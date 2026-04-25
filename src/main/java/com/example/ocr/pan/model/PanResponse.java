package com.example.ocr.pan.model;

import lombok.*;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class PanResponse {
    private String status;
    private String docType;
    private PanFields extractedFields;
    private String confidence;
    private String rawText;
}
