package com.example.ocr.pan;

import com.example.ocr.common.MultipartInputStreamFileResource;
import com.example.ocr.pan.model.PanFields;
import com.example.ocr.pan.model.PanResponse;
import com.example.ocr.pan.model.SidecarResponse;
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

    @Value("${ocr.sidecar.url}")
    private String sidecarUrl;

    public PanOcrService(RestTemplate restTemplate, PanValidator panValidator) {
        this.restTemplate = restTemplate;
        this.panValidator = panValidator;
    }

    public PanResponse processPan(MultipartFile file) throws IOException {
        HttpEntity<MultiValueMap<String, Object>> requestEntity = buildMultipartRequest(file);

        SidecarResponse sidecar;
        try {
            ResponseEntity<SidecarResponse> response = restTemplate.postForEntity(
                    sidecarUrl + "/ocr/pan", requestEntity, SidecarResponse.class);

            if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
                log.warn("Sidecar returned empty response");
                return failedResponse("OCR service returned empty response.");
            }
            sidecar = response.getBody();

        } catch (RestClientException e) {
            log.error("Python EasyOCR sidecar unreachable at {}: {}", sidecarUrl, e.getMessage());
            return failedResponse("OCR service is not running. Please start the Python sidecar.");
        } catch (Exception e) {
            log.error("Unexpected error during OCR processing", e);
            return failedResponse("Unexpected error during OCR processing.");
        }

        if (sidecar.getError() != null && !sidecar.getError().isBlank()) {
            log.warn("Sidecar returned error: {}", sidecar.getError());
            return failedResponse(sidecar.getError());
        }

        boolean valid = sidecar.getPanNumber() != null
                && !sidecar.getPanNumber().isBlank()
                && panValidator.validate(sidecar.getPanNumber());

        String confidence = sidecar.getConfidence() != null ? sidecar.getConfidence() : "low";
        String status = determineStatus(valid, confidence, sidecar);

        PanFields fields = PanFields.builder()
                .panNumber(sidecar.getPanNumber())
                .name(sidecar.getName())
                .fatherName(sidecar.getFatherName())
                .dob(sidecar.getDob())
                .build();

        return PanResponse.builder()
                .status(status)
                .docType("pan")
                .extractedFields(fields)
                .confidence(confidence)
                .rawText(sidecar.getRawZones() != null ? sidecar.getRawZones().toString() : "")
                .build();
    }

    @SuppressWarnings("unchecked")
    public Map<String, String> extractZonesRaw(MultipartFile file) throws IOException {
        HttpEntity<MultiValueMap<String, Object>> requestEntity = buildMultipartRequest(file);

        ResponseEntity<Map> response = restTemplate.postForEntity(
                sidecarUrl + "/ocr/pan/zones", requestEntity, Map.class);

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

    private String determineStatus(boolean valid, String confidence, SidecarResponse sidecar) {
        boolean allEmpty = (sidecar.getPanNumber() == null || sidecar.getPanNumber().isBlank())
                && (sidecar.getName() == null || sidecar.getName().isBlank())
                && (sidecar.getDob() == null || sidecar.getDob().isBlank());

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
