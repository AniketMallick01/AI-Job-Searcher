import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Bell, CheckCheck } from 'lucide-react';
import api, { extractApiError } from '../../api/client';
import AlertBanner from '../../components/common/AlertBanner';

export default function NotificationsPage() {
  const [items, setItems] = useState([]);
  const [error, setError] = useState('');

  const load = () => {
    api.get('/notifications')
      .then((res) => setItems(res.data.data?.content || []))
      .catch((err) => setError(extractApiError(err)));
  };

  useEffect(() => {
    load();
  }, []);

  const markRead = async (id) => {
    await api.patch(`/notifications/${id}/read`);
    load();
  };

  const markAllRead = async () => {
    await api.patch('/notifications/read-all');
    load();
  };

  return (
    <div className="space-y-6 max-w-3xl mx-auto">
      <div className="flex items-center justify-between">
        <h1 className="text-2xl font-bold tracking-tight flex items-center gap-2">
          <Bell className="w-6 h-6 text-indigo-600" /> Notifications
        </h1>
        <button onClick={markAllRead} className="btn-secondary text-xs">
          <CheckCheck className="w-4 h-4" /> Mark All Read
        </button>
      </div>

      <AlertBanner type="error" message={error} />

      <div className="space-y-3">
        {items.length === 0 ? (
          <div className="card p-10 text-center text-sm text-slate-500">You are all caught up!</div>
        ) : (
          items.map((n) => (
            <div
              key={n.id}
              className={`card p-4 flex items-start justify-between gap-4 ${
                !n.read ? 'border-l-4 border-l-indigo-600' : 'opacity-80'
              }`}
            >
              <div className="space-y-1">
                <p className="font-semibold text-sm">{n.title}</p>
                <p className="text-xs text-slate-600 dark:text-slate-300">{n.message}</p>
                <div className="flex items-center gap-3 pt-1 text-[11px] text-slate-400">
                  <span>{new Date(n.createdAt).toLocaleString()}</span>
                  {n.actionUrl && <Link to={n.actionUrl} className="text-indigo-600 font-medium hover:underline">Open</Link>}
                </div>
              </div>
              {!n.read && (
                <button onClick={() => markRead(n.id)} className="text-xs font-medium text-indigo-600 hover:underline shrink-0">
                  Mark read
                </button>
              )}
            </div>
          ))
        )}
      </div>
    </div>
  );
}
