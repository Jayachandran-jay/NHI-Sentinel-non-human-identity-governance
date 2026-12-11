import { render, screen } from '@testing-library/react';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { MemoryRouter } from 'react-router-dom';
import { describe, expect, it, vi } from 'vitest';
import { CloudAccountsPage } from '@/pages/CloudAccountsPage';
import { AuthProvider } from '@/context/AuthContext';

describe('CloudAccountsPage', () => {
  it('renders connected AWS account from API response', async () => {
    localStorage.setItem('nhi_sentinel_token', 'mock-jwt');

    vi.spyOn(globalThis, 'fetch').mockImplementation((input) => {
      const url = typeof input === 'string' ? input : input.toString();
      if (url.endsWith('/auth/me')) {
        return Promise.resolve(
          new Response(
            JSON.stringify({
              userId: 'u1',
              email: 'admin@acme.com',
              fullName: 'Alice Admin',
              organizationId: 'org1',
              organizationName: 'Acme Corp',
              role: 'ADMIN',
            }),
            { status: 200, headers: { 'Content-Type': 'application/json' } }
          )
        );
      }
      if (url.includes('/accounts')) {
        return Promise.resolve(
          new Response(
            JSON.stringify({
              items: [
                {
                  id: 'acc-1',
                  organizationId: 'org1',
                  provider: 'AWS',
                  accountIdentifier: '123456789012',
                  displayName: 'Acme Prod AWS',
                  environment: 'PRODUCTION',
                  connectionStatus: 'CONNECTED',
                  lastValidatedAt: new Date().toISOString(),
                  lastScanAt: null,
                  authMethod: 'STS_ASSUME_ROLE',
                  roleArn: 'arn:aws:iam::123456789012:role/NHISentinelReadOnly',
                  maskedExternalId: 'nhi****345',
                  region: 'us-east-1',
                  validationStatus: 'VALIDATED',
                  lastErrorMessage: null,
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
      }
      return Promise.resolve(new Response('{}', { status: 404 }));
    });

    const queryClient = new QueryClient({
      defaultOptions: { queries: { retry: false } },
    });

    render(
      <QueryClientProvider client={queryClient}>
        <AuthProvider>
          <MemoryRouter>
            <CloudAccountsPage />
          </MemoryRouter>
        </AuthProvider>
      </QueryClientProvider>
    );

    expect(await screen.findByText('Acme Prod AWS')).toBeInTheDocument();
    expect(screen.getByText('123456789012')).toBeInTheDocument();
    expect(screen.getByText('CONNECTED')).toBeInTheDocument();
    expect(screen.getByText(/ExternalId: nhi\*\*\*\*345/i)).toBeInTheDocument();
    vi.restoreAllMocks();
  });
});

