import { render, screen } from '@testing-library/react';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { MemoryRouter } from 'react-router-dom';
import { describe, expect, it, vi } from 'vitest';
import { RemediationCenterPage } from '@/pages/RemediationCenterPage';
import { ApprovalQueuePage } from '@/pages/ApprovalQueuePage';
import { AuthProvider } from '@/context/AuthContext';

describe('Phase 6 Remediation & Approval Pages', () => {
  it('renders RemediationCenterPage with approved plan and execute button for ADMIN', async () => {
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
      if (url.includes('/identities')) {
        return Promise.resolve(
          new Response(JSON.stringify({ items: [], page: 0, size: 100, totalElements: 0, totalPages: 0 }), {
            status: 200,
            headers: { 'Content-Type': 'application/json' },
          })
        );
      }
      return Promise.resolve(
        new Response(
          JSON.stringify({
            items: [
              {
                id: 'rem-1',
                identityId: 'id-1',
                findingId: null,
                actionType: 'DEACTIVATE_UNUSED_ACCESS_KEY',
                operationalMode: 'APPROVE',
                status: 'APPROVED',
                title: 'Deactivate AKIAUNUSED',
                rationale: 'Never used',
                targetParameters: { accessKeyId: 'AKIAUNUSED' },
                planHash: 'abcdef1234567890',
                snapshotObservedAt: new Date().toISOString(),
                approvalRequired: true,
                destructiveAction: true,
                proposedByEmail: 'analyst@acme.com',
                expiresAt: new Date().toISOString(),
                createdAt: new Date().toISOString(),
                approvals: [],
                executions: [],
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
            <RemediationCenterPage />
          </MemoryRouter>
        </AuthProvider>
      </QueryClientProvider>
    );

    expect(await screen.findByText('Deactivate AKIAUNUSED')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /Execute Approved Plan/i })).toBeInTheDocument();
    vi.restoreAllMocks();
  });

  it('renders ApprovalQueuePage with pending approval', async () => {
    localStorage.setItem('nhi_sentinel_token', 'mock-jwt');
    vi.spyOn(globalThis, 'fetch').mockImplementation((input) => {
      const url = typeof input === 'string' ? input : input.toString();
      if (url.endsWith('/auth/me')) {
        return Promise.resolve(
          new Response(
            JSON.stringify({
              userId: 'u2',
              email: 'approver@acme.com',
              fullName: 'Bob Approver',
              organizationId: 'org1',
              organizationName: 'Acme',
              role: 'APPROVER',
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
                id: 'rem-2',
                identityId: 'id-1',
                findingId: null,
                actionType: 'REQUEST_CREDENTIAL_ROTATION',
                operationalMode: 'APPROVE',
                status: 'PENDING_APPROVAL',
                title: 'Rotate 120d key',
                rationale: 'Exceeds 90d threshold',
                targetParameters: {},
                planHash: '1234567890abcdef',
                snapshotObservedAt: new Date().toISOString(),
                approvalRequired: true,
                destructiveAction: false,
                proposedByEmail: 'analyst@acme.com',
                expiresAt: new Date().toISOString(),
                createdAt: new Date().toISOString(),
                approvals: [],
                executions: [],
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
            <ApprovalQueuePage />
          </MemoryRouter>
        </AuthProvider>
      </QueryClientProvider>
    );

    expect(await screen.findByText('Rotate 120d key')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /Approve Bound Plan/i })).toBeInTheDocument();
    vi.restoreAllMocks();
  });
});

