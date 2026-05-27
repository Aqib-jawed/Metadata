# Metadata Change Tracker

A production-grade mini version-control system for structured JSON metadata — think **"Git for JSON configs"**. Built to mirror AutoRABIT's core DevSecOps use-case: any structured metadata artifact (Salesforce field definitions, workflow rules, page layouts) can be versioned, diffed, and rolled back through a clean REST API. Every change is immutable, every rollback creates a new version, and nothing is ever deleted.

---

## Architecture

```
┌─────────────────────────────────────────────────┐
│  REST Layer  (Controllers + DTOs + Validation)  │
├─────────────────────────────────────────────────┤
│  Service Layer  (MetadataService, DiffEngine,   │
│                  RollbackService, AuthService)   │
├─────────────────────────────────────────────────┤
│  Data Layer  (Spring Data JPA + PostgreSQL 15   │
│               JSONB + Flyway Migrations)         │
└─────────────────────────────────────────────────┘
```

---

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 3.2.x |
| Persistence | Spring Data JPA + Hibernate + PostgreSQL 15 |
| Migrations | Flyway |
| Security | Spring Security 6 + JWT (jjwt 0.12.x) |
| API Docs | Springdoc OpenAPI 2.x (Swagger UI) |
| Build | Maven 3.9 |
| Testing | JUnit 5 + Mockito + MockMvc |
| Containers | Docker + docker-compose |
| CI/CD | GitHub Actions |

---

## Local Setup

```bash
# 1. Clone the repo
git clone https://github.com/your-org/metadata-tracker.git
cd metadata-tracker

# 2. Start PostgreSQL + application
docker-compose up --build

# 3. Swagger UI
open http://localhost:8080/swagger-ui.html

# 4. Seed data is loaded automatically via Flyway V5 migration
curl http://localhost:8080/api/metadata   # requires JWT — see below
```

---

## API Endpoints

### Auth

```bash
# Register
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"username":"alice","email":"alice@example.com","password":"secret123"}'

# Login — returns JWT
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"alice","password":"secret123"}'

export TOKEN="<paste token here>"
```

### Metadata CRUD

```bash
# Create object + version 1
curl -X POST http://localhost:8080/api/metadata \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"namespace":"salesforce","type":"FieldDefinition","name":"Account.SLA","payload":"{\"label\":\"SLA\",\"required\":false}","changeSummary":"Initial"}'

# List (with optional filters)
curl "http://localhost:8080/api/metadata?namespace=salesforce&page=0&size=10" \
  -H "Authorization: Bearer $TOKEN"

# Get single object
curl http://localhost:8080/api/metadata/salesforce/FieldDefinition/Account.SLA \
  -H "Authorization: Bearer $TOKEN"

# Update (adds new version)
curl -X PUT http://localhost:8080/api/metadata/salesforce/FieldDefinition/Account.SLA \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"payload":"{\"label\":\"SLA\",\"required\":true}","changeSummary":"Make required"}'

# Soft delete
curl -X DELETE http://localhost:8080/api/metadata/salesforce/FieldDefinition/Account.SLA \
  -H "Authorization: Bearer $TOKEN"
```

### Versioning

```bash
# Version history
curl "http://localhost:8080/api/metadata/salesforce/FieldDefinition/Account.SLA/history" \
  -H "Authorization: Bearer $TOKEN"

# Specific version
curl http://localhost:8080/api/metadata/salesforce/FieldDefinition/Account.SLA/versions/2 \
  -H "Authorization: Bearer $TOKEN"

# Diff two versions
curl "http://localhost:8080/api/metadata/salesforce/FieldDefinition/Account.SLA/diff?from=1&to=2" \
  -H "Authorization: Bearer $TOKEN"

# Rollback
curl -X POST http://localhost:8080/api/metadata/salesforce/FieldDefinition/Account.SLA/rollback \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"targetVersion":1,"reason":"Revert bad deploy"}'
```

---

## How the Diff Engine Works

The `DiffEngine` recursively walks two `JsonNode` trees in parallel. For every field in the baseline it checks whether the field exists in the target: if absent, it emits a `REMOVED` entry; if present with a different value, it emits `MODIFIED`. A second pass over the target finds fields absent in the baseline and emits `ADDED`. The algorithm recurses into nested objects and compares arrays element-by-element by index. Every entry carries a dot-notation path (e.g. `sections[0].heading`), the old value, and the new value. Results are serialised and cached in the `diff_cache` table — subsequent calls for the same `(objectId, from, to)` triple are served directly from the cache.

---

## How Rollback Works

A rollback **never mutates history**. Calling `POST /rollback` with `targetVersion=2` loads that version's payload, computes a fresh checksum, and inserts a brand-new version record (`is_rollback=true`, `rollback_from=2`). The version number keeps incrementing. This means you can roll back a rollback, audit the full timeline, and never lose any state.

---

## Running Tests

```bash
mvn test
# or with coverage report
mvn verify
```

Tests use an H2 in-memory database (PostgreSQL-compatible mode) via `application-test.properties`. Flyway is disabled in the test profile; the schema is created by Hibernate `create-drop`.

---

## Environment Variables

| Variable | Default | Description |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/metatrack_db` | JDBC connection URL |
| `DB_USERNAME` | `postgres` | Database username |
| `DB_PASSWORD` | `postgres` | Database password |
| `JWT_SECRET` | *(dev placeholder)* | HMAC-SHA256 signing secret (≥ 256 bits) |
| `PORT` | `8080` | HTTP port |

---

## Live Demo

[Live Demo](https://your-deployment-url-here)
