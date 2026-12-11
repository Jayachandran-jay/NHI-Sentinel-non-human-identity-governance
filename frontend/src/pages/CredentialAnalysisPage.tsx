import { useQuery } from '@tanstack/react-query';
import { Link } from 'react-router-dom';
import { KeyRound } from 'lucide-react';
import { apiClient } from '@/api/client';
import { Badge, Card, CardContent, CardHeader } from '@/components/ui/primitives';

export function CredentialAnalysisPage() {
  const { data, isLoading, isError, error } = useQuery({
    queryKey: ['all-credentials'],
    queryFn: () => apiClient.listAllCredentials(0, 50),
  });

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-xl font-semibold text-white">Credential Analysis</h1>
        <p className="text-sm text-slate-400">
          Tracks access key age, rotation policy compliance (90-day threshold), and metadata anomalies. No secret values are ever stored.
        </p>
      </div>

      <Card>
        <CardHeader className="flex items-center gap-2">
          <KeyRound className="h-4 w-4 text-teal-400" />
          <h2 className="text-sm font-semibold text-white">Credential Metadata Inventory</h2>
        </CardHeader>
        <CardContent className="p-0">
          {isLoading ? (
            <div className="p-6 text-sm text-slate-400">Loading credential analysis...</div>
          ) : isError ? (
            <div className="p-6 text-sm text-rose-300">
              Error: {error instanceof Error ? error.message : 'Failed to load credentials'}
            </div>
          ) : !data || data.items.length === 0 ? (
            <div className="p-10 text-center text-sm text-slate-400">
              No credential metadata analyzed yet.
            </div>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-left text-xs">
                <thead className="border-b border-slate-800/80 bg-slate-950/60 uppercase text-slate-400">
                  <tr>
                    <th className="px-5 py-3">Credential ID</th>
                    <th className="px-5 py-3">Status</th>
                    <th className="px-5 py-3">Age (Days)</th>
                    <th className="px-5 py-3">Rotation Compliance</th>
                    <th className="px-5 py-3">Anomalies</th>
                    <th className="px-5 py-3">Identity</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-800/70">
                  {data.items.map((cred) => (
                    <tr key={cred.id} className="hover:bg-slate-800/30">
                      <td className="px-5 py-3 font-mono text-white">{cred.credentialIdentifier}</td>
                      <td className="px-5 py-3">
                        <Badge variant={cred.status === 'Active' ? 'success' : 'default'}>{cred.status}</Badge>
                      </td>
                      <td className="px-5 py-3 text-slate-300">{cred.ageDays}d</td>
                      <td className="px-5 py-3">
                        <Badge variant={cred.rotationCompliant ? 'success' : 'danger'}>
                          {cred.rotationCompliant ? 'COMPLIANT' : 'OVERDUE'}
                        </Badge>
                      </td>
                      <td className="px-5 py-3">
                        <div className="flex flex-wrap gap-1">
                          {cred.anomalies.length === 0 ? (
                            <span className="text-slate-500">None</span>
                          ) : (
                            cred.anomalies.map((a) => (
                              <Badge key={a} variant="warning">
                                {a}
                              </Badge>
                            ))
                          )}
                        </div>
                      </td>
                      <td className="px-5 py-3">
                        <Link to={`/identities/${cred.identityId}`} className="text-sky-400 hover:underline">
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

