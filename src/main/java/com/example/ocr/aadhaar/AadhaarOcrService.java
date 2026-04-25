package com.example.ocr.aadhaar;

import com.example.ocr.aadhaar.model.AadhaarResponse;
import com.example.ocr.aadhaar.model.AadhaarOcrMicroservicesResponse;
import com.example.ocr.aadhaar.model.ExtractedFields;
import com.example.ocr.common.MultipartInputStreamFileResource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@Service
@Slf4j
public class AadhaarOcrService {

    private final RestTemplate restTemplate;
    private final VerhoeffValidator verhoeffValidator;

    @Value("${ocr.microservices.url}")
    private String ocrMicroservicesUrl;

    public AadhaarOcrService(RestTemplate restTemplate, VerhoeffValidator verhoeffValidator) {
        this.restTemplate = restTemplate;
        this.verhoeffValidator = verhoeffValidator;
    }

    public AadhaarResponse processAadhaar(MultipartFile file, String side) throws IOException {
        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("file", new MultipartInputStreamFileResource(file.getInputStream(), file.getOriginalFilename()));

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);
        HttpEntity<MultiValueMap<String, Object>> requestEntity = new HttpEntity<>(body, headers);

        String url = side.equals("back")
                ? ocrMicroservicesUrl + "/ocr/aadhaar/back"
                : ocrMicroservicesUrl + "/ocr/aadhaar";

        AadhaarOcrMicroservicesResponse ocrResponse;
        try {
            ResponseEntity<AadhaarOcrMicroservicesResponse> response = restTemplate.postForEntity(
                    url, requestEntity, AadhaarOcrMicroservicesResponse.class);

            if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
                log.warn("OCR Microservices returned empty response");
                return failedResponse(side, "OCR service returned empty response.");
            }
            ocrResponse = response.getBody();
        } catch (RestClientException e) {
            log.error("Python EasyOCR Microservices unreachable at {}: {}", ocrMicroservicesUrl, e.getMessage());
            return failedResponse(side, "OCR service is not running. Please start the OCR Microservices.");
        } catch (Exception e) {
            log.error("Unexpected error during OCR processing", e);
            return failedResponse(side, "Unexpected error during OCR processing.");
        }

        if (ocrResponse.getError() != null && !ocrResponse.getError().isBlank()) {
            return failedResponse(side, ocrResponse.getError());
        }

        // Validate Aadhaar number
        boolean valid = ocrResponse.getAadhaarNumber() != null
                && !ocrResponse.getAadhaarNumber().isBlank()
                && verhoeffValidator.validate(ocrResponse.getAadhaarNumber());

        String confidence = ocrResponse.getConfidence() != null ? ocrResponse.getConfidence() : "low";
        String status = ocrResponse.getStatus() != null ? ocrResponse.getStatus() : "review";

        // Override status if Verhoeff fails
        if (ocrResponse.getAadhaarNumber() != null && !valid) {
            status = "review";
        }

        ExtractedFields fields = ExtractedFields.builder()
                .name(ocrResponse.getName())
                .fatherName(ocrResponse.getFatherName())
                .dob(ocrResponse.getDob())
                .number(ocrResponse.getAadhaarNumber())
                .gender(ocrResponse.getGender())
                .address(ocrResponse.getAddress())
                .build();

        return AadhaarResponse.builder()
                .status(status)
                .docType(ocrResponse.getDocType() != null ? ocrResponse.getDocType() : "aadhaar_" + side)
                .extractedFields(fields)
                .confidence(confidence)
                .maskedNumber(ocrResponse.getMaskedNumber())
                .rawText(ocrResponse.getRawZones() != null ? ocrResponse.getRawZones().toString() : "")
                .build();
    }

    private AadhaarResponse failedResponse(String side, String message) {
        return AadhaarResponse.builder()
                .status("failed")
                .docType("aadhaar_" + side)
                .confidence("low")
                .rawText(message)
                .build();
    }
}
