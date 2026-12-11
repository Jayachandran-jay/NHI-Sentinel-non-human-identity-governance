import { useQuery } from '@tanstack/react-query';
import { Link } from 'react-router-dom';
import { GitBranch } from 'lucide-react';
import { apiClient } from '@/api/client';
import { Badge, Card, CardContent, CardHeader } from '@/components/ui/primitives';

export function LifecycleManagementPage() {
  const { data, isLoading, isError, error } = useQuery({
    queryKey: ['lifecycle-events'],
    queryFn: () => apiClient.listLifecycleEvents(0, 50),
  });

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-xl font-semibold text-white">Lifecycle Management</h1>
        <p className="text-sm text-slate-400">
          Tracks identity state transitions (DISCOVERED → CLASSIFIED → ACTIVE → REVIEW_REQUIRED → REMEDIATED → DECOMMISSIONED) and periodic reviews.
        </p>
      </div>

      <Card>
        <CardHeader className="flex items-center gap-2">
          <GitBranch className="h-4 w-4 text-sky-400" />
          <h2 className="text-sm font-semibold text-white">Lifecycle Transition Log</h2>
        </CardHeader>
        <CardContent className="p-0">
          {isLoading ? (
            <div className="p-6 text-sm text-slate-400">Loading lifecycle events...</div>
          ) : isError ? (
            <div className="p-6 text-sm text-rose-300">
              Error: {error instanceof Error ? error.message : 'Failed to load lifecycle events'}
            </div>
          ) : !data || data.items.length === 0 ? (
            <div className="p-10 text-center text-sm text-slate-400">
              No lifecycle transitions recorded yet.
            </div>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-left text-xs">
                <thead className="border-b border-slate-800/80 bg-slate-950/60 uppercase text-slate-400">
                  <tr>
                    <th className="px-5 py-3">Timestamp</th>
                    <th className="px-5 py-3">Transition</th>
                    <th className="px-5 py-3">Trigger Reason</th>
                    <th className="px-5 py-3">Actor</th>
                    <th className="px-5 py-3">Identity</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-800/70">
                  {data.items.map((ev) => (
                    <tr key={ev.id} className="hover:bg-slate-800/30">
                      <td className="px-5 py-3 text-slate-400">
                        {new Date(ev.createdAt).toLocaleString()}
                      </td>
                      <td className="px-5 py-3">
                        <div className="flex items-center gap-1.5">
                          <Badge>{ev.fromState || 'NEW'}</Badge>
                          <span className="text-slate-500">→</span>
                          <Badge variant={ev.toState === 'REVIEW_REQUIRED' ? 'warning' : 'success'}>
                            {ev.toState}
                          </Badge>
                        </div>
                      </td>
                      <td className="px-5 py-3 text-slate-200">{ev.triggerReason}</td>
                      <td className="px-5 py-3 text-slate-400">{ev.actorEmail || 'automated-engine'}</td>
                      <td className="px-5 py-3">
                        <Link to={`/identities/${ev.identityId}`} className="text-sky-400 hover:underline">
                          Inspect →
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

