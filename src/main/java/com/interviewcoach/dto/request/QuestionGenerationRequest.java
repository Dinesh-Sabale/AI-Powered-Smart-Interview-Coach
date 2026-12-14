package com.interviewcoach.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QuestionGenerationRequest {
    @NotNull(message = "Session ID is required")
    private UUID sessionId;
}
