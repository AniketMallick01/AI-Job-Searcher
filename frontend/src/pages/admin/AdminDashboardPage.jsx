import { useEffect, useState } from 'react';
import { Users, Briefcase, FileText, ShieldAlert, Cpu, Activity } from 'lucide-react';
import { ResponsiveContainer, BarChart, Bar, XAxis, YAxis, Tooltip, CartesianGrid } from 'recharts';
import api, { extractApiError } from '../../api/client';
import AlertBanner from '../../components/common/AlertBanner';

export default function AdminDashboardPage() {
  const [stats, setStats] = useState(null);
  const [error, setError] = useState('');

  useEffect(() => {
    api.get('/admin/analytics')
      .then((res) => setStats(res.data.data))
      .catch((err) => setError(extractApiError(err)));
  }, []);

  if (error) return <AlertBanner type="error" message={error} />;
  if (!stats) return <div className="py-12 text-center text-sm text-slate-500">Loading platform analytics...</div>;

  const cards = [
    { label: 'Total Users', value: stats.totalUsers, sub: `${stats.activeUsers} active • ${stats.adminsCount} admins`, icon: Users },
    { label: 'Job Listings', value: stats.activeJobs, sub: `${stats.totalJobs} total • ${stats.flaggedJobs} flagged`, icon: Briefcase },
    { label: 'Resumes & ATS', value: stats.totalAtsReports, sub: `${stats.totalResumes} resumes uploaded`, icon: FileText },
    { label: 'Open Job Reports', value: stats.openJobReports, sub: 'Awaiting moderation', icon: ShieldAlert },
    { label: 'AI Executions', value: stats.totalAiCalls, sub: `${stats.aiFallbackCalls} NLP fallback • ${stats.totalAiTokens} tokens`, icon: Cpu },
    { label: 'Applications Tracked', value: stats.totalApplications, sub: `${stats.totalCompanies} companies`, icon: Activity },
  ];

  const chartData = Object.entries(stats.applicationBreakdown || {}).map(([k, v]) => ({
    status: k.replace('_', ' '),
    count: v,
  }));

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold tracking-tight">Platform Administration Analytics</h1>
        <p className="text-sm text-slate-500">Monitor users, job inventory, AI usage, and moderation health</p>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
        {cards.map((c) => {
          const Icon = c.icon;
          return (
            <div key={c.label} className="card p-5 flex items-start justify-between">
              <div>
                <p className="text-xs font-medium text-slate-500">{c.label}</p>
                <p className="text-2xl font-bold mt-1">{c.value}</p>
                <p className="text-xs text-slate-500 mt-1">{c.sub}</p>
              </div>
              <div className="p-2.5 rounded-lg bg-indigo-50 text-indigo-600 dark:bg-indigo-950/50">
                <Icon className="w-5 h-5" />
              </div>
            </div>
          );
        })}
      </div>

      <div className="card p-6">
        <h2 className="font-semibold mb-4">Platform-Wide Application Pipeline Distribution</h2>
        <div className="h-64">
          <ResponsiveContainer width="100%" height="100%">
            <BarChart data={chartData}>
              <CartesianGrid strokeDasharray="3 3" strokeOpacity={0.15} />
              <XAxis dataKey="status" tick={{ fontSize: 11 }} />
              <YAxis allowDecimals={false} tick={{ fontSize: 11 }} />
              <Tooltip />
              <Bar dataKey="count" fill="#4f46e5" radius={[6, 6, 0, 0]} />
            </BarChart>
          </ResponsiveContainer>
        </div>
      </div>
    </div>
  );
}
