import { Settings, ShieldCheck } from 'lucide-react';
import { useAuth } from '@/context/AuthContext';
import { Badge, Card, CardContent, CardHeader } from '@/components/ui/primitives';

export function SettingsPage() {
  const { user } = useAuth();

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-xl font-semibold text-white">Organization &amp; Security Settings</h1>
        <p className="text-sm text-slate-400">
          Tenant isolation, RBAC posture, and operational guardrails.
        </p>
      </div>

      <Card>
        <CardHeader className="flex items-center gap-2">
          <Settings className="h-4 w-4 text-sky-400" />
          <h2 className="text-sm font-semibold text-white">Tenant &amp; Principal Context</h2>
        </CardHeader>
        <CardContent className="space-y-3 text-xs">
          <div className="flex justify-between border-b border-slate-800 pb-2">
            <span className="text-slate-400">Organization Name</span>
            <span className="font-medium text-white">{user?.organizationName}</span>
          </div>
          <div className="flex justify-between border-b border-slate-800 pb-2">
            <span className="text-slate-400">Organization ID</span>
            <span className="font-mono text-slate-300">{user?.organizationId}</span>
          </div>
          <div className="flex justify-between border-b border-slate-800 pb-2">
            <span className="text-slate-400">Authenticated Principal</span>
            <span className="text-slate-200">{user?.email}</span>
          </div>
          <div className="flex justify-between">
            <span className="text-slate-400">RBAC Role</span>
            <Badge variant="info">{user?.role}</Badge>
          </div>
        </CardContent>
      </Card>

      <Card>
        <CardHeader className="flex items-center gap-2">
          <ShieldCheck className="h-4 w-4 text-teal-400" />
          <h2 className="text-sm font-semibold text-white">Default Governance Guardrails</h2>
        </CardHeader>
        <CardContent className="space-y-2 text-xs text-slate-300">
          <div>• Default remediation operational mode: <Badge variant="info">OBSERVE</Badge></div>
          <div>• Credential rotation compliance threshold: <Badge>90 Days</Badge></div>
          <div>• Periodic identity review cadence: <Badge>90 Days</Badge></div>
          <div>• Secret persistence: <Badge variant="success">Disabled (Metadata Only)</Badge></div>
        </CardContent>
      </Card>
    </div>
  );
}

