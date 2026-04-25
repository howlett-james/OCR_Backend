package com.example.ocr.gateway;

import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.Set;

@Aspect
@Component
@Slf4j
public class GatewayFilter {

    private static final Set<String> ALLOWED_TYPES = Set.of("image/jpeg", "image/png", "application/pdf");

    @Before("execution(* com.example.ocr.aadhaar.AadhaarController.*(..)) || execution(* com.example.ocr.pan.PanController.*(..))")
    public void validateAndLog(JoinPoint joinPoint) {
        log.info("Gateway → {} at {}", joinPoint.getSignature().toShortString(), Instant.now());

        for (Object arg : joinPoint.getArgs()) {
            if (arg instanceof MultipartFile file) {
                log.info("Gateway → file='{}', size={}KB, type='{}'",
                        file.getOriginalFilename(),
                        file.getSize() / 1024,
                        file.getContentType());

                if (file.isEmpty()) {
                    throw new IllegalArgumentException("File must not be empty.");
                }
                if (file.getContentType() == null || !ALLOWED_TYPES.contains(file.getContentType())) {
                    throw new IllegalArgumentException("File type not allowed. Accepted: JPEG, PNG, PDF.");
                }
            }
        }
    }
}
