import React from 'react';
import { clsx, type ClassValue } from 'clsx';
import { twMerge } from 'tailwind-merge';

export function cn(...inputs: ClassValue[]) {
  return twMerge(clsx(inputs));
}

export function Card({ className, children }: { className?: string; children: React.ReactNode }) {
  return (
    <div className={cn('rounded-xl border border-slate-800/80 bg-slate-900/75 shadow-sm', className)}>
      {children}
    </div>
  );
}

export function CardHeader({ className, children }: { className?: string; children: React.ReactNode }) {
  return <div className={cn('border-b border-slate-800/80 px-5 py-4', className)}>{children}</div>;
}

export function CardContent({ className, children }: { className?: string; children: React.ReactNode }) {
  return <div className={cn('p-5', className)}>{children}</div>;
}

type BadgeVariant = 'default' | 'success' | 'warning' | 'danger' | 'info';

const badgeStyles: Record<BadgeVariant, string> = {
  default: 'bg-slate-800 text-slate-300 border-slate-700',
  success: 'bg-emerald-950/70 text-emerald-300 border-emerald-800/80',
  warning: 'bg-amber-950/70 text-amber-300 border-amber-800/80',
  danger: 'bg-rose-950/70 text-rose-300 border-rose-800/80',
  info: 'bg-sky-950/70 text-sky-300 border-sky-800/80',
};

export function Badge({
  variant = 'default',
  className,
  children,
}: {
  variant?: BadgeVariant;
  className?: string;
  children: React.ReactNode;
}) {
  return (
    <span
      className={cn(
        'inline-flex items-center rounded-md border px-2 py-0.5 text-xs font-medium tracking-wide',
        badgeStyles[variant],
        className
      )}
    >
      {children}
    </span>
  );
}

export function Button({
  variant = 'primary',
  className,
  ...props
}: React.ButtonHTMLAttributes<HTMLButtonElement> & {
  variant?: 'primary' | 'secondary' | 'ghost';
}) {
  const variants = {
    primary: 'bg-sky-600 text-white hover:bg-sky-500 disabled:bg-sky-800/50 disabled:text-slate-400',
    secondary: 'border border-slate-700 bg-slate-800/90 text-slate-200 hover:bg-slate-700 disabled:opacity-50',
    ghost: 'text-slate-300 hover:bg-slate-800 hover:text-white disabled:opacity-50',
  };
  return (
    <button
      className={cn(
        'inline-flex items-center justify-center gap-2 rounded-lg px-4 py-2 text-sm font-medium transition-colors cursor-pointer disabled:cursor-not-allowed',
        variants[variant],
        className
      )}
      {...props}
    />
  );
}

