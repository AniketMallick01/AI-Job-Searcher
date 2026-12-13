import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { RefreshCw, Sparkles, Check, AlertTriangle, Bookmark, Send } from 'lucide-react';
import api, { extractApiError } from '../../api/client';
import ScoreRing from '../../components/common/ScoreRing';
import SourceBadge from '../../components/common/SourceBadge';
import AlertBanner from '../../components/common/AlertBanner';

export default function RecommendationsPage() {
  const [items, setItems] = useState([]);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [feedback, setFeedback] = useState({ type: '', msg: '' });
  const [filters, setFilters] = useState({
    location: '',
    minSalary: '',
    experienceLevel: '',
    company: '',
    employmentType: '',
    minScore: '',
  });

  const loadRecommendations = async (forceRefresh = false) => {
    if (forceRefresh) setRefreshing(true);
    else setLoading(true);
    setFeedback({ type: '', msg: '' });
    try {
      const params = { refresh: forceRefresh };
      Object.entries(filters).forEach(([k, v]) => {
        if (v !== '' && v != null) params[k] = v;
      });
      const res = await api.get('/recommendations', { params });
      setItems(res.data.data || []);
    } catch (err) {
      setFeedback({ type: 'error', msg: extractApiError(err) });
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  };

  useEffect(() => {
    loadRecommendations(false);
  }, []);

  const handleSave = async (jobId) => {
    try {
      await api.post('/saved-jobs', { jobId });
      setFeedback({ type: 'success', msg: 'Job saved to your bookmarks.' });
    } catch (err) {
      setFeedback({ type: 'error', msg: extractApiError(err) });
    }
  };

  const handleTrackApply = async (jobId) => {
    try {
      await api.post('/applications', { jobId, status: 'APPLIED' });
      setFeedback({ type: 'success', msg: 'Application tracked in your Applications pipeline.' });
    } catch (err) {
      setFeedback({ type: 'error', msg: extractApiError(err) });
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold tracking-tight flex items-center gap-2">
            <Sparkles className="w-6 h-6 text-indigo-600" /> AI Job Recommendation Engine
          </h1>
          <p className="text-sm text-slate-500 dark:text-slate-400">
            Transparent compatibility scoring across your skills, resume, experience, education, and career preferences
          </p>
        </div>
        <button onClick={() => loadRecommendations(true)} disabled={refreshing} className="btn-primary">
          <RefreshCw className={`w-4 h-4 ${refreshing ? 'animate-spin' : ''}`} />
          {refreshing ? 'Recalculating...' : 'Recalculate Matches'}
        </button>
      </div>

      <AlertBanner type={feedback.type} message={feedback.msg} />

      {/* Filters */}
      <div className="card p-4 grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-6 gap-3">
        <input
          placeholder="Location / Remote"
          value={filters.location}
          onChange={(e) => setFilters({ ...filters, location: e.target.value })}
          className="input-field"
        />
        <input
          placeholder="Company"
          value={filters.company}
          onChange={(e) => setFilters({ ...filters, company: e.target.value })}
          className="input-field"
        />
        <input
          type="number"
          placeholder="Min Salary ($)"
          value={filters.minSalary}
          onChange={(e) => setFilters({ ...filters, minSalary: e.target.value })}
          className="input-field"
        />
        <select
          value={filters.experienceLevel}
          onChange={(e) => setFilters({ ...filters, experienceLevel: e.target.value })}
          className="input-field"
        >
          <option value="">All Levels</option>
          <option value="ENTRY">Entry</option>
          <option value="MID">Mid</option>
          <option value="SENIOR">Senior</option>
          <option value="LEAD">Lead</option>
        </select>
        <select
          value={filters.employmentType}
          onChange={(e) => setFilters({ ...filters, employmentType: e.target.value })}
          className="input-field"
        >
          <option value="">All Job Types</option>
          <option value="FULL_TIME">Full Time</option>
          <option value="PART_TIME">Part Time</option>
          <option value="CONTRACT">Contract</option>
          <option value="INTERNSHIP">Internship</option>
        </select>
        <button onClick={() => loadRecommendations(false)} className="btn-secondary">
          Apply Filters
        </button>
      </div>

      {loading ? (
        <div className="py-12 text-center text-sm text-slate-500">Scoring active jobs against your resume and profile...</div>
      ) : items.length === 0 ? (
        <div className="card p-10 text-center text-sm text-slate-500">
          No recommendations match the current filters. Try clearing filters or updating your skills and resume.
        </div>
      ) : (
        <div className="space-y-4">
          {items.map((rec) => (
            <div key={rec.id} className="card p-5 sm:p-6 space-y-4">
              <div className="flex flex-col md:flex-row md:items-start justify-between gap-4">
                <div className="space-y-1.5 flex-1">
                  <div className="flex items-center gap-2 flex-wrap">
                    <Link to={`/jobs/${rec.job.id}`} className="text-lg font-bold hover:text-indigo-600">
                      {rec.job.title}
                    </Link>
                    <SourceBadge sourceType={rec.job.sourceType} />
                  </div>
                  <p className="text-sm text-slate-600 dark:text-slate-300">
                    {rec.job.company.name} • {rec.job.location} ({rec.job.remoteType}) • {rec.job.employmentType.replace('_', ' ')}
                    {rec.job.salaryMin && rec.job.salaryMax && (
                      <span className="ml-2 font-medium text-slate-800 dark:text-slate-200">
                        ${Number(rec.job.salaryMin).toLocaleString()} – ${Number(rec.job.salaryMax).toLocaleString()}
                      </span>
                    )}
                  </p>
                  <p className="text-sm text-slate-600 dark:text-slate-400 pt-1">{rec.explanation}</p>
                </div>

                <div className="flex items-center gap-4 shrink-0">
                  <ScoreRing score={rec.compatibilityScore} size={76} label="Overall Match" />
                </div>
              </div>

              {/* Sub-scores */}
              <div className="grid grid-cols-2 sm:grid-cols-4 gap-3 pt-2 border-t border-slate-100 dark:border-slate-800 text-xs">
                <div className="p-2.5 rounded-lg bg-slate-50 dark:bg-slate-800/50">
                  <span className="text-slate-500">Skills Match</span>
                  <p className="font-bold text-sm mt-0.5">{rec.skillsScore}%</p>
                </div>
                <div className="p-2.5 rounded-lg bg-slate-50 dark:bg-slate-800/50">
                  <span className="text-slate-500">Experience</span>
                  <p className="font-bold text-sm mt-0.5">{rec.experienceScore}%</p>
                </div>
                <div className="p-2.5 rounded-lg bg-slate-50 dark:bg-slate-800/50">
                  <span className="text-slate-500">Education</span>
                  <p className="font-bold text-sm mt-0.5">{rec.educationScore}%</p>
                </div>
                <div className="p-2.5 rounded-lg bg-slate-50 dark:bg-slate-800/50">
                  <span className="text-slate-500">Preferences</span>
                  <p className="font-bold text-sm mt-0.5">{rec.preferenceScore}%</p>
                </div>
              </div>

              {/* Matched & Missing Skills */}
              <div className="grid grid-cols-1 md:grid-cols-2 gap-4 text-xs">
                <div>
                  <p className="font-semibold text-emerald-700 dark:text-emerald-400 flex items-center gap-1 mb-1.5">
                    <Check className="w-3.5 h-3.5" /> Matched Skills ({rec.matchedSkills?.length || 0})
                  </p>
                  <div className="flex flex-wrap gap-1.5">
                    {(rec.matchedSkills || []).map((s) => (
                      <span key={s} className="px-2 py-0.5 rounded-md bg-emerald-50 text-emerald-700 dark:bg-emerald-950/40 dark:text-emerald-300 border border-emerald-200 dark:border-emerald-800">
                        {s}
                      </span>
                    ))}
                  </div>
                </div>
                <div>
                  <p className="font-semibold text-amber-700 dark:text-amber-400 flex items-center gap-1 mb-1.5">
                    <AlertTriangle className="w-3.5 h-3.5" /> Missing Skills ({rec.missingSkills?.length || 0})
                  </p>
                  <div className="flex flex-wrap gap-1.5">
                    {(rec.missingSkills || []).length > 0 ? (
                      rec.missingSkills.map((s) => (
                        <span key={s} className="px-2 py-0.5 rounded-md bg-amber-50 text-amber-700 dark:bg-amber-950/40 dark:text-amber-300 border border-amber-200 dark:border-amber-800">
                          {s}
                        </span>
                      ))
                    ) : (
                      <span className="text-slate-500">No missing required skills detected!</span>
                    )}
                  </div>
                </div>
              </div>

              {rec.improvementTips && (
                <p className="text-xs text-slate-600 dark:text-slate-400 bg-slate-50 dark:bg-slate-800/40 p-3 rounded-lg">
                  <span className="font-semibold">How to improve compatibility:</span> {rec.improvementTips}
                </p>
              )}

              <div className="flex flex-wrap items-center gap-2 pt-1">
                <Link to={`/jobs/${rec.job.id}`} className="btn-secondary">View Details</Link>
                <button onClick={() => handleSave(rec.job.id)} className="btn-secondary">
                  <Bookmark className="w-4 h-4" /> Save
                </button>
                <button onClick={() => handleTrackApply(rec.job.id)} className="btn-primary">
                  <Send className="w-4 h-4" /> Track Application
                </button>
                <Link to={`/ats?jobId=${rec.job.id}`} className="btn-secondary">
                  Check ATS Compatibility
                </Link>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
