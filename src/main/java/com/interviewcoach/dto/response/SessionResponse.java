package com.interviewcoach.dto.response;

import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SessionResponse {
    private UUID sessionId;
    private UUID userId;
    private String jdText;
    private String resumeText;
    private Integer overallScore;
    private Integer matchPercentage;
    private LocalDateTime createdAt;
}
