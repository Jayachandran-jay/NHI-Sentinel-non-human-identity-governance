import React, { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Link } from 'react-router-dom';
import { Wrench, Play, AlertCircle, CheckCircle2 } from 'lucide-react';
import { apiClient, ApiRequestError } from '@/api/client';
import { Badge, Button, Card, CardContent, CardHeader } from '@/components/ui/primitives';
import { useAuth } from '@/context/AuthContext';
import type { OperationalMode, RemediationActionType, RemediationPlanStatus } from '@/types/api';

function planBadgeVariant(status: RemediationPlanStatus) {
  switch (status) {
    case 'EXECUTED':
    case 'APPROVED':
      return 'success';
    case 'PENDING_APPROVAL':
      return 'warning';
    case 'STALE':
    case 'REJECTED':
    case 'FAILED':
      return 'danger';
    default:
      return 'info';
  }
}

export function RemediationCenterPage() {
  const { user } = useAuth();
  const queryClient = useQueryClient();

  const [identityId, setIdentityId] = useState('');
  const [actionType, setActionType] = useState<RemediationActionType>('REQUEST_CREDENTIAL_ROTATION');
  const [operationalMode, setOperationalMode] = useState<OperationalMode>('OBSERVE');
  const [title, setTitle] = useState('');
  const [rationale, setRationale] = useState('');
  const [accessKeyId, setAccessKeyId] = useState('');
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [execBanner, setExecBanner] = useState<string | null>(null);

  const plansQuery = useQuery({
    queryKey: ['remediations'],
    queryFn: () => apiClient.listRemediations(undefined, 0, 50),
  });

  const identitiesQuery = useQuery({
    queryKey: ['identities-for-remediation'],
    queryFn: () => apiClient.listIdentities({ page: 0, size: 100 }),
  });

  const createMutation = useMutation({
    mutationFn: () =>
      apiClient.createRemediation({
        identityId,
        actionType,
        operationalMode,
        title,
        rationale,
        targetParameters:
          actionType === 'DEACTIVATE_UNUSED_ACCESS_KEY' && accessKeyId
            ? { accessKeyId }
            : {},
      }),
    onSuccess: () => {
      setErrorMsg(null);
      setTitle('');
      setRationale('');
      setAccessKeyId('');
      queryClient.invalidateQueries({ queryKey: ['remediations'] });
      queryClient.invalidateQueries({ queryKey: ['dashboard-summary'] });
    },
    onError: (err) => {
      setErrorMsg(err instanceof ApiRequestError ? err.message : 'Failed to create remediation plan');
    },
  });

  const executeMutation = useMutation({
    mutationFn: ({ id, destructive }: { id: string; destructive: boolean }) =>
      apiClient.executeRemediation(id, `ui-${id}`, destructive),
    onSuccess: (res) => {
      setErrorMsg(null);
      setExecBanner(`Execution ${res.status} (${res.verificationStatus}): ${res.verificationDetails || ''}`);
      queryClient.invalidateQueries({ queryKey: ['remediations'] });
      queryClient.invalidateQueries({ queryKey: ['dashboard-summary'] });
    },
    onError: (err) => {
      setExecBanner(null);
      setErrorMsg(err instanceof ApiRequestError ? err.message : 'Execution failed');
    },
  });

  const canPropose = user?.role === 'ADMIN' || user?.role === 'SECURITY_ANALYST';
  const isAdmin = user?.role === 'ADMIN';

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    setErrorMsg(null);
    createMutation.mutate();
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-xl font-semibold text-white">Remediation Center</h1>
        <p className="text-sm text-slate-400">
          Propose and execute approval-bound remediations with precondition checks, stale-plan detection, and post-execution verification.
        </p>
      </div>

      {errorMsg && (
        <div role="alert" className="flex items-center gap-2 rounded-xl border border-rose-800 bg-rose-950/50 p-3 text-xs text-rose-200">
          <AlertCircle className="h-4 w-4 text-rose-400" />
          <span>{errorMsg}</span>
        </div>
      )}

      {execBanner && (
        <div className="flex items-center gap-2 rounded-xl border border-emerald-800 bg-emerald-950/50 p-3 text-xs text-emerald-200">
          <CheckCircle2 className="h-4 w-4 text-emerald-400" />
          <span>{execBanner}</span>
        </div>
      )}

      {canPropose && (
        <Card>
          <CardHeader className="flex items-center gap-2">
            <Wrench className="h-4 w-4 text-sky-400" />
            <h2 className="text-sm font-semibold text-white">Propose Remediation Plan (Default: OBSERVE)</h2>
          </CardHeader>
          <CardContent>
            <form onSubmit={handleSubmit} className="grid gap-3 md:grid-cols-3">
              <select
                required
                aria-label="Target Identity"
                value={identityId}
                onChange={(e) => setIdentityId(e.target.value)}
                className="rounded-lg border border-slate-700 bg-slate-950 px-3 py-2 text-xs text-white focus:border-sky-500 focus:outline-none"
              >
                <option value="">Select Target Identity...</option>
                {identitiesQuery.data?.items.map((i) => (
                  <option key={i.id} value={i.id}>
                    {i.displayName} ({i.identityType})
                  </option>
                ))}
              </select>

              <select
                aria-label="Action Type"
                value={actionType}
                onChange={(e) => setActionType(e.target.value as RemediationActionType)}
                className="rounded-lg border border-slate-700 bg-slate-950 px-3 py-2 text-xs text-white focus:border-sky-500 focus:outline-none"
              >
                <option value="ASSIGN_OWNER">Assign Owner</option>
                <option value="PROPOSE_LEAST_PRIVILEGE">Propose Least Privilege</option>
                <option value="REQUEST_CREDENTIAL_ROTATION">Request Credential Rotation</option>
                <option value="DEACTIVATE_UNUSED_ACCESS_KEY">Deactivate Unused Access Key</option>
                <option value="REVIEW_BROAD_TRUST">Review Broad Trust</option>
                <option value="REQUEST_RETIREMENT">Request Retirement</option>
                <option value="DECOMMISSION_IDENTITY">Decommission Identity</option>
              </select>

              <select
                aria-label="Operational Mode"
                value={operationalMode}
                onChange={(e) => setOperationalMode(e.target.value as OperationalMode)}
                className="rounded-lg border border-slate-700 bg-slate-950 px-3 py-2 text-xs text-white focus:border-sky-500 focus:outline-none"
              >
                <option value="OBSERVE">OBSERVE (Default)</option>
                <option value="RECOMMEND">RECOMMEND</option>
                <option value="APPROVE">APPROVE</option>
                <option value="ENFORCE">ENFORCE</option>
              </select>

              <input
                type="text"
                required
                value={title}
                onChange={(e) => setTitle(e.target.value)}
                placeholder="Remediation Plan Title"
                className="rounded-lg border border-slate-700 bg-slate-950 px-3 py-2 text-xs text-white placeholder-slate-500 focus:border-sky-500 focus:outline-none"
              />

              <input
                type="text"
                required
                value={rationale}
                onChange={(e) => setRationale(e.target.value)}
                placeholder="Governance rationale & dependency notes..."
                className="rounded-lg border border-slate-700 bg-slate-950 px-3 py-2 text-xs text-white placeholder-slate-500 focus:border-sky-500 focus:outline-none md:col-span-2"
              />

              {actionType === 'DEACTIVATE_UNUSED_ACCESS_KEY' && (
                <input
                  type="text"
                  required
                  value={accessKeyId}
                  onChange={(e) => setAccessKeyId(e.target.value)}
                  placeholder="Target Access Key ID (e.g. AKIA...)"
                  className="rounded-lg border border-slate-700 bg-slate-950 px-3 py-2 font-mono text-xs text-white placeholder-slate-500 focus:border-sky-500 focus:outline-none md:col-span-2"
                />
              )}

              <div className="md:col-span-3 flex justify-end">
                <Button type="submit" disabled={createMutation.isPending} className="text-xs">
                  {createMutation.isPending ? 'Creating Plan...' : 'Propose Remediation Plan'}
                </Button>
              </div>
            </form>
          </CardContent>
        </Card>
      )}

      <div className="space-y-3">
        {plansQuery.isLoading ? (
          <div className="text-sm text-slate-400">Loading remediation plans...</div>
        ) : !plansQuery.data || plansQuery.data.items.length === 0 ? (
          <Card>
            <CardContent className="py-10 text-center text-sm text-slate-400">
              No remediation plans proposed yet.
            </CardContent>
          </Card>
        ) : (
          plansQuery.data.items.map((plan) => (
            <Card key={plan.id}>
              <CardContent className="space-y-3">
                <div className="flex flex-wrap items-start justify-between gap-3">
                  <div>
                    <div className="flex flex-wrap items-center gap-2">
                      <Badge variant={planBadgeVariant(plan.status)}>{plan.status}</Badge>
                      <Badge variant="info">{plan.operationalMode}</Badge>
                      <Badge>{plan.actionType}</Badge>
                      {plan.destructiveAction && <Badge variant="danger">DESTRUCTIVE</Badge>}
                    </div>
                    <h3 className="mt-2 text-sm font-semibold text-white">{plan.title}</h3>
                    <p className="mt-1 text-xs text-slate-300">{plan.rationale}</p>
                    <div className="mt-1 font-mono text-[11px] text-slate-500">
                      Bound Hash: {plan.planHash.slice(0, 16)}...
                    </div>
                  </div>

                  <div className="flex items-center gap-2">
                    <Link to={`/identities/${plan.identityId}`} className="text-xs text-sky-400 hover:underline">
                      Identity →
                    </Link>
                    {isAdmin &&
                      plan.status === 'APPROVED' &&
                      plan.operationalMode !== 'OBSERVE' && (
                        <Button
                          onClick={() =>
                            executeMutation.mutate({
                              id: plan.id,
                              destructive: plan.actionType === 'DECOMMISSION_IDENTITY',
                            })
                          }
                          disabled={executeMutation.isPending}
                          className="px-3 py-1.5 text-xs"
                        >
                          <Play className="h-3.5 w-3.5" />
                          Execute Approved Plan
                        </Button>
                      )}
                  </div>
                </div>

                {plan.executions.length > 0 && (
                  <div className="rounded-lg border border-slate-800 bg-slate-950 p-3 text-xs">
                    <div className="font-semibold text-slate-300">
                      Execution Log ({plan.executions[0].status} · {plan.executions[0].verificationStatus})
                    </div>
                    <div className="mt-1 text-slate-400">{plan.executions[0].verificationDetails}</div>
                  </div>
                )}
              </CardContent>
            </Card>
          ))
        )}
      </div>
    </div>
  );
}

