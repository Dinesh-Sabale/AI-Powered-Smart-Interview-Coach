package com.interviewcoach.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.util.UUID;

@Entity
@Table(name = "answers")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Answer {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "question_id", nullable = false)
    @NotNull(message = "Question is required for an answer")
    private Question question;

    @Column(name = "answer_text", columnDefinition = "TEXT", nullable = false)
    @NotNull(message = "Answer text cannot be null")
    private String answerText;

    @Column(name = "ai_score")
    private Integer aiScore;

    @Column(name = "ai_feedback", columnDefinition = "TEXT")
    private String aiFeedback;

    @Column(name = "technical_accuracy")
    private Integer technicalAccuracy;

    @Column(name = "communication_score")
    private Integer communicationScore;

    @Column(name = "confidence_score")
    private Integer confidenceScore;

    @Column(name = "grammar_score")
    private Integer grammarScore;

    @Column(name = "completeness")
    private Integer completeness;

    @ElementCollection
    @CollectionTable(name = "answer_keywords", joinColumns = @JoinColumn(name = "answer_id"))
    @Column(name = "keyword")
    private java.util.List<String> technicalKeywordsUsed;

    @ElementCollection
    @CollectionTable(name = "answer_missing_concepts", joinColumns = @JoinColumn(name = "answer_id"))
    @Column(name = "concept")
    private java.util.List<String> missingConcepts;

    @ElementCollection
    @CollectionTable(name = "answer_suggestions", joinColumns = @JoinColumn(name = "answer_id"))
    @Column(name = "suggestion")
    private java.util.List<String> improvementSuggestions;
}
