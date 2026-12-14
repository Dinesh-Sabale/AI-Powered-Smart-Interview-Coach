package com.interviewcoach.controller;

import com.interviewcoach.dto.response.SessionResponse;
import com.interviewcoach.service.SessionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.security.Principal;

@RestController
@RequestMapping("/api/sessions")
@RequiredArgsConstructor
public class SessionController {

    private final SessionService sessionService;

    @PostMapping(value = "/start", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<SessionResponse> startSession(
            @RequestParam("resume") MultipartFile resume,
            @RequestParam("jdText") String jdText,
            Principal principal) {
        
        String userEmail = principal.getName();
        SessionResponse response = sessionService.startSession(resume, jdText, userEmail);
        return ResponseEntity.ok(response);
    }

    @GetMapping
    public ResponseEntity<java.util.List<SessionResponse>> getSessions(Principal principal) {
        String userEmail = principal.getName();
        return ResponseEntity.ok(sessionService.getSessionsForUser(userEmail));
    }
}
