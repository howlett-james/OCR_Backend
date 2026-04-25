package com.example.ocr.aadhaar;

import com.example.ocr.aadhaar.model.AadhaarResponse;
import com.example.ocr.aadhaar.model.AadhaarSidecarResponse;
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

    @Value("${ocr.sidecar.url}")
    private String sidecarUrl;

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
                ? sidecarUrl + "/ocr/aadhaar/back"
                : sidecarUrl + "/ocr/aadhaar";

        AadhaarSidecarResponse sidecar;
        try {
            ResponseEntity<AadhaarSidecarResponse> response = restTemplate.postForEntity(
                    url, requestEntity, AadhaarSidecarResponse.class);

            if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
                log.warn("Sidecar returned empty response");
                return failedResponse(side, "OCR service returned empty response.");
            }
            sidecar = response.getBody();
        } catch (RestClientException e) {
            log.error("Python EasyOCR sidecar unreachable at {}: {}", sidecarUrl, e.getMessage());
            return failedResponse(side, "OCR service is not running. Please start the Python sidecar.");
        } catch (Exception e) {
            log.error("Unexpected error during OCR processing", e);
            return failedResponse(side, "Unexpected error during OCR processing.");
        }

        if (sidecar.getError() != null && !sidecar.getError().isBlank()) {
            return failedResponse(side, sidecar.getError());
        }

        // Validate Aadhaar number
        boolean valid = sidecar.getAadhaarNumber() != null
                && !sidecar.getAadhaarNumber().isBlank()
                && verhoeffValidator.validate(sidecar.getAadhaarNumber());

        String confidence = sidecar.getConfidence() != null ? sidecar.getConfidence() : "low";
        String status = sidecar.getStatus() != null ? sidecar.getStatus() : "review";

        // Override status if Verhoeff fails
        if (sidecar.getAadhaarNumber() != null && !valid) {
            status = "review";
        }

        ExtractedFields fields = ExtractedFields.builder()
                .name(sidecar.getName())
                .fatherName(sidecar.getFatherName())
                .dob(sidecar.getDob())
                .number(sidecar.getAadhaarNumber())
                .gender(sidecar.getGender())
                .address(sidecar.getAddress())
                .build();

        return AadhaarResponse.builder()
                .status(status)
                .docType(sidecar.getDocType() != null ? sidecar.getDocType() : "aadhaar_" + side)
                .extractedFields(fields)
                .confidence(confidence)
                .maskedNumber(sidecar.getMaskedNumber())
                .rawText(sidecar.getRawZones() != null ? sidecar.getRawZones().toString() : "")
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
