package com.interviewcoach.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.interviewcoach.ai.OpenAiClient;
import com.interviewcoach.dto.response.AnswerResponse;
import com.interviewcoach.dto.request.AnswerSubmissionRequest;
import com.interviewcoach.entity.Answer;
import com.interviewcoach.entity.Question;
import com.interviewcoach.entity.Session;
import com.interviewcoach.entity.User;
import com.interviewcoach.repository.AnswerRepository;
import com.interviewcoach.repository.QuestionRepository;
import com.interviewcoach.repository.SessionRepository;
import com.interviewcoach.repository.UserRepository;
import com.interviewcoach.util.PromptBuilder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class AnswerService {

    private final QuestionRepository questionRepository;
    private final AnswerRepository answerRepository;
    private final SessionRepository sessionRepository;
    private final UserRepository userRepository;
    private final OpenAiClient openAiClient;
    private final PromptBuilder promptBuilder;
    private final ObjectMapper objectMapper;

    @Transactional
    public AnswerResponse submitAnswer(AnswerSubmissionRequest request, String userEmail) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with email: " + userEmail));

        Question question = questionRepository.findById(request.getQuestionId())
                .orElseThrow(() -> new IllegalArgumentException("Question not found with ID: " + request.getQuestionId()));

        Session session = question.getSession();
        if (!session.getUser().getId().equals(user.getId())) {
            throw new SecurityException("Unauthorized access to this session's question");
        }

        String systemPrompt = promptBuilder.buildScoringSystemPrompt();
        String userPrompt = promptBuilder.buildScoringUserPrompt(question.getQuestionText(), request.getAnswerText());

        String fallbackScoring = generateFallbackScoring(question.getQuestionText(), request.getAnswerText());

        String jsonResponse = openAiClient.getChatResponse(systemPrompt, userPrompt, fallbackScoring);
        log.info("Raw AI response received: {}", jsonResponse);

        // Clean up code block tags if present
        if (jsonResponse.startsWith("```json")) {
            jsonResponse = jsonResponse.substring(7);
        }
        if (jsonResponse.endsWith("```")) {
            jsonResponse = jsonResponse.substring(0, jsonResponse.length() - 3);
        }
        jsonResponse = jsonResponse.trim();

        EvaluationTemplate evaluation;
        try {
            evaluation = objectMapper.readValue(jsonResponse, EvaluationTemplate.class);
        } catch (Exception e) {
            log.error("Failed to parse JSON response from AI client. Falling back to default grading.", e);
            evaluation = new EvaluationTemplate();
            evaluation.setScore(5);
            evaluation.setFeedback("The answer was recorded successfully. Automated feedback parsing encountered a formatting discrepancy. Default score assigned.");
        }

        // Apply strict rules:
        // 1. Any score above 7 requires technical correctness (e.g. no obvious misconceptions).
        // 2. Answers containing obvious misconceptions automatically receive a maximum score of 2.
        boolean hasMisconception = hasObviousMisconceptions(question.getQuestionText(), request.getAnswerText());
        if (hasMisconception) {
            if (evaluation.getScore() > 2) {
                log.warn("Score capped to 2 due to detected misconceptions in the answer. Original score was: {}", evaluation.getScore());
                evaluation.setScore(2);
                evaluation.setFeedback("Evaluation Capped: The answer contains major technical misconceptions or off-topic information. " + evaluation.getFeedback());
            }
        }

        try {
            // Check if answer already exists to overwrite/update, else create new
            Answer answer = answerRepository.findByQuestionId(question.getId())
                    .orElse(Answer.builder().question(question).build());

            answer.setAnswerText(request.getAnswerText());
            answer.setAiScore(evaluation.getScore());
            answer.setAiFeedback(evaluation.getFeedback());
            answer.setTechnicalAccuracy(evaluation.getTechnicalAccuracy() != null ? evaluation.getTechnicalAccuracy() : evaluation.getScore());
            answer.setCommunicationScore(evaluation.getCommunicationScore() != null ? evaluation.getCommunicationScore() : evaluation.getScore());
            answer.setConfidenceScore(evaluation.getConfidenceScore() != null ? evaluation.getConfidenceScore() : evaluation.getScore());
            answer.setGrammarScore(evaluation.getGrammarScore() != null ? evaluation.getGrammarScore() : evaluation.getScore());
            answer.setCompleteness(evaluation.getCompleteness() != null ? evaluation.getCompleteness() : evaluation.getScore());
            answer.setTechnicalKeywordsUsed(evaluation.getTechnicalKeywordsUsed());
            answer.setMissingConcepts(evaluation.getMissingConcepts());
            answer.setImprovementSuggestions(evaluation.getImprovementSuggestions());

            Answer savedAnswer = answerRepository.save(answer);

            // Trigger overall score update for the session
            updateSessionOverallScore(session);

            return AnswerResponse.builder()
                    .id(savedAnswer.getId())
                    .questionId(question.getId())
                    .answerText(savedAnswer.getAnswerText())
                    .aiScore(savedAnswer.getAiScore())
                    .aiFeedback(savedAnswer.getAiFeedback())
                    .technicalAccuracy(savedAnswer.getTechnicalAccuracy())
                    .communicationScore(savedAnswer.getCommunicationScore())
                    .confidenceScore(savedAnswer.getConfidenceScore())
                    .grammarScore(savedAnswer.getGrammarScore())
                    .completeness(savedAnswer.getCompleteness())
                    .technicalKeywordsUsed(savedAnswer.getTechnicalKeywordsUsed())
                    .missingConcepts(savedAnswer.getMissingConcepts())
                    .improvementSuggestions(savedAnswer.getImprovementSuggestions())
                    .build();

        } catch (Exception e) {
            log.error("Failed to save evaluated answer in database: {}", e.getMessage(), e);
            throw new RuntimeException("Database error saving response evaluation: " + e.getMessage(), e);
        }
    }

    private void updateSessionOverallScore(Session session) {
        List<Question> questions = questionRepository.findBySessionId(session.getId());
        double totalScore = 0;
        int answeredCount = 0;

        for (Question q : questions) {
            Answer a = q.getAnswer();
            if (a == null) {
                // Check database directly if not loaded in Hibernate context
                a = answerRepository.findByQuestionId(q.getId()).orElse(null);
            }
            if (a != null && a.getAiScore() != null) {
                totalScore += a.getAiScore();
                answeredCount++;
            }
        }

        if (answeredCount > 0) {
            int averageScore = (int) Math.round(totalScore / answeredCount);
            session.setOverallScore(averageScore);
            sessionRepository.save(session);
        }
    }

    private String generateFallbackScoring(String questionText, String answerText) {
        if (answerText == null || answerText.trim().isEmpty()) {
            return "{\"score\":0,\"feedback\":\"No answer was provided. Please provide a response to evaluate.\"}";
        }
        
        String cleanAnswer = answerText.trim().toLowerCase();
        if (cleanAnswer.length() < 12) {
            return "{\"score\":1,\"feedback\":\"The answer is too short to be evaluated and does not address the question.\"}";
        }

        if (cleanAnswer.contains("don't know") || cleanAnswer.contains("dont know") || 
            cleanAnswer.contains("no idea") || cleanAnswer.contains("not sure") || 
            cleanAnswer.contains("wrong answer") || cleanAnswer.contains("gibberish") ||
            cleanAnswer.contains("rubbish") || cleanAnswer.equals("test") || 
            cleanAnswer.equals("asdf") || cleanAnswer.equals("dummy")) {
            return "{\"score\":1,\"feedback\":\"The candidate indicated they do not know the answer or provided an invalid response. The technical content is incorrect or missing.\"}";
        }

        String q = questionText.toLowerCase();

        // 1. JWT / Security misconception checking
        if (q.contains("jwt") || q.contains("security")) {
            if (cleanAnswer.contains("postgresql") && cleanAnswer.contains("jwt validation")) {
                return "{\"score\":0,\"feedback\":\"Major technical misconception: JWT validation is not performed by the PostgreSQL database. In Spring Boot, JWT validation is executed within the Spring Security filter chain (specifically by a custom JWT filter or authentication provider) and checked in memory using libraries like jjwt or spring-security-oauth2-resource-server.\"}";
            }
            if (cleanAnswer.contains("css") || cleanAnswer.contains("color") || cleanAnswer.contains("styling") || cleanAnswer.contains("style")) {
                return "{\"score\":0,\"feedback\":\"Major technical misconception: Security filters are backend interceptors used to secure API endpoints, authorize roles, and authenticate incoming requests. They are completely unrelated to website colors, styles, or CSS layouts.\"}";
            }
        }

        // 2. JPA / Hibernate misconception checking
        if (q.contains("jpa") || q.contains("hibernate") || q.contains("transaction")) {
            if (cleanAnswer.contains("frontend") || cleanAnswer.contains("css") || cleanAnswer.contains("styling") || cleanAnswer.contains("ui") || cleanAnswer.contains("colors")) {
                return "{\"score\":0,\"feedback\":\"Major technical misconception: JPA and Hibernate are Java object-relational mapping (ORM) technologies used for database persistence on the backend. They have nothing to do with frontend UI development, CSS, or webpage layout management.\"}";
            }
        }

        // 3. General cross-boundary check: Backend question answered with frontend-only layout terms
        boolean isBackendQuestion = q.contains("spring") || q.contains("jpa") || q.contains("hibernate") || 
                                    q.contains("postgresql") || q.contains("database") || q.contains("java") || 
                                    q.contains("pdfbox") || q.contains("backend") || q.contains("docker");
        boolean isFrontendAnswer = cleanAnswer.contains("css") || cleanAnswer.contains("styling") || 
                                   cleanAnswer.contains("tailwind") || cleanAnswer.contains("website colors") || 
                                   cleanAnswer.contains("html structure") || cleanAnswer.contains("flexbox") ||
                                   cleanAnswer.contains("margin") || cleanAnswer.contains("padding");

        if (isBackendQuestion && isFrontendAnswer) {
            return "{\"score\":1,\"feedback\":\"The answer is completely incorrect and off-topic. It discusses frontend styling/CSS concepts for a backend-oriented question.\"}";
        }

        // 3. OpenAI / REST / Client misconception checking
        if (q.contains("openai") || q.contains("rest") || q.contains("client")) {
            if (cleanAnswer.contains("postgresql") && (cleanAnswer.contains("css") || cleanAnswer.contains("internet"))) {
                return "{\"score\":0,\"feedback\":\"Major technical misconception: Connecting PostgreSQL database directly to the internet or using CSS files to communicate with OpenAI is architecturally impossible and extremely insecure. Communication with OpenAI models is done using HTTP requests from custom Java REST clients (e.g. RestTemplate or WebClient).\"}";
            }
        }

        // Keyword mapping for scoring
        int matchedKeywords = 0;
        int totalKeywords = 0;
        String[] keywords = new String[0];

        if (q.contains("spring boot") && q.contains("configuration")) {
            keywords = new String[]{"spring", "boot", "configuration", "auto", "inject", "ioc", "properties", "yml", "annotation"};
        } else if (q.contains("jpa") && q.contains("hibernate")) {
            keywords = new String[]{"jpa", "hibernate", "transaction", "entity", "orm", "database", "session", "persistence"};
        } else if (q.contains("security") && q.contains("jwt")) {
            keywords = new String[]{"security", "jwt", "filter", "token", "auth", "chain"};
        } else if (q.contains("pdf") && q.contains("pdfbox")) {
            keywords = new String[]{"pdf", "pdfbox", "apache", "document", "parse", "read", "load"};
        } else if (q.contains("optimistic") && q.contains("pessimistic")) {
            keywords = new String[]{"lock", "optimistic", "pessimistic", "version", "db", "concurrency", "jpa"};
        } else if (q.contains("react") && q.contains("context api")) {
            keywords = new String[]{"react", "context", "state", "provider", "consumer", "hook", "usecontext"};
        } else if (q.contains("axios") && q.contains("interceptor")) {
            keywords = new String[]{"axios", "interceptor", "jwt", "request", "response", "token", "header", "auth"};
        } else if (q.contains("optimize") && q.contains("render")) {
            keywords = new String[]{"react", "memo", "usememo", "usecallback", "render", "state", "prop", "optimize"};
        } else if (q.contains("docker") && q.contains("compose")) {
            keywords = new String[]{"docker", "compose", "container", "service", "build", "image", "volume", "port"};
        } else if (q.contains("indices") && q.contains("postgresql")) {
            keywords = new String[]{"index", "postgresql", "query", "performance", "scan", "b-tree", "explain"};
        } else if (q.contains("openai") && q.contains("rest")) {
            keywords = new String[]{"openai", "rest", "client", "api", "gpt", "model", "http"};
        } else if (q.contains("exception") && q.contains("handle")) {
            keywords = new String[]{"exception", "handler", "controlleradvice", "http", "response", "spring", "status"};
        }

        if (keywords.length > 0) {
            totalKeywords = keywords.length;
            for (String kw : keywords) {
                if (cleanAnswer.contains(kw)) {
                    matchedKeywords++;
                }
            }
        } else {
            String[] qWords = q.split("\\W+");
            for (String qw : qWords) {
                if (qw.length() > 4) {
                    totalKeywords++;
                    if (cleanAnswer.contains(qw)) {
                        matchedKeywords++;
                    }
                }
            }
        }

        int score;
        String feedback;

        if (totalKeywords == 0) {
            score = 5;
            feedback = "The answer was recorded successfully. Automated feedback parsing assigned a baseline score.";
        } else {
            double ratio = (double) matchedKeywords / totalKeywords;
            if (ratio == 0) {
                score = 1;
                feedback = "The response does not seem to address the question or contain any relevant technical keywords. Please provide a technically accurate response.";
            } else if (ratio < 0.3) {
                score = 3;
                feedback = "The answer contains a few matching terms but is mostly incorrect or off-topic, failing to address the core concepts of the question.";
            } else if (ratio < 0.6) {
                score = 5;
                feedback = "The answer is partially correct but lacks detailed explanation and is missing several key technical concepts.";
            } else if (ratio < 0.85) {
                score = 7;
                feedback = "The answer is mostly correct with some missing details or minor gaps, demonstrating a solid theoretical understanding.";
            } else {
                score = 9;
                feedback = "Excellent! The answer is technically correct, complete, and covers all key aspects of the question with appropriate terminology.";
            }
        }

        return String.format(
            "{\"score\":%d,\"feedback\":\"%s\"," +
            "\"technicalAccuracy\":%d,\"communicationScore\":%d,\"confidenceScore\":8,\"grammarScore\":9,\"completeness\":%d," +
            "\"technicalKeywordsUsed\":[],\"missingConcepts\":[],\"improvementSuggestions\":[]}",
            score, feedback, score, score, score
        );
    }

    public static boolean hasObviousMisconceptions(String question, String answer) {
        if (answer == null) return false;
        String q = question.toLowerCase();
        String a = answer.toLowerCase();

        // Connect PostgreSQL directly to the internet / use CSS to communicate with OpenAI
        if (q.contains("openai") || q.contains("rest") || q.contains("client")) {
            if (a.contains("postgresql") && (a.contains("css") || a.contains("internet"))) {
                return true;
            }
        }

        // JWT / Spring Security
        if (q.contains("jwt") || q.contains("security")) {
            if (a.contains("postgresql") && a.contains("jwt validation")) {
                return true;
            }
            if (a.contains("css") || a.contains("color") || a.contains("styling") || a.contains("style")) {
                return true;
            }
        }

        // JPA / Hibernate
        if (q.contains("jpa") || q.contains("hibernate") || q.contains("transaction")) {
            if (a.contains("frontend") || a.contains("css") || a.contains("styling") || a.contains("ui") || a.contains("colors")) {
                return true;
            }
        }

        // General cross-boundary check: Backend question answered with frontend-only layout terms
        boolean isBackendQuestion = q.contains("spring") || q.contains("jpa") || q.contains("hibernate") || 
                                    q.contains("postgresql") || q.contains("database") || q.contains("java") || 
                                    q.contains("pdfbox") || q.contains("backend") || q.contains("docker");
        boolean isFrontendAnswer = a.contains("css") || a.contains("styling") || 
                                   a.contains("tailwind") || a.contains("website colors") || 
                                   a.contains("html structure") || a.contains("flexbox") ||
                                   a.contains("margin") || a.contains("padding");

        if (isBackendQuestion && isFrontendAnswer) {
            return true;
        }

        return false;
    }

    @lombok.Data
    private static class EvaluationTemplate {
        private Integer score;
        private String feedback;
        private Integer technicalAccuracy;
        private Integer communicationScore;
        private Integer confidenceScore;
        private Integer grammarScore;
        private Integer completeness;
        private java.util.List<String> technicalKeywordsUsed = new java.util.ArrayList<>();
        private java.util.List<String> missingConcepts = new java.util.ArrayList<>();
        private java.util.List<String> improvementSuggestions = new java.util.ArrayList<>();
    }
}
