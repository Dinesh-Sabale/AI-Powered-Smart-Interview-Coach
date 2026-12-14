package com.interviewcoach.dto.response;

import lombok.*;

import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SkillGapResponse {
    private Integer matchPercentage;
    private List<SkillGapDetail> skillGaps;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SkillGapDetail {
        private UUID id;
        private String skillName;
        private Boolean inResume;
        private Boolean inJd;
        private String resourceUrl;
    }
}
