import React from 'react';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { AuthProvider, useAuth } from '@/context/AuthContext';
import { AppLayout } from '@/components/layout/AppLayout';
import { LoginPage } from '@/pages/LoginPage';
import { DashboardPage } from '@/pages/DashboardPage';
import { RiskFindingsPage } from '@/pages/RiskFindingsPage';
import { RiskAssessmentsPage } from '@/pages/RiskAssessmentsPage';
import { PermissionAnalysisPage } from '@/pages/PermissionAnalysisPage';
import { CredentialAnalysisPage } from '@/pages/CredentialAnalysisPage';
import { ActivityMonitoringPage } from '@/pages/ActivityMonitoringPage';
import { LifecycleManagementPage } from '@/pages/LifecycleManagementPage';
import { PolicyManagementPage } from '@/pages/PolicyManagementPage';
import { RemediationCenterPage } from '@/pages/RemediationCenterPage';
import { ApprovalQueuePage } from '@/pages/ApprovalQueuePage';
import { ReportsPage } from '@/pages/ReportsPage';
import { SettingsPage } from '@/pages/SettingsPage';
import { CloudAccountsPage } from '@/pages/CloudAccountsPage';
import { AddCloudAccountPage } from '@/pages/AddCloudAccountPage';
import { AuditTrailPage } from '@/pages/AuditTrailPage';
import { InventoryPage } from '@/pages/InventoryPage';
import { IdentityDetailsPage } from '@/pages/IdentityDetailsPage';

const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      retry: 1,
      refetchOnWindowFocus: false,
    },
  },
});

function ProtectedRoute({ children }: { children: React.ReactNode }) {
  const { user, isLoading } = useAuth();
  if (isLoading) {
    return (
      <div className="flex min-h-screen items-center justify-center bg-[#060b14] text-sm text-slate-400">
        Verifying session...
      </div>
    );
  }
  if (!user) {
    return <Navigate to="/login" replace />;
  }
  return <>{children}</>;
}

export function AppRoutes() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route
        path="/"
        element={
          <ProtectedRoute>
            <AppLayout />
          </ProtectedRoute>
        }
      >
        <Route index element={<DashboardPage />} />
        <Route path="identities" element={<InventoryPage />} />
        <Route path="identities/:id" element={<IdentityDetailsPage />} />
        <Route path="findings" element={<RiskFindingsPage />} />
        <Route path="risk" element={<RiskAssessmentsPage />} />
        <Route path="permissions" element={<PermissionAnalysisPage />} />
        <Route path="credentials" element={<CredentialAnalysisPage />} />
        <Route path="activity" element={<ActivityMonitoringPage />} />
        <Route path="lifecycle" element={<LifecycleManagementPage />} />
        <Route path="policies" element={<PolicyManagementPage />} />
        <Route path="remediations" element={<RemediationCenterPage />} />
        <Route path="approvals" element={<ApprovalQueuePage />} />
        <Route path="reports" element={<ReportsPage />} />
        <Route path="settings" element={<SettingsPage />} />
        <Route path="accounts" element={<CloudAccountsPage />} />
        <Route path="accounts/new" element={<AddCloudAccountPage />} />
        <Route path="audit" element={<AuditTrailPage />} />
      </Route>
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}

export default function App() {
  return (
    <QueryClientProvider client={queryClient}>
      <AuthProvider>
        <BrowserRouter>
          <AppRoutes />
        </BrowserRouter>
      </AuthProvider>
    </QueryClientProvider>
  );
}

