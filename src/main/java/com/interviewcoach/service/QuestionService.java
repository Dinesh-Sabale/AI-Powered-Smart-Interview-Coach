package com.interviewcoach.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.interviewcoach.ai.OpenAiClient;
import com.interviewcoach.dto.response.QuestionResponse;
import com.interviewcoach.entity.Question;
import com.interviewcoach.entity.Session;
import com.interviewcoach.entity.User;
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
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class QuestionService {

    private final SessionRepository sessionRepository;
    private final QuestionRepository questionRepository;
    private final UserRepository userRepository;
    private final OpenAiClient openAiClient;
    private final PromptBuilder promptBuilder;
    private final ObjectMapper objectMapper;

    @Transactional
    public List<QuestionResponse> generateQuestions(UUID sessionId, String userEmail) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with email: " + userEmail));

        Session session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("Session not found with ID: " + sessionId));

        if (!session.getUser().getId().equals(user.getId())) {
            throw new SecurityException("Unauthorized access to this session");
        }

        String systemPrompt = promptBuilder.buildSystemPrompt();
        String userPrompt = promptBuilder.buildUserPrompt(session.getResumeText(), session.getJdText());

        String fallbackQuestions = generateDynamicFallbackQuestions(session.getResumeText(), session.getJdText());

        String jsonResponse = openAiClient.getChatResponse(systemPrompt, userPrompt, fallbackQuestions);
        log.debug("Received AI response: {}", jsonResponse);

        try {
            // Clean up backticks or JSON code blocks if the LLM outputted them despite instructions
            if (jsonResponse.startsWith("```json")) {
                jsonResponse = jsonResponse.substring(7);
            }
            if (jsonResponse.endsWith("```")) {
                jsonResponse = jsonResponse.substring(0, jsonResponse.length() - 3);
            }
            jsonResponse = jsonResponse.trim();

            List<QuestionTemplate> templates = objectMapper.readValue(jsonResponse, new TypeReference<List<QuestionTemplate>>() {});

            List<Question> questions = templates.stream()
                    .map(template -> Question.builder()
                            .session(session)
                            .questionText(template.getQuestionText())
                            .category(template.getCategory())
                            .difficulty(template.getDifficulty())
                            .build())
                    .collect(Collectors.toList());

            List<Question> savedQuestions = questionRepository.saveAll(questions);

            return savedQuestions.stream()
                    .map(q -> QuestionResponse.builder()
                            .id(q.getId())
                            .questionText(q.getQuestionText())
                            .category(q.getCategory())
                            .difficulty(q.getDifficulty())
                            .build())
                    .collect(Collectors.toList());

        } catch (Exception e) {
            log.error("Failed to parse or save generated questions: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to generate questions: " + e.getMessage(), e);
        }
    }

    private String generateDynamicFallbackQuestions(String resume, String jd) {
        String combined = ((resume != null ? resume : "") + " " + (jd != null ? jd : "")).toLowerCase();
        
        java.util.List<String> selectedQuestions = new java.util.ArrayList<>();
        
        // Check Python
        if (combined.contains("python") || combined.contains("django") || combined.contains("flask") || combined.contains("fastapi") || combined.contains("sqlalchemy")) {
            selectedQuestions.add("{\"questionText\":\"Explain the Python Global Interpreter Lock (GIL) and how it affects multi-threaded applications.\",\"category\":\"Python Developer\",\"difficulty\":\"Medium\"}");
            selectedQuestions.add("{\"questionText\":\"How does FastAPI handle asynchronous requests under the hood compared to Django/Flask?\",\"category\":\"Python Developer\",\"difficulty\":\"Medium\"}");
            selectedQuestions.add("{\"questionText\":\"What is your approach to managing database migrations and queries using Django ORM or SQLAlchemy?\",\"category\":\"Python Developer\",\"difficulty\":\"Medium\"}");
            selectedQuestions.add("{\"questionText\":\"How do you optimize slow database queries and use caching (like Redis) in a Python backend?\",\"category\":\"Python Developer\",\"difficulty\":\"Hard\"}");
        }
        
        // Check Data Science / ML
        if (combined.contains("data science") || combined.contains("machine learning") || combined.contains(" ml ") || combined.contains("deep learning") || combined.contains("tensorflow") || combined.contains("pytorch") || combined.contains("nlp")) {
            selectedQuestions.add("{\"questionText\":\"Explain the trade-offs between bias and variance, and how you prevent overfitting in machine learning models.\",\"category\":\"Data Science & ML\",\"difficulty\":\"Medium\"}");
            selectedQuestions.add("{\"questionText\":\"What are the key differences between Random Forest and Gradient Boosting algorithms?\",\"category\":\"Data Science & ML\",\"difficulty\":\"Medium\"}");
            selectedQuestions.add("{\"questionText\":\"How do you handle imbalanced datasets when training a classification model?\",\"category\":\"Data Science & ML\",\"difficulty\":\"Hard\"}");
            selectedQuestions.add("{\"questionText\":\"Describe your experience with feature engineering and selecting the most relevant features for a model.\",\"category\":\"Data Science & ML\",\"difficulty\":\"Medium\"}");
        }
        
        // Check Product Management
        if (combined.contains("product manager") || combined.contains("product management") || combined.contains("roadmap") || combined.contains("scrum") || combined.contains("agile")) {
            selectedQuestions.add("{\"questionText\":\"How do you prioritize a product roadmap when dealing with competing stakeholder demands?\",\"category\":\"Product Management\",\"difficulty\":\"Medium\"}");
            selectedQuestions.add("{\"questionText\":\"What key product metrics (like DAU, MAU, retention, churn) do you track to measure feature success?\",\"category\":\"Product Management\",\"difficulty\":\"Medium\"}");
            selectedQuestions.add("{\"questionText\":\"Describe a time you had to make a difficult product decision based on conflicting user data.\",\"category\":\"Product Management\",\"difficulty\":\"Hard\"}");
            selectedQuestions.add("{\"questionText\":\"How do you design and evaluate an A/B test for a new product feature?\",\"category\":\"Product Management\",\"difficulty\":\"Medium\"}");
        }
        
        // Check UI/UX Design
        if (combined.contains("ui/ux") || combined.contains("ux ") || combined.contains("ui ") || combined.contains("designer") || combined.contains("figma") || combined.contains("wireframe") || combined.contains("usability")) {
            selectedQuestions.add("{\"questionText\":\"Describe your user research process and how you translate user insights into wireframes.\",\"category\":\"UI/UX Design\",\"difficulty\":\"Medium\"}");
            selectedQuestions.add("{\"questionText\":\"How do you construct and maintain a consistent design system across web and mobile products?\",\"category\":\"UI/UX Design\",\"difficulty\":\"Medium\"}");
            selectedQuestions.add("{\"questionText\":\"What is your approach to conducting usability testing, and how do you prioritize feedback?\",\"category\":\"UI/UX Design\",\"difficulty\":\"Medium\"}");
            selectedQuestions.add("{\"questionText\":\"Explain how you handle accessibility requirements (WCAG) in modern UI/UX design.\",\"category\":\"UI/UX Design\",\"difficulty\":\"Hard\"}");
        }
        
        // Check Frontend
        if (combined.contains("react") || combined.contains("frontend") || combined.contains("angular") || combined.contains("vue") || combined.contains("javascript") || combined.contains("typescript") || combined.contains("css")) {
            selectedQuestions.add("{\"questionText\":\"How do you structure React components and manage global state using Context API or Redux?\",\"category\":\"React Frontend\",\"difficulty\":\"Medium\"}");
            selectedQuestions.add("{\"questionText\":\"What is the purpose of Axios interceptors in a JWT authenticated client?\",\"category\":\"React Frontend\",\"difficulty\":\"Medium\"}");
            selectedQuestions.add("{\"questionText\":\"How do you optimize React render cycles and prevent unnecessary re-renders?\",\"category\":\"React Frontend\",\"difficulty\":\"Hard\"}");
            selectedQuestions.add("{\"questionText\":\"Explain the difference between Server-Side Rendering (SSR) and Client-Side Rendering (CSR) in modern web apps.\",\"category\":\"React Frontend\",\"difficulty\":\"Medium\"}");
        }
        
        // Check DevOps/Cloud
        if (combined.contains("devops") || combined.contains("aws") || combined.contains("docker") || combined.contains("kubernetes") || combined.contains("ci/cd") || combined.contains("cloud") || combined.contains("postgres") || combined.contains("database")) {
            selectedQuestions.add("{\"questionText\":\"Explain the steps to deploy a containerized full-stack application using Docker Compose.\",\"category\":\"DevOps & Cloud\",\"difficulty\":\"Medium\"}");
            selectedQuestions.add("{\"questionText\":\"How do you design database indices in PostgreSQL to optimize query performance?\",\"category\":\"DevOps & Cloud\",\"difficulty\":\"Medium\"}");
            selectedQuestions.add("{\"questionText\":\"What is the difference between blue-green deployment and canary deployment, and how do you implement them?\",\"category\":\"DevOps & Cloud\",\"difficulty\":\"Hard\"}");
            selectedQuestions.add("{\"questionText\":\"How do you secure cloud infrastructure using AWS IAM policies and VPC security groups?\",\"category\":\"DevOps & Cloud\",\"difficulty\":\"Hard\"}");
        }
        
        // Check Java/Spring Boot
        if (selectedQuestions.isEmpty() || combined.contains("java") || combined.contains("spring") || combined.contains("hibernate") || combined.contains("jpa")) {
            selectedQuestions.add("{\"questionText\":\"Explain the core concepts of Spring Boot and its configuration mechanism.\",\"category\":\"Java Backend\",\"difficulty\":\"Medium\"}");
            selectedQuestions.add("{\"questionText\":\"What is your experience with JPA, Hibernate, and transaction boundary management?\",\"category\":\"Java Backend\",\"difficulty\":\"Medium\"}");
            selectedQuestions.add("{\"questionText\":\"How do you implement security filters and JWT validation in Spring Security 6?\",\"category\":\"Security\",\"difficulty\":\"Hard\"}");
            selectedQuestions.add("{\"questionText\":\"What are the differences between optimistic locking and pessimistic locking in JPA?\",\"category\":\"JPA\",\"difficulty\":\"Hard\"}");
        }
        
        // General behavioral questions
        selectedQuestions.add("{\"questionText\":\"Describe a challenging technical problem you faced in a previous project and how you resolved it.\",\"category\":\"Behavioral\",\"difficulty\":\"Medium\"}");
        selectedQuestions.add("{\"questionText\":\"How do you handle disagreements or conflicts within a software development team?\",\"category\":\"Behavioral\",\"difficulty\":\"Medium\"}");
        selectedQuestions.add("{\"questionText\":\"Explain how you keep your technical skills up-to-date with fast-paced industry changes.\",\"category\":\"Behavioral\",\"difficulty\":\"Medium\"}");
        selectedQuestions.add("{\"questionText\":\"What is your process for reviewing code and ensuring code quality in a team setting?\",\"category\":\"Behavioral\",\"difficulty\":\"Medium\"}");
        
        // Limit to 12 questions
        java.util.List<String> finalSubList = selectedQuestions.subList(0, Math.min(12, selectedQuestions.size()));
        
        StringBuilder sb = new StringBuilder();
        sb.append("[");
        for (int i = 0; i < finalSubList.size(); i++) {
            sb.append(finalSubList.get(i));
            if (i < finalSubList.size() - 1) {
                sb.append(",");
            }
        }
        sb.append("]");
        
        return sb.toString();
    }

    @lombok.Data
    private static class QuestionTemplate {
        private String questionText;
        private String category;
        private String difficulty;
    }
}
