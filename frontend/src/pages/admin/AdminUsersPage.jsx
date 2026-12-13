import { useEffect, useState } from 'react';
import api, { extractApiError } from '../../api/client';
import AlertBanner from '../../components/common/AlertBanner';

export default function AdminUsersPage() {
  const [users, setUsers] = useState([]);
  const [search, setSearch] = useState('');
  const [feedback, setFeedback] = useState({ type: '', msg: '' });

  const load = () => {
    api.get('/admin/users', { params: { search, size: 50 } })
      .then((res) => setUsers(res.data.data?.content || []))
      .catch((err) => setFeedback({ type: 'error', msg: extractApiError(err) }));
  };

  useEffect(() => { load(); }, []);

  const toggleEnabled = async (u) => {
    try {
      await api.patch(`/admin/users/${u.id}`, { enabled: !u.enabled });
      setFeedback({ type: 'success', msg: `Updated status for ${u.email}.` });
      load();
    } catch (err) {
      setFeedback({ type: 'error', msg: extractApiError(err) });
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
        <h1 className="text-2xl font-bold tracking-tight">Registered Users</h1>
        <form onSubmit={(e) => { e.preventDefault(); load(); }} className="flex gap-2">
          <input value={search} onChange={(e) => setSearch(e.target.value)} placeholder="Search name or email..." className="input-field w-64" />
          <button type="submit" className="btn-secondary">Search</button>
        </form>
      </div>

      <AlertBanner type={feedback.type} message={feedback.msg} />

      <div className="card overflow-x-auto">
        <table className="w-full text-sm text-left">
          <thead className="bg-slate-50 dark:bg-slate-800/60 text-xs uppercase text-slate-500">
            <tr>
              <th className="px-4 py-3">Name</th>
              <th className="px-4 py-3">Email</th>
              <th className="px-4 py-3">Role</th>
              <th className="px-4 py-3">Verified</th>
              <th className="px-4 py-3">Status</th>
              <th className="px-4 py-3 text-right">Action</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-200 dark:divide-slate-800">
            {users.map((u) => (
              <tr key={u.id}>
                <td className="px-4 py-3 font-medium">{u.fullName}</td>
                <td className="px-4 py-3 text-slate-500">{u.email}</td>
                <td className="px-4 py-3 text-xs font-semibold">{u.role}</td>
                <td className="px-4 py-3 text-xs">{u.emailVerified ? 'Yes' : 'Pending'}</td>
                <td className="px-4 py-3 text-xs">
                  <span className={`px-2 py-0.5 rounded-full font-medium ${u.enabled ? 'bg-emerald-50 text-emerald-700' : 'bg-rose-50 text-rose-700'}`}>
                    {u.enabled ? 'Active' : 'Disabled'}
                  </span>
                </td>
                <td className="px-4 py-3 text-right">
                  <button onClick={() => toggleEnabled(u)} className="btn-secondary text-xs">
                    {u.enabled ? 'Disable' : 'Enable'}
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
