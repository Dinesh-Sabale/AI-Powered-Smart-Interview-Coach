package com.interviewcoach.controller;

import com.interviewcoach.dto.response.AnswerResponse;
import com.interviewcoach.dto.request.AnswerSubmissionRequest;
import com.interviewcoach.service.AnswerService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;

@RestController
@RequestMapping("/api/answers")
@RequiredArgsConstructor
public class AnswerController {

    private final AnswerService answerService;

    @PostMapping("/submit")
    public ResponseEntity<AnswerResponse> submitAnswer(
            @Valid @RequestBody AnswerSubmissionRequest request,
            Principal principal) {
        
        String userEmail = principal.getName();
        AnswerResponse response = answerService.submitAnswer(request, userEmail);
        return ResponseEntity.ok(response);
    }
}
