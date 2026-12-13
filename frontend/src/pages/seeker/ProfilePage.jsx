import { useEffect, useState } from 'react';
import { Plus, Trash2, Save, CheckCircle2 } from 'lucide-react';
import api, { extractApiError } from '../../api/client';
import { useAuth } from '../../context/AuthContext';
import AlertBanner from '../../components/common/AlertBanner';

export default function ProfilePage() {
  const { updateUserSummary } = useAuth();
  const [profile, setProfile] = useState(null);
  const [form, setForm] = useState({});
  const [prefs, setPrefs] = useState({
    preferredRoles: '',
    preferredIndustries: '',
    preferredLocations: '',
    employmentTypes: 'FULL_TIME',
    expectedSalaryMin: '',
    expectedSalaryMax: '',
    remotePreference: 'ANY',
    emailNotificationsEnabled: true,
  });
  const [newSkill, setNewSkill] = useState('');
  const [newEdu, setNewEdu] = useState({ institution: '', degree: '', fieldOfStudy: '', gradeOrGpa: '' });
  const [newExp, setNewExp] = useState({ companyName: '', jobTitle: '', location: '', description: '' });
  const [newProj, setNewProj] = useState({ title: '', techStack: '', description: '' });
  const [newCert, setNewCert] = useState({ name: '', issuingOrganization: '' });
  const [feedback, setFeedback] = useState({ type: '', msg: '' });

  const loadProfile = async () => {
    try {
      const res = await api.get('/profile');
      const p = res.data.data;
      setProfile(p);
      setForm({
        fullName: p.fullName || '',
        phone: p.phone || '',
        location: p.location || '',
        headline: p.headline || '',
        summary: p.summary || '',
        linkedinUrl: p.linkedinUrl || '',
        githubUrl: p.githubUrl || '',
        portfolioUrl: p.portfolioUrl || '',
        currentTitle: p.currentTitle || '',
        yearsOfExperience: p.yearsOfExperience ?? 0,
      });
      setPrefs({
        preferredRoles: (p.preferences?.preferredRoles || []).join(', '),
        preferredIndustries: (p.preferences?.preferredIndustries || []).join(', '),
        preferredLocations: (p.preferences?.preferredLocations || []).join(', '),
        employmentTypes: (p.preferences?.employmentTypes || ['FULL_TIME']).join(', '),
        expectedSalaryMin: p.preferences?.expectedSalaryMin ?? '',
        expectedSalaryMax: p.preferences?.expectedSalaryMax ?? '',
        remotePreference: p.preferences?.remotePreference || 'ANY',
        emailNotificationsEnabled: p.preferences?.emailNotificationsEnabled ?? true,
      });
    } catch (err) {
      setFeedback({ type: 'error', msg: extractApiError(err) });
    }
  };

  useEffect(() => {
    loadProfile();
  }, []);

  const saveBasic = async (e) => {
    e.preventDefault();
    try {
      const res = await api.put('/profile', form);
      updateUserSummary({ fullName: res.data.data.fullName });
      setFeedback({ type: 'success', msg: 'Profile updated successfully.' });
      loadProfile();
    } catch (err) {
      setFeedback({ type: 'error', msg: extractApiError(err) });
    }
  };

  const savePrefs = async (e) => {
    e.preventDefault();
    try {
      await api.put('/profile/preferences', {
        preferredRoles: prefs.preferredRoles.split(',').map((s) => s.trim()).filter(Boolean),
        preferredIndustries: prefs.preferredIndustries.split(',').map((s) => s.trim()).filter(Boolean),
        preferredLocations: prefs.preferredLocations.split(',').map((s) => s.trim()).filter(Boolean),
        employmentTypes: prefs.employmentTypes.split(',').map((s) => s.trim()).filter(Boolean),
        expectedSalaryMin: prefs.expectedSalaryMin ? Number(prefs.expectedSalaryMin) : null,
        expectedSalaryMax: prefs.expectedSalaryMax ? Number(prefs.expectedSalaryMax) : null,
        remotePreference: prefs.remotePreference,
        emailNotificationsEnabled: prefs.emailNotificationsEnabled,
      });
      setFeedback({ type: 'success', msg: 'Career preferences saved.' });
      loadProfile();
    } catch (err) {
      setFeedback({ type: 'error', msg: extractApiError(err) });
    }
  };

  const addSkill = async (e) => {
    e.preventDefault();
    if (!newSkill.trim()) return;
    try {
      await api.post('/profile/skills', { name: newSkill.trim(), proficiencyLevel: 'ADVANCED' });
      setNewSkill('');
      loadProfile();
    } catch (err) {
      setFeedback({ type: 'error', msg: extractApiError(err) });
    }
  };

  const removeSkill = async (id) => {
    await api.delete(`/profile/skills/${id}`);
    loadProfile();
  };

  const addEdu = async (e) => {
    e.preventDefault();
    await api.post('/profile/education', newEdu);
    setNewEdu({ institution: '', degree: '', fieldOfStudy: '', gradeOrGpa: '' });
    loadProfile();
  };

  const addExp = async (e) => {
    e.preventDefault();
    await api.post('/profile/experience', newExp);
    setNewExp({ companyName: '', jobTitle: '', location: '', description: '' });
    loadProfile();
  };

  const addProj = async (e) => {
    e.preventDefault();
    await api.post('/profile/projects', newProj);
    setNewProj({ title: '', techStack: '', description: '' });
    loadProfile();
  };

  const addCert = async (e) => {
    e.preventDefault();
    await api.post('/profile/certifications', newCert);
    setNewCert({ name: '', issuingOrganization: '' });
    loadProfile();
  };

  if (!profile) return <div className="py-12 text-center text-sm text-slate-500">Loading profile...</div>;

  return (
    <div className="space-y-6 max-w-5xl mx-auto">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold tracking-tight">Candidate Profile &amp; Preferences</h1>
          <p className="text-sm text-slate-500">Profile completion: <span className="font-bold text-indigo-600">{profile.profileCompletionPct}%</span></p>
        </div>
        {profile.emailVerified ? (
          <span className="inline-flex items-center gap-1.5 text-xs font-semibold text-emerald-600"><CheckCircle2 className="w-4 h-4" /> Email Verified</span>
        ) : (
          <button
            onClick={() => api.post('/auth/resend-verification').then((r) => setFeedback({ type: 'info', msg: r.data.message }))}
            className="btn-secondary text-xs"
          >
            Request Email Verification
          </button>
        )}
      </div>

      <AlertBanner type={feedback.type} message={feedback.msg} />

      {/* Personal Info */}
      <form onSubmit={saveBasic} className="card p-6 space-y-4">
        <div className="flex items-center justify-between">
          <h2 className="font-semibold text-lg">Personal &amp; Contact Information</h2>
          <button type="submit" className="btn-primary"><Save className="w-4 h-4" /> Save Profile</button>
        </div>
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
          <input required value={form.fullName} onChange={(e) => setForm({ ...form, fullName: e.target.value })} placeholder="Full Name" className="input-field" />
          <input value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} placeholder="Phone" className="input-field" />
          <input value={form.location} onChange={(e) => setForm({ ...form, location: e.target.value })} placeholder="City, Country" className="input-field" />
          <input value={form.currentTitle} onChange={(e) => setForm({ ...form, currentTitle: e.target.value })} placeholder="Current Job Title" className="input-field" />
          <input type="number" step="0.5" min="0" value={form.yearsOfExperience} onChange={(e) => setForm({ ...form, yearsOfExperience: e.target.value })} placeholder="Years of Experience" className="input-field" />
          <input value={form.headline} onChange={(e) => setForm({ ...form, headline: e.target.value })} placeholder="Professional Headline" className="input-field" />
          <input value={form.linkedinUrl} onChange={(e) => setForm({ ...form, linkedinUrl: e.target.value })} placeholder="LinkedIn URL" className="input-field" />
          <input value={form.githubUrl} onChange={(e) => setForm({ ...form, githubUrl: e.target.value })} placeholder="GitHub URL" className="input-field" />
          <input value={form.portfolioUrl} onChange={(e) => setForm({ ...form, portfolioUrl: e.target.value })} placeholder="Portfolio URL" className="input-field" />
        </div>
        <textarea rows={3} value={form.summary} onChange={(e) => setForm({ ...form, summary: e.target.value })} placeholder="Professional Summary" className="input-field" />
      </form>

      {/* Skills */}
      <div className="card p-6 space-y-4">
        <h2 className="font-semibold text-lg">Technical &amp; Professional Skills</h2>
        <form onSubmit={addSkill} className="flex gap-2">
          <input value={newSkill} onChange={(e) => setNewSkill(e.target.value)} placeholder="Add skill (e.g. Java, Spring Boot, SQL, React)" className="input-field" />
          <button type="submit" className="btn-primary shrink-0"><Plus className="w-4 h-4" /> Add</button>
        </form>
        <div className="flex flex-wrap gap-2">
          {(profile.skills || []).map((s) => (
            <span key={s.id} className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full text-xs font-medium bg-indigo-50 text-indigo-700 dark:bg-indigo-950/50 dark:text-indigo-300 border border-indigo-200 dark:border-indigo-800">
              {s.name}
              <button onClick={() => removeSkill(s.id)} className="hover:text-rose-600"><Trash2 className="w-3 h-3" /></button>
            </span>
          ))}
        </div>
      </div>

      {/* Career Preferences */}
      <form onSubmit={savePrefs} className="card p-6 space-y-4">
        <div className="flex items-center justify-between">
          <h2 className="font-semibold text-lg">Job Preferences &amp; Alerts</h2>
          <button type="submit" className="btn-primary"><Save className="w-4 h-4" /> Save Preferences</button>
        </div>
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
          <div>
            <label className="block text-xs text-slate-500 mb-1">Preferred Roles (comma-separated)</label>
            <input value={prefs.preferredRoles} onChange={(e) => setPrefs({ ...prefs, preferredRoles: e.target.value })} className="input-field" placeholder="Java Developer, Backend Engineer" />
          </div>
          <div>
            <label className="block text-xs text-slate-500 mb-1">Preferred Locations (comma-separated)</label>
            <input value={prefs.preferredLocations} onChange={(e) => setPrefs({ ...prefs, preferredLocations: e.target.value })} className="input-field" placeholder="Remote, Austin, New York" />
          </div>
          <div>
            <label className="block text-xs text-slate-500 mb-1">Expected Min Salary (USD)</label>
            <input type="number" value={prefs.expectedSalaryMin} onChange={(e) => setPrefs({ ...prefs, expectedSalaryMin: e.target.value })} className="input-field" />
          </div>
          <div>
            <label className="block text-xs text-slate-500 mb-1">Remote Preference</label>
            <select value={prefs.remotePreference} onChange={(e) => setPrefs({ ...prefs, remotePreference: e.target.value })} className="input-field">
              <option value="ANY">Any</option>
              <option value="REMOTE">Remote</option>
              <option value="HYBRID">Hybrid</option>
              <option value="ONSITE">Onsite</option>
            </select>
          </div>
        </div>
        <label className="inline-flex items-center gap-2 text-sm">
          <input type="checkbox" checked={prefs.emailNotificationsEnabled} onChange={(e) => setPrefs({ ...prefs, emailNotificationsEnabled: e.target.checked })} />
          Enable email notifications for job matches and status updates
        </label>
      </form>

      {/* Education & Experience */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <div className="card p-5 space-y-4">
          <h2 className="font-semibold">Education</h2>
          <form onSubmit={addEdu} className="space-y-2">
            <input required value={newEdu.institution} onChange={(e) => setNewEdu({ ...newEdu, institution: e.target.value })} placeholder="Institution" className="input-field" />
            <div className="grid grid-cols-2 gap-2">
              <input required value={newEdu.degree} onChange={(e) => setNewEdu({ ...newEdu, degree: e.target.value })} placeholder="Degree" className="input-field" />
              <input value={newEdu.fieldOfStudy} onChange={(e) => setNewEdu({ ...newEdu, fieldOfStudy: e.target.value })} placeholder="Field of Study" className="input-field" />
            </div>
            <button type="submit" className="btn-secondary w-full"><Plus className="w-4 h-4" /> Add Education</button>
          </form>
          <div className="space-y-2 text-sm">
            {(profile.education || []).map((ed) => (
              <div key={ed.id} className="p-3 rounded-lg bg-slate-50 dark:bg-slate-800/40 flex justify-between">
                <div>
                  <p className="font-semibold">{ed.degree} {ed.fieldOfStudy ? `in ${ed.fieldOfStudy}` : ''}</p>
                  <p className="text-xs text-slate-500">{ed.institution}</p>
                </div>
                <button onClick={() => api.delete(`/profile/education/${ed.id}`).then(loadProfile)} className="text-rose-500"><Trash2 className="w-4 h-4" /></button>
              </div>
            ))}
          </div>
        </div>

        <div className="card p-5 space-y-4">
          <h2 className="font-semibold">Work Experience</h2>
          <form onSubmit={addExp} className="space-y-2">
            <div className="grid grid-cols-2 gap-2">
              <input required value={newExp.jobTitle} onChange={(e) => setNewExp({ ...newExp, jobTitle: e.target.value })} placeholder="Job Title" className="input-field" />
              <input required value={newExp.companyName} onChange={(e) => setNewExp({ ...newExp, companyName: e.target.value })} placeholder="Company" className="input-field" />
            </div>
            <textarea rows={2} value={newExp.description} onChange={(e) => setNewExp({ ...newExp, description: e.target.value })} placeholder="Responsibilities & achievements" className="input-field" />
            <button type="submit" className="btn-secondary w-full"><Plus className="w-4 h-4" /> Add Experience</button>
          </form>
          <div className="space-y-2 text-sm">
            {(profile.workExperience || []).map((w) => (
              <div key={w.id} className="p-3 rounded-lg bg-slate-50 dark:bg-slate-800/40 flex justify-between gap-2">
                <div>
                  <p className="font-semibold">{w.jobTitle} • {w.companyName}</p>
                  <p className="text-xs text-slate-500">{w.description}</p>
                </div>
                <button onClick={() => api.delete(`/profile/experience/${w.id}`).then(loadProfile)} className="text-rose-500 shrink-0"><Trash2 className="w-4 h-4" /></button>
              </div>
            ))}
          </div>
        </div>
      </div>

      {/* Projects & Certifications */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <div className="card p-5 space-y-4">
          <h2 className="font-semibold">Projects</h2>
          <form onSubmit={addProj} className="space-y-2">
            <input required value={newProj.title} onChange={(e) => setNewProj({ ...newProj, title: e.target.value })} placeholder="Project Title" className="input-field" />
            <input value={newProj.techStack} onChange={(e) => setNewProj({ ...newProj, techStack: e.target.value })} placeholder="Tech Stack (Java, React, MySQL)" className="input-field" />
            <button type="submit" className="btn-secondary w-full"><Plus className="w-4 h-4" /> Add Project</button>
          </form>
          {(profile.projects || []).map((pr) => (
            <div key={pr.id} className="p-3 rounded-lg bg-slate-50 dark:bg-slate-800/40 flex justify-between text-sm">
              <div>
                <p className="font-semibold">{pr.title}</p>
                <p className="text-xs text-slate-500">{pr.techStack}</p>
              </div>
              <button onClick={() => api.delete(`/profile/projects/${pr.id}`).then(loadProfile)} className="text-rose-500"><Trash2 className="w-4 h-4" /></button>
            </div>
          ))}
        </div>

        <div className="card p-5 space-y-4">
          <h2 className="font-semibold">Certifications</h2>
          <form onSubmit={addCert} className="space-y-2">
            <input required value={newCert.name} onChange={(e) => setNewCert({ ...newCert, name: e.target.value })} placeholder="Certification Name" className="input-field" />
            <input required value={newCert.issuingOrganization} onChange={(e) => setNewCert({ ...newCert, issuingOrganization: e.target.value })} placeholder="Issuing Organization" className="input-field" />
            <button type="submit" className="btn-secondary w-full"><Plus className="w-4 h-4" /> Add Certification</button>
          </form>
          {(profile.certifications || []).map((c) => (
            <div key={c.id} className="p-3 rounded-lg bg-slate-50 dark:bg-slate-800/40 flex justify-between text-sm">
              <div>
                <p className="font-semibold">{c.name}</p>
                <p className="text-xs text-slate-500">{c.issuingOrganization}</p>
              </div>
              <button onClick={() => api.delete(`/profile/certifications/${c.id}`).then(loadProfile)} className="text-rose-500"><Trash2 className="w-4 h-4" /></button>
            </div>
          ))}
        </div>
      </div>
    </div>
  );
}
