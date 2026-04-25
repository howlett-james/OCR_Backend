package com.example.ocr.aadhaar;

import com.example.ocr.aadhaar.model.AadhaarResponse;
import com.example.ocr.aadhaar.model.AadhaarOcrMicroservicesResponse;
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
class AadhaarOcrServiceTest {

    @Mock private RestTemplate restTemplate;
    @Mock private VerhoeffValidator verhoeffValidator;
    @InjectMocks private AadhaarOcrService aadhaarOcrService;

    @Test
    void testProcessAadhaar_success() throws Exception {
        ReflectionTestUtils.setField(aadhaarOcrService, "ocrMicroservicesUrl", "http://localhost:5000");

        MultipartFile mockFile = mock(MultipartFile.class);
        when(mockFile.getInputStream()).thenReturn(new ByteArrayInputStream(new byte[0]));
        when(mockFile.getOriginalFilename()).thenReturn("aadhaar.jpg");

        AadhaarOcrMicroservicesResponse ocrResponse = new AadhaarOcrMicroservicesResponse();
        ocrResponse.setStatus("success");
        ocrResponse.setDocType("aadhaar_front");
        ocrResponse.setName("Rajesh Kumar");
        ocrResponse.setDob("15/08/1990");
        ocrResponse.setAadhaarNumber("1234 5678 9012");
        ocrResponse.setGender("Male");
        ocrResponse.setMaskedNumber("XXXX-XXXX-9012");
        ocrResponse.setConfidence("high");
        ocrResponse.setRawZones(Map.of("zone1", "text"));

        when(restTemplate.postForEntity(anyString(), any(HttpEntity.class), eq(AadhaarOcrMicroservicesResponse.class)))
                .thenReturn(new ResponseEntity<>(ocrResponse, HttpStatus.OK));
        when(verhoeffValidator.validate("1234 5678 9012")).thenReturn(true);

        AadhaarResponse response = aadhaarOcrService.processAadhaar(mockFile, "front");

        assertEquals("success", response.getStatus());
        assertEquals("aadhaar_front", response.getDocType());
        assertEquals("high", response.getConfidence());
        assertEquals("XXXX-XXXX-9012", response.getMaskedNumber());
    }

    @Test
    void testProcessAadhaar_microservicesUnreachable() throws Exception {
        ReflectionTestUtils.setField(aadhaarOcrService, "ocrMicroservicesUrl", "http://localhost:5000");

        MultipartFile mockFile = mock(MultipartFile.class);
        when(mockFile.getInputStream()).thenReturn(new ByteArrayInputStream(new byte[0]));
        when(mockFile.getOriginalFilename()).thenReturn("aadhaar.jpg");

        when(restTemplate.postForEntity(anyString(), any(HttpEntity.class), eq(AadhaarOcrMicroservicesResponse.class)))
                .thenThrow(new RestClientException("Connection refused"));

        AadhaarResponse response = aadhaarOcrService.processAadhaar(mockFile, "front");

        assertEquals("failed", response.getStatus());
    }

    @Test
    void testProcessAadhaar_microservicesReturnsError() throws Exception {
        ReflectionTestUtils.setField(aadhaarOcrService, "ocrMicroservicesUrl", "http://localhost:5000");

        MultipartFile mockFile = mock(MultipartFile.class);
        when(mockFile.getInputStream()).thenReturn(new ByteArrayInputStream(new byte[0]));
        when(mockFile.getOriginalFilename()).thenReturn("aadhaar.jpg");

        AadhaarOcrMicroservicesResponse ocrResponse = new AadhaarOcrMicroservicesResponse();
        ocrResponse.setError("Could not process image");

        when(restTemplate.postForEntity(anyString(), any(HttpEntity.class), eq(AadhaarOcrMicroservicesResponse.class)))
                .thenReturn(new ResponseEntity<>(ocrResponse, HttpStatus.OK));

        AadhaarResponse response = aadhaarOcrService.processAadhaar(mockFile, "front");

        assertEquals("failed", response.getStatus());
    }
}
