import { useEffect, useState } from 'react';
import api, { extractApiError } from '../../api/client';
import AlertBanner from '../../components/common/AlertBanner';

export default function AdminReportsPage() {
  const [reports, setReports] = useState([]);
  const [feedback, setFeedback] = useState({ type: '', msg: '' });

  const load = () => {
    api.get('/admin/reports')
      .then((res) => setReports(res.data.data?.content || []))
      .catch((err) => setFeedback({ type: 'error', msg: extractApiError(err) }));
  };

  useEffect(() => { load(); }, []);

  const resolve = async (id, status) => {
    await api.patch(`/admin/reports/${id}`, { status, adminNotes: `Moderated as ${status}` });
    setFeedback({ type: 'success', msg: `Report #${id} updated to ${status}.` });
    load();
  };

  return (
    <div className="space-y-6">
      <h1 className="text-2xl font-bold tracking-tight">Reported &amp; Flagged Job Listings</h1>
      <AlertBanner type={feedback.type} message={feedback.msg} />

      <div className="space-y-3">
        {reports.length === 0 ? (
          <div className="card p-10 text-center text-sm text-slate-500">No job reports submitted.</div>
        ) : (
          reports.map((r) => (
            <div key={r.id} className="card p-5 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
              <div className="space-y-1">
                <p className="font-bold">{r.jobTitle} <span className="text-xs font-normal text-slate-500">({r.companyName})</span></p>
                <p className="text-xs text-rose-600 font-semibold">Reason: {r.reason}</p>
                {r.description && <p className="text-xs text-slate-600 dark:text-slate-300">{r.description}</p>}
                <p className="text-[11px] text-slate-400">Reported by {r.reportedByEmail} • Status: {r.status}</p>
              </div>
              {r.status === 'OPEN' && (
                <div className="flex gap-2 shrink-0">
                  <button onClick={() => resolve(r.id, 'RESOLVED_REMOVED')} className="btn-primary text-xs bg-rose-600 hover:bg-rose-700">
                    Flag &amp; Hide Job
                  </button>
                  <button onClick={() => resolve(r.id, 'DISMISSED')} className="btn-secondary text-xs">
                    Dismiss
                  </button>
                </div>
              )}
            </div>
          ))
        )}
      </div>
    </div>
  );
}
