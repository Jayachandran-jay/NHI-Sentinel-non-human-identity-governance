-- NHI Sentinel Phase 3 Schema: Ownership, Workload Associations, Permissions, Credentials Metadata, Activity Telemetry

CREATE TABLE ownership_records (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    identity_id UUID NOT NULL REFERENCES nhi_identities(id) ON DELETE CASCADE,
    ownership_type VARCHAR(24) NOT NULL,
    resolution_source VARCHAR(48) NOT NULL,
    owner_name VARCHAR(150) NOT NULL,
    owner_email VARCHAR(255),
    confidence_score NUMERIC(5,2) NOT NULL,
    verified_by_user_id UUID REFERENCES users(id) ON DELETE SET NULL,
    verified_at TIMESTAMPTZ,
    evidence JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_ownership_identity ON ownership_records(organization_id, identity_id);
CREATE INDEX idx_ownership_type ON ownership_records(organization_id, ownership_type);

CREATE TABLE workload_associations (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    identity_id UUID NOT NULL REFERENCES nhi_identities(id) ON DELETE CASCADE,
    workload_name VARCHAR(255) NOT NULL,
    workload_type VARCHAR(64) NOT NULL,
    resource_identifier VARCHAR(512),
    association_source VARCHAR(48) NOT NULL,
    confidence_score NUMERIC(5,2) NOT NULL,
    metadata JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_workload_identity ON workload_associations(organization_id, identity_id);

CREATE TABLE identity_permissions (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    identity_id UUID NOT NULL REFERENCES nhi_identities(id) ON DELETE CASCADE,
    policy_name VARCHAR(255) NOT NULL,
    policy_arn VARCHAR(512),
    policy_type VARCHAR(32) NOT NULL,
    has_wildcard_action BOOLEAN NOT NULL DEFAULT FALSE,
    has_wildcard_resource BOOLEAN NOT NULL DEFAULT FALSE,
    is_administrative BOOLEAN NOT NULL DEFAULT FALSE,
    has_iam_modification BOOLEAN NOT NULL DEFAULT FALSE,
    broad_trust_policy BOOLEAN NOT NULL DEFAULT FALSE,
    external_principals JSONB NOT NULL DEFAULT '[]'::jsonb,
    effective_permissions_complete BOOLEAN NOT NULL DEFAULT FALSE,
    analysis_notes TEXT,
    policy_document JSONB NOT NULL DEFAULT '{}'::jsonb,
    analyzed_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_identity_permissions_identity ON identity_permissions(organization_id, identity_id);
CREATE INDEX idx_identity_permissions_admin ON identity_permissions(organization_id, is_administrative);

CREATE TABLE credentials_metadata (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    identity_id UUID NOT NULL REFERENCES nhi_identities(id) ON DELETE CASCADE,
    credential_type VARCHAR(40) NOT NULL,
    credential_identifier VARCHAR(128) NOT NULL,
    status VARCHAR(32) NOT NULL,
    created_at_provider TIMESTAMPTZ,
    last_used_at TIMESTAMPTZ,
    expires_at TIMESTAMPTZ,
    age_days INTEGER NOT NULL DEFAULT 0,
    rotation_compliant BOOLEAN NOT NULL DEFAULT TRUE,
    anomalies JSONB NOT NULL DEFAULT '[]'::jsonb,
    analyzed_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_credentials_identity ON credentials_metadata(organization_id, identity_id);
CREATE INDEX idx_credentials_compliance ON credentials_metadata(organization_id, rotation_compliant);

CREATE TABLE activity_records (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    identity_id UUID NOT NULL REFERENCES nhi_identities(id) ON DELETE CASCADE,
    telemetry_source VARCHAR(64) NOT NULL,
    last_activity_at TIMESTAMPTZ,
    days_since_last_activity INTEGER,
    event_count INTEGER NOT NULL DEFAULT 0,
    telemetry_available BOOLEAN NOT NULL DEFAULT FALSE,
    inactivity_candidate BOOLEAN NOT NULL DEFAULT FALSE,
    telemetry_status VARCHAR(32) NOT NULL,
    summary JSONB NOT NULL DEFAULT '{}'::jsonb,
    analyzed_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_activity_identity ON activity_records(organization_id, identity_id);
CREATE INDEX idx_activity_status ON activity_records(organization_id, telemetry_status);

