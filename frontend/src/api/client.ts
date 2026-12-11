import type {
  ActivityRecord,
  ApiErrorPayload,
  AuditEvent,
  AuthResponse,
  CloudAccount,
  ConnectionValidationResponse,
  CreateCloudAccountInput,
  CredentialMetadata,
  DashboardSummary,
  Finding,
  FindingStatus,
  IdentityObservation,
  IdentityPermission,
  LifecycleEvent,
  NhiIdentity,
  OwnershipRecord,
  PageResponse,
  PolicyItem,
  RemediationExecution,
  RemediationPlan,
  RemediationPlanStatus,
  RiskAssessment,
  ScanJob,
  UserProfile,
} from '@/types/api';

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || '/api/v1';
const TOKEN_KEY = 'nhi_sentinel_token';

export class ApiRequestError extends Error {
  status: number;
  code: string;
  validationErrors?: Record<string, string>;

  constructor(payload: ApiErrorPayload) {
    super(payload.message || 'Request failed');
    this.name = 'ApiRequestError';
    this.status = payload.status;
    this.code = payload.code;
    this.validationErrors = payload.validationErrors;
  }
}

export function getStoredToken(): string | null {
  return localStorage.getItem(TOKEN_KEY);
}

export function setStoredToken(token: string | null): void {
  if (token) {
    localStorage.setItem(TOKEN_KEY, token);
  } else {
    localStorage.removeItem(TOKEN_KEY);
  }
}

async function request<T>(path: string, options: RequestInit = {}): Promise<T> {
  const token = getStoredToken();
  const headers = new Headers(options.headers);
  if (!headers.has('Content-Type') && options.body) {
    headers.set('Content-Type', 'application/json');
  }
  if (token) {
    headers.set('Authorization', `Bearer ${token}`);
  }

  const response = await fetch(`${API_BASE_URL}${path}`, {
    ...options,
    headers,
  });

  if (!response.ok) {
    let payload: ApiErrorPayload | null = null;
    try {
      payload = (await response.json()) as ApiErrorPayload;
    } catch {
      // Ignore parse failure
    }
    if (payload) {
      throw new ApiRequestError(payload);
    }
    throw new Error(`HTTP ${response.status}: ${response.statusText}`);
  }

  return (await response.json()) as T;
}

export const apiClient = {
  login: (email: string, password: string) =>
    request<AuthResponse>('/auth/login', {
      method: 'POST',
      body: JSON.stringify({ email, password }),
    }),

  register: (fullName: string, email: string, password: string, organizationName: string) =>
    request<AuthResponse>('/auth/register', {
      method: 'POST',
      body: JSON.stringify({ fullName, email, password, organizationName }),
    }),

  me: () => request<UserProfile>('/auth/me'),

  getDashboardSummary: () => request<DashboardSummary>('/dashboard/summary'),

  listAccounts: (page = 0, size = 20) =>
    request<PageResponse<CloudAccount>>(`/accounts?page=${page}&size=${size}`),

  getAccount: (id: string) => request<CloudAccount>(`/accounts/${id}`),

  createAccount: (input: CreateCloudAccountInput) =>
    request<CloudAccount>('/accounts', {
      method: 'POST',
      body: JSON.stringify(input),
    }),

  validateAccount: (id: string) =>
    request<ConnectionValidationResponse>(`/accounts/${id}/validate`, {
      method: 'POST',
    }),

  listScans: (accountId: string, page = 0, size = 10) =>
    request<PageResponse<ScanJob>>(`/accounts/${accountId}/scans?page=${page}&size=${size}`),

  triggerScan: (accountId: string) =>
    request<ScanJob>(`/accounts/${accountId}/scans`, {
      method: 'POST',
    }),

  listIdentities: (params: Record<string, string | number | undefined>) => {
    const query = new URLSearchParams();
    Object.entries(params).forEach(([k, v]) => {
      if (v !== undefined && v !== '') query.set(k, String(v));
    });
    return request<PageResponse<NhiIdentity>>(`/identities?${query.toString()}`);
  },

  getIdentity: (id: string) => request<NhiIdentity>(`/identities/${id}`),

  getIdentityHistory: (id: string, page = 0, size = 20) =>
    request<PageResponse<IdentityObservation>>(`/identities/${id}/history?page=${page}&size=${size}`),

  getIdentityPermissions: (id: string) =>
    request<IdentityPermission[]>(`/identities/${id}/permissions`),

  getIdentityCredentials: (id: string) =>
    request<CredentialMetadata[]>(`/identities/${id}/credentials`),

  getIdentityActivity: (id: string) =>
    request<ActivityRecord[]>(`/identities/${id}/activity`),

  getIdentityOwnership: (id: string) =>
    request<OwnershipRecord[]>(`/identities/${id}/ownership`),

  assignOwner: (id: string, ownerName: string, ownerEmail?: string, workloadAssociation?: string) =>
    request<OwnershipRecord>(`/identities/${id}/owner`, {
      method: 'PATCH',
      body: JSON.stringify({ ownerName, ownerEmail: ownerEmail || null, workloadAssociation: workloadAssociation || null }),
    }),

  listAllPermissions: (page = 0, size = 30) =>
    request<PageResponse<IdentityPermission>>(`/permissions?page=${page}&size=${size}`),

  listAllCredentials: (page = 0, size = 30) =>
    request<PageResponse<CredentialMetadata>>(`/credentials?page=${page}&size=${size}`),

  listAllActivity: (page = 0, size = 30) =>
    request<PageResponse<ActivityRecord>>(`/activity?page=${page}&size=${size}`),

  runRiskAssessments: (identityId?: string) =>
    request<RiskAssessment[]>('/risk/assessments', {
      method: 'POST',
      body: JSON.stringify(identityId ? { identityId } : {}),
    }),

  listRiskAssessments: (page = 0, size = 30) =>
    request<PageResponse<RiskAssessment>>(`/risk/assessments?page=${page}&size=${size}`),

  getIdentityRisk: (id: string) => request<RiskAssessment>(`/identities/${id}/risk`),

  getIdentityFindings: (id: string) => request<Finding[]>(`/identities/${id}/findings`),

  listFindings: (params: Record<string, string | number | undefined>) => {
    const query = new URLSearchParams();
    Object.entries(params).forEach(([k, v]) => {
      if (v !== undefined && v !== '') query.set(k, String(v));
    });
    return request<PageResponse<Finding>>(`/findings?${query.toString()}`);
  },

  updateFindingStatus: (id: string, status: FindingStatus) =>
    request<Finding>(`/findings/${id}`, {
      method: 'PATCH',
      body: JSON.stringify({ status }),
    }),

  listLifecycleEvents: (page = 0, size = 30) =>
    request<PageResponse<LifecycleEvent>>(`/lifecycle/events?page=${page}&size=${size}`),

  getIdentityLifecycle: (id: string) =>
    request<LifecycleEvent[]>(`/identities/${id}/lifecycle`),

  reviewIdentity: (id: string, decision: string, notes?: string) =>
    request<LifecycleEvent>(`/identities/${id}/review`, {
      method: 'POST',
      body: JSON.stringify({ decision, notes: notes || '' }),
    }),

  listPolicies: () => request<PolicyItem[]>('/policies'),

  updatePolicy: (
    id: string,
    payload: {
      enabled: boolean;
      severity: string;
      approvalRequired: boolean;
      autoEnforce: boolean;
      conditions?: Record<string, unknown>;
    }
  ) =>
    request<PolicyItem>(`/policies/${id}`, {
      method: 'PATCH',
      body: JSON.stringify(payload),
    }),

  listRemediations: (status?: RemediationPlanStatus, page = 0, size = 30) => {
    const query = new URLSearchParams({ page: String(page), size: String(size) });
    if (status) query.set('status', status);
    return request<PageResponse<RemediationPlan>>(`/remediations?${query.toString()}`);
  },

  createRemediation: (payload: {
    identityId: string;
    findingId?: string;
    actionType: string;
    operationalMode: string;
    title: string;
    rationale: string;
    targetParameters?: Record<string, unknown>;
  }) =>
    request<RemediationPlan>('/remediations', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),

  approveRemediation: (id: string, comments?: string) =>
    request<RemediationPlan>(`/remediations/${id}/approve`, {
      method: 'POST',
      body: JSON.stringify({ comments: comments || '' }),
    }),

  rejectRemediation: (id: string, comments?: string) =>
    request<RemediationPlan>(`/remediations/${id}/reject`, {
      method: 'POST',
      body: JSON.stringify({ comments: comments || '' }),
    }),

  executeRemediation: (id: string, idempotencyKey?: string, confirmDecommission?: boolean) =>
    request<RemediationExecution>(`/remediations/${id}/execute`, {
      method: 'POST',
      body: JSON.stringify({ idempotencyKey, confirmDecommission }),
    }),

  listAuditEvents: (page = 0, size = 20) =>
    request<PageResponse<AuditEvent>>(`/audit/events?page=${page}&size=${size}`),
};

