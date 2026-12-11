-- NHI Sentinel Phase 4 Schema: 5-Dimension Risk Assessments & Explainable Security Findings

CREATE TABLE risk_assessments (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    identity_id UUID NOT NULL REFERENCES nhi_identities(id) ON DELETE CASCADE,
    overall_score NUMERIC(5,2) NOT NULL,
    severity VARCHAR(24) NOT NULL,
    permission_score NUMERIC(5,2) NOT NULL,
    credential_score NUMERIC(5,2) NOT NULL,
    lifecycle_score NUMERIC(5,2) NOT NULL,
    ownership_score NUMERIC(5,2) NOT NULL,
    activity_score NUMERIC(5,2) NOT NULL,
    confidence_score NUMERIC(5,2) NOT NULL,
    calculation_version VARCHAR(32) NOT NULL,
    escalation_applied BOOLEAN NOT NULL DEFAULT FALSE,
    escalation_reason TEXT,
    triggered_rules JSONB NOT NULL DEFAULT '[]'::jsonb,
    explanation JSONB NOT NULL DEFAULT '{}'::jsonb,
    assessed_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_risk_assessments_org_assessed ON risk_assessments(organization_id, assessed_at DESC);
CREATE INDEX idx_risk_assessments_identity ON risk_assessments(organization_id, identity_id, assessed_at DESC);

CREATE TABLE findings (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    identity_id UUID NOT NULL REFERENCES nhi_identities(id) ON DELETE CASCADE,
    risk_assessment_id UUID REFERENCES risk_assessments(id) ON DELETE SET NULL,
    finding_key VARCHAR(128) NOT NULL,
    title VARCHAR(255) NOT NULL,
    description TEXT NOT NULL,
    severity VARCHAR(24) NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'OPEN',
    confidence_score NUMERIC(5,2) NOT NULL,
    recommended_action TEXT NOT NULL,
    evidence JSONB NOT NULL DEFAULT '{}'::jsonb,
    first_detected_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    last_detected_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    resolved_at TIMESTAMPTZ,
    CONSTRAINT uq_finding_org_identity_key UNIQUE (organization_id, identity_id, finding_key)
);

CREATE INDEX idx_findings_org_status_sev ON findings(organization_id, status, severity);
CREATE INDEX idx_findings_identity ON findings(organization_id, identity_id);

