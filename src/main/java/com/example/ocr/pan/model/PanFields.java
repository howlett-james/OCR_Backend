package com.example.ocr.pan.model;

import lombok.*;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class PanFields {
    private String name;
    private String fatherName;
    private String dob;
    private String panNumber;
}
