import { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Link } from 'react-router-dom';
import { AlertTriangle, Search } from 'lucide-react';
import { apiClient } from '@/api/client';
import { Badge, Button, Card, CardContent } from '@/components/ui/primitives';
import { useAuth } from '@/context/AuthContext';
import type { FindingStatus, RiskSeverity } from '@/types/api';

function severityVariant(sev: RiskSeverity) {
  switch (sev) {
    case 'CRITICAL':
    case 'HIGH':
      return 'danger';
    case 'MEDIUM':
      return 'warning';
    default:
      return 'info';
  }
}

export function RiskFindingsPage() {
  const { user } = useAuth();
  const queryClient = useQueryClient();
  const [severity, setSeverity] = useState<RiskSeverity | ''>('');
  const [status, setStatus] = useState<FindingStatus | ''>('');
  const [search, setSearch] = useState('');
  const [page, setPage] = useState(0);

  const { data, isLoading, isError, error } = useQuery({
    queryKey: ['findings', severity, status, search, page],
    queryFn: () =>
      apiClient.listFindings({
        severity: severity || undefined,
        status: status || undefined,
        search: search || undefined,
        page,
        size: 20,
      }),
  });

  const statusMutation = useMutation({
    mutationFn: ({ id, nextStatus }: { id: string; nextStatus: FindingStatus }) =>
      apiClient.updateFindingStatus(id, nextStatus),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['findings'] });
      queryClient.invalidateQueries({ queryKey: ['dashboard-summary'] });
    },
  });

  const canTriage = user?.role === 'ADMIN' || user?.role === 'SECURITY_ANALYST';

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-xl font-semibold text-white">Risk Findings</h1>
        <p className="text-sm text-slate-400">
          Explainable non-human identity security findings with evidence, confidence, and recommended remediation.
        </p>
      </div>

      <Card>
        <CardContent className="grid gap-3 md:grid-cols-4">
          <div className="relative md:col-span-2">
            <Search className="pointer-events-none absolute left-3 top-2.5 h-4 w-4 text-slate-500" />
            <input
              type="text"
              aria-label="Search findings"
              value={search}
              onChange={(e) => {
                setSearch(e.target.value);
                setPage(0);
              }}
              placeholder="Search by finding title, key, or description..."
              className="w-full rounded-lg border border-slate-700 bg-slate-950 py-2 pl-9 pr-3 text-sm text-white placeholder-slate-500 focus:border-sky-500 focus:outline-none"
            />
          </div>

          <select
            aria-label="Filter by severity"
            value={severity}
            onChange={(e) => {
              setSeverity(e.target.value as RiskSeverity | '');
              setPage(0);
            }}
            className="rounded-lg border border-slate-700 bg-slate-950 px-3 py-2 text-sm text-white focus:border-sky-500 focus:outline-none"
          >
            <option value="">All Severities</option>
            <option value="CRITICAL">CRITICAL</option>
            <option value="HIGH">HIGH</option>
            <option value="MEDIUM">MEDIUM</option>
            <option value="LOW">LOW</option>
          </select>

          <select
            aria-label="Filter by status"
            value={status}
            onChange={(e) => {
              setStatus(e.target.value as FindingStatus | '');
              setPage(0);
            }}
            className="rounded-lg border border-slate-700 bg-slate-950 px-3 py-2 text-sm text-white focus:border-sky-500 focus:outline-none"
          >
            <option value="">All Statuses</option>
            <option value="OPEN">OPEN</option>
            <option value="ACKNOWLEDGED">ACKNOWLEDGED</option>
            <option value="RESOLVED">RESOLVED</option>
            <option value="SUPPRESSED">SUPPRESSED</option>
          </select>
        </CardContent>
      </Card>

      <div className="space-y-3">
        {isLoading ? (
          <Card>
            <CardContent className="text-sm text-slate-400">Loading findings...</CardContent>
          </Card>
        ) : isError ? (
          <Card>
            <CardContent className="text-sm text-rose-300">
              Error: {error instanceof Error ? error.message : 'Failed to load findings'}
            </CardContent>
          </Card>
        ) : !data || data.items.length === 0 ? (
          <Card>
            <CardContent className="flex flex-col items-center py-12 text-center">
              <AlertTriangle className="mb-2 h-8 w-8 text-slate-600" />
              <div className="text-sm font-medium text-slate-300">No findings match your filters</div>
            </CardContent>
          </Card>
        ) : (
          data.items.map((finding) => (
            <Card key={finding.id}>
              <CardContent className="space-y-3">
                <div className="flex flex-wrap items-start justify-between gap-3">
                  <div>
                    <div className="flex flex-wrap items-center gap-2">
                      <Badge variant={severityVariant(finding.severity)}>{finding.severity}</Badge>
                      <Badge variant={finding.status === 'OPEN' ? 'warning' : finding.status === 'RESOLVED' ? 'success' : 'default'}>
                        {finding.status}
                      </Badge>
                      <span className="font-mono text-xs text-slate-500">{finding.findingKey}</span>
                    </div>
                    <h3 className="mt-2 text-sm font-semibold text-white">{finding.title}</h3>
                    <p className="mt-1 text-xs text-slate-300">{finding.description}</p>
                  </div>

                  <div className="flex flex-wrap items-center gap-2">
                    <Link
                      to={`/identities/${finding.identityId}`}
                      className="text-xs font-medium text-sky-400 hover:underline"
                    >
                      Inspect Identity →
                    </Link>
                    {canTriage && finding.status === 'OPEN' && (
                      <Button
                        variant="secondary"
                        onClick={() => statusMutation.mutate({ id: finding.id, nextStatus: 'ACKNOWLEDGED' })}
                        className="px-2.5 py-1 text-xs"
                      >
                        Acknowledge
                      </Button>
                    )}
                    {canTriage && finding.status !== 'RESOLVED' && (
                      <Button
                        variant="secondary"
                        onClick={() => statusMutation.mutate({ id: finding.id, nextStatus: 'RESOLVED' })}
                        className="px-2.5 py-1 text-xs"
                      >
                        Resolve
                      </Button>
                    )}
                  </div>
                </div>

                <div className="grid gap-3 rounded-lg border border-slate-800/80 bg-slate-950/70 p-3 text-xs md:grid-cols-2">
                  <div>
                    <div className="font-semibold text-slate-400">Recommended Action</div>
                    <div className="mt-1 text-slate-200">{finding.recommendedAction}</div>
                  </div>
                  <div>
                    <div className="font-semibold text-slate-400">
                      Evidence (Confidence: {finding.confidenceScore}%)
                    </div>
                    <pre className="mt-1 overflow-x-auto font-mono text-[11px] text-slate-300">
                      {JSON.stringify(finding.evidence)}
                    </pre>
                  </div>
                </div>
              </CardContent>
            </Card>
          ))
        )}
      </div>
    </div>
  );
}

