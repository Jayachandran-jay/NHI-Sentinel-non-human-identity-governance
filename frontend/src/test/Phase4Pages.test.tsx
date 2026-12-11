import { render, screen } from '@testing-library/react';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { MemoryRouter } from 'react-router-dom';
import { describe, expect, it, vi } from 'vitest';
import { RiskFindingsPage } from '@/pages/RiskFindingsPage';
import { RiskAssessmentsPage } from '@/pages/RiskAssessmentsPage';
import { AuthProvider } from '@/context/AuthContext';

describe('Phase 4 Risk & Findings Pages', () => {
  it('renders RiskFindingsPage with CRITICAL finding', async () => {
    localStorage.setItem('nhi_sentinel_token', 'mock-jwt');
    vi.spyOn(globalThis, 'fetch').mockImplementation((input) => {
      const url = typeof input === 'string' ? input : input.toString();
      if (url.endsWith('/auth/me')) {
        return Promise.resolve(
          new Response(
            JSON.stringify({
              userId: 'u1',
              email: 'admin@acme.com',
              fullName: 'Alice',
              organizationId: 'org1',
              organizationName: 'Acme',
              role: 'ADMIN',
            }),
            { status: 200, headers: { 'Content-Type': 'application/json' } }
          )
        );
      }
      return Promise.resolve(
        new Response(
          JSON.stringify({
            items: [
              {
                id: 'f1',
                identityId: 'id-1',
                riskAssessmentId: 'r1',
                findingKey: 'ADMIN_PRIVILEGE',
                title: 'Administrative Privilege Granted',
                description: 'Policy AdministratorAccess grants full admin rights.',
                severity: 'CRITICAL',
                status: 'OPEN',
                confidenceScore: 95,
                recommendedAction: 'Scope down permissions.',
                evidence: { policyName: 'AdministratorAccess' },
                firstDetectedAt: new Date().toISOString(),
                lastDetectedAt: new Date().toISOString(),
                resolvedAt: null,
              },
            ],
            page: 0,
            size: 20,
            totalElements: 1,
            totalPages: 1,
          }),
          { status: 200, headers: { 'Content-Type': 'application/json' } }
        )
      );
    });

    const qc = new QueryClient({ defaultOptions: { queries: { retry: false } } });
    render(
      <QueryClientProvider client={qc}>
        <AuthProvider>
          <MemoryRouter>
            <RiskFindingsPage />
          </MemoryRouter>
        </AuthProvider>
      </QueryClientProvider>
    );

    expect(await screen.findByText('Administrative Privilege Granted')).toBeInTheDocument();
    expect(screen.getByText('CRITICAL', { selector: 'span' })).toBeInTheDocument();
    vi.restoreAllMocks();
  });

  it('renders RiskAssessmentsPage with 5-dimension scores', async () => {
    localStorage.setItem('nhi_sentinel_token', 'mock-jwt');
    vi.spyOn(globalThis, 'fetch').mockImplementation((input) => {
      const url = typeof input === 'string' ? input : input.toString();
      if (url.endsWith('/auth/me')) {
        return Promise.resolve(
          new Response(
            JSON.stringify({
              userId: 'u1',
              email: 'admin@acme.com',
              fullName: 'Alice',
              organizationId: 'org1',
              organizationName: 'Acme',
              role: 'ADMIN',
            }),
            { status: 200, headers: { 'Content-Type': 'application/json' } }
          )
        );
      }
      return Promise.resolve(
        new Response(
          JSON.stringify({
            items: [
              {
                id: 'r1',
                identityId: 'id-1',
                overallScore: 85.0,
                severity: 'CRITICAL',
                permissionScore: 85.0,
                credentialScore: 85.0,
                lifecycleScore: 30.0,
                ownershipScore: 90.0,
                activityScore: 35.0,
                confidenceScore: 80.0,
                calculationVersion: 'v1.0.0',
                escalationApplied: true,
                escalationReason: 'Escalated to CRITICAL',
                triggeredRules: ['ESCALATION_UNOWNED_PROD_ADMIN'],
                explanation: {},
                assessedAt: new Date().toISOString(),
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
    });

    const qc = new QueryClient({ defaultOptions: { queries: { retry: false } } });
    render(
      <QueryClientProvider client={qc}>
        <AuthProvider>
          <MemoryRouter>
            <RiskAssessmentsPage />
          </MemoryRouter>
        </AuthProvider>
      </QueryClientProvider>
    );

    expect(await screen.findByText('ESCALATED')).toBeInTheDocument();
    expect(screen.getByText('CRITICAL')).toBeInTheDocument();
    vi.restoreAllMocks();
  });
});

