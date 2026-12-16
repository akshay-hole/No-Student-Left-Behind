import React, { useCallback, useEffect, useMemo, useState } from 'react';
import {
  Award,
  Plus,
  Pencil,
  Archive,
  RotateCcw,
  CheckCircle2,
  AlertTriangle,
  Loader2,
  X,
  ExternalLink,
  Search,
  ShieldCheck,
  Undo2,
  CalendarDays,
} from 'lucide-react';
import apiClient, { getApiErrorMessage } from '../../services/apiClient';
import {
  type AdminOpportunity,
  type OpportunityClaim,
  CATEGORY_LABEL,
  categoryLabel,
  isHttpUrl,
} from '../../services/opportunities';

interface SubjectOption {
  id: number;
  code: string;
  name: string;
  department: string | null;
  topics: { id: number; unitNumber: number | null; title: string }[];
}

interface Options {
  subjects: SubjectOption[];
  departments: string[];
  canCreateDepartmentWide: boolean;
  canCreateCollegeWide: boolean;
  categories: string[];
  maxPoints: number;
}

type Audience = 'SUBJECT' | 'DEPARTMENT' | 'COLLEGE';

interface Form {
  title: string;
  provider: string;
  category: string;
  externalUrl: string;
  description: string;
  domain: string;
  badgeText: string;
  deadlineDate: string;
  advisoryPointsReward: string;
  estimatedHours: string;
  audience: Audience;
  subjectId: number | '';
  topicIds: number[];
  department: string;
}

const btn = 'inline-flex items-center gap-1.5 px-3 py-1.5 text-xs font-semibold rounded-lg transition-colors cursor-pointer disabled:opacity-50';
const primary = `${btn} text-white bg-jit-red hover:bg-jit-red-hover`;
const secondary = `${btn} text-[#454746] bg-white border border-[#E2E2DE] hover:bg-[#F7F7F4]`;
const input = 'w-full px-3 py-2 rounded-lg border border-[#E2E2DE] bg-white text-xs text-[#1E1F20]';

const todayIso = () => {
  const d = new Date();
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
};

const formatDate = (iso: string | null) =>
  iso ? new Date(`${iso}T00:00:00`).toLocaleDateString('en-IN', { day: 'numeric', month: 'short', year: 'numeric' }) : null;

const formatDateTime = (iso: string | null) =>
  iso ? new Date(iso).toLocaleString('en-IN', { day: 'numeric', month: 'short', hour: '2-digit', minute: '2-digit' }) : '';

const audienceLabel = (o: AdminOpportunity) =>
  o.subjectId ? `${o.subjectCode ?? ''} · ${o.subjectName ?? ''} students` : o.department ? `${o.department} students` : 'All departments';

/** Mirrors the server rules so most mistakes are caught before saving. */
const validate = (f: Form, maxPoints: number, originalDeadline: string | null): string[] => {
  const e: string[] = [];
  if (!f.title.trim()) e.push('Title is required.');
  else if (f.title.trim().length > 200) e.push('Title must be at most 200 characters.');
  if (!f.provider.trim()) e.push('Provider is required.');
  if (f.externalUrl.trim() && !isHttpUrl(f.externalUrl)) e.push('Link must be a full http(s) URL.');
  if (f.deadlineDate && f.deadlineDate < todayIso() && f.deadlineDate !== originalDeadline) e.push('Deadline cannot be in the past.');
  const pts = Number(f.advisoryPointsReward);
  if (f.advisoryPointsReward === '' || !Number.isInteger(pts) || pts < 0 || pts > maxPoints) e.push(`Points must be a whole number from 0 to ${maxPoints}.`);
  if (f.estimatedHours !== '') {
    const h = Number(f.estimatedHours);
    if (!Number.isInteger(h) || h < 1 || h > 1000) e.push('Estimated hours must be from 1 to 1000.');
  }
  if (f.audience === 'SUBJECT' && f.subjectId === '') e.push('Choose the subject.');
  if (f.audience === 'DEPARTMENT' && !f.department) e.push('Choose the department.');
  return e;
};

export const OpportunityCatalogView: React.FC = () => {
  const [tab, setTab] = useState<'catalogue' | 'claims'>('catalogue');
  const [options, setOptions] = useState<Options | null>(null);
  const [items, setItems] = useState<AdminOpportunity[]>([]);
  const [claims, setClaims] = useState<OpportunityClaim[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busyId, setBusyId] = useState<number | null>(null);
  const [search, setSearch] = useState('');
  const [show, setShow] = useState<'active' | 'archived' | 'all'>('active');
  const [editing, setEditing] = useState<AdminOpportunity | 'new' | null>(null);
  const [reviewing, setReviewing] = useState<{ claim: OpportunityClaim; mode: 'verify' | 'reject' } | null>(null);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const [opt, list, cl] = await Promise.all([
        apiClient.get<Options>('/opportunities/manage/options'),
        apiClient.get<AdminOpportunity[]>('/opportunities/manage'),
        apiClient.get<OpportunityClaim[]>('/opportunities/manage/claims'),
      ]);
      setOptions(opt.data);
      setItems(Array.isArray(list.data) ? list.data : []);
      setClaims(Array.isArray(cl.data) ? cl.data : []);
    } catch (err) {
      setError(getApiErrorMessage(err, 'Could not load learning opportunities.'));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  const canCreate = !!options && (options.subjects.length > 0 || options.canCreateDepartmentWide || options.canCreateCollegeWide);

  const visible = useMemo(() => {
    const q = search.trim().toLowerCase();
    return items
      .filter((o) => (show === 'all' ? true : show === 'active' ? o.active : !o.active))
      .filter((o) =>
        !q ||
        [o.title, o.provider, o.subjectCode, o.subjectName, o.department, categoryLabel(o.category), ...o.topicTitles]
          .filter(Boolean)
          .some((v) => String(v).toLowerCase().includes(q)),
      );
  }, [items, search, show]);

  const setActive = async (o: AdminOpportunity, active: boolean) => {
    setBusyId(o.id);
    setError(null);
    try {
      const res = await apiClient.post<AdminOpportunity>(`/opportunities/manage/${o.id}/${active ? 'restore' : 'archive'}`);
      setItems((prev) => prev.map((x) => (x.id === o.id ? res.data : x)));
      setNotice(active ? `Restored "${o.title}". Students can see it again.` : `Archived "${o.title}". Students who were tracking it keep their history.`);
    } catch (err) {
      setError(getApiErrorMessage(err, 'Could not update this opportunity.'));
    } finally {
      setBusyId(null);
    }
  };

  return (
    <div className="space-y-5 animate-in fade-in">
      <div className="bg-white border border-[#E2E2DE] rounded-xl p-5 shadow-2xs flex flex-col md:flex-row md:items-center justify-between gap-4">
        <div className="flex items-start gap-3">
          <div className="w-10 h-10 rounded-lg bg-jit-red/10 text-jit-red flex items-center justify-center shrink-0">
            <Award className="w-5 h-5" />
          </div>
          <div>
            <h2 className="text-lg font-bold text-[#1E1F20] font-heading">Learning Opportunities</h2>
            <p className="text-xs text-[#737775] max-w-2xl">
              Add courses, certifications and events for your students. Link them to a subject and syllabus topics so
              students with matching weak topics see them first. Points are awarded only when you verify a completion.
            </p>
          </div>
        </div>
        <button type="button" onClick={() => setEditing('new')} disabled={!canCreate} className={`${primary} px-3.5 py-2 shadow-xs`}>
          <Plus className="w-3.5 h-3.5" /> Add opportunity
        </button>
      </div>

      {notice && (
        <div className="px-4 py-2.5 rounded-lg bg-academic-green-light border border-academic-green/30 text-xs text-academic-green-dark flex items-center justify-between gap-2">
          <span className="flex items-center gap-2"><CheckCircle2 className="w-4 h-4" /> {notice}</span>
          <button type="button" onClick={() => setNotice(null)} aria-label="Dismiss"><X className="w-3.5 h-3.5" /></button>
        </div>
      )}
      {error && (
        <div className="px-4 py-2.5 rounded-lg bg-red-50 border border-red-200 text-xs text-red-800 flex items-center justify-between gap-2">
          <span className="flex items-center gap-2"><AlertTriangle className="w-4 h-4" /> {error}</span>
          <button type="button" onClick={() => setError(null)} aria-label="Dismiss"><X className="w-3.5 h-3.5" /></button>
        </div>
      )}

      <div className="flex gap-1 border-b border-[#E2E2DE]">
        {([
          ['catalogue', `Catalogue (${items.filter((o) => o.active).length})`],
          ['claims', `Completion claims (${claims.length})`],
        ] as const).map(([id, label]) => (
          <button
            key={id}
            type="button"
            onClick={() => setTab(id)}
            className={`px-4 py-2 text-xs font-semibold border-b-2 -mb-px cursor-pointer ${
              tab === id ? 'border-jit-red text-jit-red' : 'border-transparent text-[#737775] hover:text-[#1E1F20]'
            }`}
          >
            {label}
          </button>
        ))}
      </div>

      {loading ? (
        <div className="bg-white border border-[#E2E2DE] rounded-xl p-10 text-center text-xs text-[#737775]">
          <Loader2 className="w-5 h-5 animate-spin mx-auto mb-2" /> Loading...
        </div>
      ) : tab === 'catalogue' ? (
        <div className="space-y-4">
          <div className="flex flex-col sm:flex-row gap-2 sm:items-center justify-between">
            <div className="relative max-w-md flex-1">
              <Search className="w-3.5 h-3.5 text-[#737775] absolute left-3 top-1/2 -translate-y-1/2" />
              <input value={search} onChange={(e) => setSearch(e.target.value)} placeholder="Search title, provider, subject, topic"
                className={`${input} pl-8`} />
            </div>
            <select value={show} onChange={(e) => setShow(e.target.value as typeof show)} className={`${input} sm:w-44`}>
              <option value="active">Active only</option>
              <option value="archived">Archived only</option>
              <option value="all">All</option>
            </select>
          </div>

          {!canCreate && (
            <p className="text-xs text-[#737775] bg-white border border-dashed border-[#E2E2DE] rounded-xl px-4 py-3">
              You can add opportunities once you are allocated to teach a subject.
            </p>
          )}

          {visible.length === 0 ? (
            <div className="bg-white border border-[#E2E2DE] rounded-xl p-10 text-center space-y-1">
              <p className="text-sm font-semibold text-[#1E1F20]">No opportunities here yet</p>
              <p className="text-xs text-[#737775]">Add an NPTEL course, a certification or a workshop for your students.</p>
            </div>
          ) : (
            <div className="space-y-3">
              {visible.map((o) => (
                <div key={o.id} className={`bg-white border border-[#E2E2DE] rounded-xl p-4 shadow-2xs ${o.active ? '' : 'opacity-70'}`}>
                  <div className="flex flex-col lg:flex-row lg:items-start justify-between gap-3">
                    <div className="min-w-0 space-y-1.5">
                      <div className="flex flex-wrap items-center gap-2">
                        <span className="text-[10px] font-bold uppercase tracking-wider text-jit-red">{o.provider} · {categoryLabel(o.category)}</span>
                        {!o.active && <span className="text-[10px] px-2 py-0.5 rounded-full bg-[#F7F7F4] border border-[#E2E2DE] text-[#737775]">Archived</span>}
                        {o.expired && <span className="text-[10px] px-2 py-0.5 rounded-full bg-red-50 border border-red-200 text-red-800">Deadline passed</span>}
                      </div>
                      <h4 className="text-sm font-bold text-[#1E1F20]">{o.title}</h4>
                      <div className="flex flex-wrap gap-1.5 text-[10px]">
                        <span className="px-2 py-0.5 rounded bg-[#F7F7F4] border border-[#E2E2DE] text-[#454746]">For: {audienceLabel(o)}</span>
                        {o.topicTitles.map((t) => (
                          <span key={t} className="px-2 py-0.5 rounded bg-blue-50 border border-blue-100 text-blue-800">{t}</span>
                        ))}
                      </div>
                      <div className="flex flex-wrap gap-x-3 gap-y-1 text-[11px] text-[#737775]">
                        <span>{o.advisoryPointsReward} pts</span>
                        {o.deadlineDate && <span className="flex items-center gap-1"><CalendarDays className="w-3.5 h-3.5" /> {formatDate(o.deadlineDate)}</span>}
                        {o.estimatedHours != null && <span>~{o.estimatedHours} h</span>}
                        <span>
                          Saved {o.progressCounts.SAVED ?? 0} · Enrolled {o.progressCounts.ENROLLED ?? 0} · Awaiting review{' '}
                          {o.progressCounts.COMPLETION_SUBMITTED ?? 0} · Verified {o.progressCounts.VERIFIED ?? 0}
                        </span>
                        {o.updatedBy && <span>Last edited by {o.updatedBy}</span>}
                      </div>
                    </div>
                    <div className="flex flex-wrap items-center gap-2 shrink-0">
                      {o.externalUrl && (
                        <a href={o.externalUrl} target="_blank" rel="noopener noreferrer" className={secondary}>
                          Open <ExternalLink className="w-3.5 h-3.5" />
                        </a>
                      )}
                      <button type="button" onClick={() => setEditing(o)} className={secondary}>
                        <Pencil className="w-3.5 h-3.5" /> Edit
                      </button>
                      {o.active ? (
                        <button type="button" disabled={busyId === o.id} onClick={() => setActive(o, false)} className={secondary}>
                          <Archive className="w-3.5 h-3.5" /> Archive
                        </button>
                      ) : (
                        <button type="button" disabled={busyId === o.id} onClick={() => setActive(o, true)} className={secondary}>
                          <RotateCcw className="w-3.5 h-3.5" /> Restore
                        </button>
                      )}
                    </div>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      ) : claims.length === 0 ? (
        <div className="bg-white border border-[#E2E2DE] rounded-xl p-10 text-center space-y-1">
          <ShieldCheck className="w-7 h-7 text-academic-green mx-auto" />
          <p className="text-sm font-semibold text-[#1E1F20]">No completion claims waiting</p>
          <p className="text-xs text-[#737775]">When a student submits a certificate for one of your opportunities it appears here.</p>
        </div>
      ) : (
        <div className="space-y-3">
          {claims.map((c) => (
            <div key={c.id} className="bg-white border border-[#E2E2DE] rounded-xl p-4 shadow-2xs flex flex-col lg:flex-row lg:items-center justify-between gap-3">
              <div className="min-w-0 space-y-1">
                <div className="text-xs font-bold text-[#1E1F20]">
                  {c.studentName} <span className="font-medium text-[#737775]">{c.rollNumber ? `· ${c.rollNumber}` : ''}{c.branch ? ` · ${c.branch}` : ''}</span>
                </div>
                <div className="text-xs text-[#454746]">
                  {c.opportunityTitle} <span className="text-[#737775]">({c.provider}{c.subjectName ? ` · ${c.subjectName}` : ''})</span>
                </div>
                {c.evidenceUrl && (
                  <a href={c.evidenceUrl} target="_blank" rel="noopener noreferrer" className="text-[11px] text-jit-red hover:underline break-all inline-flex items-center gap-1">
                    {c.evidenceUrl} <ExternalLink className="w-3 h-3 shrink-0" />
                  </a>
                )}
                {c.studentNote && <p className="text-[11px] text-[#737775]">Student note: {c.studentNote}</p>}
                <p className="text-[10px] text-[#737775]">Submitted {formatDateTime(c.submittedAt)} · {c.points ?? 0} pts on approval</p>
              </div>
              <div className="flex gap-2 shrink-0">
                <button type="button" onClick={() => setReviewing({ claim: c, mode: 'reject' })} className={secondary}>
                  <Undo2 className="w-3.5 h-3.5" /> Return
                </button>
                <button type="button" onClick={() => setReviewing({ claim: c, mode: 'verify' })} className={primary}>
                  <CheckCircle2 className="w-3.5 h-3.5" /> Verify
                </button>
              </div>
            </div>
          ))}
        </div>
      )}

      {editing && options && (
        <OpportunityEditor
          options={options}
          original={editing === 'new' ? null : editing}
          onClose={() => setEditing(null)}
          onSaved={(saved, created) => {
            setItems((prev) => (created ? [saved, ...prev] : prev.map((x) => (x.id === saved.id ? saved : x))));
            setNotice(created ? `Added "${saved.title}".` : `Saved "${saved.title}".`);
            setEditing(null);
          }}
        />
      )}

      {reviewing && (
        <ReviewModal
          claim={reviewing.claim}
          mode={reviewing.mode}
          onClose={() => setReviewing(null)}
          onDone={(c) => {
            setClaims((prev) => prev.filter((x) => x.id !== c.id));
            setNotice(
              reviewing.mode === 'verify'
                ? `Verified ${c.studentName}: +${c.points ?? 0} advisory points awarded.`
                : `Returned to ${c.studentName} with your feedback.`,
            );
            setReviewing(null);
            // refresh counts on catalogue cards
            apiClient.get<AdminOpportunity[]>('/opportunities/manage').then((r) => setItems(r.data)).catch(() => undefined);
          }}
        />
      )}
    </div>
  );
};

const OpportunityEditor: React.FC<{
  options: Options;
  original: AdminOpportunity | null;
  onClose: () => void;
  onSaved: (o: AdminOpportunity, created: boolean) => void;
}> = ({ options, original, onClose, onSaved }) => {
  const audiences: Audience[] = [
    ...(options.subjects.length > 0 ? (['SUBJECT'] as Audience[]) : []),
    ...(options.canCreateDepartmentWide && options.departments.length > 0 ? (['DEPARTMENT'] as Audience[]) : []),
    ...(options.canCreateCollegeWide ? (['COLLEGE'] as Audience[]) : []),
  ];
  const [form, setForm] = useState<Form>(() => ({
    title: original?.title ?? '',
    provider: original?.provider ?? '',
    category: original?.category ?? 'COURSE',
    externalUrl: original?.externalUrl ?? '',
    description: original?.description ?? '',
    domain: original?.domain ?? '',
    badgeText: original?.badgeText ?? '',
    deadlineDate: original?.deadlineDate ?? '',
    advisoryPointsReward: String(original?.advisoryPointsReward ?? 100),
    estimatedHours: original?.estimatedHours != null ? String(original.estimatedHours) : '',
    audience: original ? (original.subjectId ? 'SUBJECT' : original.department ? 'DEPARTMENT' : 'COLLEGE') : audiences[0] ?? 'SUBJECT',
    subjectId: original?.subjectId ?? options.subjects[0]?.id ?? '',
    topicIds: original?.topicIds ?? [],
    department: original?.department ?? options.departments[0] ?? '',
  }));
  const [errors, setErrors] = useState<string[]>([]);
  const [saving, setSaving] = useState(false);
  const set = <K extends keyof Form>(k: K, v: Form[K]) => setForm((f) => ({ ...f, [k]: v }));
  const subject = options.subjects.find((s) => s.id === form.subjectId) ?? null;
  // An item may target a subject this user can no longer manage (e.g. reallocated); keep the original audience.
  const audienceChoices = original && !audiences.includes(form.audience) ? [form.audience, ...audiences] : audiences;

  const save = async () => {
    const problems = validate(form, options.maxPoints, original?.deadlineDate ?? null);
    setErrors(problems);
    if (problems.length > 0) return;
    setSaving(true);
    const body = {
      title: form.title,
      provider: form.provider,
      category: form.category,
      externalUrl: form.externalUrl || null,
      description: form.description || null,
      domain: form.domain || null,
      badgeText: form.badgeText || null,
      deadlineDate: form.deadlineDate || null,
      advisoryPointsReward: Number(form.advisoryPointsReward),
      estimatedHours: form.estimatedHours === '' ? null : Number(form.estimatedHours),
      subjectId: form.audience === 'SUBJECT' ? form.subjectId || null : null,
      topicIds: form.audience === 'SUBJECT' ? form.topicIds : [],
      department: form.audience === 'DEPARTMENT' ? form.department : null,
    };
    try {
      const res = original
        ? await apiClient.put<AdminOpportunity>(`/opportunities/manage/${original.id}`, body)
        : await apiClient.post<AdminOpportunity>('/opportunities/manage', body);
      onSaved(res.data, !original);
    } catch (err) {
      setErrors([getApiErrorMessage(err, 'Could not save this opportunity.')]);
    } finally {
      setSaving(false);
    }
  };

  const audienceText: Record<Audience, string> = {
    SUBJECT: 'Students of a subject',
    DEPARTMENT: 'A whole department',
    COLLEGE: 'All departments',
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/40 backdrop-blur-xs animate-in fade-in">
      <div className="bg-white rounded-2xl max-w-2xl w-full border border-[#E2E2DE] shadow-xl overflow-hidden flex flex-col max-h-[92vh]">
        <div className="p-4 border-b border-[#E2E2DE] flex items-center justify-between bg-[#F7F7F4]">
          <h3 className="text-sm font-bold text-[#1E1F20] font-heading">{original ? 'Edit opportunity' : 'Add opportunity'}</h3>
          <button type="button" onClick={onClose} className="p-1.5 rounded-lg hover:bg-[#E5E5E2] text-[#737775]" aria-label="Close">
            <X className="w-4 h-4" />
          </button>
        </div>
        <div className="p-5 space-y-4 overflow-y-auto">
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <label className="block text-xs font-semibold text-[#454746] space-y-1 sm:col-span-2">
              <span>Title *</span>
              <input value={form.title} onChange={(e) => set('title', e.target.value)} maxLength={200} className={input}
                placeholder="e.g. NPTEL: Introduction to Operating Systems" />
            </label>
            <label className="block text-xs font-semibold text-[#454746] space-y-1">
              <span>Provider *</span>
              <input value={form.provider} onChange={(e) => set('provider', e.target.value)} maxLength={100} className={input}
                placeholder="NPTEL, Coursera, college club..." />
            </label>
            <label className="block text-xs font-semibold text-[#454746] space-y-1">
              <span>Type</span>
              <select value={form.category} onChange={(e) => set('category', e.target.value)} className={input}>
                {options.categories.map((c) => <option key={c} value={c}>{CATEGORY_LABEL[c] ?? c}</option>)}
              </select>
            </label>
            <label className="block text-xs font-semibold text-[#454746] space-y-1 sm:col-span-2">
              <span>Link</span>
              <input value={form.externalUrl} onChange={(e) => set('externalUrl', e.target.value)} className={input} placeholder="https://..." />
            </label>
            <label className="block text-xs font-semibold text-[#454746] space-y-1 sm:col-span-2">
              <span>Description</span>
              <textarea value={form.description} onChange={(e) => set('description', e.target.value)} rows={3} maxLength={4000} className={input}
                placeholder="What students will learn, format, eligibility..." />
            </label>
          </div>

          <div className="space-y-2">
            <span className="block text-xs font-semibold text-[#454746]">Who should see it</span>
            <div className="flex flex-wrap gap-2">
              {audienceChoices.map((a) => (
                <button key={a} type="button" onClick={() => set('audience', a)}
                  className={`px-3 py-1.5 rounded-lg text-xs border cursor-pointer ${
                    form.audience === a ? 'border-jit-red bg-jit-red/5 text-jit-red font-semibold' : 'border-[#E2E2DE] text-[#454746]'
                  }`}>
                  {audienceText[a]}
                </button>
              ))}
            </div>
            {form.audience === 'SUBJECT' && (
              <div className="space-y-2 p-3 rounded-lg bg-[#F7F7F4] border border-[#EAEAE6]">
                <select
                  value={form.subjectId}
                  onChange={(e) => setForm((f) => ({ ...f, subjectId: Number(e.target.value), topicIds: [] }))}
                  className={input}
                >
                  {subject == null && form.subjectId !== '' && <option value={form.subjectId}>{original?.subjectCode} · {original?.subjectName}</option>}
                  {options.subjects.map((s) => <option key={s.id} value={s.id}>{s.code} · {s.name}</option>)}
                </select>
                {subject && subject.topics.length > 0 && (
                  <div>
                    <p className="text-[11px] text-[#737775] mb-1.5">
                      Topics it covers (optional). Students with an open weak topic here see it at the top.
                    </p>
                    <div className="flex flex-wrap gap-1.5">
                      {subject.topics.map((t) => {
                        const on = form.topicIds.includes(t.id);
                        return (
                          <button key={t.id} type="button"
                            onClick={() => set('topicIds', on ? form.topicIds.filter((x) => x !== t.id) : [...form.topicIds, t.id])}
                            className={`px-2 py-1 rounded text-[11px] border cursor-pointer ${
                              on ? 'bg-blue-50 border-blue-300 text-blue-800 font-semibold' : 'bg-white border-[#E2E2DE] text-[#454746]'
                            }`}>
                            {t.unitNumber != null ? `Unit ${t.unitNumber} · ` : ''}{t.title}
                          </button>
                        );
                      })}
                    </div>
                  </div>
                )}
              </div>
            )}
            {form.audience === 'DEPARTMENT' && (
              <select value={form.department} onChange={(e) => set('department', e.target.value)} className={input}>
                {!options.departments.includes(form.department) && form.department && <option value={form.department}>{form.department}</option>}
                {options.departments.map((d) => <option key={d} value={d}>{d}</option>)}
              </select>
            )}
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
            <label className="block text-xs font-semibold text-[#454746] space-y-1">
              <span>Deadline</span>
              <input type="date" value={form.deadlineDate} onChange={(e) => set('deadlineDate', e.target.value)} className={input} />
            </label>
            <label className="block text-xs font-semibold text-[#454746] space-y-1">
              <span>Advisory points</span>
              <input type="number" min={0} max={options.maxPoints} value={form.advisoryPointsReward}
                onChange={(e) => set('advisoryPointsReward', e.target.value)} className={input} />
            </label>
            <label className="block text-xs font-semibold text-[#454746] space-y-1">
              <span>Estimated hours</span>
              <input type="number" min={1} max={1000} value={form.estimatedHours} onChange={(e) => set('estimatedHours', e.target.value)} className={input} />
            </label>
            <label className="block text-xs font-semibold text-[#454746] space-y-1">
              <span>Domain</span>
              <input value={form.domain} onChange={(e) => set('domain', e.target.value)} maxLength={100} className={input} placeholder="e.g. Cloud & Systems" />
            </label>
            <label className="block text-xs font-semibold text-[#454746] space-y-1 sm:col-span-2">
              <span>Badge</span>
              <input value={form.badgeText} onChange={(e) => set('badgeText', e.target.value)} maxLength={50} className={input} placeholder="e.g. Free enrollment" />
            </label>
          </div>

          {errors.length > 0 && (
            <ul className="px-3 py-2 rounded-lg bg-red-50 border border-red-200 text-[11px] text-red-800 list-disc list-inside space-y-0.5">
              {errors.map((e) => <li key={e}>{e}</li>)}
            </ul>
          )}
        </div>
        <div className="p-4 border-t border-[#E2E2DE] bg-[#F7F7F4] flex justify-end gap-2">
          <button type="button" onClick={onClose} className={secondary}>Cancel</button>
          <button type="button" onClick={save} disabled={saving} className={primary}>
            {saving && <Loader2 className="w-3.5 h-3.5 animate-spin" />} {original ? 'Save changes' : 'Add opportunity'}
          </button>
        </div>
      </div>
    </div>
  );
};

const ReviewModal: React.FC<{
  claim: OpportunityClaim;
  mode: 'verify' | 'reject';
  onClose: () => void;
  onDone: (c: OpportunityClaim) => void;
}> = ({ claim, mode, onClose, onDone }) => {
  const [text, setText] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  const submit = async () => {
    if (mode === 'reject' && !text.trim()) {
      setError('Tell the student what to fix so they can resubmit.');
      return;
    }
    setSaving(true);
    setError(null);
    try {
      await apiClient.post(`/opportunities/manage/claims/${claim.id}/${mode}`, mode === 'verify' ? { note: text } : { reason: text });
      onDone(claim);
    } catch (err) {
      setError(getApiErrorMessage(err, 'Could not save your review.'));
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/40 backdrop-blur-xs animate-in fade-in">
      <div className="bg-white rounded-2xl max-w-md w-full border border-[#E2E2DE] shadow-xl overflow-hidden">
        <div className="p-4 border-b border-[#E2E2DE] bg-[#F7F7F4]">
          <h3 className="text-sm font-bold text-[#1E1F20] font-heading">
            {mode === 'verify' ? 'Verify completion' : 'Return to student'}
          </h3>
          <p className="text-[11px] text-[#737775] mt-0.5">{claim.studentName} · {claim.opportunityTitle}</p>
        </div>
        <div className="p-5 space-y-3">
          {mode === 'verify' ? (
            <p className="text-xs text-[#454746]">
              Confirm you opened the proof link and it shows this student completed the opportunity.{' '}
              <span className="font-semibold">{claim.points ?? 0} advisory points</span> will be added to their record. This cannot be undone.
            </p>
          ) : (
            <p className="text-xs text-[#454746]">The student will see your reason and can submit new proof.</p>
          )}
          <textarea value={text} onChange={(e) => setText(e.target.value)} rows={3} maxLength={1000} className={input}
            placeholder={mode === 'verify' ? 'Note (optional)' : 'Reason (required), e.g. the link asks for sign-in'} />
          {error && <p className="text-[11px] text-red-700">{error}</p>}
        </div>
        <div className="p-4 border-t border-[#E2E2DE] bg-[#F7F7F4] flex justify-end gap-2">
          <button type="button" onClick={onClose} className={secondary}>Cancel</button>
          <button type="button" onClick={submit} disabled={saving} className={primary}>
            {saving && <Loader2 className="w-3.5 h-3.5 animate-spin" />} {mode === 'verify' ? 'Verify & award points' : 'Return'}
          </button>
        </div>
      </div>
    </div>
  );
};
