import { render, screen } from '@testing-library/react';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { MemoryRouter } from 'react-router-dom';
import { describe, expect, it, vi } from 'vitest';
import { PermissionAnalysisPage } from '@/pages/PermissionAnalysisPage';
import { CredentialAnalysisPage } from '@/pages/CredentialAnalysisPage';
import { ActivityMonitoringPage } from '@/pages/ActivityMonitoringPage';

describe('Phase 3 Analysis Pages', () => {
  it('renders PermissionAnalysisPage with administrative badge', async () => {
    localStorage.setItem('nhi_sentinel_token', 'mock-jwt');
    vi.spyOn(globalThis, 'fetch').mockResolvedValueOnce(
      new Response(
        JSON.stringify({
          items: [
            {
              id: 'p1',
              identityId: 'id-1',
              policyName: 'AdministratorAccess',
              policyArn: 'arn:aws:iam::aws:policy/AdministratorAccess',
              policyType: 'MANAGED',
              hasWildcardAction: true,
              hasWildcardResource: true,
              isAdministrative: true,
              hasIamModification: true,
              broadTrustPolicy: false,
              externalPrincipals: [],
              effectivePermissionsComplete: true,
              analysisNotes: 'AWS managed AdministratorAccess',
              analyzedAt: new Date().toISOString(),
            },
          ],
          page: 0,
          size: 50,
          totalElements: 1,
          totalPages: 1,
        }),
        { status: 200, headers: { 'Content-Type': 'application/json' } }
      )
    );

    const qc = new QueryClient({ defaultOptions: { queries: { retry: false } } });
    render(
      <QueryClientProvider client={qc}>
        <MemoryRouter>
          <PermissionAnalysisPage />
        </MemoryRouter>
      </QueryClientProvider>
    );

    expect(await screen.findByText('AdministratorAccess')).toBeInTheDocument();
    expect(screen.getByText('ADMIN')).toBeInTheDocument();
    vi.restoreAllMocks();
  });

  it('renders CredentialAnalysisPage with overdue rotation badge', async () => {
    localStorage.setItem('nhi_sentinel_token', 'mock-jwt');
    vi.spyOn(globalThis, 'fetch').mockResolvedValueOnce(
      new Response(
        JSON.stringify({
          items: [
            {
              id: 'c1',
              identityId: 'id-1',
              credentialType: 'ACCESS_KEY',
              credentialIdentifier: 'AKIAOLDKEY123',
              status: 'Active',
              createdAtProvider: null,
              lastUsedAt: null,
              expiresAt: null,
              ageDays: 140,
              rotationCompliant: false,
              anomalies: ['KEY_AGE_EXCEEDS_90_DAYS'],
              analyzedAt: new Date().toISOString(),
            },
          ],
          page: 0,
          size: 50,
          totalElements: 1,
          totalPages: 1,
        }),
        { status: 200, headers: { 'Content-Type': 'application/json' } }
      )
    );

    const qc = new QueryClient({ defaultOptions: { queries: { retry: false } } });
    render(
      <QueryClientProvider client={qc}>
        <MemoryRouter>
          <CredentialAnalysisPage />
        </MemoryRouter>
      </QueryClientProvider>
    );

    expect(await screen.findByText('AKIAOLDKEY123')).toBeInTheDocument();
    expect(screen.getByText('OVERDUE')).toBeInTheDocument();
    vi.restoreAllMocks();
  });

  it('renders ActivityMonitoringPage with INSUFFICIENT_EVIDENCE status', async () => {
    localStorage.setItem('nhi_sentinel_token', 'mock-jwt');
    vi.spyOn(globalThis, 'fetch').mockResolvedValueOnce(
      new Response(
        JSON.stringify({
          items: [
            {
              id: 'a1',
              identityId: 'id-1',
              telemetrySource: 'AWS_IAM_LAST_USED',
              lastActivityAt: null,
              daysSinceLastActivity: null,
              eventCount: 0,
              telemetryAvailable: false,
              inactivityCandidate: false,
              telemetryStatus: 'INSUFFICIENT_EVIDENCE',
              summary: {},
              analyzedAt: new Date().toISOString(),
            },
          ],
          page: 0,
          size: 50,
          totalElements: 1,
          totalPages: 1,
        }),
        { status: 200, headers: { 'Content-Type': 'application/json' } }
      )
    );

    const qc = new QueryClient({ defaultOptions: { queries: { retry: false } } });
    render(
      <QueryClientProvider client={qc}>
        <MemoryRouter>
          <ActivityMonitoringPage />
        </MemoryRouter>
      </QueryClientProvider>
    );

    expect(await screen.findByText('INSUFFICIENT_EVIDENCE')).toBeInTheDocument();
    vi.restoreAllMocks();
  });
});

