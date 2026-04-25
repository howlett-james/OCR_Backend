package com.example.ocr.gateway.repository;

import com.example.ocr.gateway.entity.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
}
