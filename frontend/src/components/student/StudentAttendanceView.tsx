import React, { useCallback, useEffect, useState } from 'react';
import { CalendarCheck, AlertTriangle, CheckCircle2, Loader2, MessageSquarePlus, Clock, XCircle, Flame, X } from 'lucide-react';
import apiClient, { getApiErrorMessage } from '../../services/apiClient';

type Level = 'CRITICAL' | 'WARNING' | 'WATCH';
type CorrectionStatus = 'PENDING' | 'APPROVED' | 'REJECTED';

interface AlertItem { level: Level; code: string; text: string }

interface SubjectAttendance {
  id: number;
  code: string;
  name: string;
  semesterNumber: number | null;
  held: number;
  attended: number;
  percentage: number | null;
  belowThreshold: boolean;
  classesNeeded: number;
  classesCanMiss: number;
  absenceStreak: number;
  alerts: AlertItem[];
}

interface RecentEntry {
  recordId: number;
  sessionDate: string;
  lectureSlot: number;
  subjectCode: string;
  subjectName: string;
  sessionType: string;
  topicCovered: string | null;
  status: 'PRESENT' | 'ABSENT';
  correctionStatus: CorrectionStatus | null;
  canRequestCorrection: boolean;
}

interface CorrectionEntry {
  id: number;
  status: CorrectionStatus;
  reason: string;
  reviewerNote: string | null;
  reviewedBy: string | null;
  reviewedAt: string | null;
  createdAt: string | null;
  sessionDate: string;
  lectureSlot: number;
  subjectCode: string;
  subjectName: string;
}

interface StudentAttendanceResponse {
  thresholdPercentage: number;
  correctionWindowDays: number;
  overall: { held: number; attended: number; percentage: number | null };
  subjects: SubjectAttendance[];
  recent: RecentEntry[];
  alerts: (AlertItem & { subjectId: number; subjectCode: string; subjectName: string })[];
  corrections: CorrectionEntry[];
}

const MIN_REASON = 10;
const MAX_REASON = 500;

const formatDate = (iso: string) =>
  new Date(`${iso}T00:00:00`).toLocaleDateString(undefined, { weekday: 'short', day: 'numeric', month: 'short' });

const ALERT_STYLE: Record<Level, string> = {
  CRITICAL: 'border-l-jit-red bg-jit-red-light/60',
  WARNING: 'border-l-amber-500 bg-amber-50',
  WATCH: 'border-l-[#9A9C9A] bg-[#F7F7F4]',
};

/**
 * Lecture-level attendance recorded by faculty. Students cannot edit attendance, but they can ask
 * their faculty to review a recent absence; the faculty or an admin decides.
 */
export const StudentAttendanceView: React.FC = () => {
  const [data, setData] = useState<StudentAttendanceResponse | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);
  const [requestFor, setRequestFor] = useState<RecentEntry | null>(null);
  const [toast, setToast] = useState<string | null>(null);

  const load = useCallback(async () => {
    try {
      const res = await apiClient.get<StudentAttendanceResponse>('/attendance/me');
      setData(res.data);
      setError(null);
    } catch (err) {
      setError(getApiErrorMessage(err, 'Could not load your attendance.'));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => { load(); }, [load]);

  const threshold = data?.thresholdPercentage ?? 75;
  const overall = data?.overall;
  const alerts = data?.alerts ?? [];
  const corrections = data?.corrections ?? [];

  return (
    <div className="space-y-5 animate-in fade-in">
      {toast && (
        <div className="fixed bottom-6 right-6 z-50 bg-[#1E1F20] text-white px-4 py-3 rounded-xl shadow-lg text-xs flex items-center gap-2 border border-[#454746]">
          <CheckCircle2 className="w-4 h-4 text-academic-green" />
          <span>{toast}</span>
        </div>
      )}

      <div className="bg-white border border-[#E2E2DE] rounded-xl p-5 shadow-2xs flex items-center gap-3">
        <div className="w-10 h-10 rounded-lg bg-jit-red/10 text-jit-red flex items-center justify-center">
          <CalendarCheck className="w-5 h-5" />
        </div>
        <div>
          <h2 className="text-lg font-bold text-[#1E1F20] font-heading">My Attendance</h2>
          <p className="text-xs text-[#737775]">
            Lecture-by-lecture attendance recorded by your faculty. The minimum required is {threshold}% in every subject.
          </p>
        </div>
      </div>

      {loading && (
        <div className="p-8 flex justify-center text-xs text-[#737775] gap-2"><Loader2 className="w-4 h-4 animate-spin" /> Loading attendance…</div>
      )}
      {error && (
        <div className="p-3 rounded-lg bg-jit-red-light border border-jit-red/30 text-xs text-jit-red flex items-center gap-2">
          <AlertTriangle className="w-4 h-4" /> {error}
        </div>
      )}

      {data && data.subjects.length === 0 && (
        <div className="bg-white border border-[#E2E2DE] rounded-xl p-6 text-sm text-[#737775]">
          No lectures have been recorded for you yet. Attendance appears here as soon as your faculty start taking
          attendance in the app. Earlier semester percentages are on the <b>Academic &amp; Points</b> page.
        </div>
      )}

      {data && alerts.length > 0 && (
        <div className="bg-white border border-[#E2E2DE] rounded-xl p-4 shadow-2xs space-y-2">
          <div className="text-sm font-bold text-[#1E1F20] flex items-center gap-2">
            <AlertTriangle className="w-4 h-4 text-jit-red" /> Needs your attention
          </div>
          {alerts.map((a, i) => (
            <div key={`${a.subjectId}-${a.code}-${i}`} className={`border-l-4 rounded-r-lg px-3 py-2 text-xs ${ALERT_STYLE[a.level]}`}>
              <span className="font-mono font-semibold">{a.subjectCode}</span> <span className="text-[#454746]">{a.subjectName}</span>
              <div className="text-[#1E1F20] mt-0.5">{a.text}</div>
            </div>
          ))}
        </div>
      )}

      {data && data.subjects.length > 0 && overall && (
        <>
          <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
            <Tile label="Overall attendance" value={overall.percentage != null ? `${overall.percentage.toFixed(1)}%` : '—'}
              tone={overall.percentage != null && overall.percentage < threshold ? 'bad' : 'good'} />
            <Tile label="Lectures attended" value={`${overall.attended} / ${overall.held}`} />
            <Tile label="Subjects below requirement"
              value={String(data.subjects.filter((s) => s.belowThreshold).length)}
              tone={data.subjects.some((s) => s.belowThreshold) ? 'bad' : 'good'} />
          </div>

          <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
            {data.subjects.map((s) => {
              const pct = s.percentage ?? 0;
              const streak = (s.alerts ?? []).find((a) => a.code === 'ABSENCE_STREAK');
              return (
                <div key={s.id} className={`bg-white border rounded-xl p-4 shadow-2xs ${s.belowThreshold ? 'border-jit-red/40' : 'border-[#E2E2DE]'}`}>
                  <div className="flex items-start justify-between gap-2">
                    <div className="min-w-0">
                      <div className="text-[11px] font-mono text-[#737775]">{s.code}</div>
                      <div className="text-sm font-bold text-[#1E1F20] truncate">{s.name}</div>
                    </div>
                    <div className={`text-xl font-black font-heading ${s.belowThreshold ? 'text-jit-red' : 'text-academic-green-dark'}`}>
                      {s.percentage != null ? `${s.percentage.toFixed(1)}%` : '—'}
                    </div>
                  </div>
                  <div className="mt-3 h-2 rounded-full bg-[#EFEFEC] relative overflow-hidden" role="img" aria-label={`${pct}% attendance`}>
                    <div className={`h-full rounded-full ${s.belowThreshold ? 'bg-jit-red' : 'bg-academic-green'}`} style={{ width: `${Math.min(100, pct)}%` }} />
                    <div className="absolute top-0 bottom-0 w-0.5 bg-[#1E1F20]/60" style={{ left: `${threshold}%` }} title={`${threshold}% requirement`} />
                  </div>
                  <div className="mt-2 text-[11px] text-[#737775]">{s.attended} of {s.held} lectures attended</div>
                  <div className={`mt-1.5 text-xs flex items-center gap-1.5 ${s.belowThreshold ? 'text-jit-red' : 'text-academic-green-dark'}`}>
                    {s.belowThreshold ? <AlertTriangle className="w-3.5 h-3.5" /> : <CheckCircle2 className="w-3.5 h-3.5" />}
                    {s.belowThreshold
                      ? s.classesNeeded > 0
                        ? `Attend the next ${s.classesNeeded} lecture${s.classesNeeded === 1 ? '' : 's'} in a row to reach ${threshold}%.`
                        : `Below the ${threshold}% requirement.`
                      : s.classesCanMiss > 0
                        ? `On track. You can miss at most ${s.classesCanMiss} more lecture${s.classesCanMiss === 1 ? '' : 's'} and stay at ${threshold}%.`
                        : `Exactly at the limit. Missing the next lecture takes you below ${threshold}%.`}
                  </div>
                  {streak && (
                    <div className="mt-1 text-xs flex items-center gap-1.5 text-amber-700">
                      <Flame className="w-3.5 h-3.5" /> {streak.text}
                    </div>
                  )}
                </div>
              );
            })}
          </div>

          <div className="bg-white border border-[#E2E2DE] rounded-xl shadow-2xs overflow-hidden">
            <div className="p-4 border-b border-[#E2E2DE]">
              <div className="text-sm font-bold text-[#1E1F20]">Recent lectures</div>
              <div className="text-[11px] text-[#737775] mt-0.5">
                Marked absent by mistake? You can ask your faculty to review an absence within {data.correctionWindowDays} days of the lecture.
              </div>
            </div>
            <div className="overflow-x-auto">
              <table className="w-full text-xs">
                <thead className="bg-[#F7F7F4] text-[#737775] uppercase text-[10px] tracking-wider">
                  <tr>
                    <th className="text-left px-4 py-2">Date</th>
                    <th className="text-left px-4 py-2">Subject</th>
                    <th className="text-left px-4 py-2">Lecture</th>
                    <th className="text-left px-4 py-2">Topic</th>
                    <th className="text-left px-4 py-2">Status</th>
                    <th className="text-right px-4 py-2">Review</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-[#EFEFEC]">
                  {data.recent.map((r) => (
                    <tr key={r.recordId}>
                      <td className="px-4 py-2 whitespace-nowrap">{formatDate(r.sessionDate)}</td>
                      <td className="px-4 py-2"><span className="font-mono">{r.subjectCode}</span> <span className="text-[#737775]">{r.subjectName}</span></td>
                      <td className="px-4 py-2">L{r.lectureSlot} · <span className="capitalize">{r.sessionType.toLowerCase()}</span></td>
                      <td className="px-4 py-2 max-w-[240px] truncate" title={r.topicCovered || ''}>{r.topicCovered || '—'}</td>
                      <td className="px-4 py-2">
                        <span className={`px-2 py-0.5 rounded-full text-[10px] font-bold ${r.status === 'PRESENT' ? 'bg-academic-green-light text-academic-green-dark' : 'bg-jit-red-light text-jit-red'}`}>
                          {r.status === 'PRESENT' ? 'Present' : 'Absent'}
                        </span>
                      </td>
                      <td className="px-4 py-2 text-right whitespace-nowrap">
                        {r.correctionStatus ? (
                          <CorrectionChip status={r.correctionStatus} />
                        ) : r.canRequestCorrection ? (
                          <button
                            onClick={() => setRequestFor(r)}
                            className="px-2.5 py-1 rounded-lg text-[11px] font-semibold border border-[#E2E2DE] hover:bg-[#F7F7F4] inline-flex items-center gap-1"
                          >
                            <MessageSquarePlus className="w-3.5 h-3.5" /> Request correction
                          </button>
                        ) : (
                          <span className="text-[#C8C8C4]">—</span>
                        )}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        </>
      )}

      {data && corrections.length > 0 && (
        <div className="bg-white border border-[#E2E2DE] rounded-xl shadow-2xs overflow-hidden">
          <div className="p-4 border-b border-[#E2E2DE] text-sm font-bold text-[#1E1F20]">My correction requests</div>
          <ul className="divide-y divide-[#EFEFEC]">
            {corrections.map((c) => (
              <li key={c.id} className="px-4 py-3 text-xs flex flex-col sm:flex-row sm:items-start justify-between gap-2">
                <div className="min-w-0">
                  <div className="font-semibold text-[#1E1F20]">
                    <span className="font-mono">{c.subjectCode}</span> {c.subjectName} · {formatDate(c.sessionDate)} · L{c.lectureSlot}
                  </div>
                  <div className="text-[#454746] mt-0.5 break-words">“{c.reason}”</div>
                  {c.status !== 'PENDING' && (
                    <div className="text-[11px] text-[#737775] mt-1">
                      {c.status === 'APPROVED' ? 'Approved' : 'Rejected'}
                      {c.reviewedAt ? ` on ${new Date(c.reviewedAt).toLocaleDateString()}` : ''}
                      {c.reviewerNote ? ` — ${c.reviewerNote}` : ''}
                    </div>
                  )}
                </div>
                <CorrectionChip status={c.status} />
              </li>
            ))}
          </ul>
        </div>
      )}

      {requestFor && (
        <RequestCorrectionModal
          entry={requestFor}
          onClose={() => setRequestFor(null)}
          onSent={() => {
            setRequestFor(null);
            setToast('Request sent. Your faculty will review it.');
            setTimeout(() => setToast(null), 3500);
            load();
          }}
        />
      )}
    </div>
  );
};

const RequestCorrectionModal: React.FC<{ entry: RecentEntry; onClose: () => void; onSent: () => void }> = ({ entry, onClose, onSent }) => {
  const [reason, setReason] = useState('');
  const [sending, setSending] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const length = reason.trim().length;

  const send = async () => {
    if (length < MIN_REASON) return;
    setSending(true);
    setError(null);
    try {
      await apiClient.post('/attendance/me/corrections', { recordId: entry.recordId, reason: reason.trim() });
      onSent();
    } catch (err) {
      setError(getApiErrorMessage(err, 'Could not send your request.'));
      setSending(false);
    }
  };

  return (
    <div className="fixed inset-0 z-50 bg-black/40 flex items-center justify-center p-4 nslb-overlay animate-in fade-in duration-200" onClick={() => !sending && onClose()}>
      <div className="bg-white rounded-2xl max-w-md w-full p-5 shadow-xl" role="dialog" aria-modal="true" onClick={(e) => e.stopPropagation()}>
        <div className="flex items-start justify-between gap-3">
          <div>
            <h3 className="text-base font-bold text-[#1E1F20] font-heading">Ask for a review of this absence</h3>
            <p className="text-xs text-[#737775] mt-1">
              <span className="font-mono">{entry.subjectCode}</span> {entry.subjectName} · {formatDate(entry.sessionDate)} · Lecture {entry.lectureSlot}
            </p>
          </div>
          <button onClick={onClose} disabled={sending} className="p-1 rounded-lg hover:bg-[#F7F7F4] text-[#737775]" aria-label="Close">
            <X className="w-4 h-4" />
          </button>
        </div>
        <label className="block mt-4 text-xs">
          <span className="block font-medium text-[#454746] mb-1">What happened?</span>
          <textarea
            value={reason}
            onChange={(e) => setReason(e.target.value)}
            maxLength={MAX_REASON}
            rows={4}
            autoFocus
            placeholder="e.g. I was present and sat in the second row; my roll number may have been ticked by mistake."
            className="w-full px-3 py-2 text-xs border border-[#E2E2DE] rounded-lg"
          />
          <span className={`block text-[11px] mt-1 ${length > 0 && length < MIN_REASON ? 'text-jit-red' : 'text-[#737775]'}`}>
            {length < MIN_REASON ? `At least ${MIN_REASON} characters` : `${reason.length}/${MAX_REASON}`}
          </span>
        </label>
        <p className="text-[11px] text-[#737775] mt-2">
          Your faculty sees this message. You can send one request per lecture; if it is approved, the lecture is marked
          present and your percentage is updated.
        </p>
        {error && <p className="text-xs text-jit-red mt-3">{error}</p>}
        <div className="mt-4 flex justify-end gap-2">
          <button disabled={sending} onClick={onClose} className="px-4 py-2 rounded-xl text-xs font-semibold border border-[#E2E2DE]">Cancel</button>
          <button
            disabled={sending || length < MIN_REASON}
            onClick={send}
            className="px-4 py-2 rounded-xl text-xs font-bold bg-jit-red text-white flex items-center gap-1.5 disabled:opacity-60"
          >
            {sending && <Loader2 className="w-3.5 h-3.5 animate-spin" />} Send request
          </button>
        </div>
      </div>
    </div>
  );
};

const CorrectionChip: React.FC<{ status: CorrectionStatus }> = ({ status }) => {
  if (status === 'APPROVED') {
    return <span className="inline-flex items-center gap-1 px-2 py-0.5 rounded-full text-[10px] font-bold bg-academic-green-light text-academic-green-dark shrink-0"><CheckCircle2 className="w-3 h-3" /> Approved</span>;
  }
  if (status === 'REJECTED') {
    return <span className="inline-flex items-center gap-1 px-2 py-0.5 rounded-full text-[10px] font-bold bg-jit-red-light text-jit-red shrink-0"><XCircle className="w-3 h-3" /> Rejected</span>;
  }
  return <span className="inline-flex items-center gap-1 px-2 py-0.5 rounded-full text-[10px] font-bold bg-amber-100 text-amber-900 shrink-0"><Clock className="w-3 h-3" /> Pending review</span>;
};

const Tile: React.FC<{ label: string; value: string; tone?: 'good' | 'bad' }> = ({ label, value, tone }) => (
  <div className="bg-white border border-[#E2E2DE] rounded-xl p-4 shadow-2xs">
    <div className="text-[11px] font-semibold uppercase tracking-wide text-[#737775]">{label}</div>
    <div className={`text-xl font-black font-heading mt-1 ${tone === 'bad' ? 'text-jit-red' : tone === 'good' ? 'text-academic-green-dark' : 'text-[#1E1F20]'}`}>{value}</div>
  </div>
);
