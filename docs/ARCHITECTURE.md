# NHI Sentinel — System Architecture, ERD, Module Structure & API Contracts

## 1. Architectural Overview

**NHI Sentinel** is an enterprise Non-Human Identity (NHI) governance platform built as a **modular monolith** using Java 21+ / Spring Boot 3.x on the backend, PostgreSQL 16+ (with Flyway & JSONB) for persistence, Redis for background job coordination/rate-limiting, and React + TypeScript + Vite on the frontend.

### Core Architectural Principles
- **Strict Layered Flow**: `Controller → Service → Repository → Database`. Controllers handle HTTP mapping, Bean Validation, and RBAC annotations (`@PreAuthorize`); zero business logic resides in controllers.
- **Multi-Tenant Isolation**: Every tenant-owned entity carries `organization_id` (UUID). Tenant context is resolved from the authenticated JWT principal (`TenantContext`) and enforced at service and repository query boundaries.
- **Provider Abstraction**: Cloud provider integrations (initially AWS; extensible to Azure and GCP) sit behind connector interfaces (`CloudConnectionValidator`, `CloudIdentityDiscoveryConnector`, `CloudRemediationExecutor`).
- **Least-Privilege & Zero Secret Persistence**: AWS integration uses STS `AssumeRole` with `ExternalId` and temporary credentials. Long-lived cloud secrets or access keys are never persisted in PostgreSQL or exposed to the frontend.
- **Explainable Governance**: Every risk score is decomposed into 5 weighted dimensions (Permission 30%, Credential 25%, Lifecycle 20%, Ownership 15%, Activity 10%) with mandatory escalation rules and immutable audit evidence.

---

## 2. Backend Module Structure

All backend code lives under `backend/src/main/java/com/nhisentinel/`:

```text
com.nhisentinel/
├── NhiSentinelApplication.java
├── common/                          # Shared base entities, DTOs, exceptions, tenant context, pagination, masking
│   ├── api/                         # ApiResponse, PageResponse, ApiError
│   ├── exception/                   # GlobalExceptionHandler, DomainException, ResourceNotFoundException, etc.
│   ├── security/                    # TenantContext, SecurityUtils
│   └── persistence/                 # BaseEntity, TenantScopedEntity
├── auth/                            # Module 1: Authentication & Authorization (JWT, BCrypt, RBAC, Rate Limiting)
├── organization/                    # Module 2: Organization & Tenant Management
├── cloudaccount/                    # Module 3: Cloud Account Management & Connection Validation
├── connector/                       # Module 4: Cloud Provider Connectors (Interface + AWS STS/IAM/CloudTrail)
│   └── aws/                         # AwsStsConnector, AwsIamDiscoveryConnector (Phase 2+)
├── discovery/                       # Module 5: NHI Discovery & Scan Job Orchestration
├── normalization/                   # Module 6: Identity Normalization
├── inventory/                       # Module 7: Identity Inventory & Observations
├── ownership/                       # Module 8: Ownership Resolution (Verified vs Inferred)
├── permission/                      # Module 9: Permission Analysis
├── credential/                      # Module 10: Credential Metadata Analysis
├── activity/                        # Module 11: Activity & Telemetry Analysis
├── risk/                            # Module 12: 5-Dimension Risk Assessment Engine & Findings
├── policy/                          # Module 13: Deterministic Policy Engine
├── lifecycle/                       # Module 14: Lifecycle State Machine & Reviews
├── remediation/                     # Module 15: Remediation Planning & Safe Execution
├── approval/                        # Module 16: Approval Workflow & Stale-Plan Binding
├── audit/                           # Module 17: Audit & Evidence Management
├── notification/                    # Module 18: Notifications
├── reporting/                       # Module 19: Governance Reporting & Exports
└── jobs/                            # Module 20: Background Job Processing & Retry/Backoff
```

### Frontend Module Structure (`frontend/src/`)

```text
src/
├── api/                 # Axios/fetch client with JWT interceptor & typed API modules
├── components/          # Reusable UI primitives (shadcn-style), layout shell, severity badges
├── context/             # AuthContext (JWT, user, organization, role)
├── hooks/               # TanStack Query hooks per domain
├── pages/               # 18 governance pages (Login, Dashboard, CloudAccounts, Inventory, etc.)
├── types/               # TypeScript interfaces matching backend DTOs
└── test/                # Vitest + React Testing Library test suites
```

---

## 3. Database Entity-Relationship Diagram (ERD)

All tables use `UUID` primary keys, `TIMESTAMPTZ` timestamps, and strict `organization_id` foreign keys for tenant isolation.

```mermaid
erDiagram
    organizations ||--o{ organization_memberships : has
    users ||--o{ organization_memberships : belongs_to
    organizations ||--o{ cloud_accounts : owns
    cloud_accounts ||--|| cloud_connections : configured_with
    cloud_accounts ||--o{ scan_jobs : runs
    cloud_accounts ||--o{ nhi_identities : contains

    nhi_identities ||--o{ identity_observations : records
    nhi_identities ||--o{ identity_permissions : has
    nhi_identities ||--o{ credentials_metadata : has
    nhi_identities ||--o{ ownership_records : assigned
    nhi_identities ||--o{ workload_associations : bound_to
    nhi_identities ||--o{ activity_records : exhibits
    nhi_identities ||--o{ risk_assessments : evaluated_by
    nhi_identities ||--o{ findings : triggers
    nhi_identities ||--o{ lifecycle_events : transitions
    nhi_identities ||--o{ remediation_plans : targeted_by

    policies ||--o{ policy_versions : versions
    policies ||--o{ findings : generates

    remediation_plans ||--o{ approvals : requires
    remediation_plans ||--o{ remediation_executions : executes

    organizations ||--o{ audit_events : logs
    organizations ||--o{ notifications : dispatches

    organizations {
        uuid id PK
        varchar name
        varchar slug UK
        varchar status
        timestamptz created_at
    }
    users {
        uuid id PK
        varchar email UK
        varchar password_hash
        varchar full_name
        boolean active
        timestamptz created_at
    }
    organization_memberships {
        uuid id PK
        uuid organization_id FK
        uuid user_id FK
        varchar role
        timestamptz created_at
    }
    cloud_accounts {
        uuid id PK
        uuid organization_id FK
        varchar provider
        varchar account_identifier
        varchar display_name
        varchar environment
        varchar connection_status
        timestamptz last_validated_at
        timestamptz last_scan_at
        jsonb metadata
    }
    cloud_connections {
        uuid id PK
        uuid organization_id FK
        uuid cloud_account_id FK
        varchar auth_method
        varchar role_arn
        varchar external_id
        varchar region
        varchar validation_status
        text last_error_message
        timestamptz validated_at
    }
    scan_jobs {
        uuid id PK
        uuid organization_id FK
        uuid cloud_account_id FK
        varchar status
        varchar scan_type
        int discovered_count
        boolean partial_scan
        text error_summary
        timestamptz started_at
        timestamptz completed_at
    }
    nhi_identities {
        uuid id PK
        uuid organization_id FK
        uuid cloud_account_id FK
        varchar provider
        varchar native_identity_id
        varchar identity_type
        varchar display_name
        varchar environment
        varchar lifecycle_state
        numeric risk_score
        varchar risk_severity
        numeric confidence_score
        timestamptz first_discovered_at
        timestamptz last_observed_at
        timestamptz last_assessed_at
    }
    audit_events {
        uuid id PK
        uuid organization_id FK
        uuid actor_user_id
        varchar actor_email
        varchar action
        varchar target_type
        varchar target_id
        varchar outcome
        jsonb details
        varchar ip_address
        timestamptz created_at
    }
```

### Phase-by-Phase Flyway Migration Plan
- **V1 (Phase 1)**: `organizations`, `users`, `organization_memberships`, `cloud_accounts`, `cloud_connections`, `scan_jobs`, `audit_events`.
- **V2 (Phase 2)**: `nhi_identities`, `identity_observations`.
- **V3 (Phase 3)**: `ownership_records`, `workload_associations`, `identity_permissions`, `credentials_metadata`, `activity_records`.
- **V4 (Phase 4)**: `risk_assessments`, `findings`.
- **V5 (Phase 5)**: `policies`, `policy_versions`, `lifecycle_events`, `notifications`.
- **V6 (Phase 6)**: `remediation_plans`, `approvals`, `remediation_executions`.

---

## 4. REST API Contracts (`/api/v1`)

All responses use a consistent envelope or standard JSON DTOs, with centralized error handling (`ApiError` with `timestamp`, `status`, `error`, `code`, `message`, `path`, `validationErrors`). Internal stack traces are never returned.

### Authentication & Organization (Phase 1)
- `POST /api/v1/auth/register` — Register user & bootstrap initial organization (returns JWT + user/org profile).
- `POST /api/v1/auth/login` — Authenticate with email & password (returns JWT + role + organizationId).
- `GET /api/v1/auth/me` — Get current authenticated user, organization, and RBAC role.

### RBAC Roles
- `ADMIN`: Full tenant administration, account onboarding, policy management, approvals, remediation execution.
- `SECURITY_ANALYST`: View inventory, run scans, triage findings, propose remediations, assign owners.
- `APPROVER`: Review and approve/reject remediation plans.
- `AUDITOR`: Read-only access to inventory, findings, risk assessments, reports, and audit trail.

### Cloud Accounts (Phase 1)
- `POST /api/v1/accounts` (`ADMIN`) — Register an AWS account with STS Role ARN, ExternalId, region, and environment.
- `GET /api/v1/accounts` (All roles) — Paginated list of tenant cloud accounts with connection status.
- `GET /api/v1/accounts/{id}` (All roles) — Get cloud account & masked connection details.
- `POST /api/v1/accounts/{id}/validate` (`ADMIN`, `SECURITY_ANALYST`) — Execute live/connector STS `AssumeRole` + `GetCallerIdentity` validation and verify account ID match.
- `POST /api/v1/accounts/{id}/scans` (`ADMIN`, `SECURITY_ANALYST`) — Initiate an NHI discovery scan job (Phase 2+).
- `GET /api/v1/accounts/{id}/scans` (All roles) — Paginated scan job history for the cloud account.

### Audit & Dashboard (Phase 1+)
- `GET /api/v1/audit/events` (All roles) — Paginated tenant-scoped audit trail.
- `GET /api/v1/dashboard/summary` (All roles) — Real-time aggregated metrics from PostgreSQL.

### Identities, Risk, Lifecycle & Remediation (Phases 2–6)
- `GET /api/v1/identities`, `GET /api/v1/identities/{id}`, `GET /api/v1/identities/{id}/permissions`, `GET /api/v1/identities/{id}/activity`, `GET /api/v1/identities/{id}/history`, `PATCH /api/v1/identities/{id}/owner`, `POST /api/v1/identities/{id}/review`
- `POST /api/v1/risk/assessments`, `GET /api/v1/risk/assessments`, `GET /api/v1/findings`, `GET /api/v1/findings/{id}`, `PATCH /api/v1/findings/{id}`, `GET /api/v1/identities/{id}/risk`
- `GET /api/v1/lifecycle/events`, `POST /api/v1/remediations`, `GET /api/v1/remediations/{id}`, `POST /api/v1/remediations/{id}/approve`, `POST /api/v1/remediations/{id}/reject`, `POST /api/v1/remediations/{id}/execute`

