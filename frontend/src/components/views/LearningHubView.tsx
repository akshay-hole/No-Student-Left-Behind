import React, { useCallback, useEffect, useMemo, useState } from 'react';
import {
  GraduationCap,
  ExternalLink,
  Loader2,
  Bookmark,
  PlayCircle,
  Send,
  Undo2,
  Trash2,
  CheckCircle2,
  AlertTriangle,
  Target,
  Clock,
  CalendarDays,
  Award,
  Search,
  X,
} from 'lucide-react';
import apiClient, { getApiErrorMessage } from '../../services/apiClient';
import {
  type StudentOpportunity,
  type StudentAction,
  PROGRESS_STYLE,
  SUGGESTED,
  categoryLabel,
  isHttpUrl,
} from '../../services/opportunities';

/**
 * Student Learning Hub: courses, certifications and events curated by faculty. Each suggestion
 * shows the real reason it was suggested (open weak topic, recorded marks); there is no made-up
 * match score. Points are awarded only after faculty verify a completion.
 */
export const LearningHubView: React.FC = () => {
  const [items, setItems] = useState<StudentOpportunity[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busyId, setBusyId] = useState<number | null>(null);
  const [search, setSearch] = useState('');
  const [submitting, setSubmitting] = useState<StudentOpportunity | null>(null);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const res = await apiClient.get<StudentOpportunity[]>('/recommendations/opportunities');
      setItems(Array.isArray(res.data) ? res.data : []);
    } catch (err) {
      setError(getApiErrorMessage(err, 'Could not load learning opportunities.'));
      setItems([]);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  const act = async (opp: StudentOpportunity, action: StudentAction, evidenceUrl?: string, note?: string) => {
    setBusyId(opp.id);
    setError(null);
    setNotice(null);
    try {
      const res = await apiClient.post<StudentOpportunity>(`/recommendations/opportunities/${opp.id}/progress`, {
        action,
        evidenceUrl: evidenceUrl ?? null,
        note: note ?? null,
      });
      setItems((prev) => prev.map((o) => (o.id === opp.id ? res.data : o)));
      const messages: Record<StudentAction, string> = {
        SAVE: 'Saved to your list.',
        ENROLL: 'Marked as enrolled. Submit your certificate when you finish.',
        SUBMIT_COMPLETION: 'Completion submitted. Your faculty will review it.',
        WITHDRAW_SUBMISSION: 'Submission withdrawn.',
        REMOVE: 'Removed from your list.',
      };
      setNotice(messages[action]);
      return true;
    } catch (err) {
      setError(getApiErrorMessage(err, 'Could not update this opportunity.'));
      return false;
    } finally {
      setBusyId(null);
    }
  };

  const filtered = useMemo(() => {
    const q = search.trim().toLowerCase();
    if (!q) return items;
    return items.filter((o) =>
      [o.title, o.provider, o.subjectName, o.subjectCode, o.domain, categoryLabel(o.category), ...(o.topicTitles ?? [])]
        .filter(Boolean)
        .some((v) => String(v).toLowerCase().includes(q)),
    );
  }, [items, search]);

  const tracked = filtered.filter((o) => o.progressStatus);
  const suggested = filtered.filter((o) => !o.progressStatus && SUGGESTED.includes(o.relevance));
  const explore = filtered.filter((o) => !o.progressStatus && !SUGGESTED.includes(o.relevance));

  const pending = items.filter((o) => o.progressStatus === 'COMPLETION_SUBMITTED').length;
  const verifiedPoints = items.reduce((sum, o) => sum + (o.progressStatus === 'VERIFIED' ? o.pointsAwarded ?? 0 : 0), 0);

  return (
    <div className="space-y-5 animate-in fade-in">
      <div className="bg-white border border-[#E2E2DE] rounded-xl p-5 shadow-2xs flex flex-col md:flex-row md:items-center justify-between gap-4">
        <div className="flex items-start gap-3">
          <div className="w-10 h-10 rounded-lg bg-jit-red/10 text-jit-red flex items-center justify-center shrink-0">
            <GraduationCap className="w-5 h-5" />
          </div>
          <div>
            <h2 className="text-lg font-bold text-[#1E1F20] font-heading">Learning Hub</h2>
            <p className="text-xs text-[#737775] max-w-2xl">
              Courses, certifications and events added by your faculty. Suggestions are based on your open weak topics
              and recorded marks. Advisory points are awarded once faculty verify your completion certificate.
            </p>
          </div>
        </div>
        <div className="flex flex-wrap gap-2 text-[11px]">
          <span className="px-2.5 py-1 rounded-full border border-[#E2E2DE] bg-[#F7F7F4] text-[#454746]">
            {items.filter((o) => o.progressStatus && o.progressStatus !== 'VERIFIED').length} in progress
          </span>
          <span className="px-2.5 py-1 rounded-full border border-amber-200 bg-amber-50 text-amber-800">{pending} awaiting review</span>
          <span className="px-2.5 py-1 rounded-full border border-academic-green/30 bg-academic-green-light text-academic-green-dark">
            {verifiedPoints} pts earned here
          </span>
        </div>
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

      {loading ? (
        <div className="bg-white border border-[#E2E2DE] rounded-xl p-10 text-center">
          <Loader2 className="w-6 h-6 text-jit-red animate-spin mx-auto mb-2" />
          <p className="text-xs text-[#737775]">Loading learning opportunities...</p>
        </div>
      ) : items.length === 0 ? (
        <div className="bg-white border border-[#E2E2DE] rounded-xl p-10 text-center">
          <GraduationCap className="w-8 h-8 text-[#737775] mx-auto mb-2 opacity-60" />
          <h3 className="text-sm font-bold text-[#1E1F20]">No learning opportunities yet</h3>
          <p className="text-xs text-[#737775] mt-1">
            Your faculty have not added any courses or events for your department yet. Check back later.
          </p>
        </div>
      ) : (
        <>
          <div className="relative max-w-md">
            <Search className="w-3.5 h-3.5 text-[#737775] absolute left-3 top-1/2 -translate-y-1/2" />
            <input
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              placeholder="Search by title, provider, subject or topic"
              className="w-full pl-8 pr-3 py-2 rounded-lg border border-[#E2E2DE] bg-white text-xs text-[#1E1F20]"
            />
          </div>

          <Section title="Your progress" empty="Save or enroll in an opportunity to track it here." items={tracked}
            render={(o) => <OpportunityCard key={o.id} opp={o} busy={busyId === o.id} onAct={act} onSubmit={setSubmitting} />} />
          <Section title="Suggested for you" empty="Nothing targets your recorded gaps right now."
            items={suggested}
            render={(o) => <OpportunityCard key={o.id} opp={o} busy={busyId === o.id} onAct={act} onSubmit={setSubmitting} />} />
          <Section title="More to explore" empty="No other opportunities are open right now." items={explore}
            render={(o) => <OpportunityCard key={o.id} opp={o} busy={busyId === o.id} onAct={act} onSubmit={setSubmitting} />} />
        </>
      )}

      {submitting && (
        <SubmitCompletionModal
          opp={submitting}
          busy={busyId === submitting.id}
          onClose={() => setSubmitting(null)}
          onSubmit={async (url, note) => {
            if (await act(submitting, 'SUBMIT_COMPLETION', url, note)) setSubmitting(null);
          }}
        />
      )}
    </div>
  );
};

const Section: React.FC<{
  title: string;
  empty: string;
  items: StudentOpportunity[];
  render: (o: StudentOpportunity) => React.ReactNode;
}> = ({ title, empty, items, render }) => (
  <div className="space-y-3">
    <h3 className="text-sm font-bold text-[#1E1F20] font-heading">
      {title} <span className="text-[#737775] font-medium">({items.length})</span>
    </h3>
    {items.length === 0 ? (
      <p className="text-xs text-[#737775] bg-white border border-dashed border-[#E2E2DE] rounded-xl px-4 py-3">{empty}</p>
    ) : (
      <div className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-4">{items.map(render)}</div>
    )}
  </div>
);

const btn = 'inline-flex items-center gap-1.5 px-3 py-1.5 text-xs font-semibold rounded-lg transition-colors cursor-pointer disabled:opacity-50';
const primary = `${btn} text-white bg-jit-red hover:bg-jit-red-hover`;
const secondary = `${btn} text-[#454746] bg-white border border-[#E2E2DE] hover:bg-[#F7F7F4]`;

const OpportunityCard: React.FC<{
  opp: StudentOpportunity;
  busy: boolean;
  onAct: (o: StudentOpportunity, a: StudentAction) => void;
  onSubmit: (o: StudentOpportunity) => void;
}> = ({ opp, busy, onAct, onSubmit }) => {
  const status = opp.progressStatus;
  const style = status ? PROGRESS_STYLE[status] : null;
  return (
    <div className="bg-white border border-[#E2E2DE] rounded-xl p-4 shadow-2xs flex flex-col gap-3 hover:border-[#C8C8C4] transition-all">
      <div className="flex items-start justify-between gap-2">
        <div className="min-w-0">
          <div className="text-[10px] font-bold uppercase tracking-wider text-jit-red">
            {opp.provider} · {categoryLabel(opp.category)}
          </div>
          <h4 className="text-sm font-bold text-[#1E1F20] mt-0.5 leading-snug">{opp.title}</h4>
        </div>
        {style && (
          <span className={`shrink-0 text-[10px] font-semibold px-2 py-0.5 rounded-full border ${style.className}`}>{style.label}</span>
        )}
      </div>

      {(opp.subjectName || (opp.topicTitles?.length ?? 0) > 0 || opp.badge) && (
        <div className="flex flex-wrap gap-1.5">
          {opp.subjectName && (
            <span className="text-[10px] px-2 py-0.5 rounded bg-[#F7F7F4] border border-[#E2E2DE] text-[#454746]">
              {opp.subjectCode ? `${opp.subjectCode} · ` : ''}{opp.subjectName}
            </span>
          )}
          {opp.topicTitles?.map((t) => (
            <span key={t} className="text-[10px] px-2 py-0.5 rounded bg-blue-50 border border-blue-100 text-blue-800">{t}</span>
          ))}
          {opp.badge && (
            <span className="text-[10px] px-2 py-0.5 rounded bg-amber-50 border border-amber-100 text-amber-800">{opp.badge}</span>
          )}
        </div>
      )}

      {opp.matchReasons && opp.matchReasons.length > 0 && (
        <ul className="space-y-1">
          {opp.matchReasons.map((r) => (
            <li key={r} className="flex items-start gap-1.5 text-[11px] text-[#454746]">
              <Target className="w-3.5 h-3.5 text-jit-red shrink-0 mt-px" />
              <span>{r}</span>
            </li>
          ))}
        </ul>
      )}

      {opp.description && <p className="text-xs text-[#737775] line-clamp-3 whitespace-pre-line">{opp.description}</p>}

      <div className="flex flex-wrap gap-x-3 gap-y-1 text-[11px] text-[#737775]">
        {opp.deadline && (
          <span className={`flex items-center gap-1 ${opp.expired ? 'text-red-700' : ''}`}>
            <CalendarDays className="w-3.5 h-3.5" /> {opp.deadline}
          </span>
        )}
        {opp.estimatedHours != null && (
          <span className="flex items-center gap-1"><Clock className="w-3.5 h-3.5" /> ~{opp.estimatedHours} h</span>
        )}
        {opp.points != null && opp.points > 0 && (
          <span className="flex items-center gap-1"><Award className="w-3.5 h-3.5" /> {opp.points} pts on verified completion</span>
        )}
      </div>

      {status === 'REJECTED' && opp.reviewerNote && (
        <div className="text-[11px] px-3 py-2 rounded-lg bg-red-50 border border-red-200 text-red-800">
          <span className="font-semibold">Faculty feedback:</span> {opp.reviewerNote}
        </div>
      )}
      {status === 'VERIFIED' && (
        <div className="text-[11px] px-3 py-2 rounded-lg bg-academic-green-light border border-academic-green/30 text-academic-green-dark">
          Verified. +{opp.pointsAwarded ?? 0} advisory points added to your record.
          {opp.reviewerNote ? ` Note: ${opp.reviewerNote}` : ''}
        </div>
      )}
      {status === 'COMPLETION_SUBMITTED' && opp.evidenceUrl && (
        <div className="text-[11px] text-[#737775] truncate">
          Submitted proof:{' '}
          <a href={opp.evidenceUrl} target="_blank" rel="noopener noreferrer" className="text-jit-red hover:underline">{opp.evidenceUrl}</a>
        </div>
      )}

      <div className="pt-3 mt-auto border-t border-[#F0F0EC] flex flex-wrap items-center gap-2">
        {!status && (
          <>
            <button type="button" disabled={busy} onClick={() => onAct(opp, 'ENROLL')} className={primary}>
              <PlayCircle className="w-3.5 h-3.5" /> I've enrolled
            </button>
            <button type="button" disabled={busy} onClick={() => onAct(opp, 'SAVE')} className={secondary}>
              <Bookmark className="w-3.5 h-3.5" /> Save
            </button>
          </>
        )}
        {status === 'SAVED' && (
          <button type="button" disabled={busy} onClick={() => onAct(opp, 'ENROLL')} className={primary}>
            <PlayCircle className="w-3.5 h-3.5" /> I've enrolled
          </button>
        )}
        {(status === 'ENROLLED' || status === 'REJECTED') && (
          <button type="button" disabled={busy} onClick={() => onSubmit(opp)} className={primary}>
            <Send className="w-3.5 h-3.5" /> {status === 'REJECTED' ? 'Resubmit proof' : 'Submit completion'}
          </button>
        )}
        {status === 'COMPLETION_SUBMITTED' && (
          <button type="button" disabled={busy} onClick={() => onAct(opp, 'WITHDRAW_SUBMISSION')} className={secondary}>
            <Undo2 className="w-3.5 h-3.5" /> Withdraw
          </button>
        )}
        {(status === 'SAVED' || status === 'ENROLLED' || status === 'REJECTED') && (
          <button type="button" disabled={busy} onClick={() => onAct(opp, 'REMOVE')} className={secondary} title="Stop tracking">
            <Trash2 className="w-3.5 h-3.5" /> Remove
          </button>
        )}
        {busy && <Loader2 className="w-4 h-4 animate-spin text-[#737775]" />}
        {opp.externalUrl && (
          <a href={opp.externalUrl} target="_blank" rel="noopener noreferrer" className={`${secondary} ml-auto`}>
            Open <ExternalLink className="w-3.5 h-3.5" />
          </a>
        )}
      </div>
    </div>
  );
};

const SubmitCompletionModal: React.FC<{
  opp: StudentOpportunity;
  busy: boolean;
  onClose: () => void;
  onSubmit: (url: string, note: string) => void;
}> = ({ opp, busy, onClose, onSubmit }) => {
  const [url, setUrl] = useState(opp.evidenceUrl ?? '');
  const [note, setNote] = useState(opp.studentNote ?? '');
  const [touched, setTouched] = useState(false);
  const urlOk = isHttpUrl(url);
  const noteOk = note.length <= 1000;

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/40 backdrop-blur-xs animate-in fade-in">
      <div className="bg-white rounded-2xl max-w-lg w-full border border-[#E2E2DE] shadow-xl overflow-hidden">
        <div className="p-4 border-b border-[#E2E2DE] flex items-center justify-between bg-[#F7F7F4]">
          <div>
            <div className="text-[10px] font-bold uppercase tracking-wider text-[#737775]">Submit completion</div>
            <h3 className="text-sm font-bold text-[#1E1F20] font-heading">{opp.title}</h3>
          </div>
          <button type="button" onClick={onClose} className="p-1.5 rounded-lg hover:bg-[#E5E5E2] text-[#737775]" aria-label="Close">
            <X className="w-4 h-4" />
          </button>
        </div>
        <form
          className="p-5 space-y-4"
          onSubmit={(e) => {
            e.preventDefault();
            setTouched(true);
            if (urlOk && noteOk) onSubmit(url.trim(), note.trim());
          }}
        >
          <p className="text-xs text-[#737775]">
            Paste a link to your certificate or proof of completion (for example a Google Drive, NPTEL or Coursera link).
            Faculty will check it{opp.points ? ` before awarding ${opp.points} advisory points` : ''}.
          </p>
          <label className="block text-xs font-semibold text-[#454746] space-y-1">
            <span>Certificate / proof link *</span>
            <input
              value={url}
              onChange={(e) => setUrl(e.target.value)}
              placeholder="https://..."
              className="w-full px-3 py-2 rounded-lg border border-[#E2E2DE] text-xs text-[#1E1F20]"
            />
            {touched && !urlOk && <span className="text-[11px] text-red-700 font-normal">Enter a full link starting with http:// or https://</span>}
          </label>
          <label className="block text-xs font-semibold text-[#454746] space-y-1">
            <span>Note for faculty (optional)</span>
            <textarea
              value={note}
              onChange={(e) => setNote(e.target.value)}
              rows={3}
              placeholder="e.g. Scored 78% in the final exam"
              className="w-full px-3 py-2 rounded-lg border border-[#E2E2DE] text-xs text-[#1E1F20]"
            />
            <span className={`text-[10px] font-normal ${noteOk ? 'text-[#737775]' : 'text-red-700'}`}>{note.length}/1000</span>
          </label>
          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={onClose} className={secondary}>Cancel</button>
            <button type="submit" disabled={busy} className={primary}>
              {busy ? <Loader2 className="w-3.5 h-3.5 animate-spin" /> : <Send className="w-3.5 h-3.5" />} Submit for review
            </button>
          </div>
        </form>
      </div>
    </div>
  );
};
