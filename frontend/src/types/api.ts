export type Role = 'ADMIN' | 'SECURITY_ANALYST' | 'APPROVER' | 'AUDITOR';
export type CloudProvider = 'AWS' | 'AZURE' | 'GCP';
export type EnvironmentType = 'PRODUCTION' | 'STAGING' | 'DEVELOPMENT' | 'SANDBOX';
export type ConnectionStatus = 'PENDING_VALIDATION' | 'CONNECTED' | 'VALIDATION_FAILED' | 'DISCONNECTED';
export type IdentityType = 'IAM_USER' | 'IAM_ROLE' | 'SERVICE_LINKED_ROLE' | 'SERVICE_ACCOUNT' | 'MANAGED_IDENTITY';
export type LifecycleState =
  | 'DISCOVERED'
  | 'CLASSIFIED'
  | 'ACTIVE'
  | 'REVIEW_REQUIRED'
  | 'REMEDIATION_PENDING'
  | 'REMEDIATED'
  | 'DECOMMISSIONED';
export type RiskSeverity = 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';

export interface NhiIdentity {
  id: string;
  organizationId: string;
  cloudAccountId: string;
  provider: CloudProvider;
  nativeIdentityId: string;
  identityType: IdentityType;
  displayName: string;
  environment: EnvironmentType;
  ownerName: string | null;
  ownerEmail: string | null;
  workloadAssociation: string | null;
  lifecycleState: LifecycleState;
  riskScore: number | null;
  riskSeverity: RiskSeverity | null;
  confidenceScore: number | null;
  presentInLastScan: boolean;
  permissionsMetadata: Record<string, unknown>;
  credentialMetadata: Record<string, unknown>;
  activityMetadata: Record<string, unknown>;
  discoveryMetadata: Record<string, unknown>;
  firstDiscoveredAt: string;
  lastObservedAt: string;
  lastAssessedAt: string | null;
}

export interface IdentityObservation {
  id: string;
  identityId: string;
  scanJobId: string;
  identityType: IdentityType;
  displayName: string;
  lifecycleState: LifecycleState;
  presentInScan: boolean;
  snapshot: Record<string, unknown>;
  observedAt: string;
}

export interface OwnershipRecord {
  id: string;
  identityId: string;
  ownershipType: 'VERIFIED' | 'INFERRED';
  resolutionSource: string;
  ownerName: string;
  ownerEmail: string | null;
  confidenceScore: number;
  verifiedByUserId: string | null;
  verifiedAt: string | null;
  evidence: Record<string, unknown>;
  updatedAt: string;
}

export interface IdentityPermission {
  id: string;
  identityId: string;
  policyName: string;
  policyArn: string | null;
  policyType: string;
  hasWildcardAction: boolean;
  hasWildcardResource: boolean;
  isAdministrative: boolean;
  hasIamModification: boolean;
  broadTrustPolicy: boolean;
  externalPrincipals: string[];
  effectivePermissionsComplete: boolean;
  analysisNotes: string | null;
  analyzedAt: string;
}

export interface CredentialMetadata {
  id: string;
  identityId: string;
  credentialType: string;
  credentialIdentifier: string;
  status: string;
  createdAtProvider: string | null;
  lastUsedAt: string | null;
  expiresAt: string | null;
  ageDays: number;
  rotationCompliant: boolean;
  anomalies: string[];
  analyzedAt: string;
}

export interface ActivityRecord {
  id: string;
  identityId: string;
  telemetrySource: string;
  lastActivityAt: string | null;
  daysSinceLastActivity: number | null;
  eventCount: number;
  telemetryAvailable: boolean;
  inactivityCandidate: boolean;
  telemetryStatus: 'ACTIVE' | 'INACTIVE_CANDIDATE' | 'INSUFFICIENT_EVIDENCE';
  summary: Record<string, unknown>;
  analyzedAt: string;
}

export interface UserProfile {
  userId: string;
  email: string;
  fullName: string;
  organizationId: string;
  organizationName: string;
  role: Role;
}

export interface AuthResponse {
  accessToken: string;
  tokenType: string;
  user: UserProfile;
}

export interface CloudAccount {
  id: string;
  organizationId: string;
  provider: CloudProvider;
  accountIdentifier: string;
  displayName: string;
  environment: EnvironmentType;
  connectionStatus: ConnectionStatus;
  lastValidatedAt: string | null;
  lastScanAt: string | null;
  authMethod: string | null;
  roleArn: string | null;
  maskedExternalId: string | null;
  region: string | null;
  validationStatus: string | null;
  lastErrorMessage: string | null;
  createdAt: string;
}

export interface CreateCloudAccountInput {
  provider: CloudProvider;
  accountIdentifier: string;
  displayName: string;
  environment: EnvironmentType;
  roleArn: string;
  externalId: string;
  region: string;
}

export interface ConnectionValidationResponse {
  cloudAccountId: string;
  valid: boolean;
  connectionStatus: ConnectionStatus;
  verifiedAccountId: string | null;
  callerArn: string | null;
  errorCode: string | null;
  message: string;
  validatedAt: string;
}

export interface ScanJob {
  id: string;
  cloudAccountId: string;
  status: string;
  scanType: string;
  discoveredCount: number;
  partialScan: boolean;
  errorSummary: string | null;
  startedAt: string;
  completedAt: string | null;
}

export interface AuditEvent {
  id: string;
  organizationId: string;
  actorUserId: string | null;
  actorEmail: string | null;
  action: string;
  targetType: string;
  targetId: string | null;
  outcome: string;
  details: Record<string, unknown>;
  createdAt: string;
}

export interface DashboardSummary {
  totalCloudAccounts: number;
  connectedAccounts: number;
  pendingValidationAccounts: number;
  failedValidationAccounts: number;
  totalScans: number;
  discoveredIdentities: number;
  highRiskIdentities: number;
  criticalFindings: number;
  unownedIdentities: number;
  credentialsRequiringReview: number;
  pendingApprovals: number;
  overdueLifecycleReviews: number;
  riskDistribution: Record<string, number>;
  identityTypeDistribution: Record<string, number>;
  recentFindings: Finding[];
  recentScans: ScanJob[];
  recentAuditEvents: AuditEvent[];
}

export type FindingStatus = 'OPEN' | 'ACKNOWLEDGED' | 'RESOLVED' | 'SUPPRESSED';

export interface RiskAssessment {
  id: string;
  identityId: string;
  overallScore: number;
  severity: RiskSeverity;
  permissionScore: number;
  credentialScore: number;
  lifecycleScore: number;
  ownershipScore: number;
  activityScore: number;
  confidenceScore: number;
  calculationVersion: string;
  escalationApplied: boolean;
  escalationReason: string | null;
  triggeredRules: string[];
  explanation: Record<string, unknown>;
  assessedAt: string;
}

export interface Finding {
  id: string;
  identityId: string;
  riskAssessmentId: string | null;
  findingKey: string;
  title: string;
  description: string;
  severity: RiskSeverity;
  status: FindingStatus;
  confidenceScore: number;
  recommendedAction: string;
  evidence: Record<string, unknown>;
  firstDetectedAt: string;
  lastDetectedAt: string;
  resolvedAt: string | null;
}

export interface LifecycleEvent {
  id: string;
  identityId: string;
  fromState: LifecycleState | null;
  toState: LifecycleState;
  triggerReason: string;
  actorUserId: string | null;
  actorEmail: string | null;
  metadata: Record<string, unknown>;
  createdAt: string;
}

export interface PolicyItem {
  id: string;
  policyKey: string;
  name: string;
  description: string;
  category: string;
  scope: string;
  severity: RiskSeverity;
  recommendedRemediation: string;
  approvalRequired: boolean;
  autoEnforce: boolean;
  enabled: boolean;
  currentVersion: number;
  conditions: Record<string, unknown>;
  updatedAt: string;
}

export type OperationalMode = 'OBSERVE' | 'RECOMMEND' | 'APPROVE' | 'ENFORCE';
export type RemediationActionType =
  | 'ASSIGN_OWNER'
  | 'PROPOSE_LEAST_PRIVILEGE'
  | 'REQUEST_CREDENTIAL_ROTATION'
  | 'DEACTIVATE_UNUSED_ACCESS_KEY'
  | 'REVIEW_BROAD_TRUST'
  | 'REQUEST_RETIREMENT'
  | 'DECOMMISSION_IDENTITY';
export type RemediationPlanStatus =
  | 'PROPOSED'
  | 'PENDING_APPROVAL'
  | 'APPROVED'
  | 'REJECTED'
  | 'STALE'
  | 'EXECUTED'
  | 'FAILED';

export interface ApprovalRecord {
  id: string;
  remediationPlanId: string;
  decision: string;
  boundActionType: string;
  boundTargetIdentityId: string;
  boundPlanHash: string;
  approverEmail: string;
  comments: string | null;
  decidedAt: string;
}

export interface RemediationExecution {
  id: string;
  remediationPlanId: string;
  idempotencyKey: string;
  status: string;
  verificationStatus: string;
  verificationDetails: string | null;
  executionLogs: string[];
  errorMessage: string | null;
  executedByEmail: string | null;
  executedAt: string;
}

export interface RemediationPlan {
  id: string;
  identityId: string;
  findingId: string | null;
  actionType: RemediationActionType;
  operationalMode: OperationalMode;
  status: RemediationPlanStatus;
  title: string;
  rationale: string;
  targetParameters: Record<string, unknown>;
  planHash: string;
  snapshotObservedAt: string;
  approvalRequired: boolean;
  destructiveAction: boolean;
  proposedByEmail: string | null;
  expiresAt: string;
  createdAt: string;
  approvals: ApprovalRecord[];
  executions: RemediationExecution[];
}

export interface PageResponse<T> {
  items: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface ApiErrorPayload {
  timestamp: string;
  status: number;
  error: string;
  code: string;
  message: string;
  path: string;
  validationErrors?: Record<string, string>;
}

