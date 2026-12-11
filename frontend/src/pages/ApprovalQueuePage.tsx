import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Link } from 'react-router-dom';
import { CheckSquare, CheckCircle2, XCircle } from 'lucide-react';
import { apiClient } from '@/api/client';
import { Badge, Button, Card, CardContent } from '@/components/ui/primitives';
import { useAuth } from '@/context/AuthContext';

export function ApprovalQueuePage() {
  const { user } = useAuth();
  const queryClient = useQueryClient();

  const { data, isLoading, isError, error } = useQuery({
    queryKey: ['pending-approvals'],
    queryFn: () => apiClient.listRemediations('PENDING_APPROVAL', 0, 50),
  });

  const approveMutation = useMutation({
    mutationFn: (id: string) => apiClient.approveRemediation(id, 'Approved via Approval Queue'),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['pending-approvals'] });
      queryClient.invalidateQueries({ queryKey: ['remediations'] });
      queryClient.invalidateQueries({ queryKey: ['dashboard-summary'] });
    },
  });

  const rejectMutation = useMutation({
    mutationFn: (id: string) => apiClient.rejectRemediation(id, 'Rejected via Approval Queue'),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['pending-approvals'] });
      queryClient.invalidateQueries({ queryKey: ['remediations'] });
      queryClient.invalidateQueries({ queryKey: ['dashboard-summary'] });
    },
  });

  const canApprove = user?.role === 'ADMIN' || user?.role === 'APPROVER';

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-xl font-semibold text-white">Approval Queue</h1>
        <p className="text-sm text-slate-400">
          Review pending remediation plans. Approvals bind cryptographically to the exact action, target identity, and plan hash.
        </p>
      </div>

      {isLoading ? (
        <div className="text-sm text-slate-400">Loading pending approvals...</div>
      ) : isError ? (
        <div className="text-sm text-rose-300">
          Error: {error instanceof Error ? error.message : 'Failed to load approval queue'}
        </div>
      ) : !data || data.items.length === 0 ? (
        <Card>
          <CardContent className="flex flex-col items-center py-12 text-center">
            <CheckSquare className="mb-2 h-8 w-8 text-slate-600" />
            <div className="text-sm font-medium text-slate-300">Approval queue is clear</div>
          </CardContent>
        </Card>
      ) : (
        <div className="space-y-3">
          {data.items.map((plan) => (
            <Card key={plan.id}>
              <CardContent className="flex flex-wrap items-center justify-between gap-4">
                <div className="space-y-1">
                  <div className="flex items-center gap-2">
                    <Badge variant="warning">{plan.status}</Badge>
                    <Badge>{plan.actionType}</Badge>
                    {plan.destructiveAction && <Badge variant="danger">DESTRUCTIVE</Badge>}
                  </div>
                  <div className="text-sm font-semibold text-white">{plan.title}</div>
                  <div className="text-xs text-slate-400">{plan.rationale}</div>
                  <div className="font-mono text-[11px] text-slate-500">
                    Plan Hash: {plan.planHash} · Proposed by {plan.proposedByEmail}
                  </div>
                </div>

                <div className="flex items-center gap-2">
                  <Link to={`/identities/${plan.identityId}`} className="text-xs text-sky-400 hover:underline mr-2">
                    Inspect Identity
                  </Link>
                  {canApprove && (
                    <>
                      <Button
                        variant="secondary"
                        onClick={() => rejectMutation.mutate(plan.id)}
                        disabled={rejectMutation.isPending}
                        className="px-3 py-1.5 text-xs"
                      >
                        <XCircle className="h-3.5 w-3.5 text-rose-400" />
                        Reject
                      </Button>
                      <Button
                        onClick={() => approveMutation.mutate(plan.id)}
                        disabled={approveMutation.isPending}
                        className="px-3 py-1.5 text-xs"
                      >
                        <CheckCircle2 className="h-3.5 w-3.5" />
                        Approve Bound Plan
                      </Button>
                    </>
                  )}
                </div>
              </CardContent>
            </Card>
          ))}
        </div>
      )}
    </div>
  );
}

