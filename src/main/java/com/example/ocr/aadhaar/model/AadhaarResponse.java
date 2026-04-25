package com.example.ocr.aadhaar.model;

import lombok.*;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class AadhaarResponse {
    private String status;
    private String docType;
    private ExtractedFields extractedFields;
    private String confidence;
    private String maskedNumber;
    private String rawText;
}
