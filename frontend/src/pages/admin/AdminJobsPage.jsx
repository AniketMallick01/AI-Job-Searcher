import { useEffect, useState } from 'react';
import { Plus, RefreshCw, Trash2 } from 'lucide-react';
import api, { extractApiError } from '../../api/client';
import SourceBadge from '../../components/common/SourceBadge';
import AlertBanner from '../../components/common/AlertBanner';

export default function AdminJobsPage() {
  const [jobs, setJobs] = useState([]);
  const [companies, setCompanies] = useState([]);
  const [categories, setCategories] = useState([]);
  const [showCreate, setShowCreate] = useState(false);
  const [form, setForm] = useState({
    title: '', companyName: '', categoryId: '', location: 'Remote',
    remoteType: 'REMOTE', employmentType: 'FULL_TIME', experienceLevel: 'MID',
    minExperienceYears: 1, salaryMin: '', salaryMax: '', applicationUrl: '',
    description: '', requirements: '', requiredSkillsText: 'Java, Spring Boot, SQL',
  });
  const [feedback, setFeedback] = useState({ type: '', msg: '' });

  const load = async () => {
    try {
      const [jRes, cRes, catRes] = await Promise.all([
        api.get('/admin/jobs', { params: { size: 50 } }),
        api.get('/admin/companies'),
        api.get('/categories'),
      ]);
      setJobs(jRes.data.data?.content || []);
      setCompanies(cRes.data.data || []);
      setCategories(catRes.data.data || []);
    } catch (err) {
      setFeedback({ type: 'error', msg: extractApiError(err) });
    }
  };

  useEffect(() => {
    load();
  }, []);

  const handleCreate = async (e) => {
    e.preventDefault();
    try {
      await api.post('/admin/jobs', {
        title: form.title,
        companyName: form.companyName,
        categoryId: form.categoryId ? Number(form.categoryId) : null,
        location: form.location,
        remoteType: form.remoteType,
        employmentType: form.employmentType,
        experienceLevel: form.experienceLevel,
        minExperienceYears: Number(form.minExperienceYears || 0),
        salaryMin: form.salaryMin ? Number(form.salaryMin) : null,
        salaryMax: form.salaryMax ? Number(form.salaryMax) : null,
        applicationUrl: form.applicationUrl || null,
        sourceType: 'INTERNAL',
        status: 'ACTIVE',
        description: form.description,
        requirements: form.requirements,
        requiredSkills: form.requiredSkillsText.split(',').map((s) => s.trim()).filter(Boolean),
      });
      setFeedback({ type: 'success', msg: 'Job listing published.' });
      setShowCreate(false);
      load();
    } catch (err) {
      setFeedback({ type: 'error', msg: extractApiError(err) });
    }
  };

  const handleSyncExternal = async () => {
    try {
      const res = await api.post('/admin/jobs/sync-external?limit=10');
      const d = res.data.data;
      setFeedback({ type: d.status === 'SUCCESS' ? 'success' : 'info', msg: `External sync (${d.status}): synced ${d.synced} job(s).` });
      load();
    } catch (err) {
      setFeedback({ type: 'error', msg: extractApiError(err) });
    }
  };

  const handleDelete = async (id) => {
    await api.delete(`/admin/jobs/${id}`);
    setFeedback({ type: 'success', msg: 'Job deleted.' });
    load();
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold tracking-tight">Manage Job Listings</h1>
          <p className="text-sm text-slate-500">Create verified opportunities, synchronize external feeds, or remove listings</p>
        </div>
        <div className="flex items-center gap-2">
          <button onClick={handleSyncExternal} className="btn-secondary"><RefreshCw className="w-4 h-4" /> Sync External Feed</button>
          <button onClick={() => setShowCreate(!showCreate)} className="btn-primary"><Plus className="w-4 h-4" /> New Job</button>
        </div>
      </div>

      <AlertBanner type={feedback.type} message={feedback.msg} />

      {showCreate && (
        <form onSubmit={handleCreate} className="card p-6 space-y-4">
          <h2 className="font-semibold">Publish Job Listing</h2>
          <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
            <input required value={form.title} onChange={(e) => setForm({ ...form, title: e.target.value })} placeholder="Job Title" className="input-field" />
            <input required value={form.companyName} onChange={(e) => setForm({ ...form, companyName: e.target.value })} placeholder="Company Name" list="company-list" className="input-field" />
            <datalist id="company-list">{companies.map((c) => <option key={c.id} value={c.name} />)}</datalist>
            <select value={form.categoryId} onChange={(e) => setForm({ ...form, categoryId: e.target.value })} className="input-field">
              <option value="">Select Category</option>
              {categories.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
            </select>
            <input required value={form.location} onChange={(e) => setForm({ ...form, location: e.target.value })} placeholder="Location" className="input-field" />
            <select value={form.remoteType} onChange={(e) => setForm({ ...form, remoteType: e.target.value })} className="input-field">
              <option value="REMOTE">Remote</option><option value="HYBRID">Hybrid</option><option value="ONSITE">Onsite</option>
            </select>
            <select value={form.experienceLevel} onChange={(e) => setForm({ ...form, experienceLevel: e.target.value })} className="input-field">
              <option value="ENTRY">Entry</option><option value="MID">Mid</option><option value="SENIOR">Senior</option><option value="LEAD">Lead</option>
            </select>
            <input type="number" value={form.salaryMin} onChange={(e) => setForm({ ...form, salaryMin: e.target.value })} placeholder="Salary Min" className="input-field" />
            <input type="number" value={form.salaryMax} onChange={(e) => setForm({ ...form, salaryMax: e.target.value })} placeholder="Salary Max" className="input-field" />
            <input value={form.applicationUrl} onChange={(e) => setForm({ ...form, applicationUrl: e.target.value })} placeholder="External Apply URL" className="input-field" />
          </div>
          <input value={form.requiredSkillsText} onChange={(e) => setForm({ ...form, requiredSkillsText: e.target.value })} placeholder="Required skills (comma-separated)" className="input-field" />
          <textarea required rows={3} value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} placeholder="Job Description" className="input-field" />
          <textarea rows={2} value={form.requirements} onChange={(e) => setForm({ ...form, requirements: e.target.value })} placeholder="Requirements" className="input-field" />
          <button type="submit" className="btn-primary">Publish Job</button>
        </form>
      )}

      <div className="card overflow-x-auto">
        <table className="w-full text-sm text-left">
          <thead className="bg-slate-50 dark:bg-slate-800/60 text-xs uppercase text-slate-500">
            <tr>
              <th className="px-4 py-3">Title</th>
              <th className="px-4 py-3">Company</th>
              <th className="px-4 py-3">Location</th>
              <th className="px-4 py-3">Source</th>
              <th className="px-4 py-3">Status</th>
              <th className="px-4 py-3 text-right">Actions</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-200 dark:divide-slate-800">
            {jobs.map((j) => (
              <tr key={j.id}>
                <td className="px-4 py-3 font-medium">{j.title}</td>
                <td className="px-4 py-3 text-slate-500">{j.company.name}</td>
                <td className="px-4 py-3 text-slate-500">{j.location}</td>
                <td className="px-4 py-3"><SourceBadge sourceType={j.sourceType} /></td>
                <td className="px-4 py-3 text-xs font-semibold">{j.status}</td>
                <td className="px-4 py-3 text-right">
                  <button onClick={() => handleDelete(j.id)} className="text-rose-600 hover:text-rose-500 p-1">
                    <Trash2 className="w-4 h-4" />
                  </button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}
