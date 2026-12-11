import { useQuery } from '@tanstack/react-query';
import { FileBarChart2, Download } from 'lucide-react';
import { apiClient } from '@/api/client';
import { Button, Card, CardContent, CardHeader } from '@/components/ui/primitives';

export function ReportsPage() {
  const { data, isLoading } = useQuery({
    queryKey: ['dashboard-summary'],
    queryFn: apiClient.getDashboardSummary,
  });

  const downloadJsonReport = () => {
    if (!data) return;
    const blob = new Blob([JSON.stringify(data, null, 2)], { type: 'application/json' });
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = `nhi-sentinel-governance-report-${new Date().toISOString().slice(0, 10)}.json`;
    link.click();
    URL.revokeObjectURL(url);
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-xl font-semibold text-white">Governance Reports</h1>
          <p className="text-sm text-slate-400">
            Export real-time posture, risk distribution, and audit evidence snapshots.
          </p>
        </div>
        <Button onClick={downloadJsonReport} disabled={!data}>
          <Download className="h-4 w-4" />
          Export Executive JSON Report
        </Button>
      </div>

      <Card>
        <CardHeader className="flex items-center gap-2">
          <FileBarChart2 className="h-4 w-4 text-sky-400" />
          <h2 className="text-sm font-semibold text-white">Executive Posture Snapshot</h2>
        </CardHeader>
        <CardContent>
          {isLoading || !data ? (
            <div className="text-sm text-slate-400">Generating live report...</div>
          ) : (
            <div className="grid gap-4 sm:grid-cols-3 text-xs">
              <div className="rounded-lg bg-slate-950 p-4">
                <div className="text-slate-400">Connected Cloud Accounts</div>
                <div className="mt-1 text-xl font-bold text-white">{data.connectedAccounts}</div>
              </div>
              <div className="rounded-lg bg-slate-950 p-4">
                <div className="text-slate-400">Discovered Identities</div>
                <div className="mt-1 text-xl font-bold text-white">{data.discoveredIdentities}</div>
              </div>
              <div className="rounded-lg bg-slate-950 p-4">
                <div className="text-slate-400">High-Risk Identities</div>
                <div className="mt-1 text-xl font-bold text-rose-400">{data.highRiskIdentities}</div>
              </div>
              <div className="rounded-lg bg-slate-950 p-4">
                <div className="text-slate-400">Open Critical Findings</div>
                <div className="mt-1 text-xl font-bold text-rose-400">{data.criticalFindings}</div>
              </div>
              <div className="rounded-lg bg-slate-950 p-4">
                <div className="text-slate-400">Unowned Identities</div>
                <div className="mt-1 text-xl font-bold text-amber-400">{data.unownedIdentities}</div>
              </div>
              <div className="rounded-lg bg-slate-950 p-4">
                <div className="text-slate-400">Pending Remediation Approvals</div>
                <div className="mt-1 text-xl font-bold text-sky-400">{data.pendingApprovals}</div>
              </div>
            </div>
          )}
        </CardContent>
      </Card>
    </div>
  );
}

