import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { ArrowLeft, Bookmark, Send, ShieldCheck, Flag, ExternalLink } from 'lucide-react';
import api, { extractApiError } from '../../api/client';
import SourceBadge from '../../components/common/SourceBadge';
import AlertBanner from '../../components/common/AlertBanner';

export default function JobDetailPage() {
  const { id } = useParams();
  const [job, setJob] = useState(null);
  const [loading, setLoading] = useState(true);
  const [feedback, setFeedback] = useState({ type: '', msg: '' });
  const [showReport, setShowReport] = useState(false);
  const [reportReason, setReportReason] = useState('Expired or Broken Link');
  const [reportDesc, setReportDesc] = useState('');

  useEffect(() => {
    api.get(`/jobs/${id}`)
      .then((res) => setJob(res.data.data))
      .catch((err) => setFeedback({ type: 'error', msg: extractApiError(err) }))
      .finally(() => setLoading(false));
  }, [id]);

  const handleSave = async () => {
    try {
      await api.post('/saved-jobs', { jobId: Number(id) });
      setFeedback({ type: 'success', msg: 'Job saved to your favorites.' });
    } catch (err) {
      setFeedback({ type: 'error', msg: extractApiError(err) });
    }
  };

  const handleApply = async () => {
    try {
      await api.post('/applications', { jobId: Number(id), status: 'APPLIED' });
      setFeedback({ type: 'success', msg: 'Application tracked under Applied status!' });
    } catch (err) {
      setFeedback({ type: 'error', msg: extractApiError(err) });
    }
  };

  const handleReport = async (e) => {
    e.preventDefault();
    try {
      await api.post(`/jobs/${id}/report`, { reason: reportReason, description: reportDesc });
      setShowReport(false);
      setFeedback({ type: 'success', msg: 'Thank you. This listing has been flagged for administrator review.' });
    } catch (err) {
      setFeedback({ type: 'error', msg: extractApiError(err) });
    }
  };

  if (loading) return <div className="py-12 text-center text-sm text-slate-500">Loading job details...</div>;
  if (!job) return <AlertBanner type="error" message={feedback.msg || 'Job not found'} />;

  return (
    <div className="space-y-6 max-w-4xl mx-auto">
      <Link to="/jobs" className="inline-flex items-center gap-1.5 text-sm text-slate-500 hover:text-indigo-600">
        <ArrowLeft className="w-4 h-4" /> Back to jobs
      </Link>

      <AlertBanner type={feedback.type} message={feedback.msg} />

      <div className="card p-6 sm:p-8 space-y-6">
        <div className="flex flex-col sm:flex-row sm:items-start justify-between gap-4">
          <div className="space-y-2">
            <div className="flex items-center gap-2 flex-wrap">
              <SourceBadge sourceType={job.sourceType} />
              <span className="text-xs px-2 py-0.5 rounded bg-slate-100 dark:bg-slate-800">{job.remoteType}</span>
              <span className="text-xs px-2 py-0.5 rounded bg-slate-100 dark:bg-slate-800">{job.employmentType.replace('_', ' ')}</span>
            </div>
            <h1 className="text-2xl font-bold">{job.title}</h1>
            <p className="text-sm text-slate-600 dark:text-slate-300 font-medium">
              {job.company.name} • {job.location}
            </p>
            {job.salaryMin && job.salaryMax && (
              <p className="text-sm font-semibold text-emerald-600 dark:text-emerald-400">
                ${Number(job.salaryMin).toLocaleString()} – ${Number(job.salaryMax).toLocaleString()} {job.salaryCurrency}
              </p>
            )}
          </div>

          <div className="flex flex-wrap gap-2">
            <button onClick={handleSave} className="btn-secondary"><Bookmark className="w-4 h-4" /> Save</button>
            <button onClick={handleApply} className="btn-primary"><Send className="w-4 h-4" /> Track Apply</button>
            {job.applicationUrl && (
              <a href={job.applicationUrl} target="_blank" rel="noreferrer" className="btn-secondary">
                External Link <ExternalLink className="w-3.5 h-3.5" />
              </a>
            )}
          </div>
        </div>

        <div className="flex flex-wrap gap-2 pt-2 border-t border-slate-100 dark:border-slate-800">
          {(job.skills || []).map((s) => (
            <span
              key={s.skillId}
              className={`px-2.5 py-1 rounded-md text-xs font-medium border ${
                s.required
                  ? 'bg-indigo-50 text-indigo-700 border-indigo-200 dark:bg-indigo-950/40 dark:text-indigo-300 dark:border-indigo-800'
                  : 'bg-slate-50 text-slate-700 border-slate-200 dark:bg-slate-800 dark:text-slate-300 dark:border-slate-700'
              }`}
            >
              {s.name} {s.required ? '• Required' : '• Preferred'}
            </span>
          ))}
        </div>

        <div className="space-y-4 text-sm leading-relaxed text-slate-700 dark:text-slate-300">
          <div>
            <h2 className="font-semibold text-base text-slate-900 dark:text-slate-100 mb-1">Role Description</h2>
            <p className="whitespace-pre-line">{job.description}</p>
          </div>
          {job.requirements && (
            <div>
              <h2 className="font-semibold text-base text-slate-900 dark:text-slate-100 mb-1">Requirements</h2>
              <p className="whitespace-pre-line">{job.requirements}</p>
            </div>
          )}
          {job.responsibilities && (
            <div>
              <h2 className="font-semibold text-base text-slate-900 dark:text-slate-100 mb-1">Responsibilities</h2>
              <p className="whitespace-pre-line">{job.responsibilities}</p>
            </div>
          )}
        </div>

        <div className="pt-4 border-t border-slate-200 dark:border-slate-800 flex flex-wrap items-center justify-between gap-3">
          <Link to={`/ats?jobId=${job.id}`} className="btn-secondary">
            <ShieldCheck className="w-4 h-4 text-indigo-600" /> Check Resume ATS Compatibility for This Role
          </Link>
          <button onClick={() => setShowReport(!showReport)} className="text-xs text-rose-600 hover:underline inline-flex items-center gap-1">
            <Flag className="w-3.5 h-3.5" /> Report suspicious or expired listing
          </button>
        </div>

        {showReport && (
          <form onSubmit={handleReport} className="p-4 rounded-lg bg-rose-50/60 dark:bg-rose-950/20 border border-rose-200 dark:border-rose-900 space-y-3">
            <h3 className="text-sm font-semibold">Report Job Listing</h3>
            <select value={reportReason} onChange={(e) => setReportReason(e.target.value)} className="input-field">
              <option>Expired or Broken Link</option>
              <option>Suspected Fraud / Scam</option>
              <option>Misleading Compensation or Description</option>
              <option>Duplicate Listing</option>
            </select>
            <textarea
              rows={2}
              value={reportDesc}
              onChange={(e) => setReportDesc(e.target.value)}
              placeholder="Optional details for our moderation team..."
              className="input-field"
            />
            <button type="submit" className="btn-primary">Submit Report</button>
          </form>
        )}
      </div>
    </div>
  );
}
