import { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { ShieldCheck, Download, UploadCloud, CheckCircle2, AlertTriangle, Info } from 'lucide-react';
import api, { extractApiError } from '../../api/client';
import ScoreRing from '../../components/common/ScoreRing';
import AlertBanner from '../../components/common/AlertBanner';

export default function AtsCheckerPage() {
  const [searchParams] = useSearchParams();
  const [resumes, setResumes] = useState([]);
  const [reports, setReports] = useState([]);
  const [selectedResumeId, setSelectedResumeId] = useState('');
  const [uploadFile, setUploadFile] = useState(null);
  const [targetJobTitle, setTargetJobTitle] = useState('');
  const [jobDescriptionText, setJobDescriptionText] = useState('');
  const [activeReport, setActiveReport] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    api.get('/resumes').then((res) => {
      const list = res.data.data || [];
      setResumes(list);
      const active = list.find((r) => r.active) || list[0];
      if (active) setSelectedResumeId(String(active.id));
    }).catch(() => {});

    api.get('/ats/reports').then((res) => {
      const list = res.data.data || [];
      setReports(list);
      if (list.length > 0) setActiveReport(list[0]);
    }).catch(() => {});

    const jobId = searchParams.get('jobId');
    if (jobId) {
      api.get(`/jobs/${jobId}`).then((res) => {
        const j = res.data.data;
        setTargetJobTitle(j.title);
        setJobDescriptionText(`${j.title} at ${j.company.name}\n\n${j.description}\n\nRequirements:\n${j.requirements || ''}`);
      }).catch(() => {});
    }
  }, [searchParams]);

  const handleAnalyze = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      let res;
      if (uploadFile) {
        const form = new FormData();
        form.append('file', uploadFile);
        form.append('targetJobTitle', targetJobTitle);
        form.append('jobDescriptionText', jobDescriptionText);
        res = await api.post('/ats/analyze-upload', form, { headers: { 'Content-Type': 'multipart/form-data' } });
        setUploadFile(null);
        api.get('/resumes').then((r) => setResumes(r.data.data || [])).catch(() => {});
      } else {
        res = await api.post('/ats/analyze', {
          resumeId: selectedResumeId ? Number(selectedResumeId) : null,
          jobId: searchParams.get('jobId') ? Number(searchParams.get('jobId')) : null,
          targetJobTitle,
          jobDescriptionText,
        });
      }
      const created = res.data.data;
      setActiveReport(created);
      setReports((prev) => [created, ...prev]);
    } catch (err) {
      setError(extractApiError(err));
    } finally {
      setLoading(false);
    }
  };

  const handleDownloadPdf = async (reportId) => {
    try {
      const res = await api.get(`/ats/reports/${reportId}/pdf`, { responseType: 'blob' });
      const url = window.URL.createObjectURL(new Blob([res.data], { type: 'application/pdf' }));
      const link = document.createElement('a');
      link.href = url;
      link.setAttribute('download', `ats-report-${reportId}.pdf`);
      document.body.appendChild(link);
      link.click();
      link.remove();
      window.URL.revokeObjectURL(url);
    } catch (err) {
      setError(extractApiError(err));
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold tracking-tight flex items-center gap-2">
          <ShieldCheck className="w-6 h-6 text-indigo-600" /> Resume ATS Compatibility Checker
        </h1>
        <p className="text-sm text-slate-500 dark:text-slate-400">
          Benchmark your resume against any target job description, inspect missing keywords, and export a detailed PDF report
        </p>
      </div>

      <AlertBanner type="error" message={error} />

      <div className="grid grid-cols-1 lg:grid-cols-5 gap-6">
        {/* Input Form */}
        <form onSubmit={handleAnalyze} className="card p-5 space-y-4 lg:col-span-2 h-fit">
          <h2 className="font-semibold">Run New ATS Analysis</h2>

          <div>
            <label className="block text-xs font-medium text-slate-500 mb-1">Select Uploaded Resume</label>
            <select
              value={selectedResumeId}
              onChange={(e) => setSelectedResumeId(e.target.value)}
              disabled={!!uploadFile}
              className="input-field"
            >
              <option value="">Use active resume</option>
              {resumes.map((r) => (
                <option key={r.id} value={r.id}>
                  v{r.versionNumber} — {r.originalFileName} {r.active ? '(Active)' : ''}
                </option>
              ))}
            </select>
          </div>

          <div className="p-3 rounded-lg border border-dashed border-slate-300 dark:border-slate-700 text-center space-y-1.5">
            <label className="cursor-pointer inline-flex items-center gap-1.5 text-xs font-medium text-indigo-600">
              <UploadCloud className="w-4 h-4" />
              <span>{uploadFile ? uploadFile.name : 'Or upload a resume directly (PDF/DOCX/DOC)'}</span>
              <input type="file" accept=".pdf,.doc,.docx" className="hidden" onChange={(e) => setUploadFile(e.target.files?.[0] || null)} />
            </label>
            {uploadFile && (
              <button type="button" onClick={() => setUploadFile(null)} className="block mx-auto text-[11px] text-rose-500 hover:underline">
                Clear file
              </button>
            )}
          </div>

          <div>
            <label className="block text-xs font-medium text-slate-500 mb-1">Target Job Title</label>
            <input
              value={targetJobTitle}
              onChange={(e) => setTargetJobTitle(e.target.value)}
              placeholder="e.g. Senior Java Backend Developer"
              className="input-field"
            />
          </div>

          <div>
            <label className="block text-xs font-medium text-slate-500 mb-1">Target Job Description *</label>
            <textarea
              required
              rows={7}
              value={jobDescriptionText}
              onChange={(e) => setJobDescriptionText(e.target.value)}
              placeholder="Paste the complete job description, required skills, and qualifications..."
              className="input-field"
            />
          </div>

          <button type="submit" disabled={loading} className="btn-primary w-full py-2.5">
            {loading ? 'Analyzing Compatibility...' : 'Analyze ATS Compatibility'}
          </button>

          {reports.length > 0 && (
            <div className="pt-3 border-t border-slate-200 dark:border-slate-800 space-y-2">
              <p className="text-xs font-semibold text-slate-500">Recent Reports</p>
              <div className="space-y-1.5 max-h-48 overflow-y-auto">
                {reports.map((rep) => (
                  <button
                    type="button"
                    key={rep.id}
                    onClick={() => setActiveReport(rep)}
                    className={`w-full text-left px-3 py-2 rounded-lg text-xs flex items-center justify-between border ${
                      activeReport?.id === rep.id
                        ? 'border-indigo-500 bg-indigo-50/50 dark:bg-indigo-950/30'
                        : 'border-slate-200 dark:border-slate-800'
                    }`}
                  >
                    <span className="truncate font-medium">{rep.targetJobTitle || 'ATS Check'}</span>
                    <span className="font-bold text-indigo-600 ml-2">{rep.overallScore}/100</span>
                  </button>
                ))}
              </div>
            </div>
          )}
        </form>

        {/* Report Display */}
        <div className="card p-5 sm:p-6 lg:col-span-3 space-y-5">
          {activeReport ? (
            <>
              <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 pb-4 border-b border-slate-200 dark:border-slate-800">
                <div className="flex items-center gap-4">
                  <ScoreRing score={activeReport.overallScore} size={84} />
                  <div>
                    <h2 className="text-lg font-bold">{activeReport.targetJobTitle || 'ATS Report'}</h2>
                    <p className="text-xs text-slate-500">
                      Resume: {activeReport.resumeFileName || 'Uploaded file'} • Formatting: {activeReport.formattingRating}
                    </p>
                    <p className="text-xs mt-1">
                      Contact Validation:{' '}
                      <span className={activeReport.contactValid ? 'text-emerald-600 font-semibold' : 'text-amber-600 font-semibold'}>
                        {activeReport.contactValid ? 'Valid (Email & Phone Detected)' : 'Incomplete Contact Info'}
                      </span>
                    </p>
                  </div>
                </div>
                <button onClick={() => handleDownloadPdf(activeReport.id)} className="btn-secondary shrink-0">
                  <Download className="w-4 h-4" /> Download PDF
                </button>
              </div>

              {/* Disclaimer */}
              <div className="p-3 rounded-lg bg-amber-50/80 dark:bg-amber-950/30 border border-amber-200 dark:border-amber-800 text-xs text-amber-800 dark:text-amber-300 flex items-start gap-2">
                <Info className="w-4 h-4 shrink-0 mt-0.5" />
                <span>{activeReport.disclaimer}</span>
              </div>

              {/* Category Bars */}
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 text-xs">
                {[
                  ['Skills Compatibility', activeReport.skillsScore],
                  ['Keyword Compatibility', activeReport.keywordScore],
                  ['Experience Relevance', activeReport.experienceScore],
                  ['Education Compatibility', activeReport.educationScore],
                  ['Formatting & Readability', activeReport.formattingScore],
                ].map(([label, val]) => (
                  <div key={label} className="p-3 rounded-lg bg-slate-50 dark:bg-slate-800/40 space-y-1.5">
                    <div className="flex justify-between font-medium">
                      <span>{label}</span>
                      <span>{val}%</span>
                    </div>
                    <div className="h-2 rounded-full bg-slate-200 dark:bg-slate-700 overflow-hidden">
                      <div className="h-full bg-indigo-600 rounded-full" style={{ width: `${val}%` }} />
                    </div>
                  </div>
                ))}
              </div>

              <p className="text-sm text-slate-700 dark:text-slate-300">{activeReport.summaryFeedback}</p>

              {/* Skills & Keywords */}
              <div className="grid grid-cols-1 md:grid-cols-2 gap-4 text-xs">
                <div>
                  <p className="font-semibold text-emerald-700 dark:text-emerald-400 flex items-center gap-1 mb-1.5">
                    <CheckCircle2 className="w-3.5 h-3.5" /> Matched Skills ({activeReport.matchedSkills?.length || 0})
                  </p>
                  <div className="flex flex-wrap gap-1.5">
                    {(activeReport.matchedSkills || []).map((s) => (
                      <span key={s} className="px-2 py-0.5 rounded bg-emerald-50 text-emerald-700 dark:bg-emerald-950/40 dark:text-emerald-300">{s}</span>
                    ))}
                  </div>
                </div>
                <div>
                  <p className="font-semibold text-rose-700 dark:text-rose-400 flex items-center gap-1 mb-1.5">
                    <AlertTriangle className="w-3.5 h-3.5" /> Missing Skills ({activeReport.missingSkills?.length || 0})
                  </p>
                  <div className="flex flex-wrap gap-1.5">
                    {(activeReport.missingSkills || []).map((s) => (
                      <span key={s} className="px-2 py-0.5 rounded bg-rose-50 text-rose-700 dark:bg-rose-950/40 dark:text-rose-300">{s}</span>
                    ))}
                  </div>
                </div>
              </div>

              {activeReport.missingKeywords?.length > 0 && (
                <div className="text-xs">
                  <p className="font-semibold text-amber-700 dark:text-amber-400 mb-1.5">Missing JD Keywords</p>
                  <div className="flex flex-wrap gap-1.5">
                    {activeReport.missingKeywords.map((kw) => (
                      <span key={kw} className="px-2 py-0.5 rounded bg-amber-50 text-amber-700 dark:bg-amber-950/40 dark:text-amber-300">{kw}</span>
                    ))}
                  </div>
                </div>
              )}

              <div className="space-y-2 text-xs pt-2 border-t border-slate-200 dark:border-slate-800">
                <p className="font-semibold text-sm">Actionable Improvement Suggestions</p>
                <ul className="space-y-1.5 text-slate-600 dark:text-slate-300">
                  {(activeReport.suggestions || []).map((s, idx) => (
                    <li key={idx}>• {s}</li>
                  ))}
                </ul>
              </div>
            </>
          ) : (
            <div className="py-20 text-center text-sm text-slate-500">
              Submit a resume and target job description on the left to generate a comprehensive ATS compatibility report.
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
