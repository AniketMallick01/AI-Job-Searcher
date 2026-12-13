import { useEffect, useState } from 'react';
import { Wand2, Check, Sparkles } from 'lucide-react';
import api, { extractApiError } from '../../api/client';
import AlertBanner from '../../components/common/AlertBanner';

const ACTIONS = [
  { value: 'SUMMARY', label: 'Rewrite Professional Summary' },
  { value: 'EXPERIENCE_BULLETS', label: 'Generate Achievement Work Bullets' },
  { value: 'PROJECT_DESCRIPTION', label: 'Improve Project Description' },
  { value: 'CAREER_OBJECTIVE', label: 'Generate Career Objective' },
  { value: 'KEYWORD_OPTIMIZE', label: 'Optimize Keywords for Target Job' },
  { value: 'GRAMMAR_AUDIT', label: 'Grammar & Readability Audit' },
];

export default function AiAssistantPage() {
  const [aiStatus, setAiStatus] = useState(null);
  const [actionType, setActionType] = useState('SUMMARY');
  const [sourceText, setSourceText] = useState('');
  const [targetJobTitle, setTargetJobTitle] = useState('');
  const [targetJobDescription, setTargetJobDescription] = useState('');
  const [result, setResult] = useState(null);
  const [loading, setLoading] = useState(false);
  const [feedback, setFeedback] = useState({ type: '', msg: '' });

  useEffect(() => {
    api.get('/assistant/status').then((res) => setAiStatus(res.data.data)).catch(() => {});
  }, []);

  const handleGenerate = async (e) => {
    e.preventDefault();
    setLoading(true);
    setFeedback({ type: '', msg: '' });
    try {
      const res = await api.post('/assistant/improve', {
        actionType,
        sourceText,
        targetJobTitle,
        targetJobDescription,
      });
      setResult(res.data.data);
    } catch (err) {
      setFeedback({ type: 'error', msg: extractApiError(err) });
    } finally {
      setLoading(false);
    }
  };

  const handleApplySummaryToProfile = async () => {
    if (!result?.improvedText) return;
    try {
      const profileRes = await api.get('/profile');
      const p = profileRes.data.data;
      await api.put('/profile', {
        fullName: p.fullName,
        phone: p.phone,
        location: p.location,
        headline: p.headline,
        summary: result.improvedText,
        linkedinUrl: p.linkedinUrl,
        githubUrl: p.githubUrl,
        portfolioUrl: p.portfolioUrl,
        currentTitle: p.currentTitle,
        yearsOfExperience: p.yearsOfExperience,
      });
      setFeedback({ type: 'success', msg: 'Approved text saved to your profile summary!' });
    } catch (err) {
      setFeedback({ type: 'error', msg: extractApiError(err) });
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold tracking-tight flex items-center gap-2">
            <Wand2 className="w-6 h-6 text-indigo-600" /> AI Resume Improvement Assistant
          </h1>
          <p className="text-sm text-slate-500 dark:text-slate-400">
            Refine summaries, project descriptions, and experience bullets strictly from your verified facts
          </p>
        </div>
        {aiStatus && (
          <span className="px-3 py-1 rounded-full text-xs font-medium bg-slate-100 dark:bg-slate-800 text-slate-700 dark:text-slate-300">
            Engine: {aiStatus.externalLlmConfigured ? 'External LLM Active' : 'Built-In Java NLP Engine'}
          </span>
        )}
      </div>

      <AlertBanner type={feedback.type} message={feedback.msg} />

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <form onSubmit={handleGenerate} className="card p-5 space-y-4">
          <div>
            <label className="block text-xs font-medium text-slate-500 mb-1">Improvement Mode</label>
            <select value={actionType} onChange={(e) => setActionType(e.target.value)} className="input-field">
              {ACTIONS.map((a) => (
                <option key={a.value} value={a.value}>{a.label}</option>
              ))}
            </select>
          </div>

          <div>
            <label className="block text-xs font-medium text-slate-500 mb-1">Target Role (Optional)</label>
            <input value={targetJobTitle} onChange={(e) => setTargetJobTitle(e.target.value)} className="input-field" placeholder="e.g. Backend Java Engineer" />
          </div>

          <div>
            <label className="block text-xs font-medium text-slate-500 mb-1">Your Genuine Source Text *</label>
            <textarea
              required
              rows={6}
              value={sourceText}
              onChange={(e) => setSourceText(e.target.value)}
              placeholder="Paste your current summary, work experience notes, or project description..."
              className="input-field"
            />
          </div>

          <div>
            <label className="block text-xs font-medium text-slate-500 mb-1">Target Job Description (Optional for keyword alignment)</label>
            <textarea
              rows={3}
              value={targetJobDescription}
              onChange={(e) => setTargetJobDescription(e.target.value)}
              placeholder="Paste target job requirements..."
              className="input-field"
            />
          </div>

          <button type="submit" disabled={loading} className="btn-primary w-full py-2.5">
            <Sparkles className="w-4 h-4" />
            {loading ? 'Generating Improvements...' : 'Generate Draft for Review'}
          </button>
        </form>

        <div className="card p-5 space-y-4">
          <h2 className="font-semibold">Review &amp; Approve Output</h2>
          {result ? (
            <>
              <AlertBanner type="info" message={result.groundingNotice} />

              <div>
                <label className="block text-xs font-medium text-slate-500 mb-1">Suggested Text (Editable before approval)</label>
                <textarea
                  rows={8}
                  value={result.improvedText}
                  onChange={(e) => setResult({ ...result, improvedText: e.target.value })}
                  className="input-field font-normal"
                />
              </div>

              {result.recommendedKeywordsToWeave?.length > 0 && (
                <div className="text-xs">
                  <p className="font-semibold mb-1">Verified Matching Keywords</p>
                  <div className="flex flex-wrap gap-1.5">
                    {result.recommendedKeywordsToWeave.map((k) => (
                      <span key={k} className="px-2 py-0.5 rounded bg-emerald-50 text-emerald-700 dark:bg-emerald-950/40 dark:text-emerald-300">{k}</span>
                    ))}
                  </div>
                </div>
              )}

              {result.grammarAndReadabilityNotes?.length > 0 && (
                <div className="text-xs space-y-1 bg-slate-50 dark:bg-slate-800/40 p-3 rounded-lg">
                  <p className="font-semibold">Readability &amp; Grammar Audit</p>
                  {result.grammarAndReadabilityNotes.map((n, i) => (
                    <p key={i} className="text-slate-600 dark:text-slate-300">• {n}</p>
                  ))}
                </div>
              )}

              <div className="flex flex-wrap gap-2">
                {(actionType === 'SUMMARY' || actionType === 'CAREER_OBJECTIVE') && (
                  <button type="button" onClick={handleApplySummaryToProfile} className="btn-primary">
                    <Check className="w-4 h-4" /> Approve &amp; Save to Profile Summary
                  </button>
                )}
                <button
                  type="button"
                  onClick={() => {
                    navigator.clipboard?.writeText(result.improvedText);
                    setFeedback({ type: 'success', msg: 'Copied approved text to clipboard.' });
                  }}
                  className="btn-secondary"
                >
                  Copy to Clipboard
                </button>
              </div>
            </>
          ) : (
            <div className="py-20 text-center text-sm text-slate-500">
              Your AI-refined draft will appear here for review and approval. CareerPulse AI never fabricates credentials or employment history.
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
