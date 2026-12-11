-- NHI Sentinel Phase 1 Schema: Organizations, Users, RBAC Memberships, Cloud Accounts, Connections, Scan Jobs, Audit Trail

CREATE TABLE organizations (
    id UUID PRIMARY KEY,
    name VARCHAR(150) NOT NULL,
    slug VARCHAR(100) NOT NULL UNIQUE,
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE users (
    id UUID PRIMARY KEY,
    email VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(150) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE organization_memberships (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role VARCHAR(40) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_org_membership UNIQUE (organization_id, user_id)
);

CREATE INDEX idx_org_memberships_user ON organization_memberships(user_id);
CREATE INDEX idx_org_memberships_org ON organization_memberships(organization_id);

CREATE TABLE cloud_accounts (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    provider VARCHAR(32) NOT NULL,
    account_identifier VARCHAR(64) NOT NULL,
    display_name VARCHAR(150) NOT NULL,
    environment VARCHAR(32) NOT NULL,
    connection_status VARCHAR(32) NOT NULL DEFAULT 'PENDING_VALIDATION',
    last_validated_at TIMESTAMPTZ,
    last_scan_at TIMESTAMPTZ,
    metadata JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_org_provider_account UNIQUE (organization_id, provider, account_identifier)
);

CREATE INDEX idx_cloud_accounts_org ON cloud_accounts(organization_id);
CREATE INDEX idx_cloud_accounts_status ON cloud_accounts(organization_id, connection_status);

CREATE TABLE cloud_connections (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    cloud_account_id UUID NOT NULL UNIQUE REFERENCES cloud_accounts(id) ON DELETE CASCADE,
    auth_method VARCHAR(40) NOT NULL,
    role_arn VARCHAR(255) NOT NULL,
    external_id VARCHAR(128) NOT NULL,
    region VARCHAR(40) NOT NULL,
    validation_status VARCHAR(32) NOT NULL DEFAULT 'PENDING',
    last_error_message TEXT,
    validated_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_cloud_connections_org ON cloud_connections(organization_id);

CREATE TABLE scan_jobs (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    cloud_account_id UUID NOT NULL REFERENCES cloud_accounts(id) ON DELETE CASCADE,
    status VARCHAR(32) NOT NULL,
    scan_type VARCHAR(40) NOT NULL,
    discovered_count INTEGER NOT NULL DEFAULT 0,
    partial_scan BOOLEAN NOT NULL DEFAULT FALSE,
    error_summary TEXT,
    triggered_by_user_id UUID REFERENCES users(id) ON DELETE SET NULL,
    started_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    completed_at TIMESTAMPTZ
);

CREATE INDEX idx_scan_jobs_org_account ON scan_jobs(organization_id, cloud_account_id, started_at DESC);

CREATE TABLE audit_events (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    actor_user_id UUID,
    actor_email VARCHAR(255),
    action VARCHAR(80) NOT NULL,
    target_type VARCHAR(64) NOT NULL,
    target_id VARCHAR(128),
    outcome VARCHAR(32) NOT NULL,
    details JSONB NOT NULL DEFAULT '{}'::jsonb,
    ip_address VARCHAR(64),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_audit_events_org_created ON audit_events(organization_id, created_at DESC);
CREATE INDEX idx_audit_events_action ON audit_events(organization_id, action);

