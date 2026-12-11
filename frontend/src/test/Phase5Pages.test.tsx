import { render, screen } from '@testing-library/react';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { MemoryRouter } from 'react-router-dom';
import { describe, expect, it, vi } from 'vitest';
import { LifecycleManagementPage } from '@/pages/LifecycleManagementPage';
import { PolicyManagementPage } from '@/pages/PolicyManagementPage';
import { AuthProvider } from '@/context/AuthContext';

describe('Phase 5 Lifecycle & Policy Pages', () => {
  it('renders LifecycleManagementPage with transition event', async () => {
    localStorage.setItem('nhi_sentinel_token', 'mock-jwt');
    vi.spyOn(globalThis, 'fetch').mockResolvedValueOnce(
      new Response(
        JSON.stringify({
          items: [
            {
              id: 'ev-1',
              identityId: 'id-1',
              fromState: 'DISCOVERED',
              toState: 'REVIEW_REQUIRED',
              triggerReason: 'Missing verified owner in PRODUCTION',
              actorUserId: null,
              actorEmail: null,
              metadata: {},
              createdAt: new Date().toISOString(),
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
          <LifecycleManagementPage />
        </MemoryRouter>
      </QueryClientProvider>
    );

    expect(await screen.findByText('Missing verified owner in PRODUCTION')).toBeInTheDocument();
    expect(screen.getByText('REVIEW_REQUIRED')).toBeInTheDocument();
    vi.restoreAllMocks();
  });

  it('renders PolicyManagementPage with seeded policies', async () => {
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
          JSON.stringify([
            {
              id: 'pol-1',
              policyKey: 'POL_PROD_OWNER_REQUIRED',
              name: 'Production Verified Owner Required',
              description: 'All production NHIs must have a verified owner.',
              category: 'OWNERSHIP',
              scope: 'PRODUCTION',
              severity: 'HIGH',
              recommendedRemediation: 'Assign verified owner.',
              approvalRequired: true,
              autoEnforce: false,
              enabled: true,
              currentVersion: 1,
              conditions: {},
              updatedAt: new Date().toISOString(),
            },
          ]),
          { status: 200, headers: { 'Content-Type': 'application/json' } }
        )
      );
    });

    const qc = new QueryClient({ defaultOptions: { queries: { retry: false } } });
    render(
      <QueryClientProvider client={qc}>
        <AuthProvider>
          <MemoryRouter>
            <PolicyManagementPage />
          </MemoryRouter>
        </AuthProvider>
      </QueryClientProvider>
    );

    expect(await screen.findByText('Production Verified Owner Required')).toBeInTheDocument();
    expect(screen.getByText('POL_PROD_OWNER_REQUIRED')).toBeInTheDocument();
    vi.restoreAllMocks();
  });
});

