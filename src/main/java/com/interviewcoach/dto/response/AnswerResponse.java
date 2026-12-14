package com.interviewcoach.dto.response;

import lombok.*;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AnswerResponse {
    private UUID id;
    private UUID questionId;
    private String answerText;
    private Integer aiScore;
    private String aiFeedback;
    private Integer technicalAccuracy;
    private Integer communicationScore;
    private Integer confidenceScore;
    private Integer grammarScore;
    private Integer completeness;
    private java.util.List<String> technicalKeywordsUsed;
    private java.util.List<String> missingConcepts;
    private java.util.List<String> improvementSuggestions;
}
