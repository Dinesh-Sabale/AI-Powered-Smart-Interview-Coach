package com.interviewcoach.controller;

import com.interviewcoach.dto.response.SkillGapResponse;
import com.interviewcoach.service.SkillGapService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.UUID;

@RestController
@RequestMapping("/api/gaps")
@RequiredArgsConstructor
public class SkillGapController {

    private final SkillGapService skillGapService;

    @GetMapping("/{sessionId}")
    public ResponseEntity<SkillGapResponse> getSkillGaps(
            @PathVariable("sessionId") UUID sessionId,
            Principal principal) {
        
        String userEmail = principal.getName();
        SkillGapResponse response = skillGapService.getOrAnalyzeSkillGaps(sessionId, userEmail);
        return ResponseEntity.ok(response);
    }
}
