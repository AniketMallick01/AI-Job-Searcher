import { useEffect, useState } from 'react';
import api, { extractApiError } from '../../api/client';
import AlertBanner from '../../components/common/AlertBanner';

export default function AdminSettingsPage() {
  const [settings, setSettings] = useState([]);
  const [values, setValues] = useState({});
  const [feedback, setFeedback] = useState({ type: '', msg: '' });

  useEffect(() => {
    api.get('/admin/settings').then((res) => {
      const list = res.data.data || [];
      setSettings(list);
      const map = {};
      list.forEach((s) => { map[s.settingKey] = s.settingValue; });
      setValues(map);
    }).catch(() => {});
  }, []);

  const saveSetting = async (key) => {
    try {
      await api.put('/admin/settings', { settingKey: key, settingValue: values[key] });
      setFeedback({ type: 'success', msg: `Updated setting '${key}'.` });
    } catch (err) {
      setFeedback({ type: 'error', msg: extractApiError(err) });
    }
  };

  return (
    <div className="space-y-6 max-w-4xl">
      <h1 className="text-2xl font-bold tracking-tight">Platform Settings</h1>
      <AlertBanner type={feedback.type} message={feedback.msg} />

      <div className="space-y-3">
        {settings.map((s) => (
          <div key={s.settingKey} className="card p-4 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
            <div className="flex-1">
              <p className="font-mono text-xs font-bold text-indigo-600">{s.settingKey}</p>
              <p className="text-xs text-slate-500 mt-0.5">{s.description}</p>
            </div>
            <div className="flex items-center gap-2 sm:w-80">
              <input
                value={values[s.settingKey] || ''}
                onChange={(e) => setValues({ ...values, [s.settingKey]: e.target.value })}
                className="input-field text-xs"
              />
              <button onClick={() => saveSetting(s.settingKey)} className="btn-primary text-xs shrink-0">Save</button>
            </div>
          </div>
        ))}
      </div>
    </div>
  );
}
