-- ============================================================
-- Migration: V1__create_audit_log.sql
-- Database:  ocr_gateway on 172.23.100.10\sql2019
-- Run this ONCE against your MS SQL Server before starting app
-- ============================================================

-- Drop old table if it exists (from previous gateway project)
IF OBJECT_ID('dbo.audit_log', 'U') IS NOT NULL
    DROP TABLE dbo.audit_log;
GO

-- Create fresh audit_log table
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
GO

-- Index for querying by doc_type and status
CREATE INDEX IX_audit_log_doc_type ON dbo.audit_log (doc_type);
CREATE INDEX IX_audit_log_status   ON dbo.audit_log (status);
CREATE INDEX IX_audit_log_timestamp ON dbo.audit_log (request_timestamp DESC);
GO
