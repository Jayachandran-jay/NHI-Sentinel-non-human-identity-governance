import React, { useState } from 'react';
import { useNavigate, Link } from 'react-router-dom';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { ArrowLeft, AlertCircle, ShieldCheck } from 'lucide-react';
import { apiClient, ApiRequestError } from '@/api/client';
import { Button, Card, CardContent, CardHeader } from '@/components/ui/primitives';
import type { EnvironmentType } from '@/types/api';

export function AddCloudAccountPage() {
  const navigate = useNavigate();
  const queryClient = useQueryClient();

  const [accountIdentifier, setAccountIdentifier] = useState('');
  const [displayName, setDisplayName] = useState('');
  const [environment, setEnvironment] = useState<EnvironmentType>('PRODUCTION');
  const [roleArn, setRoleArn] = useState('');
  const [externalId, setExternalId] = useState('');
  const [region, setRegion] = useState('us-east-1');
  const [error, setError] = useState<string | null>(null);

  const mutation = useMutation({
    mutationFn: () =>
      apiClient.createAccount({
        provider: 'AWS',
        accountIdentifier,
        displayName,
        environment,
        roleArn,
        externalId,
        region,
      }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['cloud-accounts'] });
      queryClient.invalidateQueries({ queryKey: ['dashboard-summary'] });
      navigate('/accounts');
    },
    onError: (err) => {
      if (err instanceof ApiRequestError) {
        if (err.validationErrors) {
          const first = Object.values(err.validationErrors)[0];
          setError(first || err.message);
        } else {
          setError(err.message);
        }
      } else {
        setError('Failed to register cloud account');
      }
    },
  });

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    mutation.mutate();
  };

  return (
    <div className="mx-auto max-w-2xl space-y-6">
      <div className="flex items-center gap-3">
        <Link to="/accounts" className="text-slate-400 hover:text-white">
          <ArrowLeft className="h-5 w-5" />
        </Link>
        <div>
          <h1 className="text-xl font-semibold text-white">Connect AWS Account</h1>
          <p className="text-sm text-slate-400">
            Configure least-privilege cross-account STS role assumption. No long-lived AWS keys required.
          </p>
        </div>
      </div>

      <Card>
        <CardHeader>
          <div className="flex items-center gap-2 text-sm font-semibold text-white">
            <ShieldCheck className="h-4 w-4 text-teal-400" />
            AWS Cross-Account Role Configuration
          </div>
        </CardHeader>
        <CardContent>
          {error && (
            <div
              role="alert"
              className="mb-4 flex items-start gap-2 rounded-lg border border-rose-800/80 bg-rose-950/60 p-3 text-xs text-rose-200"
            >
              <AlertCircle className="mt-0.5 h-4 w-4 shrink-0 text-rose-400" />
              <span>{error}</span>
            </div>
          )}

          <form onSubmit={handleSubmit} className="space-y-4">
            <div className="grid gap-4 sm:grid-cols-2">
              <div>
                <label htmlFor="accountIdentifier" className="block text-xs font-medium text-slate-300">
                  AWS Account ID (12 digits)
                </label>
                <input
                  id="accountIdentifier"
                  type="text"
                  required
                  pattern="\d{12}"
                  value={accountIdentifier}
                  onChange={(e) => setAccountIdentifier(e.target.value)}
                  placeholder="123456789012"
                  className="mt-1.5 w-full rounded-lg border border-slate-700 bg-slate-950 px-3 py-2 font-mono text-sm text-white placeholder-slate-500 focus:border-sky-500 focus:outline-none"
                />
              </div>

              <div>
                <label htmlFor="displayName" className="block text-xs font-medium text-slate-300">
                  Display Name
                </label>
                <input
                  id="displayName"
                  type="text"
                  required
                  value={displayName}
                  onChange={(e) => setDisplayName(e.target.value)}
                  placeholder="Production Core AWS"
                  className="mt-1.5 w-full rounded-lg border border-slate-700 bg-slate-950 px-3 py-2 text-sm text-white placeholder-slate-500 focus:border-sky-500 focus:outline-none"
                />
              </div>
            </div>

            <div className="grid gap-4 sm:grid-cols-2">
              <div>
                <label htmlFor="environment" className="block text-xs font-medium text-slate-300">
                  Environment
                </label>
                <select
                  id="environment"
                  value={environment}
                  onChange={(e) => setEnvironment(e.target.value as EnvironmentType)}
                  className="mt-1.5 w-full rounded-lg border border-slate-700 bg-slate-950 px-3 py-2 text-sm text-white focus:border-sky-500 focus:outline-none"
                >
                  <option value="PRODUCTION">PRODUCTION</option>
                  <option value="STAGING">STAGING</option>
                  <option value="DEVELOPMENT">DEVELOPMENT</option>
                  <option value="SANDBOX">SANDBOX</option>
                </select>
              </div>

              <div>
                <label htmlFor="region" className="block text-xs font-medium text-slate-300">
                  AWS Region
                </label>
                <input
                  id="region"
                  type="text"
                  required
                  value={region}
                  onChange={(e) => setRegion(e.target.value)}
                  placeholder="us-east-1"
                  className="mt-1.5 w-full rounded-lg border border-slate-700 bg-slate-950 px-3 py-2 text-sm text-white focus:border-sky-500 focus:outline-none"
                />
              </div>
            </div>

            <div>
              <label htmlFor="roleArn" className="block text-xs font-medium text-slate-300">
                IAM Role ARN
              </label>
              <input
                id="roleArn"
                type="text"
                required
                value={roleArn}
                onChange={(e) => setRoleArn(e.target.value)}
                placeholder="arn:aws:iam::123456789012:role/NHISentinelReadOnlyRole"
                className="mt-1.5 w-full rounded-lg border border-slate-700 bg-slate-950 px-3 py-2 font-mono text-sm text-white placeholder-slate-500 focus:border-sky-500 focus:outline-none"
              />
            </div>

            <div>
              <label htmlFor="externalId" className="block text-xs font-medium text-slate-300">
                STS External ID (min 8 characters)
              </label>
              <input
                id="externalId"
                type="text"
                required
                minLength={8}
                value={externalId}
                onChange={(e) => setExternalId(e.target.value)}
                placeholder="nhi-sentinel-ext-9f8e7d6c"
                className="mt-1.5 w-full rounded-lg border border-slate-700 bg-slate-950 px-3 py-2 font-mono text-sm text-white placeholder-slate-500 focus:border-sky-500 focus:outline-none"
              />
            </div>

            <div className="flex justify-end gap-3 pt-2">
              <Link to="/accounts">
                <Button type="button" variant="secondary">
                  Cancel
                </Button>
              </Link>
              <Button type="submit" disabled={mutation.isPending}>
                {mutation.isPending ? 'Registering...' : 'Register AWS Account'}
              </Button>
            </div>
          </form>
        </CardContent>
      </Card>
    </div>
  );
}

