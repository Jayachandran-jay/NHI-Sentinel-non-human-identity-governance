import React, { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Link, useParams } from 'react-router-dom';
import { ArrowLeft, KeyRound, Shield, History, UserCheck, Activity, CheckCircle2, Gauge, AlertTriangle, GitBranch } from 'lucide-react';
import { apiClient, ApiRequestError } from '@/api/client';
import { Badge, Button, Card, CardContent, CardHeader } from '@/components/ui/primitives';
import { useAuth } from '@/context/AuthContext';

export function IdentityDetailsPage() {
  const { id } = useParams<{ id: string }>();
  const { user } = useAuth();
  const queryClient = useQueryClient();

  const [ownerName, setOwnerName] = useState('');
  const [ownerEmail, setOwnerEmail] = useState('');
  const [workloadName, setWorkloadName] = useState('');
  const [ownerError, setOwnerError] = useState<string | null>(null);
  const [ownerSaved, setOwnerSaved] = useState(false);
  const [reviewDecision, setReviewDecision] = useState('APPROVE_ACTIVE');
  const [reviewNotes, setReviewNotes] = useState('');
  const [reviewSaved, setReviewSaved] = useState(false);

  const identityQuery = useQuery({
    queryKey: ['identity', id],
    queryFn: () => apiClient.getIdentity(id!),
    enabled: Boolean(id),
  });

  const permissionsQuery = useQuery({
    queryKey: ['identity-permissions', id],
    queryFn: () => apiClient.getIdentityPermissions(id!),
    enabled: Boolean(id),
  });

  const credentialsQuery = useQuery({
    queryKey: ['identity-credentials', id],
    queryFn: () => apiClient.getIdentityCredentials(id!),
    enabled: Boolean(id),
  });

  const activityQuery = useQuery({
    queryKey: ['identity-activity', id],
    queryFn: () => apiClient.getIdentityActivity(id!),
    enabled: Boolean(id),
  });

  const ownershipQuery = useQuery({
    queryKey: ['identity-ownership', id],
    queryFn: () => apiClient.getIdentityOwnership(id!),
    enabled: Boolean(id),
  });

  const historyQuery = useQuery({
    queryKey: ['identity-history', id],
    queryFn: () => apiClient.getIdentityHistory(id!, 0, 20),
    enabled: Boolean(id),
  });

  const riskQuery = useQuery({
    queryKey: ['identity-risk', id],
    queryFn: () => apiClient.getIdentityRisk(id!),
    enabled: Boolean(id),
    retry: false,
  });

  const findingsQuery = useQuery({
    queryKey: ['identity-findings', id],
    queryFn: () => apiClient.getIdentityFindings(id!),
    enabled: Boolean(id),
  });

  const lifecycleQuery = useQuery({
    queryKey: ['identity-lifecycle', id],
    queryFn: () => apiClient.getIdentityLifecycle(id!),
    enabled: Boolean(id),
  });

  const assignOwnerMutation = useMutation({
    mutationFn: () => apiClient.assignOwner(id!, ownerName, ownerEmail, workloadName),
    onSuccess: () => {
      setOwnerError(null);
      setOwnerSaved(true);
      setOwnerName('');
      setOwnerEmail('');
      setWorkloadName('');
      queryClient.invalidateQueries({ queryKey: ['identity', id] });
      queryClient.invalidateQueries({ queryKey: ['identity-ownership', id] });
      queryClient.invalidateQueries({ queryKey: ['identities'] });
      queryClient.invalidateQueries({ queryKey: ['dashboard-summary'] });
    },
    onError: (err) => {
      setOwnerSaved(false);
      setOwnerError(err instanceof ApiRequestError ? err.message : 'Failed to assign owner');
    },
  });

  const reviewMutation = useMutation({
    mutationFn: () => apiClient.reviewIdentity(id!, reviewDecision, reviewNotes),
    onSuccess: () => {
      setReviewSaved(true);
      setReviewNotes('');
      queryClient.invalidateQueries({ queryKey: ['identity', id] });
      queryClient.invalidateQueries({ queryKey: ['identity-lifecycle', id] });
      queryClient.invalidateQueries({ queryKey: ['identities'] });
      queryClient.invalidateQueries({ queryKey: ['dashboard-summary'] });
    },
  });

  if (identityQuery.isLoading) {
    return <div className="text-sm text-slate-400">Loading identity details...</div>;
  }

  if (identityQuery.isError || !identityQuery.data) {
    return (
      <div className="text-sm text-rose-300">
        Failed to load identity: {identityQuery.error instanceof Error ? identityQuery.error.message : 'Not found'}
      </div>
    );
  }

  const identity = identityQuery.data;
  const canAssignOwner = user?.role === 'ADMIN' || user?.role === 'SECURITY_ANALYST';
  const verifiedOwnership = ownershipQuery.data?.find((o) => o.ownershipType === 'VERIFIED');
  const inferredOwnership = ownershipQuery.data?.find((o) => o.ownershipType === 'INFERRED');
  const latestActivity = activityQuery.data?.[0];

  const handleAssignSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    setOwnerSaved(false);
    setOwnerError(null);
    assignOwnerMutation.mutate();
  };

  return (
    <div className="space-y-6">
      <div className="flex items-center gap-3">
        <Link to="/identities" className="text-slate-400 hover:text-white">
          <ArrowLeft className="h-5 w-5" />
        </Link>
        <div>
          <div className="flex flex-wrap items-center gap-2.5">
            <h1 className="text-xl font-semibold text-white">{identity.displayName}</h1>
            <Badge variant="info">{identity.identityType}</Badge>
            <Badge variant={identity.presentInLastScan ? 'success' : 'warning'}>
              {identity.lifecycleState}
            </Badge>
          </div>
          <p className="mt-1 font-mono text-xs text-slate-400">{identity.nativeIdentityId}</p>
        </div>
      </div>

      <div className="grid gap-4 md:grid-cols-3">
        <Card>
          <CardContent>
            <div className="text-xs text-slate-400">Provider &amp; Environment</div>
            <div className="mt-2 flex items-center gap-2">
              <Badge variant="info">{identity.provider}</Badge>
              <Badge>{identity.environment}</Badge>
            </div>
            <div className="mt-3 text-xs text-slate-500">
              Present in latest scan: {identity.presentInLastScan ? 'Yes' : 'No (missing)'}
            </div>
          </CardContent>
        </Card>

        <Card>
          <CardContent>
            <div className="text-xs text-slate-400">Ownership Governance</div>
            <div className="mt-2 flex items-center gap-2">
              <span className="text-sm font-medium text-white">
                {verifiedOwnership ? verifiedOwnership.ownerName : 'No Verified Owner'}
              </span>
              <Badge variant={verifiedOwnership ? 'success' : 'warning'}>
                {verifiedOwnership ? 'VERIFIED' : 'UNOWNED'}
              </Badge>
            </div>
            {inferredOwnership && (
              <div className="mt-1.5 text-xs text-slate-400">
                Inferred: {inferredOwnership.ownerName} ({inferredOwnership.resolutionSource})
              </div>
            )}
            <div className="mt-1 text-xs text-slate-500">
              Workload: {identity.workloadAssociation || 'None resolved'}
            </div>
          </CardContent>
        </Card>

        <Card>
          <CardContent>
            <div className="flex items-center justify-between">
              <div className="text-xs text-slate-400">Activity Telemetry</div>
              <Activity className="h-4 w-4 text-sky-400" />
            </div>
            <div className="mt-2">
              <Badge
                variant={
                  latestActivity?.telemetryStatus === 'ACTIVE'
                    ? 'success'
                    : latestActivity?.telemetryStatus === 'INACTIVE_CANDIDATE'
                    ? 'warning'
                    : 'info'
                }
              >
                {latestActivity?.telemetryStatus || 'INSUFFICIENT_EVIDENCE'}
              </Badge>
            </div>
            <div className="mt-2 text-xs text-slate-400">
              {latestActivity?.lastActivityAt
                ? `Last used: ${new Date(latestActivity.lastActivityAt).toLocaleString()} (${latestActivity.daysSinceLastActivity}d ago)`
                : 'No CloudTrail or IAM last-used telemetry available'}
            </div>
          </CardContent>
        </Card>
      </div>

      {riskQuery.data && (
        <Card>
          <CardHeader className="flex items-center justify-between">
            <div className="flex items-center gap-2">
              <Gauge className="h-4 w-4 text-sky-400" />
              <h2 className="text-sm font-semibold text-white">
                5-Dimension Risk Breakdown (v{riskQuery.data.calculationVersion})
              </h2>
            </div>
            <div className="flex items-center gap-2">
              <span className="text-lg font-bold text-white">{riskQuery.data.overallScore}</span>
              <Badge
                variant={
                  riskQuery.data.severity === 'CRITICAL' || riskQuery.data.severity === 'HIGH'
                    ? 'danger'
                    : riskQuery.data.severity === 'MEDIUM'
                    ? 'warning'
                    : 'info'
                }
              >
                {riskQuery.data.severity}
              </Badge>
            </div>
          </CardHeader>
          <CardContent className="space-y-4">
            {riskQuery.data.escalationApplied && (
              <div className="rounded-lg border border-rose-800/80 bg-rose-950/50 p-3 text-xs text-rose-200">
                {riskQuery.data.escalationReason}
              </div>
            )}
            <div className="grid gap-3 sm:grid-cols-5 text-xs">
              <div className="rounded-lg bg-slate-950 p-3">
                <div className="text-slate-400">Permission (30%)</div>
                <div className="mt-1 text-base font-bold text-white">{riskQuery.data.permissionScore}</div>
              </div>
              <div className="rounded-lg bg-slate-950 p-3">
                <div className="text-slate-400">Credential (25%)</div>
                <div className="mt-1 text-base font-bold text-white">{riskQuery.data.credentialScore}</div>
              </div>
              <div className="rounded-lg bg-slate-950 p-3">
                <div className="text-slate-400">Lifecycle (20%)</div>
                <div className="mt-1 text-base font-bold text-white">{riskQuery.data.lifecycleScore}</div>
              </div>
              <div className="rounded-lg bg-slate-950 p-3">
                <div className="text-slate-400">Ownership (15%)</div>
                <div className="mt-1 text-base font-bold text-white">{riskQuery.data.ownershipScore}</div>
              </div>
              <div className="rounded-lg bg-slate-950 p-3">
                <div className="text-slate-400">Activity (10%)</div>
                <div className="mt-1 text-base font-bold text-white">{riskQuery.data.activityScore}</div>
              </div>
            </div>
            <div className="flex flex-wrap gap-1.5">
              {riskQuery.data.triggeredRules.map((rule) => (
                <Badge key={rule}>{rule}</Badge>
              ))}
            </div>
          </CardContent>
        </Card>
      )}

      {findingsQuery.data && findingsQuery.data.length > 0 && (
        <Card>
          <CardHeader className="flex items-center gap-2">
            <AlertTriangle className="h-4 w-4 text-rose-400" />
            <h2 className="text-sm font-semibold text-white">Security Findings ({findingsQuery.data.length})</h2>
          </CardHeader>
          <CardContent className="space-y-2.5 text-xs">
            {findingsQuery.data.map((f) => (
              <div key={f.id} className="rounded-lg border border-slate-800 bg-slate-950 p-3">
                <div className="flex items-center justify-between gap-2">
                  <span className="font-semibold text-white">{f.title}</span>
                  <div className="flex gap-1.5">
                    <Badge variant={f.severity === 'CRITICAL' || f.severity === 'HIGH' ? 'danger' : 'warning'}>
                      {f.severity}
                    </Badge>
                    <Badge>{f.status}</Badge>
                  </div>
                </div>
                <p className="mt-1 text-slate-400">{f.description}</p>
                <p className="mt-1 text-teal-300">Recommended: {f.recommendedAction}</p>
              </div>
            ))}
          </CardContent>
        </Card>
      )}

      {canAssignOwner && (
        <Card>
          <CardHeader className="flex items-center gap-2">
            <UserCheck className="h-4 w-4 text-teal-400" />
            <h2 className="text-sm font-semibold text-white">Assign Verified Owner</h2>
          </CardHeader>
          <CardContent>
            {ownerSaved && (
              <div className="mb-3 flex items-center gap-2 rounded-lg border border-emerald-800 bg-emerald-950/50 px-3 py-2 text-xs text-emerald-200">
                <CheckCircle2 className="h-4 w-4 text-emerald-400" />
                Verified owner updated and audit event recorded.
              </div>
            )}
            {ownerError && (
              <div className="mb-3 rounded-lg border border-rose-800 bg-rose-950/50 px-3 py-2 text-xs text-rose-200">
                {ownerError}
              </div>
            )}
            <form onSubmit={handleAssignSubmit} className="grid gap-3 md:grid-cols-4">
              <input
                type="text"
                required
                value={ownerName}
                onChange={(e) => setOwnerName(e.target.value)}
                placeholder="Owner / Team Name"
                className="rounded-lg border border-slate-700 bg-slate-950 px-3 py-2 text-xs text-white placeholder-slate-500 focus:border-sky-500 focus:outline-none"
              />
              <input
                type="email"
                value={ownerEmail}
                onChange={(e) => setOwnerEmail(e.target.value)}
                placeholder="owner@company.com"
                className="rounded-lg border border-slate-700 bg-slate-950 px-3 py-2 text-xs text-white placeholder-slate-500 focus:border-sky-500 focus:outline-none"
              />
              <input
                type="text"
                value={workloadName}
                onChange={(e) => setWorkloadName(e.target.value)}
                placeholder="Workload / Service (optional)"
                className="rounded-lg border border-slate-700 bg-slate-950 px-3 py-2 text-xs text-white placeholder-slate-500 focus:border-sky-500 focus:outline-none"
              />
              <Button type="submit" disabled={assignOwnerMutation.isPending} className="text-xs">
                {assignOwnerMutation.isPending ? 'Saving...' : 'Verify Owner'}
              </Button>
            </form>
          </CardContent>
        </Card>
      )}

      <div className="grid gap-6 lg:grid-cols-2">
        <Card>
          <CardHeader className="flex items-center gap-2">
            <Shield className="h-4 w-4 text-sky-400" />
            <h2 className="text-sm font-semibold text-white">Permission Analysis</h2>
          </CardHeader>
          <CardContent className="space-y-3 text-xs">
            {!permissionsQuery.data || permissionsQuery.data.length === 0 ? (
              <div className="text-slate-500">No analyzed policies recorded for this identity.</div>
            ) : (
              permissionsQuery.data.map((perm) => (
                <div key={perm.id} className="rounded-lg border border-slate-800 bg-slate-950 p-3">
                  <div className="flex items-center justify-between gap-2">
                    <span className="font-mono font-medium text-white">{perm.policyName}</span>
                    <div className="flex gap-1.5">
                      <Badge variant="info">{perm.policyType}</Badge>
                      <Badge variant={perm.effectivePermissionsComplete ? 'success' : 'warning'}>
                        {perm.effectivePermissionsComplete ? 'COMPLETE' : 'INCOMPLETE'}
                      </Badge>
                    </div>
                  </div>
                  <div className="mt-2 flex flex-wrap gap-1.5">
                    {perm.isAdministrative && <Badge variant="danger">ADMINISTRATIVE</Badge>}
                    {perm.hasWildcardAction && <Badge variant="warning">WILDCARD ACTION</Badge>}
                    {perm.hasWildcardResource && <Badge variant="warning">WILDCARD RESOURCE</Badge>}
                    {perm.hasIamModification && <Badge variant="warning">IAM MODIFICATION</Badge>}
                    {perm.broadTrustPolicy && <Badge variant="danger">BROAD TRUST</Badge>}
                  </div>
                  {perm.analysisNotes && (
                    <div className="mt-2 text-slate-400">{perm.analysisNotes}</div>
                  )}
                </div>
              ))
            )}
          </CardContent>
        </Card>

        <Card>
          <CardHeader className="flex items-center gap-2">
            <KeyRound className="h-4 w-4 text-teal-400" />
            <h2 className="text-sm font-semibold text-white">Credential Analysis (No Secrets Stored)</h2>
          </CardHeader>
          <CardContent className="space-y-3 text-xs">
            {!credentialsQuery.data || credentialsQuery.data.length === 0 ? (
              <div className="text-slate-500">No IAM access keys associated with this identity.</div>
            ) : (
              credentialsQuery.data.map((cred) => (
                <div key={cred.id} className="rounded-lg border border-slate-800 bg-slate-950 p-3">
                  <div className="flex items-center justify-between">
                    <span className="font-mono text-slate-200">{cred.credentialIdentifier}</span>
                    <div className="flex gap-1.5">
                      <Badge variant={cred.status === 'Active' ? 'success' : 'default'}>{cred.status}</Badge>
                      <Badge variant={cred.rotationCompliant ? 'success' : 'danger'}>
                        {cred.rotationCompliant ? 'COMPLIANT' : 'ROTATION OVERDUE'}
                      </Badge>
                    </div>
                  </div>
                  <div className="mt-1.5 text-slate-400">Age: {cred.ageDays} days</div>
                  {cred.anomalies.length > 0 && (
                    <div className="mt-2 flex flex-wrap gap-1">
                      {cred.anomalies.map((a) => (
                        <Badge key={a} variant="warning">
                          {a}
                        </Badge>
                      ))}
                    </div>
                  )}
                </div>
              ))
            )}
          </CardContent>
        </Card>
      </div>

      {canAssignOwner && (
        <Card>
          <CardHeader className="flex items-center gap-2">
            <GitBranch className="h-4 w-4 text-sky-400" />
            <h2 className="text-sm font-semibold text-white">Periodic Governance Review</h2>
          </CardHeader>
          <CardContent>
            {reviewSaved && (
              <div className="mb-3 flex items-center gap-2 rounded-lg border border-emerald-800 bg-emerald-950/50 px-3 py-2 text-xs text-emerald-200">
                <CheckCircle2 className="h-4 w-4 text-emerald-400" />
                Periodic review recorded and lifecycle state updated.
              </div>
            )}
            <form
              onSubmit={(e) => {
                e.preventDefault();
                setReviewSaved(false);
                reviewMutation.mutate();
              }}
              className="grid gap-3 md:grid-cols-4"
            >
              <select
                value={reviewDecision}
                onChange={(e) => setReviewDecision(e.target.value)}
                className="rounded-lg border border-slate-700 bg-slate-950 px-3 py-2 text-xs text-white focus:border-sky-500 focus:outline-none"
              >
                <option value="APPROVE_ACTIVE">Approve Active (90d)</option>
                <option value="REQUIRE_REMEDIATION">Require Remediation</option>
                <option value="REQUEST_DECOMMISSION">Request Decommission</option>
              </select>
              <input
                type="text"
                value={reviewNotes}
                onChange={(e) => setReviewNotes(e.target.value)}
                placeholder="Review justification notes..."
                className="rounded-lg border border-slate-700 bg-slate-950 px-3 py-2 text-xs text-white placeholder-slate-500 focus:border-sky-500 focus:outline-none md:col-span-2"
              />
              <Button type="submit" disabled={reviewMutation.isPending} className="text-xs">
                {reviewMutation.isPending ? 'Submitting...' : 'Submit Review'}
              </Button>
            </form>
          </CardContent>
        </Card>
      )}

      {lifecycleQuery.data && lifecycleQuery.data.length > 0 && (
        <Card>
          <CardHeader className="flex items-center gap-2">
            <GitBranch className="h-4 w-4 text-teal-400" />
            <h2 className="text-sm font-semibold text-white">Lifecycle History</h2>
          </CardHeader>
          <CardContent className="space-y-2 text-xs">
            {lifecycleQuery.data.map((ev) => (
              <div key={ev.id} className="flex items-center justify-between rounded-lg bg-slate-950 px-3 py-2">
                <div>
                  <span className="font-medium text-slate-200">{ev.fromState || 'NEW'} → {ev.toState}</span>
                  <div className="text-slate-400">{ev.triggerReason}</div>
                </div>
                <span className="text-slate-500">{new Date(ev.createdAt).toLocaleString()}</span>
              </div>
            ))}
          </CardContent>
        </Card>
      )}

      <Card>
        <CardHeader className="flex items-center gap-2">
          <History className="h-4 w-4 text-sky-400" />
          <h2 className="text-sm font-semibold text-white">Historical Observations</h2>
        </CardHeader>
        <CardContent className="p-0">
          {!historyQuery.data || historyQuery.data.items.length === 0 ? (
            <div className="p-6 text-sm text-slate-400">No historical observations recorded.</div>
          ) : (
            <table className="w-full text-left text-xs">
              <thead className="border-b border-slate-800/80 bg-slate-950/60 uppercase text-slate-400">
                <tr>
                  <th className="px-5 py-3">Observed At</th>
                  <th className="px-5 py-3">Scan Job</th>
                  <th className="px-5 py-3">Display Name</th>
                  <th className="px-5 py-3">Lifecycle State</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-800/70">
                {historyQuery.data.items.map((obs) => (
                  <tr key={obs.id}>
                    <td className="px-5 py-3 text-slate-300">{new Date(obs.observedAt).toLocaleString()}</td>
                    <td className="px-5 py-3 font-mono text-slate-400">{obs.scanJobId.slice(0, 8)}...</td>
                    <td className="px-5 py-3 text-slate-200">{obs.displayName}</td>
                    <td className="px-5 py-3">
                      <Badge>{obs.lifecycleState}</Badge>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </CardContent>
      </Card>
    </div>
  );
}
