import { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { useNavigate } from 'react-router-dom';
import { Search, Download, Fingerprint, ArrowUpDown } from 'lucide-react';
import { apiClient } from '@/api/client';
import { Badge, Button, Card, CardContent } from '@/components/ui/primitives';
import type { EnvironmentType, IdentityType, LifecycleState, NhiIdentity } from '@/types/api';

function exportToCsv(items: NhiIdentity[]) {
  const headers = [
    'Display Name',
    'Provider',
    'Identity Type',
    'Native Identity ID',
    'Environment',
    'Lifecycle State',
    'Present In Last Scan',
    'Last Observed',
  ];
  const rows = items.map((i) => [
    i.displayName,
    i.provider,
    i.identityType,
    i.nativeIdentityId,
    i.environment,
    i.lifecycleState,
    String(i.presentInLastScan),
    i.lastObservedAt,
  ]);
  const csv = [headers, ...rows]
    .map((r) => r.map((cell) => `"${String(cell).replace(/"/g, '""')}"`).join(','))
    .join('\n');
  const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
  const url = URL.createObjectURL(blob);
  const link = document.createElement('a');
  link.href = url;
  link.download = 'nhi-inventory.csv';
  link.click();
  URL.revokeObjectURL(url);
}

export function InventoryPage() {
  const navigate = useNavigate();
  const [search, setSearch] = useState('');
  const [provider, setProvider] = useState('');
  const [identityType, setIdentityType] = useState<IdentityType | ''>('');
  const [environment, setEnvironment] = useState<EnvironmentType | ''>('');
  const [lifecycleState, setLifecycleState] = useState<LifecycleState | ''>('');
  const [sortBy, setSortBy] = useState('lastObservedAt');
  const [sortDir, setSortDir] = useState<'asc' | 'desc'>('desc');
  const [page, setPage] = useState(0);

  const { data, isLoading, isError, error } = useQuery({
    queryKey: ['identities', search, provider, identityType, environment, lifecycleState, sortBy, sortDir, page],
    queryFn: () =>
      apiClient.listIdentities({
        search: search || undefined,
        provider: provider || undefined,
        identityType: identityType || undefined,
        environment: environment || undefined,
        lifecycleState: lifecycleState || undefined,
        sortBy,
        sortDir,
        page,
        size: 20,
      }),
  });

  const toggleSort = (field: string) => {
    if (sortBy === field) {
      setSortDir((prev) => (prev === 'asc' ? 'desc' : 'asc'));
    } else {
      setSortBy(field);
      setSortDir('asc');
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-xl font-semibold text-white">NHI Inventory</h1>
          <p className="text-sm text-slate-400">
            Normalized non-human identities discovered across connected cloud accounts.
          </p>
        </div>
        <Button
          variant="secondary"
          disabled={!data || data.items.length === 0}
          onClick={() => data && exportToCsv(data.items)}
        >
          <Download className="h-4 w-4" />
          Export CSV
        </Button>
      </div>

      <Card>
        <CardContent className="grid gap-3 md:grid-cols-5">
          <div className="relative md:col-span-2">
            <Search className="pointer-events-none absolute left-3 top-2.5 h-4 w-4 text-slate-500" />
            <input
              type="text"
              aria-label="Search identities"
              value={search}
              onChange={(e) => {
                setSearch(e.target.value);
                setPage(0);
              }}
              placeholder="Search by display name or native ARN/ID..."
              className="w-full rounded-lg border border-slate-700 bg-slate-950 py-2 pl-9 pr-3 text-sm text-white placeholder-slate-500 focus:border-sky-500 focus:outline-none"
            />
          </div>

          <select
            aria-label="Filter by provider"
            value={provider}
            onChange={(e) => {
              setProvider(e.target.value);
              setPage(0);
            }}
            className="rounded-lg border border-slate-700 bg-slate-950 px-3 py-2 text-sm text-white focus:border-sky-500 focus:outline-none"
          >
            <option value="">All Providers</option>
            <option value="AWS">AWS</option>
            <option value="AZURE">Azure</option>
            <option value="GCP">GCP</option>
          </select>

          <select
            aria-label="Filter by identity type"
            value={identityType}
            onChange={(e) => {
              setIdentityType(e.target.value as IdentityType | '');
              setPage(0);
            }}
            className="rounded-lg border border-slate-700 bg-slate-950 px-3 py-2 text-sm text-white focus:border-sky-500 focus:outline-none"
          >
            <option value="">All Types</option>
            <option value="IAM_USER">IAM User</option>
            <option value="IAM_ROLE">IAM Role</option>
            <option value="SERVICE_LINKED_ROLE">Service-Linked Role</option>
          </select>

          <select
            aria-label="Filter by environment"
            value={environment}
            onChange={(e) => {
              setEnvironment(e.target.value as EnvironmentType | '');
              setPage(0);
            }}
            className="rounded-lg border border-slate-700 bg-slate-950 px-3 py-2 text-sm text-white focus:border-sky-500 focus:outline-none"
          >
            <option value="">All Environments</option>
            <option value="PRODUCTION">PRODUCTION</option>
            <option value="STAGING">STAGING</option>
            <option value="DEVELOPMENT">DEVELOPMENT</option>
            <option value="SANDBOX">SANDBOX</option>
          </select>

          <select
            aria-label="Filter by lifecycle state"
            value={lifecycleState}
            onChange={(e) => {
              setLifecycleState(e.target.value as LifecycleState | '');
              setPage(0);
            }}
            className="rounded-lg border border-slate-700 bg-slate-950 px-3 py-2 text-sm text-white focus:border-sky-500 focus:outline-none md:col-span-2"
          >
            <option value="">All Lifecycle States</option>
            <option value="DISCOVERED">DISCOVERED</option>
            <option value="CLASSIFIED">CLASSIFIED</option>
            <option value="ACTIVE">ACTIVE</option>
            <option value="REVIEW_REQUIRED">REVIEW_REQUIRED</option>
            <option value="REMEDIATION_PENDING">REMEDIATION_PENDING</option>
            <option value="REMEDIATED">REMEDIATED</option>
            <option value="DECOMMISSIONED">DECOMMISSIONED</option>
          </select>
        </CardContent>
      </Card>

      <Card>
        <CardContent className="p-0">
          {isLoading ? (
            <div className="p-6 text-sm text-slate-400">Loading non-human identities...</div>
          ) : isError ? (
            <div className="p-6 text-sm text-rose-300">
              Error loading inventory: {error instanceof Error ? error.message : 'Unknown error'}
            </div>
          ) : !data || data.items.length === 0 ? (
            <div className="flex flex-col items-center justify-center py-14 text-center">
              <Fingerprint className="mb-3 h-10 w-10 text-slate-600" />
              <div className="text-sm font-medium text-slate-300">No identities found</div>
              <p className="mt-1 max-w-md text-xs text-slate-500">
                Run a discovery scan on a validated AWS account or adjust your filters.
              </p>
            </div>
          ) : (
            <>
              <div className="overflow-x-auto">
                <table className="w-full text-left text-sm">
                  <thead className="border-b border-slate-800/80 bg-slate-950/60 text-xs uppercase text-slate-400">
                    <tr>
                      <th className="px-5 py-3">
                        <button
                          type="button"
                          onClick={() => toggleSort('displayName')}
                          className="inline-flex items-center gap-1 cursor-pointer hover:text-white"
                        >
                          Identity <ArrowUpDown className="h-3 w-3" />
                        </button>
                      </th>
                      <th className="px-5 py-3">Type</th>
                      <th className="px-5 py-3">Environment</th>
                      <th className="px-5 py-3">Lifecycle</th>
                      <th className="px-5 py-3">Owner</th>
                      <th className="px-5 py-3">
                        <button
                          type="button"
                          onClick={() => toggleSort('lastObservedAt')}
                          className="inline-flex items-center gap-1 cursor-pointer hover:text-white"
                        >
                          Last Observed <ArrowUpDown className="h-3 w-3" />
                        </button>
                      </th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-800/70">
                    {data.items.map((identity) => (
                      <tr
                        key={identity.id}
                        onClick={() => navigate(`/identities/${identity.id}`)}
                        className="cursor-pointer hover:bg-slate-800/40"
                      >
                        <td className="px-5 py-4">
                          <div className="font-medium text-white">{identity.displayName}</div>
                          <div className="max-w-sm truncate font-mono text-xs text-slate-400">
                            {identity.nativeIdentityId}
                          </div>
                        </td>
                        <td className="px-5 py-4">
                          <Badge variant="info">{identity.identityType}</Badge>
                        </td>
                        <td className="px-5 py-4">
                          <Badge>{identity.environment}</Badge>
                        </td>
                        <td className="px-5 py-4">
                          <Badge variant={identity.presentInLastScan ? 'success' : 'warning'}>
                            {identity.lifecycleState}
                          </Badge>
                        </td>
                        <td className="px-5 py-4 text-xs text-slate-400">
                          {identity.ownerName || <span className="text-amber-400">Unassigned</span>}
                        </td>
                        <td className="px-5 py-4 text-xs text-slate-400">
                          {new Date(identity.lastObservedAt).toLocaleString()}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>

              <div className="flex items-center justify-between border-t border-slate-800/80 px-5 py-3 text-xs text-slate-400">
                <span>
                  Page {data.page + 1} of {Math.max(data.totalPages, 1)} · {data.totalElements} identities
                </span>
                <div className="flex gap-2">
                  <Button
                    variant="secondary"
                    disabled={page === 0}
                    onClick={() => setPage((p) => Math.max(p - 1, 0))}
                    className="px-3 py-1 text-xs"
                  >
                    Previous
                  </Button>
                  <Button
                    variant="secondary"
                    disabled={page + 1 >= data.totalPages}
                    onClick={() => setPage((p) => p + 1)}
                    className="px-3 py-1 text-xs"
                  >
                    Next
                  </Button>
                </div>
              </div>
            </>
          )}
        </CardContent>
      </Card>
    </div>
  );
}

