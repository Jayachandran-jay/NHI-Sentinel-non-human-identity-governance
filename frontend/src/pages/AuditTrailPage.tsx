import { useQuery } from '@tanstack/react-query';
import { FileClock } from 'lucide-react';
import { apiClient } from '@/api/client';
import { Badge, Card, CardContent, CardHeader } from '@/components/ui/primitives';

export function AuditTrailPage() {
  const { data, isLoading, isError, error } = useQuery({
    queryKey: ['audit-events'],
    queryFn: () => apiClient.listAuditEvents(0, 50),
  });

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-xl font-semibold text-white">Audit Trail</h1>
        <p className="text-sm text-slate-400">
          Immutable tenant-isolated log of authentication, cloud onboarding, validation, and governance actions.
        </p>
      </div>

      <Card>
        <CardHeader className="flex items-center gap-2">
          <FileClock className="h-4 w-4 text-sky-400" />
          <h2 className="text-sm font-semibold text-white">Organization Audit Events</h2>
        </CardHeader>
        <CardContent className="p-0">
          {isLoading ? (
            <div className="p-6 text-sm text-slate-400">Loading audit events...</div>
          ) : isError ? (
            <div className="p-6 text-sm text-rose-300">
              Error loading audit events: {error instanceof Error ? error.message : 'Unknown error'}
            </div>
          ) : !data || data.items.length === 0 ? (
            <div className="p-10 text-center text-sm text-slate-400">No audit events recorded.</div>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-left text-sm">
                <thead className="border-b border-slate-800/80 bg-slate-950/60 text-xs uppercase text-slate-400">
                  <tr>
                    <th className="px-5 py-3">Timestamp</th>
                    <th className="px-5 py-3">Action</th>
                    <th className="px-5 py-3">Actor</th>
                    <th className="px-5 py-3">Target</th>
                    <th className="px-5 py-3">Outcome</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-800/70">
                  {data.items.map((event) => (
                    <tr key={event.id} className="hover:bg-slate-800/30">
                      <td className="px-5 py-3 text-xs text-slate-400">
                        {new Date(event.createdAt).toLocaleString()}
                      </td>
                      <td className="px-5 py-3 font-mono text-xs text-slate-200">{event.action}</td>
                      <td className="px-5 py-3 text-xs text-slate-300">{event.actorEmail || 'system'}</td>
                      <td className="px-5 py-3 text-xs text-slate-400">
                        {event.targetType} {event.targetId ? `(${event.targetId.slice(0, 8)}...)` : ''}
                      </td>
                      <td className="px-5 py-3">
                        <Badge variant={event.outcome === 'SUCCESS' ? 'success' : 'danger'}>
                          {event.outcome}
                        </Badge>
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

