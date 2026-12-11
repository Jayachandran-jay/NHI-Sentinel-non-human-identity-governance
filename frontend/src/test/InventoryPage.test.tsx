import { render, screen } from '@testing-library/react';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { MemoryRouter } from 'react-router-dom';
import { describe, expect, it, vi } from 'vitest';
import { InventoryPage } from '@/pages/InventoryPage';

describe('InventoryPage', () => {
  it('renders discovered non-human identities from API', async () => {
    localStorage.setItem('nhi_sentinel_token', 'mock-jwt');

    vi.spyOn(globalThis, 'fetch').mockResolvedValue(
      new Response(
        JSON.stringify({
          items: [
            {
              id: 'id-1',
              organizationId: 'org-1',
              cloudAccountId: 'acc-1',
              provider: 'AWS',
              nativeIdentityId: 'arn:aws:iam::123456789012:role/payments-worker',
              identityType: 'IAM_ROLE',
              displayName: 'payments-worker',
              environment: 'PRODUCTION',
              ownerName: null,
              ownerEmail: null,
              workloadAssociation: null,
              lifecycleState: 'DISCOVERED',
              riskScore: null,
              riskSeverity: null,
              confidenceScore: null,
              presentInLastScan: true,
              permissionsMetadata: {},
              credentialMetadata: {},
              activityMetadata: {},
              discoveryMetadata: {},
              firstDiscoveredAt: new Date().toISOString(),
              lastObservedAt: new Date().toISOString(),
              lastAssessedAt: null,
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

    const queryClient = new QueryClient({
      defaultOptions: { queries: { retry: false } },
    });

    render(
      <QueryClientProvider client={queryClient}>
        <MemoryRouter>
          <InventoryPage />
        </MemoryRouter>
      </QueryClientProvider>
    );

    expect(await screen.findByText('payments-worker')).toBeInTheDocument();
    expect(screen.getByText('IAM_ROLE')).toBeInTheDocument();
    expect(screen.getByText('DISCOVERED', { selector: 'span' })).toBeInTheDocument();
    expect(screen.getByText('Unassigned')).toBeInTheDocument();
    vi.restoreAllMocks();
  });
});
