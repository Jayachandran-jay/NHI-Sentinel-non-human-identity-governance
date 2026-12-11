-- NHI Sentinel Phase 2 Schema: Normalized NHI Inventory & Historical Observations

CREATE TABLE nhi_identities (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    cloud_account_id UUID NOT NULL REFERENCES cloud_accounts(id) ON DELETE CASCADE,
    provider VARCHAR(32) NOT NULL,
    native_identity_id VARCHAR(512) NOT NULL,
    identity_type VARCHAR(48) NOT NULL,
    display_name VARCHAR(255) NOT NULL,
    environment VARCHAR(32) NOT NULL,
    owner_name VARCHAR(150),
    owner_email VARCHAR(255),
    workload_association VARCHAR(255),
    lifecycle_state VARCHAR(32) NOT NULL DEFAULT 'DISCOVERED',
    risk_score NUMERIC(5,2),
    risk_severity VARCHAR(24),
    confidence_score NUMERIC(5,2),
    present_in_last_scan BOOLEAN NOT NULL DEFAULT TRUE,
    permissions_metadata JSONB NOT NULL DEFAULT '{}'::jsonb,
    credential_metadata JSONB NOT NULL DEFAULT '{}'::jsonb,
    activity_metadata JSONB NOT NULL DEFAULT '{}'::jsonb,
    discovery_metadata JSONB NOT NULL DEFAULT '{}'::jsonb,
    first_discovered_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    last_observed_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    last_assessed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_nhi_identity_native UNIQUE (organization_id, cloud_account_id, provider, native_identity_id)
);

CREATE INDEX idx_nhi_identities_org ON nhi_identities(organization_id);
CREATE INDEX idx_nhi_identities_org_account ON nhi_identities(organization_id, cloud_account_id);
CREATE INDEX idx_nhi_identities_org_type ON nhi_identities(organization_id, identity_type);
CREATE INDEX idx_nhi_identities_org_lifecycle ON nhi_identities(organization_id, lifecycle_state);
CREATE INDEX idx_nhi_identities_org_risk ON nhi_identities(organization_id, risk_severity);

CREATE TABLE identity_observations (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    identity_id UUID NOT NULL REFERENCES nhi_identities(id) ON DELETE CASCADE,
    scan_job_id UUID NOT NULL REFERENCES scan_jobs(id) ON DELETE CASCADE,
    identity_type VARCHAR(48) NOT NULL,
    display_name VARCHAR(255) NOT NULL,
    lifecycle_state VARCHAR(32) NOT NULL,
    present_in_scan BOOLEAN NOT NULL DEFAULT TRUE,
    snapshot JSONB NOT NULL DEFAULT '{}'::jsonb,
    observed_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_identity_observations_identity ON identity_observations(organization_id, identity_id, observed_at DESC);
CREATE INDEX idx_identity_observations_scan ON identity_observations(scan_job_id);

