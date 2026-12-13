import { useEffect, useState } from 'react';
import { UploadCloud, FileText, CheckCircle2, Trash2, Save, Sparkles } from 'lucide-react';
import api, { extractApiError } from '../../api/client';
import AlertBanner from '../../components/common/AlertBanner';

export default function ResumesPage() {
  const [resumes, setResumes] = useState([]);
  const [selected, setSelected] = useState(null);
  const [editData, setEditData] = useState(null);
  const [skillsInput, setSkillsInput] = useState('');
  const [uploading, setUploading] = useState(false);
  const [feedback, setFeedback] = useState({ type: '', msg: '' });

  const loadResumes = async () => {
    try {
      const res = await api.get('/resumes');
      const list = res.data.data || [];
      setResumes(list);
      if (list.length > 0 && !selected) {
        selectResume(list[0]);
      } else if (selected) {
        const updated = list.find((r) => r.id === selected.id) || list[0] || null;
        selectResume(updated);
      }
    } catch (err) {
      setFeedback({ type: 'error', msg: extractApiError(err) });
    }
  };

  const selectResume = (r) => {
    setSelected(r);
    if (r?.extractedData) {
      setEditData({ ...r.extractedData });
      setSkillsInput((r.extractedData.skills || []).join(', '));
    } else {
      setEditData(null);
      setSkillsInput('');
    }
  };

  useEffect(() => {
    loadResumes();
  }, []);

  const handleUpload = async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    setUploading(true);
    setFeedback({ type: '', msg: '' });
    try {
      const form = new FormData();
      form.append('file', file);
      const res = await api.post('/resumes/upload', form, {
        headers: { 'Content-Type': 'multipart/form-data' },
      });
      setFeedback({ type: 'success', msg: `Uploaded & parsed ${file.name} (v${res.data.data.versionNumber}).` });
      await loadResumes();
      selectResume(res.data.data);
    } catch (err) {
      setFeedback({ type: 'error', msg: extractApiError(err) });
    } finally {
      setUploading(false);
      e.target.value = '';
    }
  };

  const handleSaveExtracted = async () => {
    if (!selected || !editData) return;
    try {
      const payload = {
        ...editData,
        skills: skillsInput.split(',').map((s) => s.trim()).filter(Boolean),
      };
      const res = await api.put(`/resumes/${selected.id}/extracted`, payload);
      setFeedback({ type: 'success', msg: 'Reviewed resume data saved.' });
      await loadResumes();
      selectResume(res.data.data);
    } catch (err) {
      setFeedback({ type: 'error', msg: extractApiError(err) });
    }
  };

  const handleApplyToProfile = async (id) => {
    try {
      await api.post(`/resumes/${id}/apply-to-profile`);
      setFeedback({ type: 'success', msg: 'Extracted skills and summary synced to your candidate profile!' });
    } catch (err) {
      setFeedback({ type: 'error', msg: extractApiError(err) });
    }
  };

  const handleActivate = async (id) => {
    try {
      await api.patch(`/resumes/${id}/activate`);
      setFeedback({ type: 'success', msg: 'Active resume version updated.' });
      await loadResumes();
    } catch (err) {
      setFeedback({ type: 'error', msg: extractApiError(err) });
    }
  };

  const handleDelete = async (id) => {
    try {
      await api.delete(`/resumes/${id}`);
      setSelected(null);
      setFeedback({ type: 'success', msg: 'Resume version deleted.' });
      await loadResumes();
    } catch (err) {
      setFeedback({ type: 'error', msg: extractApiError(err) });
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold tracking-tight">Resumes &amp; AI Resume Parser</h1>
          <p className="text-sm text-slate-500 dark:text-slate-400">
            Upload PDF, DOCX, or DOC resumes, inspect extracted qualifications, manage version history, and sync to your profile
          </p>
        </div>
        <label className="btn-primary cursor-pointer">
          <UploadCloud className="w-4 h-4" />
          <span>{uploading ? 'Uploading & Parsing...' : 'Upload New Version'}</span>
          <input type="file" accept=".pdf,.doc,.docx" className="hidden" onChange={handleUpload} disabled={uploading} />
        </label>
      </div>

      <AlertBanner type={feedback.type} message={feedback.msg} />

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Version History */}
        <div className="card p-5 space-y-3">
          <h2 className="font-semibold">Resume Version History ({resumes.length})</h2>
          {resumes.length === 0 ? (
            <p className="text-sm text-slate-500 py-6 text-center">No resumes uploaded yet. Upload a PDF, DOCX, or DOC file to get started.</p>
          ) : (
            <div className="space-y-2.5">
              {resumes.map((r) => (
                <div
                  key={r.id}
                  onClick={() => selectResume(r)}
                  className={`p-3.5 rounded-lg border cursor-pointer transition-colors ${
                    selected?.id === r.id
                      ? 'border-indigo-500 bg-indigo-50/60 dark:bg-indigo-950/30'
                      : 'border-slate-200 dark:border-slate-800 hover:bg-slate-50 dark:hover:bg-slate-800/40'
                  }`}
                >
                  <div className="flex items-start justify-between gap-2">
                    <div className="flex items-center gap-2 min-w-0">
                      <FileText className="w-4 h-4 text-indigo-600 shrink-0" />
                      <div className="min-w-0">
                        <p className="text-sm font-semibold truncate">{r.originalFileName}</p>
                        <p className="text-xs text-slate-500">v{r.versionNumber} • {r.fileType} • {(r.fileSizeBytes / 1024).toFixed(1)} KB</p>
                      </div>
                    </div>
                    {r.active && (
                      <span className="px-2 py-0.5 text-[10px] font-bold uppercase rounded-full bg-emerald-100 text-emerald-700 dark:bg-emerald-950 dark:text-emerald-300">
                        Active
                      </span>
                    )}
                  </div>

                  <div className="flex items-center gap-2 mt-3">
                    {!r.active && (
                      <button
                        type="button"
                        onClick={(e) => { e.stopPropagation(); handleActivate(r.id); }}
                        className="text-xs font-medium text-indigo-600 hover:underline"
                      >
                        Set Active
                      </button>
                    )}
                    <button
                      type="button"
                      onClick={(e) => { e.stopPropagation(); handleDelete(r.id); }}
                      className="text-xs font-medium text-rose-600 hover:underline ml-auto inline-flex items-center gap-1"
                    >
                      <Trash2 className="w-3 h-3" /> Delete
                    </button>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>

        {/* Extracted Data Review & Editor */}
        <div className="card p-5 sm:p-6 lg:col-span-2 space-y-5">
          {selected && editData ? (
            <>
              <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 pb-3 border-b border-slate-200 dark:border-slate-800">
                <div>
                  <h2 className="font-semibold text-lg">Extracted Resume Intelligence (v{selected.versionNumber})</h2>
                  <p className="text-xs text-slate-500">
                    Parser: {editData.aiProvider} • Confidence: {editData.confidenceScore}% •{' '}
                    {editData.userReviewed ? 'Reviewed by you' : 'Pending review'}
                  </p>
                </div>
                <div className="flex items-center gap-2">
                  <button onClick={() => handleApplyToProfile(selected.id)} className="btn-secondary">
                    <Sparkles className="w-4 h-4 text-indigo-600" /> Sync to Profile
                  </button>
                  <button onClick={handleSaveExtracted} className="btn-primary">
                    <Save className="w-4 h-4" /> Save Review
                  </button>
                </div>
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                <div>
                  <label className="block text-xs font-medium text-slate-500 mb-1">Candidate Name</label>
                  <input value={editData.candidateName || ''} onChange={(e) => setEditData({ ...editData, candidateName: e.target.value })} className="input-field" />
                </div>
                <div>
                  <label className="block text-xs font-medium text-slate-500 mb-1">Email</label>
                  <input value={editData.email || ''} onChange={(e) => setEditData({ ...editData, email: e.target.value })} className="input-field" />
                </div>
                <div>
                  <label className="block text-xs font-medium text-slate-500 mb-1">Phone</label>
                  <input value={editData.phone || ''} onChange={(e) => setEditData({ ...editData, phone: e.target.value })} className="input-field" />
                </div>
                <div>
                  <label className="block text-xs font-medium text-slate-500 mb-1">Location</label>
                  <input value={editData.location || ''} onChange={(e) => setEditData({ ...editData, location: e.target.value })} className="input-field" />
                </div>
              </div>

              <div>
                <label className="block text-xs font-medium text-slate-500 mb-1">Professional Summary</label>
                <textarea rows={3} value={editData.summary || ''} onChange={(e) => setEditData({ ...editData, summary: e.target.value })} className="input-field" />
              </div>

              <div>
                <label className="block text-xs font-medium text-slate-500 mb-1">Extracted Skills (comma-separated)</label>
                <textarea rows={2} value={skillsInput} onChange={(e) => setSkillsInput(e.target.value)} className="input-field" />
              </div>

              <div className="grid grid-cols-1 md:grid-cols-2 gap-4 text-xs">
                <div className="p-3.5 rounded-lg bg-slate-50 dark:bg-slate-800/40 space-y-1.5">
                  <p className="font-semibold text-sm">Detected Experience ({editData.experience?.length || 0})</p>
                  {(editData.experience || []).map((exp, idx) => (
                    <div key={idx} className="border-b border-slate-200 dark:border-slate-700 pb-1.5 last:border-none">
                      <p className="font-medium">{exp.title} {exp.company ? `@ ${exp.company}` : ''}</p>
                      <p className="text-slate-500 line-clamp-2">{exp.description}</p>
                    </div>
                  ))}
                </div>

                <div className="p-3.5 rounded-lg bg-slate-50 dark:bg-slate-800/40 space-y-1.5">
                  <p className="font-semibold text-sm">Education &amp; Suggested Roles</p>
                  {(editData.education || []).map((ed, idx) => (
                    <p key={idx} className="text-slate-700 dark:text-slate-300">• {ed.institution} {ed.degree ? `— ${ed.degree}` : ''}</p>
                  ))}
                  <div className="pt-2 flex flex-wrap gap-1">
                    {(editData.careerInterests || []).map((role) => (
                      <span key={role} className="px-2 py-0.5 rounded bg-indigo-100 text-indigo-700 dark:bg-indigo-950 dark:text-indigo-300">
                        {role}
                      </span>
                    ))}
                  </div>
                </div>
              </div>
            </>
          ) : (
            <div className="py-16 text-center text-sm text-slate-500">
              Select a resume version or upload a new resume to inspect and edit extracted information.
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
