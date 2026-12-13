import { useEffect, useState } from 'react';
import api from '../../api/client';

export default function AdminAiUsagePage() {
  const [logs, setLogs] = useState([]);

  useEffect(() => {
    api.get('/admin/ai-usage').then((res) => setLogs(res.data.data?.content || [])).catch(() => {});
  }, []);

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold tracking-tight">AI API &amp; NLP Engine Monitor</h1>
        <p className="text-sm text-slate-500">Audit LLM vs heuristic fallback executions, token consumption, and latency</p>
      </div>

      <div className="card overflow-x-auto">
        <table className="w-full text-sm text-left">
          <thead className="bg-slate-50 dark:bg-slate-800/60 text-xs uppercase text-slate-500">
            <tr>
              <th className="px-4 py-3">Feature</th>
              <th className="px-4 py-3">Provider</th>
              <th className="px-4 py-3">Model</th>
              <th className="px-4 py-3">Tokens</th>
              <th className="px-4 py-3">Latency</th>
              <th className="px-4 py-3">Fallback</th>
              <th className="px-4 py-3">Timestamp</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-200 dark:divide-slate-800">
            {logs.map((l) => (
              <tr key={l.id}>
                <td className="px-4 py-3 font-medium">{l.feature}</td>
                <td className="px-4 py-3 text-xs">{l.provider}</td>
                <td className="px-4 py-3 text-xs text-slate-500">{l.model}</td>
                <td className="px-4 py-3 text-xs">{l.totalTokens}</td>
                <td className="px-4 py-3 text-xs">{l.latencyMs} ms</td>
                <td className="px-4 py-3 text-xs">{l.fallbackUsed ? 'Yes' : 'No'}</td>
                <td className="px-4 py-3 text-xs text-slate-500">{new Date(l.createdAt).toLocaleString()}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}
