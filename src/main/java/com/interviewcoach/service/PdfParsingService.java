package com.interviewcoach.service;

import com.interviewcoach.util.PdfUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@Service
@RequiredArgsConstructor
public class PdfParsingService {

    private final PdfUtil pdfUtil;

    public String extractTextFromPdf(MultipartFile file) {
        try {
            return pdfUtil.extractText(file);
        } catch (IOException e) {
            throw new RuntimeException("Failed to parse PDF resume: " + e.getMessage(), e);
        }
    }
}
