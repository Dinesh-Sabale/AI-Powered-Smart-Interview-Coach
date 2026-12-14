package com.interviewcoach.ai;

import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.List;

@Component
@Slf4j
public class OpenAiClient {

    private final RestTemplate restTemplate;
    private final String apiKey;
    private final String model;
    private final String apiUrl = "https://api.openai.com/v1/chat/completions";

    public OpenAiClient(
            RestTemplate restTemplate,
            @Value("${app.openai.api-key:}") String apiKey,
            @Value("${app.openai.model:gpt-4o}") String model) {
        this.restTemplate = restTemplate;
        this.apiKey = apiKey;
        this.model = model;
    }

    public String getChatResponse(String systemPrompt, String userPrompt) {
        // Default fallback to empty array
        return getChatResponse(systemPrompt, userPrompt, "[]");
    }

    public String getChatResponse(String systemPrompt, String userPrompt, String fallbackJson) {
        if (apiKey == null || apiKey.trim().isEmpty()) {
            // Development fallback mock response in case no API Key is provided
            log.warn("OpenAI API key is missing. Triggering local dynamic fallback evaluator for user prompt: {}", userPrompt);
            return fallbackJson;
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(apiKey);

        ChatCompletionRequest requestBody = new ChatCompletionRequest();
        requestBody.setModel(model);
        requestBody.getMessages().add(new ChatMessage("system", systemPrompt));
        requestBody.getMessages().add(new ChatMessage("user", userPrompt));

        HttpEntity<ChatCompletionRequest> entity = new HttpEntity<>(requestBody, headers);

        try {
            ChatCompletionResponse response = restTemplate.postForObject(apiUrl, entity, ChatCompletionResponse.class);
            if (response != null && !response.getChoices().isEmpty()) {
                return response.getChoices().get(0).getMessage().getContent().trim();
            }
        } catch (Exception e) {
            log.error("Error communicating with OpenAI Chat API: {}", e.getMessage(), e);
            throw new RuntimeException("AI service error: " + e.getMessage(), e);
        }

        throw new RuntimeException("No response received from AI service");
    }

    @Data
    private static class ChatCompletionRequest {
        private String model;
        private List<ChatMessage> messages = new ArrayList<>();
    }

    @Data
    private static class ChatMessage {
        private String role;
        private String content;

        public ChatMessage(String role, String content) {
            this.role = role;
            this.content = content;
        }
    }

    @Data
    private static class ChatCompletionResponse {
        private List<Choice> choices = new ArrayList<>();

        @Data
        private static class Choice {
            private Message message;

            @Data
            private static class Message {
                private String content;
            }
        }
    }
}
