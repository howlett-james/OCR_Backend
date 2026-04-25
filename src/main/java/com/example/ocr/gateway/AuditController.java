package com.example.ocr.gateway;

import com.example.ocr.gateway.entity.AuditLog;
import com.example.ocr.gateway.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/audit")
@RequiredArgsConstructor
public class AuditController {

    private final AuditLogRepository auditLogRepository;

    @GetMapping("/logs")
    public ResponseEntity<List<AuditLog>> getLogs() {
        List<AuditLog> logs = auditLogRepository.findAll();
        return ResponseEntity.ok(logs);
    }

    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getStats() {
        List<AuditLog> logs = auditLogRepository.findAll();

        long totalRequests = logs.size();
        long successCount = logs.stream().filter(l -> "SUCCESS".equals(l.getStatus())).count();
        long failedCount = logs.stream().filter(l -> "FAILED".equals(l.getStatus())).count();
        double avgLatency = logs.stream().mapToLong(AuditLog::getLatencyMs).average().orElse(0);

        Map<String, Long> byDocType = logs.stream()
                .collect(Collectors.groupingBy(AuditLog::getDocType, Collectors.counting()));

        return ResponseEntity.ok(Map.of(
                "totalRequests", totalRequests,
                "successCount", successCount,
                "failedCount", failedCount,
                "avgLatencyMs", Math.round(avgLatency),
                "byDocType", byDocType
        ));
    }
}
