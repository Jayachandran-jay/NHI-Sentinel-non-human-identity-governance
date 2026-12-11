-- NHI Sentinel Phase 5 Schema: Lifecycle Events, Policies, Policy Versions, Notifications

ALTER TABLE nhi_identities
    ADD COLUMN last_reviewed_at TIMESTAMPTZ,
    ADD COLUMN next_review_due_at TIMESTAMPTZ;

CREATE TABLE policies (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    policy_key VARCHAR(128) NOT NULL,
    name VARCHAR(200) NOT NULL,
    description TEXT NOT NULL,
    category VARCHAR(48) NOT NULL,
    scope VARCHAR(64) NOT NULL DEFAULT 'ALL_IDENTITIES',
    severity VARCHAR(24) NOT NULL,
    recommended_remediation TEXT NOT NULL,
    approval_required BOOLEAN NOT NULL DEFAULT TRUE,
    auto_enforce BOOLEAN NOT NULL DEFAULT FALSE,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    current_version INTEGER NOT NULL DEFAULT 1,
    conditions JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_policy_org_key UNIQUE (organization_id, policy_key)
);

CREATE INDEX idx_policies_org ON policies(organization_id);

CREATE TABLE policy_versions (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    policy_id UUID NOT NULL REFERENCES policies(id) ON DELETE CASCADE,
    version_number INTEGER NOT NULL,
    severity VARCHAR(24) NOT NULL,
    approval_required BOOLEAN NOT NULL DEFAULT TRUE,
    auto_enforce BOOLEAN NOT NULL DEFAULT FALSE,
    conditions JSONB NOT NULL DEFAULT '{}'::jsonb,
    changed_by_user_id UUID REFERENCES users(id) ON DELETE SET NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_policy_versions_policy ON policy_versions(policy_id, version_number DESC);

CREATE TABLE lifecycle_events (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    identity_id UUID NOT NULL REFERENCES nhi_identities(id) ON DELETE CASCADE,
    from_state VARCHAR(32),
    to_state VARCHAR(32) NOT NULL,
    trigger_reason TEXT NOT NULL,
    actor_user_id UUID,
    actor_email VARCHAR(255),
    metadata JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_lifecycle_events_org ON lifecycle_events(organization_id, created_at DESC);
CREATE INDEX idx_lifecycle_events_identity ON lifecycle_events(organization_id, identity_id, created_at DESC);

CREATE TABLE notifications (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    recipient_email VARCHAR(255),
    title VARCHAR(200) NOT NULL,
    message TEXT NOT NULL,
    severity VARCHAR(24) NOT NULL,
    read_flag BOOLEAN NOT NULL DEFAULT FALSE,
    related_entity_type VARCHAR(64),
    related_entity_id UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_notifications_org ON notifications(organization_id, created_at DESC);

