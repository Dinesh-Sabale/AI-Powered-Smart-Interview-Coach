package com.interviewcoach.service;

import com.interviewcoach.dto.response.SessionResponse;
import com.interviewcoach.entity.Session;
import com.interviewcoach.entity.User;
import com.interviewcoach.repository.SessionRepository;
import com.interviewcoach.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class SessionService {

    private final SessionRepository sessionRepository;
    private final UserRepository userRepository;
    private final PdfParsingService pdfParsingService;

    @Transactional
    public SessionResponse startSession(MultipartFile resume, String jdText, String userEmail) {
        if (resume == null || resume.isEmpty()) {
            throw new IllegalArgumentException("Resume file cannot be empty");
        }
        if (resume.getSize() > 5 * 1024 * 1024) {
            throw new IllegalArgumentException("Resume file size must not exceed 5MB");
        }
        String contentType = resume.getContentType();
        if (contentType == null || !contentType.equals("application/pdf")) {
            throw new IllegalArgumentException("Only PDF resumes are supported");
        }

        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with email: " + userEmail));

        String resumeText = pdfParsingService.extractTextFromPdf(resume);

        Session session = Session.builder()
                .user(user)
                .jdText(jdText)
                .resumeText(resumeText)
                .build();

        Session savedSession = sessionRepository.save(session);

        return SessionResponse.builder()
                .sessionId(savedSession.getId())
                .userId(user.getId())
                .jdText(savedSession.getJdText())
                .resumeText(savedSession.getResumeText())
                .overallScore(savedSession.getOverallScore())
                .matchPercentage(0) // Brand new sessions don't have analysis calculated yet
                .createdAt(savedSession.getCreatedAt())
                .build();
    }

    @Transactional(readOnly = true)
    public java.util.List<SessionResponse> getSessionsForUser(String userEmail) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with email: " + userEmail));

        return sessionRepository.findByUserOrderByCreatedAtDesc(user).stream()
                .map(s -> {
                    int matchPct = s.getSkillGaps().isEmpty() ? 0 : (int) Math.round(
                            ((double) s.getSkillGaps().stream().filter(sg -> sg.getInResume()).count() / s.getSkillGaps().size()) * 100
                    );

                    return SessionResponse.builder()
                            .sessionId(s.getId())
                            .userId(user.getId())
                            .jdText(s.getJdText())
                            .resumeText(s.getResumeText())
                            .overallScore(s.getOverallScore())
                            .matchPercentage(matchPct)
                            .createdAt(s.getCreatedAt())
                            .build();
                })
                .collect(java.util.stream.Collectors.toList());
    }
}
