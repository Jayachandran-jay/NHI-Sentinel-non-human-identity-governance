import { useQuery } from '@tanstack/react-query';
import { Link } from 'react-router-dom';
import { ShieldAlert } from 'lucide-react';
import { apiClient } from '@/api/client';
import { Badge, Card, CardContent, CardHeader } from '@/components/ui/primitives';

export function PermissionAnalysisPage() {
  const { data, isLoading, isError, error } = useQuery({
    queryKey: ['all-permissions'],
    queryFn: () => apiClient.listAllPermissions(0, 50),
  });

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-xl font-semibold text-white">Permission Analysis</h1>
        <p className="text-sm text-slate-400">
          Evaluates wildcard actions, administrative privileges, IAM modification rights, broad trust policies, and effective permission completeness.
        </p>
      </div>

      <Card>
        <CardHeader className="flex items-center gap-2">
          <ShieldAlert className="h-4 w-4 text-sky-400" />
          <h2 className="text-sm font-semibold text-white">Analyzed Identity Policies</h2>
        </CardHeader>
        <CardContent className="p-0">
          {isLoading ? (
            <div className="p-6 text-sm text-slate-400">Loading permission analysis...</div>
          ) : isError ? (
            <div className="p-6 text-sm text-rose-300">
              Error: {error instanceof Error ? error.message : 'Failed to load permissions'}
            </div>
          ) : !data || data.items.length === 0 ? (
            <div className="p-10 text-center text-sm text-slate-400">
              No permission records analyzed yet. Run a discovery scan on a connected cloud account.
            </div>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-left text-xs">
                <thead className="border-b border-slate-800/80 bg-slate-950/60 uppercase text-slate-400">
                  <tr>
                    <th className="px-5 py-3">Policy</th>
                    <th className="px-5 py-3">Type</th>
                    <th className="px-5 py-3">Risk Signals</th>
                    <th className="px-5 py-3">Effective Scope</th>
                    <th className="px-5 py-3">Identity</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-800/70">
                  {data.items.map((perm) => (
                    <tr key={perm.id} className="hover:bg-slate-800/30">
                      <td className="px-5 py-3">
                        <div className="font-mono font-medium text-white">{perm.policyName}</div>
                        {perm.analysisNotes && (
                          <div className="mt-0.5 text-[11px] text-slate-400">{perm.analysisNotes}</div>
                        )}
                      </td>
                      <td className="px-5 py-3">
                        <Badge variant="info">{perm.policyType}</Badge>
                      </td>
                      <td className="px-5 py-3">
                        <div className="flex flex-wrap gap-1.5">
                          {perm.isAdministrative && <Badge variant="danger">ADMIN</Badge>}
                          {perm.hasWildcardAction && <Badge variant="warning">WILDCARD ACTION</Badge>}
                          {perm.hasWildcardResource && <Badge variant="warning">WILDCARD RESOURCE</Badge>}
                          {perm.hasIamModification && <Badge variant="warning">IAM MOD</Badge>}
                          {perm.broadTrustPolicy && <Badge variant="danger">BROAD TRUST</Badge>}
                          {!perm.isAdministrative &&
                            !perm.hasWildcardAction &&
                            !perm.hasWildcardResource &&
                            !perm.hasIamModification &&
                            !perm.broadTrustPolicy && <Badge variant="success">SCOPED</Badge>}
                        </div>
                      </td>
                      <td className="px-5 py-3">
                        <Badge variant={perm.effectivePermissionsComplete ? 'success' : 'warning'}>
                          {perm.effectivePermissionsComplete ? 'COMPLETE' : 'INCOMPLETE'}
                        </Badge>
                      </td>
                      <td className="px-5 py-3">
                        <Link to={`/identities/${perm.identityId}`} className="text-sky-400 hover:underline">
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

