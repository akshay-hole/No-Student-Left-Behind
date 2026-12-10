import React, { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import {
  CalendarCheck,
  CheckCircle2,
  UserX,
  UserCheck,
  Search,
  Lock,
  Trash2,
  Pencil,
  AlertTriangle,
  Loader2,
  ListChecks,
  BarChart3,
  Bell,
  Inbox,
  ShieldAlert,
} from 'lucide-react';
import apiClient, { getApiErrorMessage } from '../../services/apiClient';
import { useAuth } from '../../context/AuthContext';
import { AttendanceAlertsPanel } from './AttendanceAlertsPanel';
import { AttendanceCorrectionsPanel, type CorrectionRequest } from './AttendanceCorrectionsPanel';
import {
  ATTENDANCE_VIEW_EVENT,
  takeRequestedAttendanceView,
  type AttendanceView,
} from './attendanceViewRequest';

/** Same minimum the server applies to a reason for changing a locked record. */
const MIN_CORRECTION_REASON = 5;

type MarkingMode = 'MARK_ABSENT' | 'MARK_PRESENT';
type SessionType = 'LECTURE' | 'PRACTICAL' | 'TUTORIAL';

interface ClassOption {
  subjectId: number;
  code: string;
  name: string;
  division: string;
  label: string;
  semesterNumber?: number | null;
}

interface RegisterStudent {
  studentProfileId: number;
  name: string;
  rollNumber: string | null;
  division: string | null;
  status: 'PRESENT' | 'ABSENT' | null;
  held: number;
  attended: number;
  percentage: number | null;
}

interface SessionSummary {
  id: number;
  sessionDate: string;
  lectureSlot: number;
  division: string;
  sessionType: SessionType;
  topicCovered: string | null;
  markingMode: MarkingMode;
  totalStudents: number;
  presentCount: number;
  absentCount: number;
  recordedBy: string;
  lastEditedBy: string | null;
  createdAt: string | null;
  updatedAt: string | null;
  editable: boolean;
  /** Past the faculty edit window. Only admins can still change it, with a reason. */
  locked: boolean;
  editableUntil: string | null;
}

interface RegisterResponse {
  thresholdPercentage: number;
  maxLectureSlots: number;
  backdateDays: number | null;
  editWindowHours: number;
  today: string;
  students: RegisterStudent[];
  session: SessionSummary | null;
}

interface SummaryRow {
  studentProfileId: number;
  name: string;
  rollNumber: string | null;
  held: number;
  attended: number;
  percentage: number | null;
  belowThreshold: boolean;
  classesNeeded: number;
}

interface SummaryResponse {
  thresholdPercentage: number;
  sessionsHeld: number;
  defaulterCount: number;
  students: SummaryRow[];
}

const MODE_KEY = 'nslb.attendance.markingMode';

const localToday = () => {
  const d = new Date();
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
};

const shiftDate = (iso: string, days: number) => {
  const [y, m, d] = iso.split('-').map(Number);
  const dt = new Date(y, m - 1, d + days);
  return `${dt.getFullYear()}-${String(dt.getMonth() + 1).padStart(2, '0')}-${String(dt.getDate()).padStart(2, '0')}`;
};

const formatDate = (iso: string) =>
  new Date(`${iso}T00:00:00`).toLocaleDateString(undefined, { weekday: 'short', day: 'numeric', month: 'short', year: 'numeric' });

const formatDateTime = (iso: string | null) => (iso ? new Date(iso).toLocaleString() : '—');

const readStoredMode = (): MarkingMode => {
  try {
    const v = localStorage.getItem(MODE_KEY);
    return v === 'MARK_PRESENT' ? 'MARK_PRESENT' : 'MARK_ABSENT';
  } catch {
    return 'MARK_ABSENT';
  }
};

export const FacultyAttendanceView: React.FC = () => {
  const { user } = useAuth();
  const isStaffAdmin = user?.role === 'ADMIN' || user?.role === 'DEPT_ADMIN';
  const [view, setView] = useState<AttendanceView>(() => takeRequestedAttendanceView() ?? 'take');
  const [corrections, setCorrections] = useState<CorrectionRequest[] | null>(null);
  const [correctionsError, setCorrectionsError] = useState<string | null>(null);
  const [correctionReason, setCorrectionReason] = useState('');
  const [deleteTarget, setDeleteTarget] = useState<SessionSummary | null>(null);
  const [deleteReason, setDeleteReason] = useState('');
  const [deleting, setDeleting] = useState(false);
  const [deleteError, setDeleteError] = useState<string | null>(null);
  const [classes, setClasses] = useState<ClassOption[]>([]);
  const [classesError, setClassesError] = useState<string | null>(null);
  const [classKey, setClassKey] = useState('');
  const [date, setDate] = useState(localToday());
  const [slot, setSlot] = useState(1);
  const [sessionType, setSessionType] = useState<SessionType>('LECTURE');
  const [topic, setTopic] = useState('');

  const [mode, setMode] = useState<MarkingMode>(readStoredMode);
  const [register, setRegister] = useState<RegisterResponse | null>(null);
  const [presentIds, setPresentIds] = useState<Set<number>>(new Set());
  const [pristine, setPristine] = useState(true);
  const [loadingRegister, setLoadingRegister] = useState(false);
  const [registerError, setRegisterError] = useState<string | null>(null);
  const [search, setSearch] = useState('');

  const [sessions, setSessions] = useState<SessionSummary[]>([]);
  const [summary, setSummary] = useState<SummaryResponse | null>(null);
  const [defaultersOnly, setDefaultersOnly] = useState(false);

  const [confirmOpen, setConfirmOpen] = useState(false);
  const [saving, setSaving] = useState(false);
  const [saveError, setSaveError] = useState<string | null>(null);
  const [toast, setToast] = useState<string | null>(null);
  const requestSeq = useRef(0);
  const topRef = useRef<HTMLDivElement>(null);

  const selectedClass = useMemo(
    () => classes.find((c) => `${c.subjectId}|${c.division}` === classKey) || null,
    [classes, classKey]
  );

  const showToast = (msg: string) => {
    setToast(msg);
    setTimeout(() => setToast(null), 3500);
  };

  // ---- load classes once
  useEffect(() => {
    apiClient
      .get<ClassOption[]>('/attendance/classes')
      .then((res) => {
        setClasses(res.data);
        if (res.data.length > 0) setClassKey(`${res.data[0].subjectId}|${res.data[0].division}`);
      })
      .catch((err) => setClassesError(getApiErrorMessage(err, 'Could not load your classes.')));
  }, []);

  // ---- load register for class + date + lecture
  const loadRegister = useCallback(async () => {
    if (!selectedClass) return;
    const seq = ++requestSeq.current;
    setLoadingRegister(true);
    setRegisterError(null);
    setSaveError(null);
    try {
      const res = await apiClient.get<RegisterResponse>('/attendance/register', {
        params: { subjectId: selectedClass.subjectId, division: selectedClass.division, date, slot },
      });
      if (seq !== requestSeq.current) return;
      const data = res.data;
      setRegister(data);
      if (data.session) {
        setMode(data.session.markingMode);
        setSessionType(data.session.sessionType);
        setTopic(data.session.topicCovered || '');
        setPresentIds(new Set(data.students.filter((s) => s.status === 'PRESENT').map((s) => s.studentProfileId)));
      } else {
        setTopic('');
        setPresentIds(mode === 'MARK_ABSENT' ? new Set(data.students.map((s) => s.studentProfileId)) : new Set());
      }
      setPristine(true);
    } catch (err) {
      if (seq === requestSeq.current) {
        setRegister(null);
        setRegisterError(getApiErrorMessage(err, 'Could not load the class register.'));
      }
    } finally {
      if (seq === requestSeq.current) setLoadingRegister(false);
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [selectedClass, date, slot]);

  const loadSessions = useCallback(async () => {
    if (!selectedClass) return;
    try {
      const res = await apiClient.get<SessionSummary[]>('/attendance/sessions', {
        params: { subjectId: selectedClass.subjectId, division: selectedClass.division },
      });
      setSessions(res.data);
    } catch {
      setSessions([]);
    }
  }, [selectedClass]);

  const loadSummary = useCallback(async () => {
    if (!selectedClass) return;
    try {
      const res = await apiClient.get<SummaryResponse>('/attendance/summary', {
        params: { subjectId: selectedClass.subjectId, division: selectedClass.division },
      });
      setSummary(res.data);
    } catch (err) {
      setSummary(null);
      setRegisterError(getApiErrorMessage(err, 'Could not load the attendance summary.'));
    }
  }, [selectedClass]);

  const loadCorrections = useCallback(async () => {
    try {
      const res = await apiClient.get<CorrectionRequest[]>('/attendance/corrections');
      setCorrections(res.data);
      setCorrectionsError(null);
    } catch (err) {
      setCorrectionsError(getApiErrorMessage(err, 'Could not load correction requests.'));
    }
  }, []);

  useEffect(() => { loadRegister(); }, [loadRegister]);
  useEffect(() => { loadSessions(); }, [loadSessions]);
  useEffect(() => { if (view === 'summary') loadSummary(); }, [view, loadSummary]);
  // Pending count shows on the tab, so load once up front and again whenever the tab opens.
  useEffect(() => { loadCorrections(); }, [loadCorrections]);
  useEffect(() => { if (view === 'corrections') loadCorrections(); }, [view, loadCorrections]);

  // A top-bar notice can ask this screen to switch view while it is already open.
  useEffect(() => {
    const onRequest = (e: Event) => {
      const v = (e as CustomEvent<AttendanceView>).detail;
      takeRequestedAttendanceView();
      if (v) setView(v);
    };
    window.addEventListener(ATTENDANCE_VIEW_EVENT, onRequest);
    return () => window.removeEventListener(ATTENDANCE_VIEW_EVENT, onRequest);
  }, []);

  // ---- marking
  const students = register?.students || [];
  const session = register?.session || null;
  const locked = !!session && !session.editable;
  /** An admin changing a record that faculty can no longer edit: a reason is required and audited. */
  const correctingLocked = !!session && session.editable && session.locked;
  const pendingCorrections = corrections?.length ?? 0;
  const threshold = register?.thresholdPercentage ?? 75;

  const isTicked = (id: number) => (mode === 'MARK_ABSENT' ? !presentIds.has(id) : presentIds.has(id));

  const toggle = (id: number) => {
    if (locked) return;
    setPresentIds((prev) => {
      const next = new Set(prev);
      if (next.has(id)) next.delete(id);
      else next.add(id);
      return next;
    });
    setPristine(false);
  };

  const changeMode = (next: MarkingMode) => {
    if (next === mode || locked) return;
    setMode(next);
    try { localStorage.setItem(MODE_KEY, next); } catch { /* ignore */ }
    // Fresh register with nothing ticked yet: start from the new mode's default.
    // Otherwise keep the marks already made - only the meaning of a tick changes.
    if (!session && pristine) {
      setPresentIds(next === 'MARK_ABSENT' ? new Set(students.map((s) => s.studentProfileId)) : new Set());
    }
  };

  const tickAll = (tick: boolean) => {
    if (locked) return;
    const allIds = students.map((s) => s.studentProfileId);
    // In MARK_ABSENT a tick means absent; in MARK_PRESENT a tick means present.
    const makePresent = mode === 'MARK_ABSENT' ? !tick : tick;
    setPresentIds(makePresent ? new Set(allIds) : new Set());
    setPristine(false);
  };

  const presentCount = students.filter((s) => presentIds.has(s.studentProfileId)).length;
  const absentCount = students.length - presentCount;
  const tickedCount = students.filter((s) => isTicked(s.studentProfileId)).length;
  const absentees = students.filter((s) => !presentIds.has(s.studentProfileId));

  const filteredStudents = students.filter((s) => {
    if (!search.trim()) return true;
    const q = search.toLowerCase();
    return s.name.toLowerCase().includes(q) || (s.rollNumber || '').toLowerCase().includes(q);
  });

  const minDate = register?.backdateDays != null ? shiftDate(register.today, -register.backdateDays) : undefined;
  const maxDate = register?.today || localToday();

  const save = async () => {
    if (!selectedClass) return;
    if (correctingLocked && correctionReason.trim().length < MIN_CORRECTION_REASON) {
      setSaveError(`Give a reason for correcting a locked record (at least ${MIN_CORRECTION_REASON} characters).`);
      return;
    }
    setSaving(true);
    setSaveError(null);
    try {
      const markedStudentIds = students
        .filter((s) => isTicked(s.studentProfileId))
        .map((s) => s.studentProfileId);
      const res = await apiClient.post<{ updated: boolean }>('/attendance/sessions', {
        subjectId: selectedClass.subjectId,
        division: selectedClass.division,
        sessionDate: date,
        lectureSlot: slot,
        sessionType,
        topicCovered: topic.trim() || null,
        markingMode: mode,
        markedStudentIds,
        correctionReason: correctingLocked ? correctionReason.trim() : null,
      });
      setConfirmOpen(false);
      setCorrectionReason('');
      showToast(`${res.data.updated ? 'Attendance updated' : 'Attendance saved'}: ${presentCount} present, ${absentCount} absent.`);
      await Promise.all([loadRegister(), loadSessions()]);
    } catch (err) {
      setSaveError(getApiErrorMessage(err, 'Could not save attendance.'));
    } finally {
      setSaving(false);
    }
  };

  const openDelete = (s: SessionSummary) => {
    setDeleteTarget(s);
    setDeleteReason('');
    setDeleteError(null);
  };

  const confirmDelete = async () => {
    const s = deleteTarget;
    if (!s) return;
    if (s.locked && deleteReason.trim().length < MIN_CORRECTION_REASON) {
      setDeleteError(`Give a reason for deleting a locked record (at least ${MIN_CORRECTION_REASON} characters).`);
      return;
    }
    setDeleting(true);
    setDeleteError(null);
    try {
      await apiClient.delete(`/attendance/sessions/${s.id}`, {
        params: deleteReason.trim() ? { reason: deleteReason.trim() } : undefined,
      });
      setDeleteTarget(null);
      showToast('Attendance session deleted.');
      await Promise.all([loadRegister(), loadSessions(), loadCorrections()]);
    } catch (err) {
      setDeleteError(getApiErrorMessage(err, 'Could not delete the session.'));
    } finally {
      setDeleting(false);
    }
  };

  const openSession = (s: SessionSummary) => {
    setView('take');
    setDate(s.sessionDate);
    setSlot(s.lectureSlot);
    topRef.current?.scrollIntoView({ behavior: 'smooth', block: 'start' });
  };

  const pctClass = (p: number | null) =>
    p == null ? 'text-[#737775]' : p < threshold ? 'text-jit-red font-bold' : 'text-academic-green-dark font-semibold';

  return (
    <div ref={topRef} className="space-y-5 max-w-7xl mx-auto pb-28 font-sans animate-in fade-in">
      {toast && (
        <div className="fixed bottom-6 right-6 z-50 bg-[#1E1F20] text-white px-4 py-3 rounded-xl shadow-lg text-xs flex items-center gap-2 border border-[#454746]">
          <CheckCircle2 className="w-4 h-4 text-academic-green" />
          <span>{toast}</span>
        </div>
      )}

      {/* Header */}
      <div className="bg-white rounded-2xl p-5 md:p-6 border border-[#E2E2DE] shadow-card flex flex-col md:flex-row md:items-center justify-between gap-4">
        <div className="flex items-start gap-3.5">
          <div className="w-11 h-11 rounded-xl bg-jit-red/10 text-jit-red flex items-center justify-center shrink-0 mt-0.5">
            <CalendarCheck className="w-6 h-6" />
          </div>
          <div>
            <h1 className="text-xl md:text-2xl font-bold text-[#1E1F20] font-heading tracking-tight">Lecture Attendance</h1>
            <p className="text-xs text-[#737775] mt-1 max-w-2xl">
              {isStaffAdmin ? (
                <>
                  Review and correct lecture attendance, follow up on students below the requirement and decide on
                  students' correction requests. Faculty can edit a lecture for {register?.editWindowHours ?? 48} hours;
                  after that only administrators can change it, with a reason that is recorded in the audit log.
                </>
              ) : (
                <>
                  Take attendance for each lecture. Subject and semester attendance percentages are calculated automatically
                  from these records. You can correct a lecture for {register?.editWindowHours ?? 48} hours after saving.
                </>
              )}
            </p>
          </div>
        </div>
        <div className="flex flex-wrap gap-2">
          <ViewTab active={view === 'take'} onClick={() => setView('take')} icon={<ListChecks className="w-3.5 h-3.5" />} label={isStaffAdmin ? 'Lectures' : 'Take attendance'} />
          <ViewTab active={view === 'summary'} onClick={() => setView('summary')} icon={<BarChart3 className="w-3.5 h-3.5" />} label="Class summary" />
          <ViewTab active={view === 'alerts'} onClick={() => setView('alerts')} icon={<Bell className="w-3.5 h-3.5" />} label="Alerts" />
          <ViewTab
            active={view === 'corrections'}
            onClick={() => setView('corrections')}
            icon={<Inbox className="w-3.5 h-3.5" />}
            label="Correction requests"
            badge={pendingCorrections > 0 ? pendingCorrections : undefined}
          />
        </div>
      </div>

      {classesError && <ErrorBox message={classesError} />}
      {!classesError && classes.length === 0 && (view === 'take' || view === 'summary') && (
        <div className="bg-white border border-[#E2E2DE] rounded-xl p-6 text-sm text-[#737775]">
          {isStaffAdmin
            ? 'No subjects have been allocated to faculty yet, so there are no classes to show.'
            : 'You have no classes allocated yet. Ask your department admin to allocate subjects to you.'}
        </div>
      )}

      {view === 'alerts' && <AttendanceAlertsPanel />}

      {view === 'corrections' && (
        <AttendanceCorrectionsPanel
          items={corrections}
          error={correctionsError}
          onChanged={(message) => {
            showToast(message);
            loadCorrections();
            loadRegister();
            loadSessions();
          }}
        />
      )}

      {classes.length > 0 && (view === 'take' || view === 'summary') && (
        <div className="bg-white rounded-2xl p-4 md:p-5 border border-[#E2E2DE] shadow-2xs grid grid-cols-1 md:grid-cols-12 gap-3">
          <Field label="Class" className="md:col-span-5">
            <select value={classKey} onChange={(e) => setClassKey(e.target.value)} className={inputCls}>
              {classes.map((c) => (
                <option key={`${c.subjectId}|${c.division}`} value={`${c.subjectId}|${c.division}`}>{c.label}</option>
              ))}
            </select>
          </Field>
          {view === 'take' && (
            <>
              <Field label="Date" className="md:col-span-3">
                <input type="date" value={date} min={minDate} max={maxDate} onChange={(e) => e.target.value && setDate(e.target.value)} className={inputCls} />
              </Field>
              <Field label="Lecture no." className="md:col-span-2">
                <select value={slot} onChange={(e) => setSlot(Number(e.target.value))} className={inputCls}>
                  {Array.from({ length: register?.maxLectureSlots || 10 }, (_, i) => i + 1).map((n) => (
                    <option key={n} value={n}>Lecture {n}</option>
                  ))}
                </select>
              </Field>
              <Field label="Type" className="md:col-span-2">
                <select value={sessionType} disabled={locked} onChange={(e) => setSessionType(e.target.value as SessionType)} className={inputCls}>
                  <option value="LECTURE">Lecture</option>
                  <option value="PRACTICAL">Practical</option>
                  <option value="TUTORIAL">Tutorial</option>
                </select>
              </Field>
              <Field label="Topic covered (optional)" className="md:col-span-12">
                <input value={topic} disabled={locked} maxLength={255} onChange={(e) => setTopic(e.target.value)} placeholder="e.g. Unit 3 – Page replacement algorithms" className={inputCls} />
              </Field>
            </>
          )}
        </div>
      )}

      {registerError && (view === 'take' || view === 'summary') && <ErrorBox message={registerError} />}

      {/* ---------------- TAKE ATTENDANCE ---------------- */}
      {view === 'take' && selectedClass && (
        <>
          {/* Marking mode */}
          <div className="bg-white rounded-2xl p-4 md:p-5 border border-[#E2E2DE] shadow-2xs">
            <div className="text-[11px] font-bold uppercase tracking-wider text-[#737775] mb-2">How do you want to mark?</div>
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
              <ModeCard
                active={mode === 'MARK_ABSENT'}
                disabled={locked}
                onClick={() => changeMode('MARK_ABSENT')}
                icon={<UserX className="w-5 h-5" />}
                title="Mark absent students"
                text="Everyone starts as Present. Tick only the students who are absent."
              />
              <ModeCard
                active={mode === 'MARK_PRESENT'}
                disabled={locked}
                onClick={() => changeMode('MARK_PRESENT')}
                icon={<UserCheck className="w-5 h-5" />}
                title="Mark present students"
                text="Everyone starts as Absent. Tick only the students who are present."
              />
            </div>
            {!pristine && !session && (
              <p className="text-[11px] text-[#737775] mt-2">Switching mode keeps the marks you have already made.</p>
            )}
          </div>

          {/* Existing session banner */}
          {session && (
            <div className={`rounded-xl p-3.5 border text-xs flex items-start gap-2 ${
              locked ? 'bg-[#F4F4F2] border-[#E2E2DE] text-[#454746]'
                : correctingLocked ? 'bg-jit-red-light border-jit-red/30 text-[#1E1F20]'
                : 'bg-amber-50 border-amber-200 text-amber-900'}`}>
              {locked ? <Lock className="w-4 h-4 mt-0.5 shrink-0" />
                : correctingLocked ? <ShieldAlert className="w-4 h-4 mt-0.5 shrink-0 text-jit-red" />
                : <Pencil className="w-4 h-4 mt-0.5 shrink-0" />}
              <div>
                Attendance for this lecture was recorded by <b>{session.recordedBy}</b> on {formatDateTime(session.createdAt)}
                {session.lastEditedBy && <> and last edited by <b>{session.lastEditedBy}</b> on {formatDateTime(session.updatedAt)}</>}.{' '}
                {locked
                  ? 'It is now locked. Ask your department admin if it needs a correction. Students can also ask for a review of their own absence, which appears under Correction requests.'
                  : correctingLocked
                    ? 'This record is past the faculty edit window. You can still correct it as an administrator; you will be asked for a reason, and the change is recorded in the audit log.'
                    : session.editableUntil
                      ? `You are editing it — changes allowed until ${formatDateTime(session.editableUntil)}.`
                      : 'You are editing it.'}
              </div>
            </div>
          )}

          {/* Register */}
          <div className="bg-white rounded-2xl border border-[#E2E2DE] shadow-2xs overflow-hidden">
            <div className="p-4 flex flex-col md:flex-row md:items-center justify-between gap-3 border-b border-[#E2E2DE]">
              <div>
                <div className="text-sm font-bold text-[#1E1F20]">
                  Register · {formatDate(date)} · Lecture {slot}
                </div>
                <div className="text-[11px] text-[#737775]">
                  {students.length} students · ticking marks a student as{' '}
                  <b className={mode === 'MARK_ABSENT' ? 'text-jit-red' : 'text-academic-green-dark'}>
                    {mode === 'MARK_ABSENT' ? 'ABSENT' : 'PRESENT'}
                  </b>
                </div>
              </div>
              <div className="flex flex-wrap gap-2 items-center">
                <div className="relative">
                  <Search className="w-3.5 h-3.5 absolute left-2.5 top-1/2 -translate-y-1/2 text-[#737775]" />
                  <input value={search} onChange={(e) => setSearch(e.target.value)} placeholder="Search roll no. or name" className="pl-8 pr-3 py-1.5 text-xs border border-[#E2E2DE] rounded-lg w-52" />
                </div>
                <button disabled={locked} onClick={() => tickAll(true)} className={smallBtn}>Tick all</button>
                <button disabled={locked} onClick={() => tickAll(false)} className={smallBtn}>Clear ticks</button>
              </div>
            </div>

            {loadingRegister ? (
              <div className="p-8 flex justify-center text-[#737775] text-xs gap-2"><Loader2 className="w-4 h-4 animate-spin" /> Loading register…</div>
            ) : students.length === 0 ? (
              <div className="p-8 text-center text-xs text-[#737775]">No active students are on the register for this class.</div>
            ) : (
              <ul className="divide-y divide-[#EFEFEC] max-h-[55vh] overflow-y-auto">
                {filteredStudents.map((s) => {
                  const ticked = isTicked(s.studentProfileId);
                  const present = presentIds.has(s.studentProfileId);
                  return (
                    <li key={s.studentProfileId}>
                      <label className={`flex items-center gap-3 px-4 py-2.5 text-xs ${locked ? 'cursor-not-allowed' : 'cursor-pointer hover:bg-[#FAFAF8]'} ${ticked ? (mode === 'MARK_ABSENT' ? 'bg-jit-red/5' : 'bg-academic-green-light/40') : ''}`}>
                        <input
                          type="checkbox"
                          checked={ticked}
                          disabled={locked}
                          onChange={() => toggle(s.studentProfileId)}
                          className={`w-4 h-4 ${mode === 'MARK_ABSENT' ? 'accent-[#A51E17]' : 'accent-[#285B36]'}`}
                        />
                        <span className="w-28 font-mono text-[#454746] shrink-0">{s.rollNumber || '—'}</span>
                        <span className="flex-1 font-semibold text-[#1E1F20] truncate">{s.name}</span>
                        <span className={`hidden sm:inline w-28 text-right ${pctClass(s.percentage)}`} title={`${s.attended}/${s.held} lectures attended so far`}>
                          {s.percentage != null ? `${s.percentage.toFixed(1)}% (${s.attended}/${s.held})` : 'No lectures yet'}
                        </span>
                        <span className={`w-16 text-center px-2 py-0.5 rounded-full text-[10px] font-bold ${present ? 'bg-academic-green-light text-academic-green-dark' : 'bg-jit-red-light text-jit-red'}`}>
                          {present ? 'Present' : 'Absent'}
                        </span>
                      </label>
                    </li>
                  );
                })}
              </ul>
            )}
          </div>

          {/* Recent sessions */}
          <div className="bg-white rounded-2xl border border-[#E2E2DE] shadow-2xs">
            <div className="p-4 border-b border-[#E2E2DE] text-sm font-bold text-[#1E1F20]">Recent lectures for this class</div>
            {sessions.length === 0 ? (
              <div className="p-5 text-xs text-[#737775]">No attendance recorded for this class yet.</div>
            ) : (
              <div className="overflow-x-auto">
                <table className="w-full text-xs">
                  <thead className="bg-[#F7F7F4] text-[#737775] uppercase text-[10px] tracking-wider">
                    <tr>
                      <th className="text-left px-4 py-2">Date</th>
                      <th className="text-left px-4 py-2">Lecture</th>
                      <th className="text-left px-4 py-2">Type</th>
                      <th className="text-left px-4 py-2">Topic</th>
                      <th className="text-right px-4 py-2">Present</th>
                      <th className="text-left px-4 py-2">Recorded by</th>
                      <th className="text-right px-4 py-2">Actions</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-[#EFEFEC]">
                    {sessions.map((s) => (
                      <tr key={s.id} className={s.sessionDate === date && s.lectureSlot === slot ? 'bg-amber-50/60' : ''}>
                        <td className="px-4 py-2 whitespace-nowrap">{formatDate(s.sessionDate)}</td>
                        <td className="px-4 py-2">L{s.lectureSlot}</td>
                        <td className="px-4 py-2 capitalize">{s.sessionType.toLowerCase()}</td>
                        <td className="px-4 py-2 max-w-[220px] truncate" title={s.topicCovered || ''}>{s.topicCovered || '—'}</td>
                        <td className="px-4 py-2 text-right font-semibold">{s.presentCount}/{s.totalStudents}</td>
                        <td className="px-4 py-2">{s.recordedBy}</td>
                        <td className="px-4 py-2">
                          <div className="flex justify-end gap-1.5">
                            {s.locked && (
                              <span className="self-center text-[#737775]" title={s.editable ? 'Past the faculty edit window — changes need a reason' : 'Locked'}>
                                <Lock className="w-3.5 h-3.5" />
                              </span>
                            )}
                            <button onClick={() => openSession(s)} className={smallBtn}>{s.editable ? (s.locked ? 'Open / correct' : 'Open / edit') : 'View'}</button>
                            {s.editable && (
                              <button onClick={() => openDelete(s)} className="p-1.5 rounded-lg border border-[#E2E2DE] text-jit-red hover:bg-jit-red-light" title="Delete">
                                <Trash2 className="w-3.5 h-3.5" />
                              </button>
                            )}
                          </div>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>

          {/* Sticky save bar */}
          {students.length > 0 && !locked && (
            <div className="fixed bottom-0 left-0 right-0 md:left-64 z-40 bg-white/95 backdrop-blur border-t border-[#E2E2DE] px-4 py-3">
              <div className="max-w-7xl mx-auto flex flex-col sm:flex-row items-center justify-between gap-3">
                <div className="text-xs flex flex-wrap gap-x-4 gap-y-1">
                  <span><b className="text-academic-green-dark">{presentCount}</b> present</span>
                  <span><b className="text-jit-red">{absentCount}</b> absent</span>
                  <span className="text-[#737775]">{students.length} total · {tickedCount} ticked</span>
                </div>
                <div className="flex items-center gap-2">
                  {saveError && <span className="text-xs text-jit-red">{saveError}</span>}
                  <button onClick={() => { setSaveError(null); setCorrectionReason(''); setConfirmOpen(true); }} className="px-4 py-2 rounded-xl bg-jit-red hover:bg-jit-red-dark text-white text-xs font-bold flex items-center gap-1.5">
                    <CheckCircle2 className="w-4 h-4" /> {correctingLocked ? 'Correct attendance' : session ? 'Update attendance' : 'Save attendance'}
                  </button>
                </div>
              </div>
            </div>
          )}
        </>
      )}

      {/* ---------------- CLASS SUMMARY ---------------- */}
      {view === 'summary' && selectedClass && (
        <div className="bg-white rounded-2xl border border-[#E2E2DE] shadow-2xs overflow-hidden">
          <div className="p-4 flex flex-col md:flex-row md:items-center justify-between gap-3 border-b border-[#E2E2DE]">
            <div>
              <div className="text-sm font-bold text-[#1E1F20]">{selectedClass.label}</div>
              <div className="text-[11px] text-[#737775]">
                {summary ? `${summary.sessionsHeld} lectures held · ${summary.defaulterCount} below ${summary.thresholdPercentage}%` : 'Loading…'}
              </div>
            </div>
            <label className="text-xs flex items-center gap-2 cursor-pointer">
              <input type="checkbox" checked={defaultersOnly} onChange={(e) => setDefaultersOnly(e.target.checked)} className="accent-[#A51E17]" />
              Show only students below {summary?.thresholdPercentage ?? 75}%
            </label>
          </div>
          {summary && (
            <div className="overflow-x-auto">
              <table className="w-full text-xs">
                <thead className="bg-[#F7F7F4] text-[#737775] uppercase text-[10px] tracking-wider">
                  <tr>
                    <th className="text-left px-4 py-2">Roll no.</th>
                    <th className="text-left px-4 py-2">Student</th>
                    <th className="text-right px-4 py-2">Attended</th>
                    <th className="text-right px-4 py-2">Attendance</th>
                    <th className="text-left px-4 py-2">Status</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-[#EFEFEC]">
                  {summary.students
                    .filter((r) => !defaultersOnly || r.belowThreshold)
                    .map((r) => (
                      <tr key={r.studentProfileId}>
                        <td className="px-4 py-2 font-mono">{r.rollNumber || '—'}</td>
                        <td className="px-4 py-2 font-semibold">{r.name}</td>
                        <td className="px-4 py-2 text-right">{r.attended}/{r.held}</td>
                        <td className={`px-4 py-2 text-right ${pctClass(r.percentage)}`}>{r.percentage != null ? `${r.percentage.toFixed(1)}%` : '—'}</td>
                        <td className="px-4 py-2">
                          {r.percentage == null ? (
                            <span className="text-[#737775]">No lectures yet</span>
                          ) : r.belowThreshold ? (
                            <span className="text-jit-red flex items-center gap-1">
                              <AlertTriangle className="w-3.5 h-3.5" />
                              {r.classesNeeded > 0 ? `Needs ${r.classesNeeded} consecutive lecture${r.classesNeeded === 1 ? '' : 's'} to reach ${summary.thresholdPercentage}%` : 'Below threshold'}
                            </span>
                          ) : (
                            <span className="text-academic-green-dark">Meets requirement</span>
                          )}
                        </td>
                      </tr>
                    ))}
                </tbody>
              </table>
            </div>
          )}
        </div>
      )}

      {/* Confirm dialog */}
      {confirmOpen && (
        <div className="fixed inset-0 z-50 bg-black/40 flex items-center justify-center p-4" onClick={() => !saving && setConfirmOpen(false)}>
          <div className="bg-white rounded-2xl max-w-md w-full p-5 shadow-xl" onClick={(e) => e.stopPropagation()}>
            <h3 className="text-base font-bold text-[#1E1F20] font-heading">{correctingLocked ? 'Correct locked' : session ? 'Update' : 'Save'} attendance?</h3>
            <p className="text-xs text-[#737775] mt-1">
              {selectedClass?.label} · {formatDate(date)} · Lecture {slot}
            </p>
            <div className="mt-3 grid grid-cols-2 gap-2 text-center">
              <div className="rounded-xl bg-academic-green-light p-3">
                <div className="text-xl font-black text-academic-green-dark">{presentCount}</div>
                <div className="text-[11px] text-academic-green-dark">Present</div>
              </div>
              <div className="rounded-xl bg-jit-red-light p-3">
                <div className="text-xl font-black text-jit-red">{absentCount}</div>
                <div className="text-[11px] text-jit-red">Absent</div>
              </div>
            </div>
            {absentees.length > 0 && (
              <div className="mt-3">
                <div className="text-[11px] font-bold uppercase tracking-wider text-[#737775] mb-1">Absent students</div>
                <div className="max-h-40 overflow-y-auto text-xs border border-[#E2E2DE] rounded-lg divide-y divide-[#EFEFEC]">
                  {absentees.map((s) => (
                    <div key={s.studentProfileId} className="px-3 py-1.5 flex gap-3">
                      <span className="font-mono w-24 shrink-0">{s.rollNumber || '—'}</span>
                      <span className="truncate">{s.name}</span>
                    </div>
                  ))}
                </div>
              </div>
            )}
            {correctingLocked && (
              <label className="block mt-3 text-xs">
                <span className="block font-bold text-[#1E1F20] mb-1">Reason for the correction (required, audited)</span>
                <textarea
                  value={correctionReason}
                  onChange={(e) => setCorrectionReason(e.target.value)}
                  maxLength={500}
                  rows={2}
                  autoFocus
                  placeholder="e.g. Faculty marked the wrong division; verified with the lab register."
                  className="w-full px-3 py-2 text-xs border border-[#E2E2DE] rounded-lg"
                />
              </label>
            )}
            {saveError && <p className="text-xs text-jit-red mt-3">{saveError}</p>}
            <div className="mt-4 flex justify-end gap-2">
              <button disabled={saving} onClick={() => setConfirmOpen(false)} className="px-4 py-2 rounded-xl text-xs font-semibold border border-[#E2E2DE]">Back</button>
              <button
                disabled={saving || (correctingLocked && correctionReason.trim().length < MIN_CORRECTION_REASON)}
                onClick={save}
                className="px-4 py-2 rounded-xl text-xs font-bold bg-jit-red text-white flex items-center gap-1.5 disabled:opacity-60"
              >
                {saving && <Loader2 className="w-3.5 h-3.5 animate-spin" />} Confirm
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Delete dialog */}
      {deleteTarget && (
        <div className="fixed inset-0 z-50 bg-black/40 flex items-center justify-center p-4" onClick={() => !deleting && setDeleteTarget(null)}>
          <div className="bg-white rounded-2xl max-w-md w-full p-5 shadow-xl" onClick={(e) => e.stopPropagation()}>
            <h3 className="text-base font-bold text-[#1E1F20] font-heading flex items-center gap-2">
              <Trash2 className="w-4 h-4 text-jit-red" /> Delete this lecture's attendance?
            </h3>
            <p className="text-xs text-[#737775] mt-1">
              {selectedClass?.label} · {formatDate(deleteTarget.sessionDate)} · Lecture {deleteTarget.lectureSlot} ·{' '}
              {deleteTarget.presentCount}/{deleteTarget.totalStudents} present
            </p>
            <p className="text-xs text-[#454746] mt-3">
              All {deleteTarget.totalStudents} records for this lecture are removed and students' percentages are
              recalculated. Any correction requests for it are removed too.
            </p>
            <label className="block mt-3 text-xs">
              <span className="block font-bold text-[#1E1F20] mb-1">
                {deleteTarget.locked ? 'Reason (required, audited)' : 'Reason (optional)'}
              </span>
              <textarea
                value={deleteReason}
                onChange={(e) => setDeleteReason(e.target.value)}
                maxLength={500}
                rows={2}
                autoFocus
                placeholder="e.g. Recorded under the wrong subject."
                className="w-full px-3 py-2 text-xs border border-[#E2E2DE] rounded-lg"
              />
            </label>
            {deleteError && <p className="text-xs text-jit-red mt-3">{deleteError}</p>}
            <div className="mt-4 flex justify-end gap-2">
              <button disabled={deleting} onClick={() => setDeleteTarget(null)} className="px-4 py-2 rounded-xl text-xs font-semibold border border-[#E2E2DE]">Cancel</button>
              <button
                disabled={deleting || (deleteTarget.locked && deleteReason.trim().length < MIN_CORRECTION_REASON)}
                onClick={confirmDelete}
                className="px-4 py-2 rounded-xl text-xs font-bold bg-jit-red text-white flex items-center gap-1.5 disabled:opacity-60"
              >
                {deleting && <Loader2 className="w-3.5 h-3.5 animate-spin" />} Delete
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};

const ViewTab: React.FC<{ active: boolean; onClick: () => void; icon: React.ReactNode; label: string; badge?: number }> = ({
  active, onClick, icon, label, badge,
}) => (
  <button
    onClick={onClick}
    aria-pressed={active}
    className={`px-3.5 py-2 rounded-xl text-xs font-bold flex items-center gap-1.5 border ${active ? 'bg-jit-red text-white border-jit-red' : 'bg-white text-[#1E1F20] border-[#E2E2DE] hover:bg-[#F7F7F4]'}`}
  >
    {icon} {label}
    {badge != null && (
      <span className={`ml-0.5 min-w-[18px] px-1 py-px rounded-full text-[10px] leading-4 text-center ${active ? 'bg-white text-jit-red' : 'bg-jit-red text-white'}`}>{badge}</span>
    )}
  </button>
);

const inputCls = 'w-full px-3 py-2 text-xs border border-[#E2E2DE] rounded-lg bg-white disabled:bg-[#F4F4F2] disabled:text-[#737775]';
const smallBtn = 'px-2.5 py-1.5 rounded-lg text-[11px] font-semibold border border-[#E2E2DE] hover:bg-[#F7F7F4] disabled:opacity-50 disabled:cursor-not-allowed';

const Field: React.FC<{ label: string; className?: string; children: React.ReactNode }> = ({ label, className, children }) => (
  <label className={`block ${className || ''}`}>
    <span className="text-[11px] font-bold uppercase tracking-wider text-[#737775]">{label}</span>
    <div className="mt-1">{children}</div>
  </label>
);

const ModeCard: React.FC<{ active: boolean; disabled?: boolean; onClick: () => void; icon: React.ReactNode; title: string; text: string }> = ({
  active, disabled, onClick, icon, title, text,
}) => (
  <button
    type="button"
    onClick={onClick}
    disabled={disabled}
    aria-pressed={active}
    className={`text-left rounded-xl p-3.5 border-2 flex gap-3 transition-colors disabled:cursor-not-allowed ${active ? 'border-jit-red bg-jit-red/5' : 'border-[#E2E2DE] hover:border-[#C9C9C4]'}`}
  >
    <span className={`w-9 h-9 rounded-lg flex items-center justify-center shrink-0 ${active ? 'bg-jit-red text-white' : 'bg-[#F4F4F2] text-[#454746]'}`}>{icon}</span>
    <span>
      <span className="block text-sm font-bold text-[#1E1F20]">{title}</span>
      <span className="block text-[11px] text-[#737775] mt-0.5">{text}</span>
    </span>
  </button>
);

const ErrorBox: React.FC<{ message: string }> = ({ message }) => (
  <div className="p-3 rounded-lg bg-jit-red-light border border-jit-red/30 text-xs text-jit-red flex items-center gap-2">
    <AlertTriangle className="w-4 h-4" /> {message}
  </div>
);
