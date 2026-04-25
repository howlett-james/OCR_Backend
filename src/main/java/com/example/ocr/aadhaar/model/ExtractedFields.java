package com.example.ocr.aadhaar.model;

import lombok.*;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class ExtractedFields {
    private String name;
    private String fatherName;
    private String dob;
    private String number;
    private String gender;
    private String address;
}
