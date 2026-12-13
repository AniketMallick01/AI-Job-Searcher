import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { ClipboardList, Bookmark, Trash2, Calendar, Save } from 'lucide-react';
import api, { extractApiError } from '../../api/client';
import AlertBanner from '../../components/common/AlertBanner';

const STATUSES = ['SAVED', 'APPLIED', 'UNDER_REVIEW', 'INTERVIEW_SCHEDULED', 'SELECTED', 'REJECTED'];

export default function ApplicationsPage() {
  const [tab, setTab] = useState('applications');
  const [applications, setApplications] = useState([]);
  const [savedJobs, setSavedJobs] = useState([]);
  const [statusFilter, setStatusFilter] = useState('');
  const [edits, setEdits] = useState({});
  const [feedback, setFeedback] = useState({ type: '', msg: '' });

  const loadAll = async () => {
    try {
      const [appRes, savedRes] = await Promise.all([
        api.get('/applications', { params: statusFilter ? { status: statusFilter } : {} }),
        api.get('/saved-jobs'),
      ]);
      const apps = appRes.data.data || [];
      setApplications(apps);
      setSavedJobs(savedRes.data.data || []);
      const map = {};
      apps.forEach((a) => {
        map[a.id] = {
          status: a.status,
          notes: a.notes || '',
          interviewAt: a.interviewAt ? a.interviewAt.slice(0, 16) : '',
          reminderAt: a.reminderAt ? a.reminderAt.slice(0, 16) : '',
        };
      });
      setEdits(map);
    } catch (err) {
      setFeedback({ type: 'error', msg: extractApiError(err) });
    }
  };

  useEffect(() => {
    loadAll();
  }, [statusFilter]);

  const handleUpdate = async (id) => {
    const e = edits[id];
    try {
      await api.patch(`/applications/${id}`, {
        status: e.status,
        notes: e.notes,
        interviewAt: e.interviewAt || null,
        reminderAt: e.reminderAt || null,
      });
      setFeedback({ type: 'success', msg: 'Application updated.' });
      loadAll();
    } catch (err) {
      setFeedback({ type: 'error', msg: extractApiError(err) });
    }
  };

  const handleDeleteApp = async (id) => {
    try {
      await api.delete(`/applications/${id}`);
      setFeedback({ type: 'success', msg: 'Application removed.' });
      loadAll();
    } catch (err) {
      setFeedback({ type: 'error', msg: extractApiError(err) });
    }
  };

  const handleUnsave = async (jobId) => {
    try {
      await api.delete(`/saved-jobs/${jobId}`);
      loadAll();
    } catch (err) {
      setFeedback({ type: 'error', msg: extractApiError(err) });
    }
  };

  const handleConvertSavedToApplied = async (jobId) => {
    try {
      await api.post('/applications', { jobId, status: 'APPLIED' });
      setFeedback({ type: 'success', msg: 'Moved to Applied tracker!' });
      setTab('applications');
      loadAll();
    } catch (err) {
      setFeedback({ type: 'error', msg: extractApiError(err) });
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold tracking-tight flex items-center gap-2">
            <ClipboardList className="w-6 h-6 text-indigo-600" /> Applications &amp; Saved Jobs
          </h1>
          <p className="text-sm text-slate-500 dark:text-slate-400">
            Track statuses, interview dates, reminders, and personal notes across your job search
          </p>
        </div>

        <div className="inline-flex rounded-lg border border-slate-200 dark:border-slate-800 p-1 bg-white dark:bg-slate-900">
          <button
            onClick={() => setTab('applications')}
            className={`px-3 py-1.5 rounded-md text-xs font-semibold ${tab === 'applications' ? 'bg-indigo-600 text-white' : 'text-slate-600 dark:text-slate-300'}`}
          >
            Applications ({applications.length})
          </button>
          <button
            onClick={() => setTab('saved')}
            className={`px-3 py-1.5 rounded-md text-xs font-semibold ${tab === 'saved' ? 'bg-indigo-600 text-white' : 'text-slate-600 dark:text-slate-300'}`}
          >
            Saved Jobs ({savedJobs.length})
          </button>
        </div>
      </div>

      <AlertBanner type={feedback.type} message={feedback.msg} />

      {tab === 'applications' ? (
        <div className="space-y-4">
          <div className="flex items-center gap-2 flex-wrap">
            <button onClick={() => setStatusFilter('')} className={`btn-secondary text-xs ${statusFilter === '' ? 'ring-2 ring-indigo-500' : ''}`}>All</button>
            {STATUSES.map((st) => (
              <button
                key={st}
                onClick={() => setStatusFilter(st)}
                className={`btn-secondary text-xs ${statusFilter === st ? 'ring-2 ring-indigo-500' : ''}`}
              >
                {st.replace('_', ' ')}
              </button>
            ))}
          </div>

          {applications.length === 0 ? (
            <div className="card p-10 text-center text-sm text-slate-500">
              No tracked applications yet. Browse <Link to="/jobs" className="text-indigo-600 font-medium underline">Jobs</Link> to track one.
            </div>
          ) : (
            applications.map((app) => {
              const e = edits[app.id] || {};
              return (
                <div key={app.id} className="card p-5 space-y-4">
                  <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2">
                    <div>
                      <Link to={`/jobs/${app.job.id}`} className="font-bold text-base hover:text-indigo-600">{app.job.title}</Link>
                      <p className="text-xs text-slate-500">{app.job.company.name} • {app.job.location}</p>
                    </div>
                    <div className="flex items-center gap-2">
                      <select
                        value={e.status || app.status}
                        onChange={(ev) => setEdits({ ...edits, [app.id]: { ...e, status: ev.target.value } })}
                        className="input-field w-auto text-xs font-semibold"
                      >
                        {STATUSES.map((st) => <option key={st} value={st}>{st.replace('_', ' ')}</option>)}
                      </select>
                      <button onClick={() => handleUpdate(app.id)} className="btn-primary text-xs">
                        <Save className="w-3.5 h-3.5" /> Save
                      </button>
                      <button onClick={() => handleDeleteApp(app.id)} className="btn-secondary text-xs text-rose-600">
                        <Trash2 className="w-3.5 h-3.5" />
                      </button>
                    </div>
                  </div>

                  <div className="grid grid-cols-1 md:grid-cols-3 gap-3 text-xs">
                    <div>
                      <label className="block text-slate-500 mb-1 flex items-center gap-1"><Calendar className="w-3 h-3" /> Interview Date/Time</label>
                      <input
                        type="datetime-local"
                        value={e.interviewAt || ''}
                        onChange={(ev) => setEdits({ ...edits, [app.id]: { ...e, interviewAt: ev.target.value } })}
                        className="input-field text-xs"
                      />
                    </div>
                    <div>
                      <label className="block text-slate-500 mb-1">Reminder Date/Time</label>
                      <input
                        type="datetime-local"
                        value={e.reminderAt || ''}
                        onChange={(ev) => setEdits({ ...edits, [app.id]: { ...e, reminderAt: ev.target.value } })}
                        className="input-field text-xs"
                      />
                    </div>
                    <div>
                      <label className="block text-slate-500 mb-1">Personal Notes</label>
                      <input
                        value={e.notes || ''}
                        onChange={(ev) => setEdits({ ...edits, [app.id]: { ...e, notes: ev.target.value } })}
                        placeholder="Recruiter contact, prep notes..."
                        className="input-field text-xs"
                      />
                    </div>
                  </div>

                  {app.statusHistory?.length > 0 && (
                    <div className="text-[11px] text-slate-500 flex flex-wrap gap-3 pt-2 border-t border-slate-100 dark:border-slate-800">
                      {app.statusHistory.slice(-4).map((h, i) => (
                        <span key={i}>• {h.status} ({h.timestamp?.slice(0, 10)})</span>
                      ))}
                    </div>
                  )}
                </div>
              );
            })
          )}
        </div>
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          {savedJobs.length === 0 ? (
            <div className="card p-10 text-center text-sm text-slate-500 md:col-span-2">No saved jobs yet.</div>
          ) : (
            savedJobs.map((s) => (
              <div key={s.id} className="card p-5 flex flex-col justify-between gap-3">
                <div>
                  <div className="flex items-start justify-between gap-2">
                    <Link to={`/jobs/${s.job.id}`} className="font-bold hover:text-indigo-600">{s.job.title}</Link>
                    <Bookmark className="w-4 h-4 text-indigo-600 shrink-0" />
                  </div>
                  <p className="text-xs text-slate-500 mt-0.5">{s.job.company.name} • {s.job.location}</p>
                </div>
                <div className="flex items-center gap-2">
                  <button onClick={() => handleConvertSavedToApplied(s.job.id)} className="btn-primary text-xs flex-1">Mark as Applied</button>
                  <button onClick={() => handleUnsave(s.job.id)} className="btn-secondary text-xs text-rose-600">Remove</button>
                </div>
              </div>
            ))
          )}
        </div>
      )}
    </div>
  );
}
