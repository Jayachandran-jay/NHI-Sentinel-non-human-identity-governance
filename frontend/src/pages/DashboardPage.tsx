import { useQuery } from '@tanstack/react-query';
import { Link } from 'react-router-dom';
import {
  Cloud,
  CheckCircle2,
  AlertTriangle,
  ShieldAlert,
  KeyRound,
  UserX,
  Clock,
  FileCheck2,
  PlusCircle,
} from 'lucide-react';
import { BarChart, Bar, XAxis, YAxis, Tooltip, ResponsiveContainer, Cell } from 'recharts';
import { apiClient } from '@/api/client';
import { Badge, Button, Card, CardContent, CardHeader } from '@/components/ui/primitives';
import { useAuth } from '@/context/AuthContext';

export function DashboardPage() {
  const { user } = useAuth();
  const { data, isLoading, isError, error } = useQuery({
    queryKey: ['dashboard-summary'],
    queryFn: apiClient.getDashboardSummary,
  });

  if (isLoading) {
    return (
      <div className="space-y-4">
        <div className="h-8 w-64 animate-pulse rounded bg-slate-800" />
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
          {Array.from({ length: 8 }).map((_, idx) => (
            <div key={idx} className="h-28 animate-pulse rounded-xl bg-slate-900" />
          ))}
        </div>
      </div>
    );
  }

  if (isError || !data) {
    return (
      <Card>
        <CardContent className="flex items-center gap-3 text-sm text-rose-300">
          <AlertTriangle className="h-5 w-5 text-rose-400" />
          <span>Failed to load dashboard summary: {error instanceof Error ? error.message : 'Unknown error'}</span>
        </CardContent>
      </Card>
    );
  }

  const kpis = [
    { label: 'AWS Accounts Connected', value: data.connectedAccounts, sub: `${data.totalCloudAccounts} total registered`, icon: Cloud, tone: 'text-sky-400' },
    { label: 'Pending Validation', value: data.pendingValidationAccounts, sub: `${data.failedValidationAccounts} failed`, icon: Clock, tone: 'text-amber-400' },
    { label: 'Discovered Identities', value: data.discoveredIdentities, sub: `${data.totalScans} scans run`, icon: CheckCircle2, tone: 'text-teal-400' },
    { label: 'High-Risk Identities', value: data.highRiskIdentities, sub: 'HIGH or CRITICAL severity', icon: ShieldAlert, tone: 'text-rose-400' },
    { label: 'Critical Findings', value: data.criticalFindings, sub: 'Open critical severity', icon: AlertTriangle, tone: 'text-rose-400' },
    { label: 'Unowned Identities', value: data.unownedIdentities, sub: 'Missing verified owner', icon: UserX, tone: 'text-amber-400' },
    { label: 'Credentials For Review', value: data.credentialsRequiringReview, sub: 'Rotation overdue', icon: KeyRound, tone: 'text-sky-400' },
    { label: 'Pending Approvals', value: data.pendingApprovals, sub: `${data.overdueLifecycleReviews} overdue reviews`, icon: FileCheck2, tone: 'text-teal-400' },
  ];

  const riskColors: Record<string, string> = {
    CRITICAL: '#f43f5e',
    HIGH: '#f97316',
    MEDIUM: '#f59e0b',
    LOW: '#10b981',
  };

  const riskChartData = Object.entries(data.riskDistribution || {}).map(([name, count]) => ({
    name,
    count,
    color: riskColors[name] || '#38bdf8',
  }));

  const typeChartData = Object.entries(data.identityTypeDistribution || {}).map(([name, count]) => ({
    name,
    count,
  }));

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-xl font-semibold text-white">Governance Overview</h1>
          <p className="text-sm text-slate-400">
            Live posture metrics for <span className="text-slate-200">{user?.organizationName}</span>
          </p>
        </div>
        {user?.role === 'ADMIN' && (
          <Link to="/accounts/new">
            <Button>
              <PlusCircle className="h-4 w-4" />
              Connect AWS Account
            </Button>
          </Link>
        )}
      </div>

      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        {kpis.map((kpi) => (
          <Card key={kpi.label}>
            <CardContent className="flex items-start justify-between">
              <div>
                <div className="text-xs font-medium text-slate-400">{kpi.label}</div>
                <div className="mt-2 text-2xl font-bold text-white">{kpi.value}</div>
                <div className="mt-1 text-xs text-slate-500">{kpi.sub}</div>
              </div>
              <kpi.icon className={`h-5 w-5 ${kpi.tone}`} />
            </CardContent>
          </Card>
        ))}
      </div>

      <div className="grid gap-6 lg:grid-cols-2">
        <Card>
          <CardHeader>
            <h2 className="text-sm font-semibold text-white">Identity Risk Distribution</h2>
          </CardHeader>
          <CardContent className="h-64">
            {data.discoveredIdentities === 0 ? (
              <div className="flex h-full flex-col items-center justify-center text-center text-sm text-slate-400">
                <ShieldAlert className="mb-2 h-8 w-8 text-slate-600" />
                <p>No identities assessed yet.</p>
              </div>
            ) : (
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={riskChartData}>
                  <XAxis dataKey="name" stroke="#94a3b8" fontSize={12} />
                  <YAxis stroke="#94a3b8" fontSize={12} allowDecimals={false} />
                  <Tooltip
                    contentStyle={{
                      backgroundColor: '#0f172a',
                      borderColor: '#334155',
                      color: '#f8fafc',
                      fontSize: '12px',
                    }}
                  />
                  <Bar dataKey="count" radius={[6, 6, 0, 0]}>
                    {riskChartData.map((entry) => (
                      <Cell key={entry.name} fill={entry.color} />
                    ))}
                  </Bar>
                </BarChart>
              </ResponsiveContainer>
            )}
          </CardContent>
        </Card>

        <Card>
          <CardHeader>
            <h2 className="text-sm font-semibold text-white">Identity Type Distribution</h2>
          </CardHeader>
          <CardContent className="h-64">
            {typeChartData.length === 0 ? (
              <div className="flex h-full flex-col items-center justify-center text-center text-sm text-slate-400">
                <Cloud className="mb-2 h-8 w-8 text-slate-600" />
                <p>No identity types discovered yet.</p>
              </div>
            ) : (
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={typeChartData}>
                  <XAxis dataKey="name" stroke="#94a3b8" fontSize={11} />
                  <YAxis stroke="#94a3b8" fontSize={12} allowDecimals={false} />
                  <Tooltip
                    contentStyle={{
                      backgroundColor: '#0f172a',
                      borderColor: '#334155',
                      color: '#f8fafc',
                      fontSize: '12px',
                    }}
                  />
                  <Bar dataKey="count" fill="#38bdf8" radius={[6, 6, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            )}
          </CardContent>
        </Card>
      </div>

      <div className="grid gap-6 lg:grid-cols-2">
        <Card>
          <CardHeader className="flex items-center justify-between">
            <h2 className="text-sm font-semibold text-white">Recent Security Findings</h2>
            <Link to="/findings" className="text-xs text-sky-400 hover:underline">
              View all findings
            </Link>
          </CardHeader>
          <CardContent>
            {data.recentFindings.length === 0 ? (
              <div className="py-10 text-center text-sm text-slate-400">No security findings generated yet.</div>
            ) : (
              <div className="space-y-2.5">
                {data.recentFindings.map((f) => (
                  <div
                    key={f.id}
                    className="flex items-center justify-between rounded-lg border border-slate-800/70 bg-slate-950/60 px-3.5 py-2.5 text-xs"
                  >
                    <div className="min-w-0 pr-3">
                      <div className="truncate font-medium text-slate-200">{f.title}</div>
                      <div className="truncate text-slate-500">{f.findingKey}</div>
                    </div>
                    <Badge variant={f.severity === 'CRITICAL' || f.severity === 'HIGH' ? 'danger' : 'warning'}>
                      {f.severity}
                    </Badge>
                  </div>
                ))}
              </div>
            )}
          </CardContent>
        </Card>

        <Card>
          <CardHeader className="flex items-center justify-between">
            <h2 className="text-sm font-semibold text-white">Recent Audit Activity</h2>
            <Link to="/audit" className="text-xs text-sky-400 hover:underline">
              View full trail
            </Link>
          </CardHeader>
          <CardContent>
            {data.recentAuditEvents.length === 0 ? (
              <div className="py-10 text-center text-sm text-slate-400">No audit events recorded yet.</div>
            ) : (
              <div className="space-y-2.5">
                {data.recentAuditEvents.map((event) => (
                  <div
                    key={event.id}
                    className="flex items-center justify-between rounded-lg border border-slate-800/70 bg-slate-950/60 px-3.5 py-2.5 text-xs"
                  >
                    <div>
                      <div className="font-medium text-slate-200">{event.action}</div>
                      <div className="text-slate-500">
                        {event.actorEmail || 'system'} · {event.targetType}
                      </div>
                    </div>
                    <Badge variant={event.outcome === 'SUCCESS' ? 'success' : 'danger'}>
                      {event.outcome}
                    </Badge>
                  </div>
                ))}
              </div>
            )}
          </CardContent>
        </Card>
      </div>
    </div>
  );
}
