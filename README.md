# NHI Sentinel — Non-Human Identity Governance Platform

**Autonomous Non-Human Identity (NHI) Risk Assessment, Ownership Governance, and Lifecycle Management Across Cloud Environments**

NHI Sentinel is a full-stack enterprise cybersecurity governance platform that discovers, inventories, analyzes, scores, and governs Non-Human Identities (IAM users, IAM roles, service-linked roles, and access keys) with explainable 5-dimension risk scoring, deterministic policies, and approval-bound remediation.

---

## Key Capabilities

- **Multi-Tenant & RBAC Security**: Organization-level tenant isolation, stateless JWT + BCrypt authentication, per-IP auth rate limiting, and role-based access control (`ADMIN`, `SECURITY_ANALYST`, `APPROVER`, `AUDITOR`).
- **AWS Cloud Onboarding & Discovery**: Cross-account STS `AssumeRole` + `ExternalId` connection validation (no long-lived cloud keys persisted), paginated AWS IAM discovery with exponential backoff + jitter retry, and partial-scan safety.
- **Ownership & Analysis Engines**:
  - **6-Tier Ownership Resolution** keeping `VERIFIED` administrative assignments strictly separate from `INFERRED` signals.
  - **Permission Analysis** detecting administrative policies, wildcard actions/resources, IAM modification rights, broad trust policies, and effective-permission completeness.
  - **Credential Metadata Analysis** tracking access key age, 90-day rotation compliance, and unused/multiple active keys (zero secret values stored).
  - **Activity Analysis** classifying missing telemetry honestly as `INSUFFICIENT_EVIDENCE` rather than false inactivity.
- **5-Dimension Explainable Risk Engine**:
  - Weighted scoring: **Permission (30%) + Credential (25%) + Lifecycle (20%) + Ownership (15%) + Activity (10%)** with mandatory critical escalation rules and duplicate-prevented findings.
- **Lifecycle & Deterministic Policy Engine**:
  - State machine (`DISCOVERED` → `CLASSIFIED` → `ACTIVE` → `REVIEW_REQUIRED` → `REMEDIATION_PENDING` → `REMEDIATED` → `DECOMMISSIONED`), periodic review workflows, and versioned governance policies.
- **Approval-Bound Remediation**:
  - `OBSERVE` (default), `RECOMMEND`, `APPROVE`, and `ENFORCE` modes; SHA-256 plan-hash approval binding; stale-plan detection (`409`); idempotent execution; and post-execution verification.

---

## Tech Stack

| Layer | Technologies |
|---|---|
| **Backend** | Java 21, Spring Boot 3.4, Spring Security (JWT), Spring Data JPA, Hibernate, Flyway, AWS SDK v2 (`sts`, `iam`), OpenAPI (`springdoc`) |
| **Database** | PostgreSQL 16+ (`JSONB`, UUID PKs, Flyway migrations `V1`–`V6`), Redis 7 |
| **Frontend** | React 19, TypeScript, Vite, Tailwind CSS, React Router, TanStack Query, Recharts, Lucide Icons |
| **Testing & CI** | JUnit 5, Mockito, MockMvc, Vitest, React Testing Library, GitHub Actions, Docker Compose |

---

## Documentation

- **System Architecture, ERD & API Contracts**: [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)
- **Security Review**: [docs/SECURITY_REVIEW.md](docs/SECURITY_REVIEW.md)

---

## Clone & Run Locally

### 1. Clone the Repository
```bash
git clone https://github.com/Jayachandran-jay/NHI-Sentinel-non-human-identity-governance.git
cd NHI-Sentinel-non-human-identity-governance
cp .env.example .env
```

### 2. Option A — Docker Compose (Recommended)
```bash
docker compose up --build
```
- **Frontend**: http://localhost:5173
- **Backend API**: http://localhost:8080/api/v1
- **Swagger / OpenAPI**: http://localhost:8080/swagger-ui.html

### 3. Option B — Run Locally Without Docker
Requires **Java 21+**, **Node.js 20+**, and **PostgreSQL 16+** (`nhi_sentinel` and `nhi_sentinel_test` databases owned by `nhi_user` with password `nhi_dev_password`).

**Backend (Live AWS STS/IAM mode):**
```bash
cd backend
./mvnw spring-boot:run
```

**Backend (Sandbox Demo mode — no AWS account required):**
```bash
cd backend
./mvnw spring-boot:run -Dspring-boot.run.profiles=demo
```

**Frontend:**
```bash
cd frontend
npm install
npm run dev
```
Open http://localhost:5173 and click **Create Organization** to register your first `ADMIN` account.

---

## Running Automated Tests

```bash
# Backend unit + PostgreSQL integration tests (12 tests)
cd backend && ./mvnw verify

# Frontend production build + Vitest / React Testing Library (13 tests)
cd frontend && npm run build && npm test
```
