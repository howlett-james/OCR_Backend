package com.example.ocr.pan;

import com.example.ocr.common.MultipartInputStreamFileResource;
import com.example.ocr.pan.model.PanFields;
import com.example.ocr.pan.model.PanResponse;
import com.example.ocr.pan.model.OcrMicroservicesResponse;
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
import java.util.Map;

@Service
@Slf4j
public class PanOcrService {

    private final RestTemplate restTemplate;
    private final PanValidator panValidator;

    @Value("${ocr.microservices.url}")
    private String ocrMicroservicesUrl;

    public PanOcrService(RestTemplate restTemplate, PanValidator panValidator) {
        this.restTemplate = restTemplate;
        this.panValidator = panValidator;
    }

    public PanResponse processPan(MultipartFile file) throws IOException {
        HttpEntity<MultiValueMap<String, Object>> requestEntity = buildMultipartRequest(file);

        OcrMicroservicesResponse ocrResponse;
        try {
            ResponseEntity<OcrMicroservicesResponse> response = restTemplate.postForEntity(
                    ocrMicroservicesUrl + "/ocr/pan", requestEntity, OcrMicroservicesResponse.class);

            if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
                log.warn("OCR Microservices returned empty response");
                return failedResponse("OCR service returned empty response.");
            }
            ocrResponse = response.getBody();

        } catch (RestClientException e) {
            log.error("Python EasyOCR Microservices unreachable at {}: {}", ocrMicroservicesUrl, e.getMessage());
            return failedResponse("OCR service is not running. Please start the OCR Microservices.");
        } catch (Exception e) {
            log.error("Unexpected error during OCR processing", e);
            return failedResponse("Unexpected error during OCR processing.");
        }

        if (ocrResponse.getError() != null && !ocrResponse.getError().isBlank()) {
            log.warn("OCR Microservices returned error: {}", ocrResponse.getError());
            return failedResponse(ocrResponse.getError());
        }

        boolean valid = ocrResponse.getPanNumber() != null
                && !ocrResponse.getPanNumber().isBlank()
                && panValidator.validate(ocrResponse.getPanNumber());

        String confidence = ocrResponse.getConfidence() != null ? ocrResponse.getConfidence() : "low";
        String status = determineStatus(valid, confidence, ocrResponse);

        PanFields fields = PanFields.builder()
                .panNumber(ocrResponse.getPanNumber())
                .name(ocrResponse.getName())
                .fatherName(ocrResponse.getFatherName())
                .dob(ocrResponse.getDob())
                .build();

        return PanResponse.builder()
                .status(status)
                .docType("pan")
                .extractedFields(fields)
                .confidence(confidence)
                .rawText(ocrResponse.getRawZones() != null ? ocrResponse.getRawZones().toString() : "")
                .build();
    }

    @SuppressWarnings("unchecked")
    public Map<String, String> extractZonesRaw(MultipartFile file) throws IOException {
        HttpEntity<MultiValueMap<String, Object>> requestEntity = buildMultipartRequest(file);

        ResponseEntity<Map> response = restTemplate.postForEntity(
                ocrMicroservicesUrl + "/ocr/pan/zones", requestEntity, Map.class);

        return response.getBody();
    }

    private HttpEntity<MultiValueMap<String, Object>> buildMultipartRequest(MultipartFile file) throws IOException {
        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("file", new MultipartInputStreamFileResource(
                file.getInputStream(), file.getOriginalFilename()));

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);

        return new HttpEntity<>(body, headers);
    }

    private String determineStatus(boolean valid, String confidence, OcrMicroservicesResponse ocrResponse) {
        boolean allEmpty = (ocrResponse.getPanNumber() == null || ocrResponse.getPanNumber().isBlank())
                && (ocrResponse.getName() == null || ocrResponse.getName().isBlank())
                && (ocrResponse.getDob() == null || ocrResponse.getDob().isBlank());

        if (allEmpty) return "failed";
        if (valid && ("high".equals(confidence) || "medium".equals(confidence))) return "success";
        return "review";
    }

    private PanResponse failedResponse(String message) {
        return PanResponse.builder()
                .status("failed")
                .docType("pan")
                .confidence("low")
                .rawText(message)
                .build();
    }
}
