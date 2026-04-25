# OCR Sample Project — Aadhaar & PAN Card OCR

Java 17 + Spring Boot 3.x API gateway that extracts text from Aadhaar and PAN card images by delegating to a Python EasyOCR Microservices, with rate limiting and audit logging to MS SQL Server.

## Prerequisites

- **Java 17+**
- **Python EasyOCR Microservices** running at `http://localhost:5000`
- **MS SQL Server** with database `ocr_gateway` (run `V1__create_audit_log.sql` to set up)
- **Gradle** (wrapper included)

## Database Setup

Run the migration script against your MS SQL Server to create the database and table:

```bash
sqlcmd -S <your-server> -i src/main/resources/db/migration/V1__create_audit_log.sql
```

Then update `src/main/resources/application.properties` with your server address and credentials.

## Run

```bash
gradlew bootRun
```

Server starts on `http://localhost:8080`.

## Architecture

```
Request → RateLimitFilter (10 req/min per IP)
        → GatewayFilter (AOP: request logging + file validation)
        → AuditAspect (AOP: audit log to MS SQL)
        → Controller → OCR Service → Python EasyOCR Microservices → Response
```

## API Endpoints

### POST /ocr/aadhaar

```bash
curl -X POST http://localhost:8080/ocr/aadhaar ^
  -F "file=@aadhaar.jpg" ^
  -F "side=front"
```

Parameters:
- `file` — Image file (JPEG, PNG, or PDF, max 5MB)
- `side` — `front` or `back` (default: `front`)

### POST /ocr/pan

```bash
curl -X POST http://localhost:8080/ocr/pan ^
  -F "file=@pan.jpg"
```

Parameters:
- `file` — Image file (JPEG, PNG, or PDF, max 5MB)

## Sample Response (Aadhaar)

```json
{
  "status": "success",
  "docType": "aadhaar_front",
  "extractedFields": {
    "name": "Rajesh Kumar",
    "dob": "15/08/1990",
    "number": "1234 5678 9012",
    "gender": "Male",
    "address": null
  },
  "confidence": "high",
  "maskedNumber": "XXXX-XXXX-9012",
  "rawText": "..."
}
```

## Sample Response (PAN)

```json
{
  "status": "success",
  "docType": "pan",
  "extractedFields": {
    "name": "RAJESH KUMAR",
    "fatherName": "SURESH KUMAR",
    "dob": "15/08/1990",
    "panNumber": "ABCDE1234F"
  },
  "confidence": "high",
  "rawText": "..."
}
```

## Rate Limit Response (HTTP 429)

```json
{
  "error": true,
  "message": "Too many requests. Please wait a moment and try again.",
  "status": 429
}
```

## Run Tests

```bash
gradlew test
```

## Project Structure

```
src/main/java/com/example/ocr/
├── OcrApplication.java
├── gateway/
│   ├── GatewayFilter.java          (AOP: request logging + file validation)
│   ├── RateLimitFilter.java         (Servlet filter: 10 req/min per IP)
│   ├── AuditAspect.java            (AOP: audit log to MS SQL)
│   ├── AuditController.java        (GET /audit/logs, /audit/stats)
│   ├── entity/
│   │   └── AuditLog.java           (JPA entity)
│   └── repository/
│       └── AuditLogRepository.java
├── common/
│   ├── CorsConfig.java
│   ├── GlobalExceptionHandler.java
│   ├── MultipartInputStreamFileResource.java
│   └── RestTemplateConfig.java
├── aadhaar/
│   ├── AadhaarController.java
│   ├── AadhaarOcrService.java       (delegates to OCR Microservices)
│   ├── VerhoeffValidator.java
│   └── model/
│       ├── AadhaarResponse.java
│       ├── AadhaarOcrMicroservicesResponse.java
│       └── ExtractedFields.java
└── pan/
    ├── PanController.java
    ├── PanOcrService.java           (delegates to OCR Microservices)
    ├── PanValidator.java
    └── model/
        ├── PanFields.java
        ├── PanResponse.java
        └── OcrMicroservicesResponse.java
```

## Database

Audit logs are written to `audit_log` table in MS SQL Server (database `ocr_gateway`).
Table is auto-created by Hibernate on startup, or you can run the migration script manually.
