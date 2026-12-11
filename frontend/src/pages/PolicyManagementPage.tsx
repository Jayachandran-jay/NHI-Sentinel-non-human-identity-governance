import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { ScrollText } from 'lucide-react';
import { apiClient } from '@/api/client';
import { Badge, Button, Card, CardContent } from '@/components/ui/primitives';
import { useAuth } from '@/context/AuthContext';
import type { PolicyItem } from '@/types/api';

export function PolicyManagementPage() {
  const { user } = useAuth();
  const queryClient = useQueryClient();

  const { data, isLoading, isError, error } = useQuery({
    queryKey: ['policies'],
    queryFn: apiClient.listPolicies,
  });

  const toggleMutation = useMutation({
    mutationFn: (policy: PolicyItem) =>
      apiClient.updatePolicy(policy.id, {
        enabled: !policy.enabled,
        severity: policy.severity,
        approvalRequired: policy.approvalRequired,
        autoEnforce: policy.autoEnforce,
        conditions: policy.conditions,
      }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['policies'] });
    },
  });

  const isAdmin = user?.role === 'ADMIN';

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-xl font-semibold text-white">Policy Management</h1>
        <p className="text-sm text-slate-400">
          Configurable deterministic governance policies with versioned audit history and approval controls.
        </p>
      </div>

      {isLoading ? (
        <div className="text-sm text-slate-400">Loading policies...</div>
      ) : isError ? (
        <div className="text-sm text-rose-300">
          Error: {error instanceof Error ? error.message : 'Failed to load policies'}
        </div>
      ) : !data || data.length === 0 ? (
        <div className="text-sm text-slate-400">No policies configured.</div>
      ) : (
        <div className="grid gap-4 md:grid-cols-2">
          {data.map((policy) => (
            <Card key={policy.id}>
              <CardContent className="space-y-3">
                <div className="flex items-start justify-between gap-3">
                  <div>
                    <div className="flex items-center gap-2">
                      <ScrollText className="h-4 w-4 text-sky-400" />
                      <span className="font-mono text-xs text-slate-400">{policy.policyKey}</span>
                      <Badge variant="info">v{policy.currentVersion}</Badge>
                    </div>
                    <h2 className="mt-1.5 text-sm font-semibold text-white">{policy.name}</h2>
                  </div>
                  <Badge variant={policy.enabled ? 'success' : 'default'}>
                    {policy.enabled ? 'ENABLED' : 'DISABLED'}
                  </Badge>
                </div>

                <p className="text-xs text-slate-300">{policy.description}</p>

                <div className="flex flex-wrap gap-1.5 text-xs">
                  <Badge>{policy.category}</Badge>
                  <Badge>{policy.scope}</Badge>
                  <Badge variant={policy.severity === 'CRITICAL' || policy.severity === 'HIGH' ? 'danger' : 'warning'}>
                    {policy.severity}
                  </Badge>
                  <Badge variant="info">
                    {policy.approvalRequired ? 'Approval Required' : 'No Approval'}
                  </Badge>
                </div>

                <div className="rounded bg-slate-950 p-2.5 text-xs text-slate-400">
                  Remediation: <span className="text-slate-200">{policy.recommendedRemediation}</span>
                </div>

                {isAdmin && (
                  <div className="flex justify-end">
                    <Button
                      variant="secondary"
                      onClick={() => toggleMutation.mutate(policy)}
                      disabled={toggleMutation.isPending}
                      className="px-3 py-1.5 text-xs"
                    >
                      {policy.enabled ? 'Disable Policy' : 'Enable Policy'}
                    </Button>
                  </div>
                )}
              </CardContent>
            </Card>
          ))}
        </div>
      )}
    </div>
  );
}

