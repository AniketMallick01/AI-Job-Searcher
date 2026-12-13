import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Search, MapPin, Briefcase, Bookmark, ExternalLink } from 'lucide-react';
import api, { extractApiError } from '../../api/client';
import SourceBadge from '../../components/common/SourceBadge';
import AlertBanner from '../../components/common/AlertBanner';

export default function JobsPage() {
  const [jobs, setJobs] = useState([]);
  const [categories, setCategories] = useState([]);
  const [pageInfo, setPageInfo] = useState({ page: 0, totalPages: 1, totalElements: 0 });
  const [loading, setLoading] = useState(true);
  const [feedback, setFeedback] = useState({ type: '', msg: '' });
  const [filters, setFilters] = useState({
    q: '',
    location: '',
    remoteType: '',
    employmentType: '',
    experienceLevel: '',
    categoryId: '',
    sortBy: 'newest',
  });

  const fetchJobs = async (page = 0) => {
    setLoading(true);
    try {
      const params = { page, size: 9, sortBy: filters.sortBy };
      Object.entries(filters).forEach(([k, v]) => {
        if (v !== '' && k !== 'sortBy') params[k] = v;
      });
      const res = await api.get('/jobs', { params });
      const paged = res.data.data;
      setJobs(paged.content || []);
      setPageInfo({ page: paged.page, totalPages: paged.totalPages, totalElements: paged.totalElements });
    } catch (err) {
      setFeedback({ type: 'error', msg: extractApiError(err) });
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    api.get('/categories').then((res) => setCategories(res.data.data || [])).catch(() => {});
    fetchJobs(0);
  }, []);

  const handleSave = async (jobId) => {
    try {
      await api.post('/saved-jobs', { jobId });
      setFeedback({ type: 'success', msg: 'Job saved to favorites.' });
    } catch (err) {
      setFeedback({ type: 'error', msg: extractApiError(err) });
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold tracking-tight">Explore Job Opportunities</h1>
        <p className="text-sm text-slate-500 dark:text-slate-400">
          Search across verified listings, external feeds, and labeled sample demonstration roles
        </p>
      </div>

      <AlertBanner type={feedback.type} message={feedback.msg} />

      <form
        onSubmit={(e) => {
          e.preventDefault();
          fetchJobs(0);
        }}
        className="card p-4 grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3"
      >
        <div className="relative lg:col-span-2">
          <Search className="w-4 h-4 text-slate-400 absolute left-3 top-2.5" />
          <input
            placeholder="Job title, skill (Java, React, SQL), or company"
            value={filters.q}
            onChange={(e) => setFilters({ ...filters, q: e.target.value })}
            className="input-field pl-9"
          />
        </div>
        <div className="relative">
          <MapPin className="w-4 h-4 text-slate-400 absolute left-3 top-2.5" />
          <input
            placeholder="Location"
            value={filters.location}
            onChange={(e) => setFilters({ ...filters, location: e.target.value })}
            className="input-field pl-9"
          />
        </div>
        <select
          value={filters.sortBy}
          onChange={(e) => setFilters({ ...filters, sortBy: e.target.value })}
          className="input-field"
        >
          <option value="newest">Sort: Newest</option>
          <option value="salary_desc">Sort: Highest Salary</option>
          <option value="salary_asc">Sort: Lowest Salary</option>
          <option value="title">Sort: Title A–Z</option>
        </select>

        <select value={filters.remoteType} onChange={(e) => setFilters({ ...filters, remoteType: e.target.value })} className="input-field">
          <option value="">Work Mode: Any</option>
          <option value="REMOTE">Remote</option>
          <option value="HYBRID">Hybrid</option>
          <option value="ONSITE">Onsite</option>
        </select>
        <select value={filters.employmentType} onChange={(e) => setFilters({ ...filters, employmentType: e.target.value })} className="input-field">
          <option value="">Job Type: Any</option>
          <option value="FULL_TIME">Full Time</option>
          <option value="PART_TIME">Part Time</option>
          <option value="CONTRACT">Contract</option>
          <option value="INTERNSHIP">Internship</option>
        </select>
        <select value={filters.categoryId} onChange={(e) => setFilters({ ...filters, categoryId: e.target.value })} className="input-field">
          <option value="">All Categories</option>
          {categories.map((c) => (
            <option key={c.id} value={c.id}>{c.name}</option>
          ))}
        </select>
        <button type="submit" className="btn-primary">Search Jobs</button>
      </form>

      <div className="text-xs text-slate-500">{pageInfo.totalElements} matching job(s) found</div>

      {loading ? (
        <div className="py-12 text-center text-sm text-slate-500">Searching jobs...</div>
      ) : jobs.length === 0 ? (
        <div className="card p-10 text-center text-sm text-slate-500">No jobs matched your search criteria.</div>
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
          {jobs.map((job) => (
            <div key={job.id} className="card p-5 flex flex-col justify-between gap-4">
              <div className="space-y-2">
                <div className="flex items-start justify-between gap-2">
                  <SourceBadge sourceType={job.sourceType} />
                  <button
                    onClick={() => handleSave(job.id)}
                    className="p-1.5 rounded-lg text-slate-400 hover:text-indigo-600 hover:bg-indigo-50 dark:hover:bg-slate-800"
                    title="Save job"
                  >
                    <Bookmark className="w-4 h-4" />
                  </button>
                </div>
                <Link to={`/jobs/${job.id}`} className="block font-bold text-base hover:text-indigo-600">
                  {job.title}
                </Link>
                <p className="text-xs text-slate-500 font-medium">{job.company.name}</p>
                <p className="text-xs text-slate-500 flex items-center gap-1">
                  <Briefcase className="w-3.5 h-3.5" /> {job.location} • {job.remoteType} • {job.experienceLevel}
                </p>
                {job.salaryMin && job.salaryMax && (
                  <p className="text-xs font-semibold text-emerald-600 dark:text-emerald-400">
                    ${Number(job.salaryMin).toLocaleString()} – ${Number(job.salaryMax).toLocaleString()} {job.salaryCurrency}
                  </p>
                )}
                <div className="flex flex-wrap gap-1 pt-1">
                  {(job.skills || []).slice(0, 4).map((s) => (
                    <span key={s.skillId} className="px-2 py-0.5 text-[11px] rounded bg-slate-100 dark:bg-slate-800 text-slate-700 dark:text-slate-300">
                      {s.name}
                    </span>
                  ))}
                </div>
              </div>

              <div className="flex items-center gap-2 pt-2 border-t border-slate-100 dark:border-slate-800">
                <Link to={`/jobs/${job.id}`} className="btn-primary flex-1 text-xs">View Role</Link>
                {job.applicationUrl && (
                  <a href={job.applicationUrl} target="_blank" rel="noreferrer" className="btn-secondary text-xs">
                    <ExternalLink className="w-3.5 h-3.5" />
                  </a>
                )}
              </div>
            </div>
          ))}
        </div>
      )}

      {pageInfo.totalPages > 1 && (
        <div className="flex items-center justify-center gap-2">
          <button disabled={pageInfo.page === 0} onClick={() => fetchJobs(pageInfo.page - 1)} className="btn-secondary">Previous</button>
          <span className="text-xs text-slate-500">Page {pageInfo.page + 1} of {pageInfo.totalPages}</span>
          <button disabled={pageInfo.page + 1 >= pageInfo.totalPages} onClick={() => fetchJobs(pageInfo.page + 1)} className="btn-secondary">Next</button>
        </div>
      )}
    </div>
  );
}
