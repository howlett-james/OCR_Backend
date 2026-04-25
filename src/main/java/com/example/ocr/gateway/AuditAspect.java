package com.example.ocr.gateway;

import com.example.ocr.gateway.entity.AuditLog;
import com.example.ocr.gateway.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.multipart.MultipartFile;

import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;

@Aspect
@Component
@RequiredArgsConstructor
@Slf4j
public class AuditAspect {

    private final AuditLogRepository auditLogRepository;

    @Around("execution(* com.example.ocr.aadhaar.AadhaarController.*(..)) || execution(* com.example.ocr.pan.PanController.*(..))")
    public Object audit(ProceedingJoinPoint joinPoint) throws Throwable {
        long start = System.currentTimeMillis();
        String status = "SUCCESS";
        String docType = joinPoint.getSignature().getName().contains("Aadhaar") ? "aadhaar" : "pan";

        // Extract file info from args
        String fileName = null;
        long fileSize = 0;
        for (Object arg : joinPoint.getArgs()) {
            if (arg instanceof MultipartFile file) {
                fileName = file.getOriginalFilename();
                fileSize = file.getSize();
            }
        }

        try {
            return joinPoint.proceed();
        } catch (Throwable t) {
            status = "FAILED";
            throw t;
        } finally {
            long latency = System.currentTimeMillis() - start;
            String clientIp = "unknown";
            String endpoint = "unknown";
            try {
                ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
                if (attrs != null) {
                    HttpServletRequest req = attrs.getRequest();
                    clientIp = req.getRemoteAddr();
                    endpoint = req.getMethod() + " " + req.getRequestURI();
                }
            } catch (Exception ignored) {}

            try {
                auditLogRepository.save(AuditLog.builder()
                        .requestTimestamp(Instant.now())
                        .endpoint(endpoint)
                        .clientIp(clientIp)
                        .docType(docType)
                        .status(status)
                        .latencyMs(latency)
                        .fileName(fileName)
                        .fileSizeBytes(fileSize)
                        .build());
            } catch (Exception e) {
                log.error("Failed to save audit log: {}", e.getMessage());
            }

            log.info("Audit → endpoint={}, ip={}, docType={}, status={}, latency={}ms",
                    endpoint, clientIp, docType, status, latency);
        }
    }
}
