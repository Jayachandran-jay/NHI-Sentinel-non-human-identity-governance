import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Link } from 'react-router-dom';
import { Gauge, RefreshCw } from 'lucide-react';
import { apiClient } from '@/api/client';
import { Badge, Button, Card, CardContent, CardHeader } from '@/components/ui/primitives';
import { useAuth } from '@/context/AuthContext';

export function RiskAssessmentsPage() {
  const { user } = useAuth();
  const queryClient = useQueryClient();

  const { data, isLoading, isError, error } = useQuery({
    queryKey: ['risk-assessments'],
    queryFn: () => apiClient.listRiskAssessments(0, 50),
  });

  const runMutation = useMutation({
    mutationFn: () => apiClient.runRiskAssessments(),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['risk-assessments'] });
      queryClient.invalidateQueries({ queryKey: ['findings'] });
      queryClient.invalidateQueries({ queryKey: ['dashboard-summary'] });
      queryClient.invalidateQueries({ queryKey: ['identities'] });
    },
  });

  const canRun = user?.role === 'ADMIN' || user?.role === 'SECURITY_ANALYST';

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-xl font-semibold text-white">Risk Assessment Engine</h1>
          <p className="text-sm text-slate-400">
            5-dimension weighted risk scoring: Permission (30%), Credential (25%), Lifecycle (20%), Ownership (15%), Activity (10%).
          </p>
        </div>
        {canRun && (
          <Button onClick={() => runMutation.mutate()} disabled={runMutation.isPending}>
            <RefreshCw className={`h-4 w-4 ${runMutation.isPending ? 'animate-spin' : ''}`} />
            {runMutation.isPending ? 'Assessing...' : 'Run Risk Assessment'}
          </Button>
        )}
      </div>

      <Card>
        <CardHeader className="flex items-center gap-2">
          <Gauge className="h-4 w-4 text-sky-400" />
          <h2 className="text-sm font-semibold text-white">Latest Identity Risk Assessments</h2>
        </CardHeader>
        <CardContent className="p-0">
          {isLoading ? (
            <div className="p-6 text-sm text-slate-400">Loading risk assessments...</div>
          ) : isError ? (
            <div className="p-6 text-sm text-rose-300">
              Error: {error instanceof Error ? error.message : 'Failed to load assessments'}
            </div>
          ) : !data || data.items.length === 0 ? (
            <div className="p-10 text-center text-sm text-slate-400">
              No risk assessments recorded yet.
            </div>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-left text-xs">
                <thead className="border-b border-slate-800/80 bg-slate-950/60 uppercase text-slate-400">
                  <tr>
                    <th className="px-4 py-3">Overall</th>
                    <th className="px-4 py-3">Perm (30%)</th>
                    <th className="px-4 py-3">Cred (25%)</th>
                    <th className="px-4 py-3">Life (20%)</th>
                    <th className="px-4 py-3">Owner (15%)</th>
                    <th className="px-4 py-3">Act (10%)</th>
                    <th className="px-4 py-3">Escalation</th>
                    <th className="px-4 py-3">Identity</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-800/70">
                  {data.items.map((r) => (
                    <tr key={r.id} className="hover:bg-slate-800/30">
                      <td className="px-4 py-3">
                        <div className="flex items-center gap-2">
                          <span className="font-bold text-white">{r.overallScore}</span>
                          <Badge
                            variant={
                              r.severity === 'CRITICAL' || r.severity === 'HIGH'
                                ? 'danger'
                                : r.severity === 'MEDIUM'
                                ? 'warning'
                                : 'info'
                            }
                          >
                            {r.severity}
                          </Badge>
                        </div>
                      </td>
                      <td className="px-4 py-3 text-slate-300">{r.permissionScore}</td>
                      <td className="px-4 py-3 text-slate-300">{r.credentialScore}</td>
                      <td className="px-4 py-3 text-slate-300">{r.lifecycleScore}</td>
                      <td className="px-4 py-3 text-slate-300">{r.ownershipScore}</td>
                      <td className="px-4 py-3 text-slate-300">{r.activityScore}</td>
                      <td className="px-4 py-3">
                        {r.escalationApplied ? (
                          <Badge variant="danger">ESCALATED</Badge>
                        ) : (
                          <span className="text-slate-500">None</span>
                        )}
                      </td>
                      <td className="px-4 py-3">
                        <Link to={`/identities/${r.identityId}`} className="text-sky-400 hover:underline">
                          View →
                        </Link>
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

