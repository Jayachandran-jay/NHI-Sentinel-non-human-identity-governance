import { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Link } from 'react-router-dom';
import { Cloud, CheckCircle2, RefreshCw, PlusCircle, AlertCircle, Shield, Play } from 'lucide-react';
import { apiClient, ApiRequestError } from '@/api/client';
import { Badge, Button, Card, CardContent, CardHeader } from '@/components/ui/primitives';
import { useAuth } from '@/context/AuthContext';
import type { ConnectionStatus, ConnectionValidationResponse, ScanJob } from '@/types/api';

function statusBadge(status: ConnectionStatus) {
  switch (status) {
    case 'CONNECTED':
      return <Badge variant="success">CONNECTED</Badge>;
    case 'PENDING_VALIDATION':
      return <Badge variant="warning">PENDING VALIDATION</Badge>;
    case 'VALIDATION_FAILED':
      return <Badge variant="danger">VALIDATION FAILED</Badge>;
    default:
      return <Badge>{status}</Badge>;
  }
}

export function CloudAccountsPage() {
  const { user } = useAuth();
  const queryClient = useQueryClient();
  const [validationBanner, setValidationBanner] = useState<ConnectionValidationResponse | null>(null);
  const [scanBanner, setScanBanner] = useState<ScanJob | null>(null);
  const [validationError, setValidationError] = useState<string | null>(null);

  const { data, isLoading, isError, error } = useQuery({
    queryKey: ['cloud-accounts'],
    queryFn: () => apiClient.listAccounts(0, 50),
  });

  const validateMutation = useMutation({
    mutationFn: (accountId: string) => apiClient.validateAccount(accountId),
    onSuccess: (result) => {
      setValidationError(null);
      setValidationBanner(result);
      queryClient.invalidateQueries({ queryKey: ['cloud-accounts'] });
      queryClient.invalidateQueries({ queryKey: ['dashboard-summary'] });
    },
    onError: (err) => {
      setValidationBanner(null);
      setValidationError(err instanceof ApiRequestError ? err.message : 'Validation request failed');
    },
  });

  const scanMutation = useMutation({
    mutationFn: (accountId: string) => apiClient.triggerScan(accountId),
    onSuccess: (job) => {
      setValidationError(null);
      setScanBanner(job);
      queryClient.invalidateQueries({ queryKey: ['cloud-accounts'] });
      queryClient.invalidateQueries({ queryKey: ['dashboard-summary'] });
      queryClient.invalidateQueries({ queryKey: ['identities'] });
    },
    onError: (err) => {
      setScanBanner(null);
      setValidationError(err instanceof ApiRequestError ? err.message : 'Discovery scan failed');
    },
  });

  const canValidate = user?.role === 'ADMIN' || user?.role === 'SECURITY_ANALYST';

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-xl font-semibold text-white">Cloud Accounts</h1>
          <p className="text-sm text-slate-400">
            Manage cross-account AWS STS connections and validate least-privilege read access.
          </p>
        </div>
        {user?.role === 'ADMIN' && (
          <Link to="/accounts/new">
            <Button>
              <PlusCircle className="h-4 w-4" />
              Add Cloud Account
            </Button>
          </Link>
        )}
      </div>

      {validationBanner && (
        <div
          className={`flex items-start gap-3 rounded-xl border p-4 text-sm ${
            validationBanner.valid
              ? 'border-emerald-800/80 bg-emerald-950/50 text-emerald-200'
              : 'border-rose-800/80 bg-rose-950/50 text-rose-200'
          }`}
        >
          {validationBanner.valid ? (
            <CheckCircle2 className="mt-0.5 h-5 w-5 shrink-0 text-emerald-400" />
          ) : (
            <AlertCircle className="mt-0.5 h-5 w-5 shrink-0 text-rose-400" />
          )}
          <div>
            <div className="font-medium">{validationBanner.message}</div>
            {validationBanner.callerArn && (
              <div className="mt-1 font-mono text-xs text-emerald-300/90">
                Verified Caller ARN: {validationBanner.callerArn}
              </div>
            )}
          </div>
        </div>
      )}

      {scanBanner && (
        <div className="flex items-start gap-3 rounded-xl border border-sky-800/80 bg-sky-950/50 p-4 text-sm text-sky-200">
          <CheckCircle2 className="mt-0.5 h-5 w-5 shrink-0 text-sky-400" />
          <div>
            <div className="font-medium">
              Discovery scan {scanBanner.status}: {scanBanner.discoveredCount} identities observed
              {scanBanner.partialScan ? ' (partial scan — existing identities preserved)' : ''}
            </div>
            <Link to="/identities" className="mt-1 inline-block text-xs text-sky-300 underline">
              View NHI Inventory →
            </Link>
          </div>
        </div>
      )}

      {validationError && (
        <div className="flex items-center gap-2 rounded-xl border border-rose-800/80 bg-rose-950/50 p-4 text-sm text-rose-200">
          <AlertCircle className="h-5 w-5 text-rose-400" />
          <span>{validationError}</span>
        </div>
      )}

      <Card>
        <CardHeader>
          <h2 className="text-sm font-semibold text-white">Registered Accounts</h2>
        </CardHeader>
        <CardContent className="p-0">
          {isLoading ? (
            <div className="p-6 text-sm text-slate-400">Loading cloud accounts...</div>
          ) : isError ? (
            <div className="p-6 text-sm text-rose-300">
              Error loading accounts: {error instanceof Error ? error.message : 'Unknown error'}
            </div>
          ) : !data || data.items.length === 0 ? (
            <div className="flex flex-col items-center justify-center py-14 text-center">
              <Cloud className="mb-3 h-10 w-10 text-slate-600" />
              <div className="text-sm font-medium text-slate-300">No cloud accounts connected</div>
              <p className="mt-1 max-w-md text-xs text-slate-500">
                Connect an AWS account using an IAM Role ARN and ExternalId to begin non-human identity governance.
              </p>
            </div>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-left text-sm">
                <thead className="border-b border-slate-800/80 bg-slate-950/60 text-xs uppercase text-slate-400">
                  <tr>
                    <th className="px-5 py-3">Account</th>
                    <th className="px-5 py-3">Provider / Env</th>
                    <th className="px-5 py-3">IAM Role &amp; External ID</th>
                    <th className="px-5 py-3">Status</th>
                    <th className="px-5 py-3">Last Validated</th>
                    <th className="px-5 py-3 text-right">Actions</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-800/70">
                  {data.items.map((account) => (
                    <tr key={account.id} className="hover:bg-slate-800/30">
                      <td className="px-5 py-4">
                        <div className="font-medium text-white">{account.displayName}</div>
                        <div className="font-mono text-xs text-slate-400">{account.accountIdentifier}</div>
                      </td>
                      <td className="px-5 py-4">
                        <div className="flex items-center gap-2">
                          <Badge variant="info">{account.provider}</Badge>
                          <Badge>{account.environment}</Badge>
                        </div>
                        <div className="mt-1 text-xs text-slate-500">{account.region}</div>
                      </td>
                      <td className="px-5 py-4">
                        <div className="max-w-xs truncate font-mono text-xs text-slate-300" title={account.roleArn || ''}>
                          {account.roleArn}
                        </div>
                        <div className="mt-1 flex items-center gap-1 text-xs text-slate-500">
                          <Shield className="h-3 w-3 text-teal-400" />
                          <span>ExternalId: {account.maskedExternalId}</span>
                        </div>
                      </td>
                      <td className="px-5 py-4">
                        {statusBadge(account.connectionStatus)}
                        {account.lastErrorMessage && (
                          <div className="mt-1 max-w-xs truncate text-xs text-rose-400" title={account.lastErrorMessage}>
                            {account.lastErrorMessage}
                          </div>
                        )}
                      </td>
                      <td className="px-5 py-4 text-xs text-slate-400">
                        {account.lastValidatedAt ? new Date(account.lastValidatedAt).toLocaleString() : 'Never'}
                      </td>
                      <td className="px-5 py-4 text-right">
                        {canValidate && (
                          <div className="flex justify-end gap-2">
                            <Button
                              variant="secondary"
                              onClick={() => validateMutation.mutate(account.id)}
                              disabled={validateMutation.isPending}
                              className="px-3 py-1.5 text-xs"
                            >
                              <RefreshCw
                                className={`h-3.5 w-3.5 ${validateMutation.isPending ? 'animate-spin' : ''}`}
                              />
                              Validate
                            </Button>
                            {account.connectionStatus === 'CONNECTED' && (
                              <Button
                                onClick={() => scanMutation.mutate(account.id)}
                                disabled={scanMutation.isPending}
                                className="px-3 py-1.5 text-xs"
                              >
                                <Play className="h-3.5 w-3.5" />
                                {scanMutation.isPending ? 'Scanning...' : 'Run Scan'}
                              </Button>
                            )}
                          </div>
                        )}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </CardContent>
      </Card>
    </div>
  );
}

