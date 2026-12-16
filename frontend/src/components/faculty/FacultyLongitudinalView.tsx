import React, { useEffect, useState } from 'react';
import {
  History,
  CheckCircle2,
  ChevronDown,
  Sparkles,
  MessageSquare,
  Plus,
  AlertTriangle
} from 'lucide-react';
import apiClient, { getApiErrorMessage } from '../../services/apiClient';
import { FOCUS_STUDENT_KEY } from '../../services/facultyInsights';

interface CohortStudent {
  id: number;
  name: string;
  rollNumber: string;
  department: string | null;
  currentYearCode: string | null;
  division: string | null;
  currentCgpa: number | null;
  advisoryPoints: number;
  riskLevel: string;
  status: string;
}

interface YearSummary {
  yearCode: string;
  yearTitle: string;
  period: string | null;
  sgpa: string | null;
  status: string | null;
  notes: string | null;
  events: string[];
}

interface LongitudinalHistory {
  currentCgpa: number | null;
  academicStanding: string | null;
  overallAttendancePercentage: number | null;
  totalAdvisoryPoints: number | null;
  years: YearSummary[];
}

interface WeakTopic {
  weakTopicId: number;
  topicName: string | null;
  subjectName: string | null;
  masteryScore: number | null;
  severity: string | null;
  rootCause: string | null;
}

interface MentorshipNote {
  id: number;
  note: string;
  authorName: string;
  createdAt: string | null;
}

export const FacultyLongitudinalView: React.FC = () => {
  const [students, setStudents] = useState<CohortStudent[]>([]);
  const [cohortError, setCohortError] = useState<string | null>(null);
  const [selectedStudentId, setSelectedStudentId] = useState<number | null>(null);

  const [history, setHistory] = useState<LongitudinalHistory | null>(null);
  const [weakTopics, setWeakTopics] = useState<WeakTopic[]>([]);
  const [notes, setNotes] = useState<MentorshipNote[]>([]);
  const [isLoadingStudent, setIsLoadingStudent] = useState(false);
  const [studentError, setStudentError] = useState<string | null>(null);

  const [newNote, setNewNote] = useState('');
  const [isSavingNote, setIsSavingNote] = useState(false);
  const [toastMessage, setToastMessage] = useState<string | null>(null);

  const showToast = (msg: string) => {
    setToastMessage(msg);
    setTimeout(() => setToastMessage(null), 3500);
  };

  // Load the faculty member's cohort once.
  useEffect(() => {
    let cancelled = false;
    apiClient.get<CohortStudent[]>('/faculty/cohort')
      .then((res) => {
        if (cancelled) return;
        const list = res.data || [];
        setStudents(list);
        let focus: number | null = null;
        try {
          const raw = sessionStorage.getItem(FOCUS_STUDENT_KEY);
          sessionStorage.removeItem(FOCUS_STUDENT_KEY);
          if (raw) focus = Number(raw);
        } catch { /* ignore */ }
        const focused = focus != null ? list.find((s) => s.id === focus) : undefined;
        if (focused) setSelectedStudentId(focused.id);
        else if (list.length > 0) setSelectedStudentId(list[0].id);
      })
      .catch((err) => {
        if (!cancelled) setCohortError(getApiErrorMessage(err, 'Could not load your student cohort.'));
      });
    return () => { cancelled = true; };
  }, []);

  // Load the selected student's longitudinal record, open gaps and mentorship notes.
  useEffect(() => {
    if (selectedStudentId == null) return;
    let cancelled = false;
    const load = async () => {
      setIsLoadingStudent(true);
      setStudentError(null);
      try {
        const [historyRes, overviewRes, notesRes] = await Promise.all([
          apiClient.get<LongitudinalHistory>(`/students/academic-history?studentProfileId=${selectedStudentId}`),
          apiClient.get<{ weakTopics: WeakTopic[] }>(`/assessments/reassessments/overview?studentProfileId=${selectedStudentId}`),
          apiClient.get<MentorshipNote[]>(`/faculty/students/${selectedStudentId}/notes`),
        ]);
        if (cancelled) return;
        setHistory(historyRes.data);
        setWeakTopics(overviewRes.data?.weakTopics || []);
        setNotes(notesRes.data || []);
      } catch (err) {
        if (!cancelled) {
          setHistory(null);
          setWeakTopics([]);
          setNotes([]);
          setStudentError(getApiErrorMessage(err, 'Could not load this student\'s longitudinal record.'));
        }
      } finally {
        if (!cancelled) setIsLoadingStudent(false);
      }
    };
    load();
    return () => { cancelled = true; };
  }, [selectedStudentId]);

  const currentStudent = students.find((s) => s.id === selectedStudentId) || null;

  const handleAddNote = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!newNote.trim() || selectedStudentId == null) return;
    setIsSavingNote(true);
    try {
      const res = await apiClient.post<MentorshipNote>(`/faculty/students/${selectedStudentId}/notes`, { note: newNote.trim() });
      setNotes((prev) => [res.data, ...prev]);
      setNewNote('');
      showToast('Mentorship note saved to the student\'s longitudinal record.');
    } catch (err) {
      showToast(getApiErrorMessage(err, 'Failed to save note.'));
    } finally {
      setIsSavingNote(false);
    }
  };

  const initials = (name: string) => name.split(' ').filter(Boolean).map((n) => n[0]).join('').slice(0, 2).toUpperCase();
  const attendance = history?.overallAttendancePercentage ?? null;

  return (
    <div className="space-y-6 max-w-7xl mx-auto pb-8 font-sans animate-in fade-in">
      {toastMessage && (
        <div className="fixed bottom-6 right-6 z-50 bg-[#1E1F20] text-white px-4 py-3 rounded-xl shadow-lg text-xs flex items-center gap-2 border border-[#454746] animate-in fade-in slide-in-from-bottom-2">
          <CheckCircle2 className="w-4 h-4 text-academic-green" />
          <span>{toastMessage}</span>
        </div>
      )}

      {/* Header Banner */}
      <div className="bg-white rounded-2xl p-5 md:p-6 border border-[#E2E2DE] shadow-card flex flex-col md:flex-row md:items-center justify-between gap-4">
        <div className="flex items-start gap-3.5">
          <div className="w-11 h-11 rounded-xl bg-jit-red-light text-jit-red flex items-center justify-center shrink-0 mt-0.5">
            <History className="w-6 h-6" />
          </div>
          <div>
            <div className="inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-full bg-jit-red-light text-jit-red text-[11px] font-bold uppercase tracking-wider mb-1">
              Longitudinal Academic Memory · FE → SE → TE → BE
            </div>
            <h1 className="text-xl md:text-2xl font-bold text-[#1E1F20] font-heading tracking-tight">
              Four-Year Longitudinal Learning Record
            </h1>
            <p className="text-xs text-[#737775] mt-1 max-w-2xl">
              A continuous record across all 8 semesters, so gaps flagged early stay visible in later years.
            </p>
          </div>
        </div>

        <div className="relative w-full md:w-72 shrink-0">
          <label className="text-[10px] font-bold text-[#737775] uppercase tracking-wider block mb-1">
            Inspect Student Longitudinal Profile:
          </label>
          <div className="relative">
            <select
              value={selectedStudentId ?? ''}
              onChange={(e) => setSelectedStudentId(Number(e.target.value))}
              disabled={students.length === 0}
              className="w-full appearance-none bg-[#F7F7F4] hover:bg-[#EAEAE6] border border-[#E2E2DE] rounded-xl pl-3 pr-8 py-2 text-xs font-bold text-[#1E1F20] focus:outline-none focus:ring-1 focus:ring-jit-red cursor-pointer disabled:cursor-not-allowed"
            >
              {students.length === 0 && <option value="">No students in cohort</option>}
              {students.map((s) => (
                <option key={s.id} value={s.id}>
                  {s.name} ({s.rollNumber})
                </option>
              ))}
            </select>
            <ChevronDown className="w-4 h-4 text-[#737775] absolute right-3 top-1/2 -translate-y-1/2 pointer-events-none" />
          </div>
        </div>
      </div>

      {(cohortError || studentError) && (
        <div className="p-3 rounded-lg bg-jit-red-light border border-jit-red/30 text-xs text-jit-red flex items-center gap-2">
          <AlertTriangle className="w-4 h-4" /> {cohortError || studentError}
        </div>
      )}

      {currentStudent && (
        <>
          {/* Selected Student Banner */}
          <div className="bg-white rounded-2xl p-5 border border-[#E2E2DE] shadow-card flex flex-col md:flex-row md:items-center justify-between gap-4">
            <div className="flex items-center gap-3.5 min-w-0">
              <div className="w-12 h-12 rounded-full bg-[#1E1F20] text-white flex items-center justify-center font-bold text-base shadow-xs shrink-0">
                {initials(currentStudent.name)}
              </div>
              <div className="min-w-0">
                <div className="flex flex-wrap items-center gap-2">
                  <h2 className="text-lg font-bold text-[#1E1F20]">{currentStudent.name}</h2>
                  <span className="text-xs font-mono bg-[#E5E5E2] text-[#454746] px-2 py-0.5 rounded font-semibold">
                    {currentStudent.rollNumber}
                  </span>
                  {history?.academicStanding && (
                    <span className={`text-[11px] font-bold px-2 py-0.5 rounded-full ${
                      history.academicStanding === 'Good Standing'
                        ? 'bg-academic-green-light text-academic-green-dark'
                        : 'bg-jit-red-light text-jit-red'
                    }`}>
                      {history.academicStanding}
                    </span>
                  )}
                </div>
                <p className="text-xs text-[#737775] mt-0.5">
                  {[currentStudent.department, currentStudent.currentYearCode, currentStudent.division && `Division ${currentStudent.division}`]
                    .filter(Boolean).join(' · ')}
                </p>
              </div>
            </div>

            <div className="flex flex-wrap items-center gap-3 text-center">
              <StatPill label="CUMULATIVE CGPA" value={history?.currentCgpa != null ? history.currentCgpa.toFixed(2) : '—'} />
              <StatPill
                label="ATTENDANCE"
                value={attendance != null ? `${attendance.toFixed(1)}%` : '—'}
                tone={attendance != null && attendance < 75 ? 'red' : 'green'}
              />
              <StatPill label="ADVISORY POINTS" value={`${history?.totalAdvisoryPoints ?? currentStudent.advisoryPoints} pts`} tone="red" />
            </div>
          </div>

          {isLoadingStudent ? (
            <p className="text-xs text-[#737775] py-10 text-center">Loading longitudinal record...</p>
          ) : (
            <>
              {/* 4-Year Journey Timeline */}
              <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-4">
                {(history?.years || []).map((y) => (
                  <div key={y.yearCode} className="bg-white rounded-xl p-5 border border-[#E2E2DE] shadow-2xs flex flex-col justify-between space-y-3">
                    <div>
                      <div className="flex items-center justify-between gap-2 pb-2 border-b border-[#F0F0EC]">
                        <div>
                          {y.period && (
                            <span className="text-[10px] font-bold text-jit-red uppercase tracking-wider">{y.period}</span>
                          )}
                          <h3 className="text-sm font-bold text-[#1E1F20]">{y.yearTitle}</h3>
                        </div>
                        {y.status && (
                          <span className={`text-[10px] font-bold px-2 py-0.5 rounded-full shrink-0 ${
                            y.status === 'Completed'
                              ? 'bg-academic-green-light text-academic-green-dark'
                              : y.status.includes('Progress') || y.status.includes('Active')
                              ? 'bg-jit-red-light text-jit-red'
                              : 'bg-[#E5E5E2] text-[#454746]'
                          }`}>
                            {y.status}
                          </span>
                        )}
                      </div>
                      <div className="mt-2 text-xs font-semibold text-[#1E1F20]">
                        SGPA: <span className="font-bold text-jit-red">{y.sgpa || '—'}</span>
                      </div>
                      {y.notes && <p className="text-[11px] text-[#737775] mt-1 leading-relaxed">{y.notes}</p>}
                    </div>

                    {y.events && y.events.length > 0 && (
                      <div className="pt-2 border-t border-[#F0F0EC] space-y-1">
                        <span className="text-[10px] font-bold text-[#1E1F20] uppercase tracking-wider">Milestones & Flags:</span>
                        {y.events.map((ev, eIdx) => (
                          <div key={eIdx} className="text-[11px] text-[#454746] flex items-start gap-1.5">
                            <span className="w-1.5 h-1.5 rounded-full bg-jit-red mt-1 shrink-0" />
                            <span>{ev}</span>
                          </div>
                        ))}
                      </div>
                    )}
                  </div>
                ))}
              </div>

              <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
                {/* Open weak topics */}
                <div className="lg:col-span-2 space-y-4">
                  <h3 className="text-sm font-bold text-[#1E1F20] font-heading uppercase tracking-wider flex items-center gap-2">
                    <Sparkles className="w-4 h-4 text-jit-gold" />
                    <span>Unresolved Weak Topics (Knowledge Memory)</span>
                  </h3>

                  <div className="bg-white rounded-xl border border-[#E2E2DE] shadow-2xs overflow-hidden">
                    <div className="divide-y divide-[#E2E2DE]">
                      {weakTopics.length > 0 ? (
                        weakTopics.map((wt) => (
                          <div key={wt.weakTopicId} className="p-4 space-y-1 hover:bg-[#FDF9F8] transition-colors">
                            <div className="flex flex-wrap items-center gap-2">
                              <span className="text-xs font-bold text-[#1E1F20]">
                                {wt.subjectName || 'Subject'}{wt.topicName ? ` · ${wt.topicName}` : ''}
                              </span>
                              {wt.severity && (
                                <span className={`px-2 py-0.5 rounded-full text-[10px] font-bold ${
                                  wt.severity === 'HIGH' ? 'bg-jit-red-light text-jit-red' : 'bg-amber-100 text-amber-800'
                                }`}>
                                  {wt.severity}
                                </span>
                              )}
                              <span className="text-[11px] text-[#737775]">
                                Mastery: <strong>{wt.masteryScore != null ? `${wt.masteryScore}%` : 'not measured'}</strong>
                              </span>
                            </div>
                            {wt.rootCause && <p className="text-xs text-[#454746]">{wt.rootCause}</p>}
                          </div>
                        ))
                      ) : (
                        <div className="p-8 text-center text-xs text-[#737775]">
                          No unresolved weak topics for this student.
                        </div>
                      )}
                    </div>
                  </div>
                </div>

                {/* Mentorship notes */}
                <div className="space-y-4">
                  <h3 className="text-sm font-bold text-[#1E1F20] font-heading uppercase tracking-wider flex items-center gap-2">
                    <MessageSquare className="w-4 h-4 text-jit-red" />
                    <span>Faculty Mentorship Notes</span>
                  </h3>

                  <div className="bg-white rounded-xl p-4 border border-[#E2E2DE] shadow-2xs space-y-3">
                    <form onSubmit={handleAddNote} className="space-y-2">
                      <textarea
                        value={newNote}
                        onChange={(e) => setNewNote(e.target.value)}
                        rows={3}
                        maxLength={2000}
                        placeholder="Add a confidential observation to this student's record..."
                        className="w-full bg-[#F7F7F4] border border-[#E2E2DE] rounded-xl p-2.5 text-xs text-[#1E1F20] placeholder-[#737775] focus:outline-none focus:ring-1 focus:ring-jit-red resize-none"
                      />
                      <button
                        type="submit"
                        disabled={isSavingNote || !newNote.trim()}
                        className="w-full py-1.5 text-xs font-semibold rounded-xl bg-[#1E1F20] hover:bg-black disabled:bg-[#D1D1CD] text-white transition-colors cursor-pointer flex items-center justify-center gap-1.5"
                      >
                        <Plus className="w-3.5 h-3.5 text-jit-red" />
                        <span>{isSavingNote ? 'Saving...' : 'Save Observation'}</span>
                      </button>
                    </form>

                    <div className="space-y-2.5 pt-2 border-t border-[#F0F0EC] max-h-64 overflow-y-auto">
                      {notes.length === 0 ? (
                        <p className="text-[11px] text-[#737775] text-center py-3">No mentorship notes yet.</p>
                      ) : (
                        notes.map((n) => (
                          <div key={n.id} className="p-2.5 rounded-lg bg-[#F7F7F4] border border-[#EAEAE6] text-xs text-[#454746] leading-relaxed space-y-1">
                            <div className="text-[10px] font-semibold text-[#737775]">
                              {n.createdAt ? new Date(n.createdAt).toLocaleDateString() : ''} · {n.authorName}
                            </div>
                            <div className="whitespace-pre-wrap">{n.note}</div>
                          </div>
                        ))
                      )}
                    </div>
                  </div>
                </div>
              </div>
            </>
          )}
        </>
      )}
    </div>
  );
};

const StatPill: React.FC<{ label: string; value: string; tone?: 'red' | 'green' }> = ({ label, value, tone }) => (
  <div className="px-3 py-1.5 bg-[#F7F7F4] rounded-xl border border-[#E2E2DE]">
    <span className="text-[10px] text-[#737775] block font-bold">{label}</span>
    <span className={`text-base font-bold ${
      tone === 'red' ? 'text-jit-red' : tone === 'green' ? 'text-academic-green-dark' : 'text-[#1E1F20]'
    }`}>
      {value}
    </span>
  </div>
);
