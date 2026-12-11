import { NavLink, Outlet } from 'react-router-dom';
import {
  ShieldCheck,
  LayoutDashboard,
  Cloud,
  PlusCircle,
  FileClock,
  LogOut,
  Building2,
  Fingerprint,
  ShieldAlert,
  KeyRound,
  Activity,
  AlertTriangle,
  Gauge,
  GitBranch,
  ScrollText,
  Wrench,
  CheckSquare,
  FileBarChart2,
  Settings,
} from 'lucide-react';
import { useAuth } from '@/context/AuthContext';
import { Badge, Button } from '@/components/ui/primitives';

const navItems = [
  { to: '/', label: 'Dashboard', icon: LayoutDashboard, end: true },
  { to: '/identities', label: 'NHI Inventory', icon: Fingerprint, end: false },
  { to: '/findings', label: 'Risk Findings', icon: AlertTriangle, end: true },
  { to: '/risk', label: 'Risk Assessments', icon: Gauge, end: true },
  { to: '/permissions', label: 'Permission Analysis', icon: ShieldAlert, end: true },
  { to: '/credentials', label: 'Credential Analysis', icon: KeyRound, end: true },
  { to: '/activity', label: 'Activity Monitoring', icon: Activity, end: true },
  { to: '/lifecycle', label: 'Lifecycle Management', icon: GitBranch, end: true },
  { to: '/policies', label: 'Policy Management', icon: ScrollText, end: true },
  { to: '/remediations', label: 'Remediation Center', icon: Wrench, end: true },
  { to: '/approvals', label: 'Approval Queue', icon: CheckSquare, end: true },
  { to: '/accounts', label: 'Cloud Accounts', icon: Cloud, end: true },
  { to: '/accounts/new', label: 'Add Cloud Account', icon: PlusCircle, end: true, roles: ['ADMIN'] },
  { to: '/audit', label: 'Audit Trail', icon: FileClock, end: true },
  { to: '/reports', label: 'Reports', icon: FileBarChart2, end: true },
  { to: '/settings', label: 'Settings', icon: Settings, end: true },
];

export function AppLayout() {
  const { user, logout } = useAuth();

  return (
    <div className="flex min-h-screen bg-[#060b14] text-slate-100">
      <aside className="hidden w-64 shrink-0 border-r border-slate-800/80 bg-[#0a111f] md:flex md:flex-col">
        <div className="flex h-16 items-center gap-2.5 border-b border-slate-800/80 px-5">
          <div className="flex h-9 w-9 items-center justify-center rounded-lg bg-sky-500/15 text-sky-400 ring-1 ring-sky-500/30">
            <ShieldCheck className="h-5 w-5" />
          </div>
          <div>
            <div className="text-sm font-semibold tracking-tight text-white">NHI Sentinel</div>
            <div className="text-[11px] text-slate-400">Identity Governance</div>
          </div>
        </div>

        <nav className="flex-1 space-y-1 p-3">
          <div className="px-3 pb-1.5 pt-2 text-[11px] font-semibold uppercase tracking-wider text-slate-500">
            Governance Core
          </div>
          {navItems
            .filter((item) => !item.roles || (user && item.roles.includes(user.role)))
            .map((item) => (
              <NavLink
                key={item.to}
                to={item.to}
                end={item.end}
                className={({ isActive }) =>
                  `flex items-center gap-2.5 rounded-lg px-3 py-2 text-sm font-medium transition-colors ${
                    isActive
                      ? 'bg-sky-500/15 text-sky-300 ring-1 ring-sky-500/30'
                      : 'text-slate-400 hover:bg-slate-800/60 hover:text-slate-200'
                  }`
                }
              >
                <item.icon className="h-4 w-4" />
                {item.label}
              </NavLink>
            ))}

        </nav>

        <div className="border-t border-slate-800/80 p-4">
          <div className="flex items-center gap-2 text-xs text-slate-400">
            <Building2 className="h-3.5 w-3.5 text-teal-400" />
            <span className="truncate font-medium text-slate-200">{user?.organizationName}</span>
          </div>
          <div className="mt-2 flex items-center justify-between">
            <span className="truncate text-xs text-slate-400">{user?.email}</span>
            <Badge variant="info">{user?.role}</Badge>
          </div>
        </div>
      </aside>

      <div className="flex flex-1 flex-col">
        <header className="flex h-16 items-center justify-between border-b border-slate-800/80 bg-[#0a111f]/80 px-6 backdrop-blur">
          <div className="flex items-center gap-3 md:hidden">
            <ShieldCheck className="h-5 w-5 text-sky-400" />
            <span className="font-semibold text-white">NHI Sentinel</span>
          </div>
          <div className="hidden text-xs text-slate-400 md:block">
            Tenant Isolation Active · <span className="text-slate-200">{user?.organizationName}</span>
          </div>
          <div className="flex items-center gap-3">
            <span className="hidden text-xs text-slate-300 sm:inline">{user?.fullName}</span>
            <Button variant="ghost" onClick={logout} className="px-2.5 py-1.5 text-xs">
              <LogOut className="h-3.5 w-3.5" />
              Sign out
            </Button>
          </div>
        </header>

        <main className="flex-1 p-6">
          <Outlet />
        </main>
      </div>
    </div>
  );
}

