package com.example.ocr.pan;

import com.example.ocr.pan.model.PanResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/ocr")
@RequiredArgsConstructor
public class PanController {

    private static final Set<String> ALLOWED_TYPES = Set.of("image/jpeg", "image/png", "application/pdf");

    private final PanOcrService panOcrService;

    @PostMapping("/pan")
    public ResponseEntity<PanResponse> processPan(
            @RequestParam("file") MultipartFile file) throws IOException {

        PanResponse response = panOcrService.processPan(file);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/pan/zones")
    @CrossOrigin(origins = "*")
    public ResponseEntity<?> extractZones(
            @RequestParam("file") MultipartFile file) {

        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "File must not be empty."));
        }
        if (file.getContentType() == null || !ALLOWED_TYPES.contains(file.getContentType())) {
            return ResponseEntity.badRequest().body(Map.of("error", "File type not allowed. Accepted: JPEG, PNG, PDF."));
        }

        try {
            Map<String, String> zones = panOcrService.extractZonesRaw(file);
            return ResponseEntity.ok(zones);
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body(Map.of("error", "Could not reach OCR Microservices."));
        }
    }
}
