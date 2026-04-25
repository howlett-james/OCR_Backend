package com.example.ocr.gateway.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "audit_log")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Instant requestTimestamp;

    @Column(nullable = false)
    private String endpoint;

    @Column(nullable = false)
    private String clientIp;

    @Column(nullable = false)
    private String docType;

    @Column(nullable = false)
    private String status;

    @Column(nullable = false)
    private Long latencyMs;

    private String fileName;

    private Long fileSizeBytes;
}
