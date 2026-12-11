-- NHI Sentinel Phase 6 Schema: Remediation Plans, Bound Approvals, and Execution Logs

CREATE TABLE remediation_plans (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    identity_id UUID NOT NULL REFERENCES nhi_identities(id) ON DELETE CASCADE,
    finding_id UUID REFERENCES findings(id) ON DELETE SET NULL,
    action_type VARCHAR(48) NOT NULL,
    operational_mode VARCHAR(24) NOT NULL DEFAULT 'OBSERVE',
    status VARCHAR(32) NOT NULL DEFAULT 'PROPOSED',
    title VARCHAR(255) NOT NULL,
    rationale TEXT NOT NULL,
    target_parameters JSONB NOT NULL DEFAULT '{}'::jsonb,
    plan_hash VARCHAR(128) NOT NULL,
    snapshot_observed_at TIMESTAMPTZ NOT NULL,
    approval_required BOOLEAN NOT NULL DEFAULT TRUE,
    destructive_action BOOLEAN NOT NULL DEFAULT FALSE,
    proposed_by_user_id UUID REFERENCES users(id) ON DELETE SET NULL,
    proposed_by_email VARCHAR(255),
    expires_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_remediation_plans_org ON remediation_plans(organization_id, created_at DESC);
CREATE INDEX idx_remediation_plans_status ON remediation_plans(organization_id, status);

CREATE TABLE approvals (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    remediation_plan_id UUID NOT NULL REFERENCES remediation_plans(id) ON DELETE CASCADE,
    decision VARCHAR(24) NOT NULL,
    bound_action_type VARCHAR(48) NOT NULL,
    bound_target_identity_id UUID NOT NULL,
    bound_plan_hash VARCHAR(128) NOT NULL,
    approver_user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    approver_email VARCHAR(255) NOT NULL,
    comments TEXT,
    decided_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_approvals_plan ON approvals(remediation_plan_id, decided_at DESC);

CREATE TABLE remediation_executions (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    remediation_plan_id UUID NOT NULL REFERENCES remediation_plans(id) ON DELETE CASCADE,
    idempotency_key VARCHAR(128) NOT NULL UNIQUE,
    status VARCHAR(32) NOT NULL,
    verification_status VARCHAR(32) NOT NULL,
    verification_details TEXT,
    execution_logs JSONB NOT NULL DEFAULT '[]'::jsonb,
    error_message TEXT,
    executed_by_user_id UUID REFERENCES users(id) ON DELETE SET NULL,
    executed_by_email VARCHAR(255),
    executed_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_remediation_executions_plan ON remediation_executions(remediation_plan_id, executed_at DESC);

