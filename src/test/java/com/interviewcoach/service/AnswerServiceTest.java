package com.interviewcoach.service;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

public class AnswerServiceTest {

    @Test
    public void testHasObviousMisconceptions_OpenAiCss() {
        String question = "Describe a scenario where you integrated custom REST clients to call external OpenAI models.";
        String wrongAnswer = "I connected PostgreSQL directly to the internet and used CSS files to communicate with OpenAI.";
        
        boolean hasMisconception = AnswerService.hasObviousMisconceptions(question, wrongAnswer);
        assertTrue(hasMisconception, "Should detect PostgreSQL and CSS misconception for OpenAI integration question");
    }

    @Test
    public void testHasObviousMisconceptions_JwtPostgres() {
        String question = "How do you implement security filters and JWT validation in Spring Security 6?";
        String wrongAnswer = "JWT validation is performed by PostgreSQL. Security filters are used for website colors and CSS styling.";

        boolean hasMisconception = AnswerService.hasObviousMisconceptions(question, wrongAnswer);
        assertTrue(hasMisconception, "Should detect PostgreSQL and CSS misconception for JWT security question");
    }

    @Test
    public void testHasObviousMisconceptions_JpaFrontend() {
        String question = "What is your experience with JPA, Hibernate, and transaction boundary management?";
        String wrongAnswer = "I use JPA and Hibernate for frontend development and CSS management.";

        boolean hasMisconception = AnswerService.hasObviousMisconceptions(question, wrongAnswer);
        assertTrue(hasMisconception, "Should detect JPA/Hibernate on frontend misconception");
    }
}
