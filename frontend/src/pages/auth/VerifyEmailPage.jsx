import { useEffect, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import api, { extractApiError } from '../../api/client';
import AlertBanner from '../../components/common/AlertBanner';

export default function VerifyEmailPage() {
  const [params] = useSearchParams();
  const [token, setToken] = useState(params.get('token') || '');
  const [status, setStatus] = useState({ type: 'info', msg: '' });

  useEffect(() => {
    const urlToken = params.get('token');
    if (urlToken) {
      api.post('/auth/verify-email', { token: urlToken })
        .then(() => setStatus({ type: 'success', msg: 'Your email has been verified successfully!' }))
        .catch((err) => setStatus({ type: 'error', msg: extractApiError(err) }));
    }
  }, [params]);

  const handleSubmit = async (e) => {
    e.preventDefault();
    try {
      await api.post('/auth/verify-email', { token });
      setStatus({ type: 'success', msg: 'Email verified successfully!' });
    } catch (err) {
      setStatus({ type: 'error', msg: extractApiError(err) });
    }
  };

  return (
    <div className="min-h-screen flex items-center justify-center bg-slate-50 dark:bg-slate-950 px-4">
      <div className="card max-w-md w-full p-6 space-y-4">
        <h1 className="text-xl font-bold">Verify Email Address</h1>
        <AlertBanner type={status.type} message={status.msg} />
        <form onSubmit={handleSubmit} className="space-y-3">
          <input value={token} onChange={(e) => setToken(e.target.value)} className="input-field" placeholder="Paste verification token" required />
          <button type="submit" className="btn-primary w-full">Verify Email</button>
        </form>
        <Link to="/login" className="block text-center text-sm text-indigo-600 font-medium">Return to Sign In</Link>
      </div>
    </div>
  );
}
