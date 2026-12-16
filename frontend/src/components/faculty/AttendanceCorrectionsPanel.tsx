import React, { useState } from 'react';
import { Check, X, Loader2, Inbox, MessageSquareText, AlertTriangle } from 'lucide-react';
import apiClient, { getApiErrorMessage } from '../../services/apiClient';

export interface CorrectionRequest {
  id: number;
  status: 'PENDING' | 'APPROVED' | 'REJECTED';
  reason: string;
  createdAt: string | null;
  sessionId: number;
  sessionDate: string;
  lectureSlot: number;
  division: string;
  subjectCode: string;
  subjectName: string;
  topicCovered: string | null;
  studentProfileId: number;
  studentName: string;
  rollNumber: string | null;
  recordedBy: string | null;
}

interface Props {
  items: CorrectionRequest[] | null;
  error: string | null;
  onChanged: (message: string) => void;
}

const MIN_REJECT_REASON = 5;

const formatDate = (iso: string) =>
  new Date(`${iso}T00:00:00`).toLocaleDateString(undefined, { weekday: 'short', day: 'numeric', month: 'short', year: 'numeric' });

/** Students' requests to correct an absence; approving marks the record present and is audited. */
export const AttendanceCorrectionsPanel: React.FC<Props> = ({ items, error, onChanged }) => {
  const [openId, setOpenId] = useState<number | null>(null);
  const [mode, setMode] = useState<'approve' | 'reject'>('approve');
  const [text, setText] = useState('');
  const [busy, setBusy] = useState(false);
  const [actionError, setActionError] = useState<string | null>(null);

  const start = (id: number, m: 'approve' | 'reject') => {
    setOpenId(id);
    setMode(m);
    setText('');
    setActionError(null);
  };

  const submit = async (c: CorrectionRequest) => {
    if (mode === 'reject' && text.trim().length < MIN_REJECT_REASON) {
      setActionError(`Tell the student why (at least ${MIN_REJECT_REASON} characters).`);
      return;
    }
    setBusy(true);
    setActionError(null);
    try {
      if (mode === 'approve') {
        await apiClient.post(`/attendance/corrections/${c.id}/approve`, { note: text.trim() || null });
        onChanged(`${c.studentName} is now marked present for ${c.subjectCode} on ${formatDate(c.sessionDate)}.`);
      } else {
        await apiClient.post(`/attendance/corrections/${c.id}/reject`, { reason: text.trim() });
        onChanged(`Request from ${c.studentName} rejected.`);
      }
      setOpenId(null);
    } catch (err) {
      setActionError(getApiErrorMessage(err, 'Could not update this request.'));
    } finally {
      setBusy(false);
    }
  };

  if (error) {
    return (
      <div className="p-3 rounded-lg bg-jit-red-light border border-jit-red/30 text-xs text-jit-red flex items-center gap-2">
        <AlertTriangle className="w-4 h-4" /> {error}
      </div>
    );
  }
  if (items == null) {
    return <div className="p-8 flex justify-center text-[#737775] text-xs gap-2"><Loader2 className="w-4 h-4 animate-spin" /> Loading requests…</div>;
  }
  if (items.length === 0) {
    return (
      <div className="bg-white border border-[#E2E2DE] rounded-2xl p-8 text-center text-xs text-[#737775] flex flex-col items-center gap-2">
        <Inbox className="w-6 h-6" />
        No pending correction requests. Students can ask for a review of an absence from their attendance page.
      </div>
    );
  }

  return (
    <div className="space-y-3">
      <p className="text-[11px] text-[#737775]">
        Approving marks the student present for that lecture and recalculates their percentage. Every decision is
        recorded in the audit log with the student's explanation.
      </p>
      {items.map((c) => (
        <div key={c.id} className="bg-white rounded-2xl border border-[#E2E2DE] shadow-2xs p-4">
          <div className="flex flex-col md:flex-row md:items-start justify-between gap-3">
            <div className="min-w-0">
              <div className="text-sm font-bold text-[#1E1F20]">
                {c.studentName} <span className="font-mono text-xs text-[#737775] font-normal">{c.rollNumber || ''}</span>
              </div>
              <div className="text-[11px] text-[#454746] mt-0.5">
                <span className="font-mono">{c.subjectCode}</span> {c.subjectName} · {formatDate(c.sessionDate)} · Lecture {c.lectureSlot}
                {c.division && c.division !== 'ALL' ? ` · Div ${c.division}` : ''}
              </div>
              <div className="text-[10px] text-[#737775] mt-0.5">
                Marked absent by {c.recordedBy || 'unknown'} · requested {c.createdAt ? new Date(c.createdAt).toLocaleString() : '—'}
              </div>
              <div className="mt-2 p-2.5 rounded-lg bg-[#F7F7F4] text-xs text-[#1E1F20] flex gap-2">
                <MessageSquareText className="w-3.5 h-3.5 text-[#737775] shrink-0 mt-0.5" />
                <span className="whitespace-pre-wrap break-words">{c.reason}</span>
              </div>
            </div>
            {openId !== c.id && (
              <div className="flex gap-2 shrink-0">
                <button onClick={() => start(c.id, 'approve')} className="px-3 py-1.5 rounded-lg text-xs font-bold bg-academic-green text-white hover:opacity-90 flex items-center gap-1">
                  <Check className="w-3.5 h-3.5" /> Mark present
                </button>
                <button onClick={() => start(c.id, 'reject')} className="px-3 py-1.5 rounded-lg text-xs font-bold border border-[#E2E2DE] text-jit-red hover:bg-jit-red-light flex items-center gap-1">
                  <X className="w-3.5 h-3.5" /> Reject
                </button>
              </div>
            )}
          </div>

          {openId === c.id && (
            <div className="mt-3 pt-3 border-t border-[#EFEFEC] space-y-2">
              <label className="block text-xs">
                <span className="block font-medium text-[#454746] mb-1">
                  {mode === 'approve' ? 'Note to the student (optional)' : 'Reason for rejecting (shown to the student)'}
                </span>
                <textarea
                  value={text}
                  onChange={(e) => setText(e.target.value)}
                  maxLength={500}
                  rows={2}
                  autoFocus
                  className="w-full px-3 py-2 text-xs border border-[#E2E2DE] rounded-lg"
                  placeholder={mode === 'approve' ? 'e.g. Confirmed from the lab register.' : 'e.g. You were not in the lab register for this session.'}
                />
              </label>
              {actionError && <p className="text-xs text-jit-red">{actionError}</p>}
              <div className="flex justify-end gap-2">
                <button disabled={busy} onClick={() => setOpenId(null)} className="px-3 py-1.5 rounded-lg text-xs font-semibold border border-[#E2E2DE]">Cancel</button>
                <button
                  disabled={busy}
                  onClick={() => submit(c)}
                  className={`px-3 py-1.5 rounded-lg text-xs font-bold text-white flex items-center gap-1.5 disabled:opacity-60 ${mode === 'approve' ? 'bg-academic-green' : 'bg-jit-red'}`}
                >
                  {busy && <Loader2 className="w-3.5 h-3.5 animate-spin" />}
                  {mode === 'approve' ? 'Confirm: mark present' : 'Confirm rejection'}
                </button>
              </div>
            </div>
          )}
        </div>
      ))}
    </div>
  );
};
