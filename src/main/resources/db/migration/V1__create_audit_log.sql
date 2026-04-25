-- ============================================================
-- Migration: V1__create_audit_log.sql
-- Run this ONCE against your MS SQL Server before starting app
-- ============================================================

-- 1. Create database if it doesn't exist
IF DB_ID('ocr_gateway') IS NULL
    CREATE DATABASE ocr_gateway;
GO

USE ocr_gateway;
GO

-- 2. Create audit_log table if it doesn't exist
IF OBJECT_ID('dbo.audit_log', 'U') IS NULL
BEGIN

CREATE TABLE dbo.audit_log (
    id                 BIGINT IDENTITY(1,1) PRIMARY KEY,
    request_timestamp  DATETIME2      NOT NULL,
    endpoint           NVARCHAR(255)  NOT NULL,
    client_ip          NVARCHAR(50)   NOT NULL,
    doc_type           NVARCHAR(20)   NOT NULL,
    status             NVARCHAR(20)   NOT NULL,
    latency_ms         BIGINT         NOT NULL,
    file_name          NVARCHAR(255)  NULL,
    file_size_bytes    BIGINT         NULL
);

CREATE INDEX IX_audit_log_doc_type  ON dbo.audit_log (doc_type);
CREATE INDEX IX_audit_log_status    ON dbo.audit_log (status);
CREATE INDEX IX_audit_log_timestamp ON dbo.audit_log (request_timestamp DESC);

END
GO
