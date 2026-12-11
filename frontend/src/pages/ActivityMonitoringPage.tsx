import { useQuery } from '@tanstack/react-query';
import { Link } from 'react-router-dom';
import { Activity } from 'lucide-react';
import { apiClient } from '@/api/client';
import { Badge, Card, CardContent, CardHeader } from '@/components/ui/primitives';

export function ActivityMonitoringPage() {
  const { data, isLoading, isError, error } = useQuery({
    queryKey: ['all-activity'],
    queryFn: () => apiClient.listAllActivity(0, 50),
  });

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-xl font-semibold text-white">Activity Monitoring</h1>
        <p className="text-sm text-slate-400">
          Analyzes last-used telemetry and inactivity candidates. Missing telemetry is explicitly marked as Insufficient Evidence.
        </p>
      </div>

      <Card>
        <CardHeader className="flex items-center gap-2">
          <Activity className="h-4 w-4 text-sky-400" />
          <h2 className="text-sm font-semibold text-white">Identity Activity Telemetry</h2>
        </CardHeader>
        <CardContent className="p-0">
          {isLoading ? (
            <div className="p-6 text-sm text-slate-400">Loading activity telemetry...</div>
          ) : isError ? (
            <div className="p-6 text-sm text-rose-300">
              Error: {error instanceof Error ? error.message : 'Failed to load activity'}
            </div>
          ) : !data || data.items.length === 0 ? (
            <div className="p-10 text-center text-sm text-slate-400">
              No activity telemetry analyzed yet.
            </div>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-left text-xs">
                <thead className="border-b border-slate-800/80 bg-slate-950/60 uppercase text-slate-400">
                  <tr>
                    <th className="px-5 py-3">Telemetry Status</th>
                    <th className="px-5 py-3">Source</th>
                    <th className="px-5 py-3">Last Activity</th>
                    <th className="px-5 py-3">Days Inactive</th>
                    <th className="px-5 py-3">Identity</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-800/70">
                  {data.items.map((act) => (
                    <tr key={act.id} className="hover:bg-slate-800/30">
                      <td className="px-5 py-3">
                        <Badge
                          variant={
                            act.telemetryStatus === 'ACTIVE'
                              ? 'success'
                              : act.telemetryStatus === 'INACTIVE_CANDIDATE'
                              ? 'warning'
                              : 'info'
                          }
                        >
                          {act.telemetryStatus}
                        </Badge>
                      </td>
                      <td className="px-5 py-3 text-slate-300">{act.telemetrySource}</td>
                      <td className="px-5 py-3 text-slate-400">
                        {act.lastActivityAt ? new Date(act.lastActivityAt).toLocaleString() : 'Unavailable'}
                      </td>
                      <td className="px-5 py-3 text-slate-300">
                        {act.daysSinceLastActivity !== null ? `${act.daysSinceLastActivity}d` : '—'}
                      </td>
                      <td className="px-5 py-3">
                        <Link to={`/identities/${act.identityId}`} className="text-sky-400 hover:underline">
                          View Identity →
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

