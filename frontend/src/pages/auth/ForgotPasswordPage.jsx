import { useState } from 'react';
import { Link } from 'react-router-dom';
import api, { extractApiError } from '../../api/client';
import AlertBanner from '../../components/common/AlertBanner';

export default function ForgotPasswordPage() {
  const [email, setEmail] = useState('');
  const [status, setStatus] = useState({ type: 'info', msg: '' });
  const [loading, setLoading] = useState(false);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setLoading(true);
    try {
      const res = await api.post('/auth/forgot-password', { email });
      setStatus({ type: 'success', msg: res.data.message });
    } catch (err) {
      setStatus({ type: 'error', msg: extractApiError(err) });
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="min-h-screen flex items-center justify-center bg-slate-50 dark:bg-slate-950 px-4">
      <div className="card max-w-md w-full p-6 space-y-4">
        <h1 className="text-xl font-bold">Reset your password</h1>
        <p className="text-sm text-slate-500">Enter your email address to receive password reset instructions.</p>
        <AlertBanner type={status.type} message={status.msg} />
        <form onSubmit={handleSubmit} className="space-y-4">
          <input type="email" required value={email} onChange={(e) => setEmail(e.target.value)} className="input-field" placeholder="you@example.com" />
          <button type="submit" disabled={loading} className="btn-primary w-full">
            {loading ? 'Sending...' : 'Send Reset Instructions'}
          </button>
        </form>
        <Link to="/login" className="block text-center text-sm text-indigo-600 font-medium">Back to Sign In</Link>
      </div>
    </div>
  );
}
