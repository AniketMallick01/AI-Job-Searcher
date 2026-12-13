import { useEffect, useState } from 'react';
import { Plus, Trash2 } from 'lucide-react';
import api, { extractApiError } from '../../api/client';
import AlertBanner from '../../components/common/AlertBanner';

export default function AdminCompaniesPage() {
  const [companies, setCompanies] = useState([]);
  const [categories, setCategories] = useState([]);
  const [companyForm, setCompanyForm] = useState({ name: '', industry: '', headquarters: '', website: '', verified: true });
  const [categoryName, setCategoryName] = useState('');
  const [feedback, setFeedback] = useState({ type: '', msg: '' });

  const load = async () => {
    const [cRes, catRes] = await Promise.all([api.get('/admin/companies'), api.get('/categories')]);
    setCompanies(cRes.data.data || []);
    setCategories(catRes.data.data || []);
  };

  useEffect(() => { load().catch(() => {}); }, []);

  const addCompany = async (e) => {
    e.preventDefault();
    try {
      await api.post('/admin/companies', companyForm);
      setCompanyForm({ name: '', industry: '', headquarters: '', website: '', verified: true });
      setFeedback({ type: 'success', msg: 'Company added.' });
      load();
    } catch (err) {
      setFeedback({ type: 'error', msg: extractApiError(err) });
    }
  };

  const addCategory = async (e) => {
    e.preventDefault();
    if (!categoryName.trim()) return;
    await api.post('/admin/categories', { name: categoryName.trim() });
    setCategoryName('');
    load();
  };

  return (
    <div className="space-y-6">
      <h1 className="text-2xl font-bold tracking-tight">Companies &amp; Job Categories</h1>
      <AlertBanner type={feedback.type} message={feedback.msg} />

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <div className="card p-5 space-y-4">
          <h2 className="font-semibold">Companies ({companies.length})</h2>
          <form onSubmit={addCompany} className="grid grid-cols-2 gap-2">
            <input required value={companyForm.name} onChange={(e) => setCompanyForm({ ...companyForm, name: e.target.value })} placeholder="Company Name" className="input-field" />
            <input value={companyForm.industry} onChange={(e) => setCompanyForm({ ...companyForm, industry: e.target.value })} placeholder="Industry" className="input-field" />
            <input value={companyForm.headquarters} onChange={(e) => setCompanyForm({ ...companyForm, headquarters: e.target.value })} placeholder="Headquarters" className="input-field" />
            <button type="submit" className="btn-primary"><Plus className="w-4 h-4" /> Add Company</button>
          </form>
          <div className="space-y-2 max-h-80 overflow-y-auto">
            {companies.map((c) => (
              <div key={c.id} className="p-3 rounded-lg bg-slate-50 dark:bg-slate-800/40 flex items-center justify-between text-sm">
                <div>
                  <p className="font-semibold">{c.name}</p>
                  <p className="text-xs text-slate-500">{c.industry} • {c.headquarters}</p>
                </div>
                <button onClick={() => api.delete(`/admin/companies/${c.id}`).then(load)} className="text-rose-500"><Trash2 className="w-4 h-4" /></button>
              </div>
            ))}
          </div>
        </div>

        <div className="card p-5 space-y-4">
          <h2 className="font-semibold">Job Categories ({categories.length})</h2>
          <form onSubmit={addCategory} className="flex gap-2">
            <input required value={categoryName} onChange={(e) => setCategoryName(e.target.value)} placeholder="New Category Name" className="input-field" />
            <button type="submit" className="btn-primary shrink-0"><Plus className="w-4 h-4" /> Add</button>
          </form>
          <div className="space-y-2">
            {categories.map((cat) => (
              <div key={cat.id} className="p-3 rounded-lg bg-slate-50 dark:bg-slate-800/40 flex items-center justify-between text-sm">
                <div>
                  <p className="font-semibold">{cat.name}</p>
                  <p className="text-xs text-slate-500">{cat.slug}</p>
                </div>
                <button onClick={() => api.delete(`/admin/categories/${cat.id}`).then(load)} className="text-rose-500"><Trash2 className="w-4 h-4" /></button>
              </div>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
}
