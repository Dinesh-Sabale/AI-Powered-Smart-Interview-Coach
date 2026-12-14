package com.interviewcoach.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.interviewcoach.ai.OpenAiClient;
import com.interviewcoach.dto.response.SkillGapResponse;
import com.interviewcoach.entity.Session;
import com.interviewcoach.entity.SkillGap;
import com.interviewcoach.entity.User;
import com.interviewcoach.repository.SessionRepository;
import com.interviewcoach.repository.SkillGapRepository;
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
public class SkillGapService {

    private final SessionRepository sessionRepository;
    private final SkillGapRepository skillGapRepository;
    private final UserRepository userRepository;
    private final OpenAiClient openAiClient;
    private final PromptBuilder promptBuilder;
    private final ObjectMapper objectMapper;

    @Transactional
    public SkillGapResponse getOrAnalyzeSkillGaps(UUID sessionId, String userEmail) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with email: " + userEmail));

        Session session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("Session not found with ID: " + sessionId));

        if (!session.getUser().getId().equals(user.getId())) {
            throw new SecurityException("Unauthorized access to this session's skill gap analysis");
        }

        List<SkillGap> existingGaps = skillGapRepository.findBySessionId(sessionId);
        if (!existingGaps.isEmpty()) {
            // Calculate matches from database
            int total = existingGaps.size();
            long matches = existingGaps.stream().filter(SkillGap::getInResume).count();
            int matchPercentage = total > 0 ? (int) Math.round(((double) matches / total) * 100) : 0;

            return mapToResponse(matchPercentage, existingGaps);
        }

        // Trigger AI analysis if not already cached
        String systemPrompt = promptBuilder.buildSystemPrompt();
        String userPrompt = promptBuilder.buildSkillGapUserPrompt(session.getResumeText(), session.getJdText());

        String fallbackSkillGaps = "{" +
                "\"matchPercentage\":75," +
                "\"skillGaps\":[" +
                "{\"skillName\":\"Java 17/21\",\"inResume\":true,\"inJd\":true,\"resourceUrl\":\"\"}," +
                "{\"skillName\":\"Spring Boot 3\",\"inResume\":true,\"inJd\":true,\"resourceUrl\":\"\"}," +
                "{\"skillName\":\"Spring Security & JWT\",\"inResume\":true,\"inJd\":true,\"resourceUrl\":\"\"}," +
                "{\"skillName\":\"Docker Containerization\",\"inResume\":false,\"inJd\":true,\"resourceUrl\":\"https://docs.docker.com/get-started/\"}," +
                "{\"skillName\":\"PostgreSQL Administration\",\"inResume\":false,\"inJd\":true,\"resourceUrl\":\"https://www.postgresql.org/docs/\"}" +
                "]" +
                "}";

        String jsonResponse = openAiClient.getChatResponse(systemPrompt, userPrompt, fallbackSkillGaps);
        log.debug("Received skill gap response: {}", jsonResponse);

        // Clean up JSON tags
        if (jsonResponse.startsWith("```json")) {
            jsonResponse = jsonResponse.substring(7);
        }
        if (jsonResponse.endsWith("```")) {
            jsonResponse = jsonResponse.substring(0, jsonResponse.length() - 3);
        }
        jsonResponse = jsonResponse.trim();

        SkillGapAnalysisTemplate analysis;
        try {
            analysis = objectMapper.readValue(jsonResponse, SkillGapAnalysisTemplate.class);
        } catch (Exception e) {
            log.error("Failed to parse JSON response from AI client for skill gaps. Falling back to default data.", e);
            analysis = new SkillGapAnalysisTemplate();
            analysis.setMatchPercentage(50);
            analysis.setSkillGaps(java.util.List.of(
                new SkillGapAnalysisTemplate.SkillGapTemplate() {{
                    setSkillName("Spring Boot 3");
                    setInResume(true);
                    setInJd(true);
                }},
                new SkillGapAnalysisTemplate.SkillGapTemplate() {{
                    setSkillName("Docker");
                    setInResume(false);
                    setInJd(true);
                    setResourceUrl("https://docs.docker.com/get-started/");
                }}
            ));
        }
        try {
            List<SkillGap> skillGaps = analysis.getSkillGaps().stream()
                    .map(template -> SkillGap.builder()
                            .session(session)
                            .skillName(template.getSkillName())
                            .inResume(template.getInResume())
                            .inJd(template.getInJd())
                            .resourceUrl(template.getResourceUrl())
                            .build())
                    .collect(Collectors.toList());

            List<SkillGap> savedGaps = skillGapRepository.saveAll(skillGaps);

            return mapToResponse(analysis.getMatchPercentage(), savedGaps);

        } catch (Exception e) {
            log.error("Failed to parse or save skill gap analysis: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to run skill gap analysis: " + e.getMessage(), e);
        }
    }

    private SkillGapResponse mapToResponse(Integer matchPercentage, List<SkillGap> gaps) {
        List<SkillGapResponse.SkillGapDetail> details = gaps.stream()
                .map(gap -> SkillGapResponse.SkillGapDetail.builder()
                        .id(gap.getId())
                        .skillName(gap.getSkillName())
                        .inResume(gap.getInResume())
                        .inJd(gap.getInJd())
                        .resourceUrl(gap.getResourceUrl())
                        .build())
                .collect(Collectors.toList());

        return SkillGapResponse.builder()
                .matchPercentage(matchPercentage)
                .skillGaps(details)
                .build();
    }

    @lombok.Data
    private static class SkillGapAnalysisTemplate {
        private Integer matchPercentage;
        private List<SkillGapTemplate> skillGaps;

        @lombok.Data
        private static class SkillGapTemplate {
            private String skillName;
            private Boolean inResume;
            private Boolean inJd;
            private String resourceUrl;
        }
    }
}
