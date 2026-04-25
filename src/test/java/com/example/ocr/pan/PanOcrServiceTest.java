package com.example.ocr.pan;

import com.example.ocr.pan.model.PanResponse;
import com.example.ocr.pan.model.OcrMicroservicesResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PanOcrServiceTest {

    @Mock private RestTemplate restTemplate;
    @Mock private PanValidator panValidator;
    @InjectMocks private PanOcrService panOcrService;

    @Test
    void testProcessPan_success() throws Exception {
        ReflectionTestUtils.setField(panOcrService, "ocrMicroservicesUrl", "http://localhost:5000");

        MultipartFile mockFile = mock(MultipartFile.class);
        when(mockFile.getInputStream()).thenReturn(new ByteArrayInputStream(new byte[0]));
        when(mockFile.getOriginalFilename()).thenReturn("pan.jpg");

        OcrMicroservicesResponse ocrResponse = new OcrMicroservicesResponse();
        ocrResponse.setPanNumber("ABCDE1234F");
        ocrResponse.setName("RAJESH KUMAR");
        ocrResponse.setFatherName("SURESH KUMAR");
        ocrResponse.setDob("15/08/1990");
        ocrResponse.setConfidence("high");
        ocrResponse.setRawZones(Map.of("zone1", "text"));

        when(restTemplate.postForEntity(anyString(), any(HttpEntity.class), eq(OcrMicroservicesResponse.class)))
                .thenReturn(new ResponseEntity<>(ocrResponse, HttpStatus.OK));
        when(panValidator.validate("ABCDE1234F")).thenReturn(true);

        PanResponse response = panOcrService.processPan(mockFile);

        assertEquals("success", response.getStatus());
        assertEquals("pan", response.getDocType());
        assertEquals("high", response.getConfidence());
        assertEquals("ABCDE1234F", response.getExtractedFields().getPanNumber());
    }

    @Test
    void testProcessPan_microservicesUnreachable() throws Exception {
        ReflectionTestUtils.setField(panOcrService, "ocrMicroservicesUrl", "http://localhost:5000");

        MultipartFile mockFile = mock(MultipartFile.class);
        when(mockFile.getInputStream()).thenReturn(new ByteArrayInputStream(new byte[0]));
        when(mockFile.getOriginalFilename()).thenReturn("pan.jpg");

        when(restTemplate.postForEntity(anyString(), any(HttpEntity.class), eq(OcrMicroservicesResponse.class)))
                .thenThrow(new RestClientException("Connection refused"));

        PanResponse response = panOcrService.processPan(mockFile);

        assertEquals("failed", response.getStatus());
    }

    @Test
    void testProcessPan_microservicesReturnsError() throws Exception {
        ReflectionTestUtils.setField(panOcrService, "ocrMicroservicesUrl", "http://localhost:5000");

        MultipartFile mockFile = mock(MultipartFile.class);
        when(mockFile.getInputStream()).thenReturn(new ByteArrayInputStream(new byte[0]));
        when(mockFile.getOriginalFilename()).thenReturn("pan.jpg");

        OcrMicroservicesResponse ocrResponse = new OcrMicroservicesResponse();
        ocrResponse.setError("Could not process image");

        when(restTemplate.postForEntity(anyString(), any(HttpEntity.class), eq(OcrMicroservicesResponse.class)))
                .thenReturn(new ResponseEntity<>(ocrResponse, HttpStatus.OK));

        PanResponse response = panOcrService.processPan(mockFile);

        assertEquals("failed", response.getStatus());
    }
}
