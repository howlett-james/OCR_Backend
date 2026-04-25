package com.example.ocr.aadhaar.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;

import java.util.Map;

@Data @NoArgsConstructor @AllArgsConstructor
public class AadhaarOcrMicroservicesResponse {

    @JsonProperty("status")
    private String status;

    @JsonProperty("doc_type")
    private String docType;

    @JsonProperty("name")
    private String name;

    @JsonProperty("father_name")
    private String fatherName;

    @JsonProperty("dob")
    private String dob;

    @JsonProperty("gender")
    private String gender;

    @JsonProperty("aadhaar_number")
    private String aadhaarNumber;

    @JsonProperty("masked_number")
    private String maskedNumber;

    @JsonProperty("address")
    private String address;

    @JsonProperty("confidence")
    private String confidence;

    @JsonProperty("raw_zones")
    private Map<String, String> rawZones;

    @JsonProperty("error")
    private String error;
}
