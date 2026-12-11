import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { describe, expect, it, vi } from 'vitest';
import { LoginPage } from '@/pages/LoginPage';
import { AuthProvider } from '@/context/AuthContext';

describe('LoginPage', () => {
  it('renders sign in form and toggles to organization registration', async () => {
    const user = userEvent.setup();
    render(
      <AuthProvider>
        <MemoryRouter>
          <LoginPage />
        </MemoryRouter>
      </AuthProvider>
    );

    expect(screen.getByText('NHI Sentinel')).toBeInTheDocument();
    expect(screen.getByLabelText(/Work Email/i)).toBeInTheDocument();
    expect(screen.getAllByRole('button', { name: 'Sign In' })).toHaveLength(2);

    await user.click(screen.getByRole('button', { name: 'Create Organization' }));
    expect(screen.getByLabelText(/Administrator Name/i)).toBeInTheDocument();
    expect(screen.getByLabelText(/Organization Name/i)).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /Create Organization & Sign In/i })).toBeInTheDocument();
  });

  it('displays API error message when login fails', async () => {
    const user = userEvent.setup();
    vi.spyOn(globalThis, 'fetch').mockResolvedValueOnce(
      new Response(
        JSON.stringify({
          timestamp: new Date().toISOString(),
          status: 401,
          error: 'Unauthorized',
          code: 'UNAUTHORIZED',
          message: 'Invalid email or password',
          path: '/api/v1/auth/login',
        }),
        { status: 401, headers: { 'Content-Type': 'application/json' } }
      )
    );

    render(
      <AuthProvider>
        <MemoryRouter>
          <LoginPage />
        </MemoryRouter>
      </AuthProvider>
    );

    await user.type(screen.getByLabelText(/Work Email/i), 'bad@example.com');
    await user.type(screen.getByLabelText(/Password/i), 'wrongpassword');
    await user.click(screen.getAllByRole('button', { name: 'Sign In' })[1]);

    expect(await screen.findByRole('alert')).toHaveTextContent('Invalid email or password');
    vi.restoreAllMocks();
  });
});
