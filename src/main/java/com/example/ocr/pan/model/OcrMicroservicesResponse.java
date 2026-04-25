package com.example.ocr.pan.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;

import java.util.Map;

@Data @NoArgsConstructor @AllArgsConstructor
public class OcrMicroservicesResponse {

    @JsonProperty("pan_number")
    private String panNumber;

    @JsonProperty("name")
    private String name;

    @JsonProperty("father_name")
    private String fatherName;

    @JsonProperty("dob")
    private String dob;

    @JsonProperty("confidence")
    private String confidence;

    @JsonProperty("raw_zones")
    private Map<String, String> rawZones;

    @JsonProperty("error")
    private String error;
}
