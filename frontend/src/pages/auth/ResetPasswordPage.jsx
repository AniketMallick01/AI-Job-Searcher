import { useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import api, { extractApiError } from '../../api/client';
import AlertBanner from '../../components/common/AlertBanner';

export default function ResetPasswordPage() {
  const [params] = useSearchParams();
  const [token, setToken] = useState(params.get('token') || '');
  const [newPassword, setNewPassword] = useState('');
  const [status, setStatus] = useState({ type: 'info', msg: '' });

  const handleSubmit = async (e) => {
    e.preventDefault();
    try {
      await api.post('/auth/reset-password', { token, newPassword });
      setStatus({ type: 'success', msg: 'Password updated! You can now sign in with your new password.' });
    } catch (err) {
      setStatus({ type: 'error', msg: extractApiError(err) });
    }
  };

  return (
    <div className="min-h-screen flex items-center justify-center bg-slate-50 dark:bg-slate-950 px-4">
      <div className="card max-w-md w-full p-6 space-y-4">
        <h1 className="text-xl font-bold">Choose a new password</h1>
        <AlertBanner type={status.type} message={status.msg} />
        <form onSubmit={handleSubmit} className="space-y-3">
          <input required value={token} onChange={(e) => setToken(e.target.value)} className="input-field" placeholder="Reset token" />
          <input type="password" required minLength={8} value={newPassword} onChange={(e) => setNewPassword(e.target.value)} className="input-field" placeholder="New password (min 8 chars)" />
          <button type="submit" className="btn-primary w-full">Update Password</button>
        </form>
        <Link to="/login" className="block text-center text-sm text-indigo-600 font-medium">Go to Sign In</Link>
      </div>
    </div>
  );
}
