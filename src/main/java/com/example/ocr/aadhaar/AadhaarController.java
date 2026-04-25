package com.example.ocr.aadhaar;

import com.example.ocr.aadhaar.model.AadhaarResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@RestController
@RequestMapping("/ocr")
@RequiredArgsConstructor
public class AadhaarController {

    private final AadhaarOcrService aadhaarOcrService;

    @PostMapping("/aadhaar")
    public ResponseEntity<AadhaarResponse> processAadhaar(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "side", defaultValue = "front") String side) throws IOException {

        if (file.isEmpty()) {
            throw new IllegalArgumentException("File must not be empty");
        }
        String contentType = file.getContentType();
        if (contentType == null || !(contentType.equals("image/jpeg") || contentType.equals("image/png") || contentType.equals("application/pdf"))) {
            throw new IllegalArgumentException("Only JPEG, PNG, or PDF files are allowed");
        }
        if (!"front".equalsIgnoreCase(side) && !"back".equalsIgnoreCase(side)) {
            throw new IllegalArgumentException("side must be front or back");
        }

        AadhaarResponse response = aadhaarOcrService.processAadhaar(file, side.toLowerCase());
        return ResponseEntity.ok(response);
    }
}
