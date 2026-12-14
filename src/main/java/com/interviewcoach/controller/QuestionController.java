package com.interviewcoach.controller;

import com.interviewcoach.dto.request.QuestionGenerationRequest;
import com.interviewcoach.dto.response.QuestionResponse;
import com.interviewcoach.service.QuestionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/questions")
@RequiredArgsConstructor
public class QuestionController {

    private final QuestionService questionService;

    @PostMapping("/generate")
    public ResponseEntity<List<QuestionResponse>> generateQuestions(
            @Valid @RequestBody QuestionGenerationRequest request,
            Principal principal) {
        
        String userEmail = principal.getName();
        List<QuestionResponse> response = questionService.generateQuestions(request.getSessionId(), userEmail);
        return ResponseEntity.ok(response);
    }
}
