import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  Briefcase, Sparkles, Bookmark, Send, Calendar, ShieldCheck, ArrowRight, CheckCircle2
} from 'lucide-react';
import {
  ResponsiveContainer, BarChart, Bar, XAxis, YAxis, Tooltip, LineChart, Line, CartesianGrid
} from 'recharts';
import api, { extractApiError } from '../../api/client';
import ScoreRing from '../../components/common/ScoreRing';
import SourceBadge from '../../components/common/SourceBadge';
import AlertBanner from '../../components/common/AlertBanner';

export default function DashboardPage() {
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    api.get('/dashboard')
      .then((res) => setData(res.data.data))
      .catch((err) => setError(extractApiError(err)))
      .finally(() => setLoading(false));
  }, []);

  if (loading) {
    return <div className="py-12 text-center text-sm text-slate-500">Loading your career intelligence dashboard...</div>;
  }
  if (error) {
    return <AlertBanner type="error" message={error} />;
  }

  const pipelineData = Object.entries(data.pipelineCounts || {}).map(([status, count]) => ({
    status: status.replace('_', ' '),
    count,
  }));

  const stats = [
    { label: 'Recommended Jobs', value: data.totalRecommendedJobs, sub: `${data.highMatchJobsCount} strong matches (75%+)`, icon: Sparkles, color: 'text-indigo-600 bg-indigo-50 dark:bg-indigo-950/50' },
    { label: 'Saved Jobs', value: data.savedJobsCount, sub: 'Bookmarked opportunities', icon: Bookmark, color: 'text-sky-600 bg-sky-50 dark:bg-sky-950/50' },
    { label: 'Applied Jobs', value: data.appliedJobsCount, sub: `${data.upcomingInterviewsCount} upcoming interviews`, icon: Send, color: 'text-emerald-600 bg-emerald-50 dark:bg-emerald-950/50' },
    { label: 'Latest ATS Score', value: data.latestAtsScore != null ? `${data.latestAtsScore}/100` : 'N/A', sub: 'Estimated compatibility', icon: ShieldCheck, color: 'text-amber-600 bg-amber-50 dark:bg-amber-950/50' },
  ];

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold tracking-tight">Career Intelligence Dashboard</h1>
          <p className="text-sm text-slate-500 dark:text-slate-400">
            Track your job matches, resume ATS readiness, skill gaps, and active applications
          </p>
        </div>
        <div className="flex items-center gap-2">
          <Link to="/resumes" className="btn-secondary">Upload Resume</Link>
          <Link to="/ats" className="btn-primary">Run ATS Check</Link>
        </div>
      </div>

      {/* KPI Cards */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        {stats.map((s) => {
          const Icon = s.icon;
          return (
            <div key={s.label} className="card p-5 flex items-start justify-between">
              <div>
                <p className="text-xs font-medium text-slate-500 dark:text-slate-400">{s.label}</p>
                <p className="mt-1.5 text-2xl font-bold">{s.value}</p>
                <p className="mt-1 text-xs text-slate-500 dark:text-slate-400">{s.sub}</p>
              </div>
              <div className={`p-2.5 rounded-lg ${s.color}`}>
                <Icon className="w-5 h-5" />
              </div>
            </div>
          );
        })}
      </div>

      {/* Profile Completion + Top Skill Gaps */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        <div className="card p-5 flex flex-col justify-between">
          <div>
            <div className="flex items-center justify-between">
              <h2 className="font-semibold">Profile Completion</h2>
              <span className="text-sm font-bold text-indigo-600">{data.profileCompletionPct}%</span>
            </div>
            <div className="mt-3 h-2.5 rounded-full bg-slate-100 dark:bg-slate-800 overflow-hidden">
              <div
                className="h-full bg-indigo-600 rounded-full transition-all"
                style={{ width: `${data.profileCompletionPct}%` }}
              />
            </div>
            {data.missingProfileSections?.length > 0 ? (
              <div className="mt-4 space-y-1.5">
                <p className="text-xs font-medium text-slate-500">Recommended next updates:</p>
                {data.missingProfileSections.slice(0, 4).map((m) => (
                  <p key={m} className="text-xs text-slate-600 dark:text-slate-300 flex items-center gap-1.5">
                    <span className="w-1.5 h-1.5 rounded-full bg-amber-500" />
                    {m}
                  </p>
                ))}
              </div>
            ) : (
              <p className="mt-4 text-xs text-emerald-600 flex items-center gap-1.5">
                <CheckCircle2 className="w-4 h-4" /> Your profile is comprehensive and ready for matching.
              </p>
            )}
          </div>
          <Link to="/profile" className="mt-4 inline-flex items-center gap-1 text-sm font-medium text-indigo-600 hover:underline">
            Update profile <ArrowRight className="w-3.5 h-3.5" />
          </Link>
        </div>

        <div className="card p-5 lg:col-span-2">
          <div className="flex items-center justify-between mb-3">
            <h2 className="font-semibold">Application Pipeline</h2>
            <Link to="/applications" className="text-xs font-medium text-indigo-600 hover:underline">Manage tracker</Link>
          </div>
          <div className="h-52">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={pipelineData}>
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

      {/* Skill Gap & ATS Trend */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <div className="card p-5">
          <h2 className="font-semibold mb-1">In-Demand Skill Gaps</h2>
          <p className="text-xs text-slate-500 mb-4">Most frequently requested missing skills across recommended roles</p>
          {data.topSkillGaps?.length > 0 ? (
            <div className="h-52">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={data.topSkillGaps} layout="vertical">
                  <CartesianGrid strokeDasharray="3 3" strokeOpacity={0.15} />
                  <XAxis type="number" allowDecimals={false} tick={{ fontSize: 11 }} />
                  <YAxis dataKey="skill" type="category" width={110} tick={{ fontSize: 11 }} />
                  <Tooltip />
                  <Bar dataKey="demandCount" fill="#f59e0b" radius={[0, 6, 6, 0]} />
                </BarChart>
              </ResponsiveContainer>
            </div>
          ) : (
            <p className="text-sm text-slate-500 py-8 text-center">No skill gaps detected yet — upload a resume or view recommendations.</p>
          )}
        </div>

        <div className="card p-5">
          <h2 className="font-semibold mb-1">ATS Score History</h2>
          <p className="text-xs text-slate-500 mb-4">Estimated compatibility across your recent ATS checks</p>
          {data.atsTrend?.length > 0 ? (
            <div className="h-52">
              <ResponsiveContainer width="100%" height="100%">
                <LineChart data={[...data.atsTrend].reverse()}>
                  <CartesianGrid strokeDasharray="3 3" strokeOpacity={0.15} />
                  <XAxis dataKey="title" tick={{ fontSize: 11 }} />
                  <YAxis domain={[0, 100]} tick={{ fontSize: 11 }} />
                  <Tooltip />
                  <Line type="monotone" dataKey="score" stroke="#10b981" strokeWidth={2.5} dot={{ r: 4 }} />
                </LineChart>
              </ResponsiveContainer>
            </div>
          ) : (
            <div className="py-10 text-center space-y-2">
              <p className="text-sm text-slate-500">Run your first ATS compatibility analysis to track progress.</p>
              <Link to="/ats" className="btn-secondary inline-flex">Open ATS Checker</Link>
            </div>
          )}
        </div>
      </div>

      {/* Top Recommendations & Latest Jobs */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <div className="card p-5 space-y-4">
          <div className="flex items-center justify-between">
            <h2 className="font-semibold">Top AI Job Recommendations</h2>
            <Link to="/recommendations" className="text-xs font-medium text-indigo-600 hover:underline">See all</Link>
          </div>
          <div className="space-y-3">
            {(data.topRecommendations || []).map((rec) => (
              <Link
                key={rec.id}
                to={`/jobs/${rec.job.id}`}
                className="flex items-center justify-between gap-4 p-3 rounded-lg border border-slate-200 dark:border-slate-800 hover:border-indigo-400 transition-colors"
              >
                <div className="min-w-0">
                  <div className="flex items-center gap-2 flex-wrap">
                    <p className="font-medium text-sm truncate">{rec.job.title}</p>
                    <SourceBadge sourceType={rec.job.sourceType} />
                  </div>
                  <p className="text-xs text-slate-500 mt-0.5">{rec.job.company.name} • {rec.job.location}</p>
                  <p className="text-xs text-emerald-600 dark:text-emerald-400 mt-1 truncate">
                    Matched: {rec.matchedSkills?.slice(0, 4).join(', ') || 'Role alignment'}
                  </p>
                </div>
                <ScoreRing score={rec.compatibilityScore} size={56} />
              </Link>
            ))}
          </div>
        </div>

        <div className="card p-5 space-y-4">
          <div className="flex items-center justify-between">
            <h2 className="font-semibold">Latest Opportunities &amp; Upcoming Interviews</h2>
            <Link to="/jobs" className="text-xs font-medium text-indigo-600 hover:underline">Browse jobs</Link>
          </div>
          {data.upcomingInterviews?.length > 0 && (
            <div className="p-3 rounded-lg bg-indigo-50/70 dark:bg-indigo-950/30 border border-indigo-200 dark:border-indigo-900 space-y-1.5">
              <p className="text-xs font-semibold text-indigo-700 dark:text-indigo-300 flex items-center gap-1.5">
                <Calendar className="w-3.5 h-3.5" /> Upcoming Interviews
              </p>
              {data.upcomingInterviews.map((app) => (
                <p key={app.id} className="text-xs text-slate-700 dark:text-slate-300">
                  {app.job.title} @ {app.job.company.name}
                </p>
              ))}
            </div>
          )}
          <div className="space-y-2.5">
            {(data.latestJobs || []).map((job) => (
              <Link
                key={job.id}
                to={`/jobs/${job.id}`}
                className="flex items-center justify-between p-3 rounded-lg border border-slate-200 dark:border-slate-800 hover:bg-slate-50 dark:hover:bg-slate-800/40"
              >
                <div className="min-w-0">
                  <p className="text-sm font-medium truncate">{job.title}</p>
                  <p className="text-xs text-slate-500">{job.company.name} • {job.location} • {job.remoteType}</p>
                </div>
                <Briefcase className="w-4 h-4 text-slate-400 shrink-0" />
              </Link>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
}
