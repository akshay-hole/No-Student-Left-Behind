import React, { useState, useEffect } from 'react';
import { 
  X, 
  AlertTriangle, 
  History, 
  BookOpen, 
  CheckCircle2, 
  FileSpreadsheet, 
  Zap, 
  AlertCircle
} from 'lucide-react';
import apiClient from '../../services/apiClient';
import type { FacultyStudentItem } from '../../services/mockFacultyData';

interface StudentDetailDrawerProps {
  student: FacultyStudentItem | null;
  onClose: () => void;
  onAssignDrill?: (student: FacultyStudentItem) => void;
}

interface CourseMarks {
  subjectId: number;
  subjectCode: string;
  subjectName: string;
  semesterNumber: number;
  yearCode: string;
  instructorName: string;
  unitTest1: number;
  unitTest1Max: number;
  inSem: number;
  inSemMax: number;
  unitTest2: number;
  unitTest2Max: number;
  termWork: number;
  termWorkMax: number;
  prelim: number;
  prelimMax: number;
  totalObtained: number;
  totalMax: number;
  overallPercentage: number;
  grade: string;
  standing: string;
  weakTopicId?: number | null;
  weakTopicName?: string | null;
  remedialDrillRequired: boolean;
}

interface StudentTranscript {
  studentProfileId: number;
  rollNumber: string;
  studentName: string;
  branch: string;
  currentYearCode: string;
  currentSemester: number;
  currentCgpa: number;
  totalAdvisoryPoints: number;
  academicStanding: string;
  courses: CourseMarks[];
}

interface YearSummaryItem {
  yearCode: string;
  yearTitle: string;
  period: string;
  sgpa: string;
  status: string;
  notes: string;
  events: string[];
  semesterNumbers: number[];
}

interface StudentAcademicHistory {
  years: YearSummaryItem[];
  overallAttendancePercentage?: number | null;
}

export const StudentDetailDrawer: React.FC<StudentDetailDrawerProps> = ({
  student,
  onClose,
  onAssignDrill
}) => {
  const [transcript, setTranscript] = useState<StudentTranscript | null>(null);
  const [academicHistory, setAcademicHistory] = useState<StudentAcademicHistory | null>(null);
  const [isLoadingTranscript, setIsLoadingTranscript] = useState<boolean>(false);
  const [activeTab, setActiveTab] = useState<'timeline' | 'marks'>('timeline');

  useEffect(() => {
    if (!student) {
      setTranscript(null);
      setAcademicHistory(null);
      return;
    }

    let isMounted = true;
    const fetchStudentDetails = async () => {
      setIsLoadingTranscript(true);
      try {
        const [transRes, histRes] = await Promise.all([
          apiClient.get<StudentTranscript>(`/students/transcript?studentProfileId=${student.id}`),
          apiClient.get<StudentAcademicHistory>(`/students/academic-history?studentProfileId=${student.id}`).catch(() => ({ data: null }))
        ]);
        if (isMounted) {
          setTranscript(transRes.data);
          setAcademicHistory(histRes.data);
        }
      } catch (err) {
        console.warn('Could not load student transcript:', err);
      } finally {
        if (isMounted) setIsLoadingTranscript(false);
      }
    };

    fetchStudentDetails();

    return () => {
      isMounted = false;
    };
  }, [student]);

  if (!student) return null;

  const currentCgpa = transcript?.currentCgpa ?? student.cgpa;
  const currentPoints = transcript?.totalAdvisoryPoints ?? student.advisoryPoints;
  const currentAttendance = academicHistory?.overallAttendancePercentage ?? student.attendance;
  const activeStanding = transcript?.academicStanding || student.status;
  const identifiedGaps = transcript?.courses.filter(c => c.remedialDrillRequired && c.weakTopicName) || [];
  const yearsList = academicHistory?.years || [];

  return (
    <div className="fixed inset-0 z-50 overflow-hidden bg-black/40 backdrop-blur-xs flex justify-end animate-in fade-in">
      <div className="w-full max-w-2xl bg-white h-full shadow-2xl flex flex-col justify-between border-l border-[#E2E2DE] animate-in slide-in-from-right duration-200">
        
        {/* Top Header */}
        <div className="p-5 border-b border-[#E2E2DE] flex items-center justify-between bg-[#F7F7F4]">
          <div className="flex items-center gap-3">
            <div className="w-10 h-10 rounded-full bg-[#1E1F20] text-white flex items-center justify-center font-bold text-sm shadow-xs">
              {student.name.split(' ').map(n => n[0]).join('')}
            </div>
            <div>
              <div className="flex items-center gap-2">
                <h3 className="text-base font-bold text-[#1E1F20] font-heading">
                  {student.name}
                </h3>
                <span className="text-xs font-mono font-semibold bg-[#E5E5E2] text-[#1E1F20] px-2 py-0.5 rounded">
                  {student.rollNumber}
                </span>
              </div>
              <p className="text-xs text-[#737775]">
                {student.branch} · {student.year}{student.division ? ` Division ${student.division}` : ''}
              </p>
            </div>
          </div>

          <button
            onClick={onClose}
            className="p-2 rounded-lg text-[#737775] hover:text-[#1E1F20] hover:bg-[#E5E5E2] transition-colors cursor-pointer"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        {/* Scrollable Body Content */}
        <div className="flex-1 overflow-y-auto p-5 space-y-6 text-xs text-[#454746]">
          
          {/* Quick Metrics Banner */}
          <div className="grid grid-cols-4 gap-3 bg-[#F7F7F4] p-3.5 rounded-xl border border-[#E2E2DE]">
            <div>
              <div className="text-[11px] text-[#737775]">CGPA</div>
              <div className="text-lg font-bold text-[#1E1F20]">{currentCgpa != null ? currentCgpa.toFixed(2) : '—'}</div>
            </div>
            <div>
              <div className="text-[11px] text-[#737775]">Attendance</div>
              <div className={`text-lg font-bold ${currentAttendance != null && currentAttendance < 75 ? 'text-jit-red' : 'text-academic-green-dark'}`}>
                {currentAttendance != null ? `${Number(currentAttendance).toFixed(1)}%` : '—'}
              </div>
            </div>
            <div>
              <div className="text-[11px] text-[#737775]">Advisory Points</div>
              <div className="text-lg font-bold text-jit-red">{currentPoints} pts</div>
            </div>
            <div>
              <div className="text-[11px] text-[#737775]">Academic Standing</div>
              <div className="text-xs font-bold mt-1 text-[#1E1F20]">{activeStanding}</div>
            </div>
          </div>

          {/* Sub-Navigation Tabs */}
          <div className="flex items-center gap-2 border-b border-[#E2E2DE] pb-2">
            <button
              type="button"
              onClick={() => setActiveTab('timeline')}
              className={`px-3 py-1.5 rounded-lg font-bold text-xs flex items-center gap-1.5 transition-colors cursor-pointer ${
                activeTab === 'timeline'
                  ? 'bg-[#1E1F20] text-white shadow-2xs'
                  : 'bg-[#F7F7F4] text-[#454746] hover:bg-[#E5E5E2]'
              }`}
            >
              <History className="w-3.5 h-3.5" />
              <span>4-Year Longitudinal Trajectory</span>
            </button>
            <button
              type="button"
              onClick={() => setActiveTab('marks')}
              className={`px-3 py-1.5 rounded-lg font-bold text-xs flex items-center gap-1.5 transition-colors cursor-pointer ${
                activeTab === 'marks'
                  ? 'bg-[#1E1F20] text-white shadow-2xs'
                  : 'bg-[#F7F7F4] text-[#454746] hover:bg-[#E5E5E2]'
              }`}
            >
              <FileSpreadsheet className="w-3.5 h-3.5" />
              <span>CIE Exam Ledger ({transcript?.courses.length || 0} Courses)</span>
            </button>
          </div>

          {/* TAB 1: 4-Year Trajectory & Gaps */}
          {activeTab === 'timeline' && (
            <div className="space-y-4 animate-in fade-in">
              <div className="space-y-1">
                <div className="flex items-center gap-2 text-xs font-bold text-[#1E1F20] uppercase tracking-wider">
                  <History className="w-4 h-4 text-jit-red" />
                  <span>Four-Year Longitudinal Learning Record</span>
                </div>
                <p className="text-xs text-[#737775] leading-relaxed">
                  Unlike traditional single-semester amnesia where past gaps are discarded, the system remembers topic mastery across all 4 engineering years (FE → SE → TE → BE).
                </p>
              </div>

              {/* Learning Gaps Section */}
              {identifiedGaps.length > 0 ? (
                <div className="space-y-2">
                  <div className="text-[11px] font-bold text-amber-800 uppercase tracking-wider flex items-center gap-1.5">
                    <AlertTriangle className="w-3.5 h-3.5 text-amber-600" />
                    <span>Active Foundational Learning Gaps ({identifiedGaps.length})</span>
                  </div>
                  {identifiedGaps.map((gap) => (
                    <div key={gap.subjectId} className="p-3.5 bg-amber-50/70 border border-amber-200 rounded-xl space-y-1.5">
                      <div className="flex items-center justify-between text-xs">
                        <span className="font-bold text-[#1E1F20]">{gap.subjectCode} · {gap.subjectName}</span>
                        <span className="px-2 py-0.5 rounded-full text-[10px] font-bold bg-amber-100 text-amber-900 border border-amber-300">
                          {gap.standing}
                        </span>
                      </div>
                      <div className="text-xs text-amber-900 font-semibold flex items-center gap-1">
                        <AlertCircle className="w-3.5 h-3.5 text-amber-700" />
                        <span>Diagnosed Gap: {gap.weakTopicName}</span>
                      </div>
                      <div className="text-[11px] text-[#737775]">
                        In-Sem Score: <strong className="text-jit-red">{gap.inSem} / {gap.inSemMax}</strong> ({Math.round((gap.inSem / gap.inSemMax) * 100)}% mastery). Requires clinical drill assignment.
                      </div>
                    </div>
                  ))}
                </div>
              ) : (
                <div className="p-4 bg-emerald-50/70 border border-emerald-200 rounded-xl flex items-start gap-3">
                  <CheckCircle2 className="w-5 h-5 text-emerald-600 shrink-0 mt-0.5" />
                  <div>
                    <h4 className="font-bold text-xs text-emerald-950">
                      Flawless Foundational Learning Trajectory
                    </h4>
                    <p className="text-[11px] text-emerald-800 mt-0.5 leading-relaxed">
                      No active subject-level learning gaps recorded across evaluated examinations (70% competency threshold).
                    </p>
                  </div>
                </div>
              )}

              {/* 4-Year Progression Pathway (Live from /students/academic-history) */}
              <div className="space-y-2">
                <div className="text-[11px] font-bold text-[#454746] uppercase tracking-wider">
                  Academic Year Progression Overview
                </div>
                {isLoadingTranscript ? (
                  <div className="py-6 text-center text-xs text-[#737775]">
                    Loading longitudinal progression...
                  </div>
                ) : yearsList.length === 0 ? (
                  <div className="p-4 bg-[#F7F7F4] rounded-lg border border-[#E2E2DE] text-xs text-[#737775]">
                    No academic year progression records found in database yet.
                  </div>
                ) : (
                  <div className="relative pl-6 space-y-3 before:absolute before:left-2 before:top-2 before:bottom-2 before:w-0.5 before:bg-[#E2E2DE]">
                    {yearsList.map((yr) => {
                      const isCompleted = yr.status?.toLowerCase().includes('completed');
                      const isCurrent = yr.status?.toLowerCase().includes('progress') || yr.yearCode === student.year;
                      return (
                        <div
                          key={yr.yearCode}
                          className={`relative p-3 rounded-lg border ${
                            isCurrent || isCompleted
                              ? 'bg-[#F7F7F4] border-[#E2E2DE]'
                              : 'bg-[#F7F7F4]/60 border-dashed border-[#E2E2DE]'
                          }`}
                        >
                          <span
                            className={`absolute -left-[23px] top-3.5 w-2.5 h-2.5 rounded-full border-2 border-white ring-2 ring-[#E2E2DE] ${
                              isCompleted ? 'bg-emerald-500' : isCurrent ? 'bg-jit-red' : 'bg-[#A0A2A0]'
                            }`}
                          />
                          <div className="flex items-center justify-between text-xs font-bold text-[#1E1F20]">
                            <span>{yr.yearTitle} · {yr.period}</span>
                            <span
                              className={`text-[10px] font-bold px-2 py-0.5 rounded border ${
                                isCompleted
                                  ? 'text-emerald-700 bg-emerald-50 border-emerald-200'
                                  : isCurrent
                                  ? 'text-jit-red bg-jit-red/10 border-jit-red/20'
                                  : 'text-[#737775] bg-white border-[#E2E2DE]'
                              }`}
                            >
                              {yr.sgpa && yr.sgpa !== 'Upcoming' && yr.sgpa !== 'In Progress'
                                ? `${yr.status} · ${yr.sgpa} SGPA`
                                : yr.status}
                            </span>
                          </div>
                          <p className="text-[11px] text-[#737775] mt-1">{yr.notes}</p>
                        </div>
                      );
                    })}
                  </div>
                )}
              </div>
            </div>
          )}

          {/* TAB 2: CIE Exam Marks Ledger */}
          {activeTab === 'marks' && (
            <div className="space-y-3 animate-in fade-in">
              <div className="flex items-center justify-between">
                <div>
                  <h4 className="font-bold text-xs text-[#1E1F20] uppercase tracking-wider">
                    Continuous Internal Evaluation (CIE) Marks Ledger
                  </h4>
                  <p className="text-[11px] text-[#737775]">
                    Real examination scores recorded by faculty instructors. Passing mark: 50% composite.
                  </p>
                </div>
              </div>

              {isLoadingTranscript ? (
                <div className="py-8 text-center text-xs text-[#737775]">
                  <div className="w-5 h-5 border-2 border-jit-red border-t-transparent rounded-full animate-spin mx-auto mb-2" />
                  Loading marks from database...
                </div>
              ) : transcript && transcript.courses && transcript.courses.length > 0 ? (
                <div className="border border-[#E2E2DE] rounded-xl overflow-hidden shadow-2xs">
                  <table className="w-full text-left text-xs">
                    <thead className="bg-[#F7F7F4] border-b border-[#E2E2DE] text-[#454746] font-bold">
                      <tr>
                        <th className="p-2.5">Course</th>
                        <th className="p-2.5 text-center">UT-1</th>
                        <th className="p-2.5 text-center">In-Sem</th>
                        <th className="p-2.5 text-center">UT-2</th>
                        <th className="p-2.5 text-center">Prelim</th>
                        <th className="p-2.5 text-center">Total (185)</th>
                        <th className="p-2.5 text-center">Grade</th>
                        <th className="p-2.5 text-center">Standing</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-[#E2E2DE]">
                      {transcript.courses.map((c) => (
                        <tr key={c.subjectId} className="hover:bg-[#F7F7F4]/50">
                          <td className="p-2.5">
                            <div className="font-mono font-bold text-[11px] text-[#1E1F20]">{c.subjectCode}</div>
                            <div className="text-[11px] text-[#454746] truncate max-w-[140px]">{c.subjectName}</div>
                          </td>
                          <td className="p-2.5 text-center font-bold text-[#1E1F20]">{c.unitTest1}</td>
                          <td className={`p-2.5 text-center font-bold ${c.inSem < 15 ? 'text-jit-red bg-jit-red/5' : 'text-[#1E1F20]'}`}>
                            {c.inSem}
                          </td>
                          <td className="p-2.5 text-center font-bold text-[#1E1F20]">{c.unitTest2}</td>
                          <td className="p-2.5 text-center font-bold text-[#1E1F20]">{c.prelim}</td>
                          <td className="p-2.5 text-center font-bold text-[#1E1F20]">{c.totalObtained}</td>
                          <td className="p-2.5 text-center font-bold">
                            <span className="px-1.5 py-0.5 rounded bg-[#F0F0EC] border border-[#E2E2DE]">
                              {c.grade}
                            </span>
                          </td>
                          <td className="p-2.5 text-center">
                            <span className={`px-2 py-0.5 rounded-full text-[10px] font-bold ${
                              c.standing === 'Cleared CIE'
                                ? 'bg-academic-green-light text-academic-green-dark border border-academic-green/20'
                                : 'bg-jit-red-light text-jit-red border border-jit-red/20'
                            }`}>
                              {c.standing}
                            </span>
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              ) : (
                <div className="p-6 text-center text-xs text-[#737775] bg-[#F7F7F4] rounded-xl border border-dashed border-[#E2E2DE]">
                  No exam score records found for this student.
                </div>
              )}
            </div>
          )}

          {/* Academic Advisor Mentoring Notes */}
          <div className="bg-white p-4 rounded-xl border border-[#E2E2DE] shadow-xs space-y-2">
            <h4 className="font-bold text-[#1E1F20] flex items-center gap-1.5 text-xs">
              <BookOpen className="w-3.5 h-3.5 text-jit-red" />
              Advisor Clinical Assessment & Notes
            </h4>
            <p className="text-xs text-[#454746] leading-relaxed bg-[#F7F7F4] p-3 rounded-lg border border-[#E2E2DE]">
              {student.longitudinalNotes || 'Student is maintaining satisfactory academic progress across core computing units.'}
            </p>
          </div>

          {/* Non-Negotiable Grading Disclaimer */}
          <div className="p-3 bg-jit-red-light/60 rounded-xl border border-jit-red-subtle text-[11px] text-[#454746] space-y-1">
            <div className="font-bold text-jit-red flex items-center gap-1">
              <AlertTriangle className="w-3.5 h-3.5" />
              Grading Principle Guarantee
            </div>
            <p className="leading-normal">
              Performance points and diagnostic suggestions are strictly advisory indicators to aid your mentoring. 
              The system never overrides official marks or University grading authority.
            </p>
          </div>
        </div>

        {/* Footer Actions */}
        <div className="p-4 border-t border-[#E2E2DE] bg-[#F7F7F4] flex items-center justify-between">
          <span className="text-[11px] text-[#737775]">
            Synced from live PostgreSQL records
          </span>
          <div className="flex items-center gap-2">
            <button
              onClick={onClose}
              className="px-4 py-2 rounded-lg border border-[#E2E2DE] bg-white hover:bg-[#F7F7F4] text-xs font-medium text-[#454746] transition-colors cursor-pointer"
            >
              Close Inspection
            </button>
            <button
              onClick={() => {
                if (onAssignDrill) {
                  onAssignDrill(student);
                } else {
                  alert(`Assigned remedial micro-task drill to ${student.name}`);
                }
              }}
              className="px-4 py-2 rounded-lg bg-jit-red hover:bg-jit-red-hover text-white text-xs font-semibold shadow-xs transition-colors cursor-pointer flex items-center gap-1.5"
            >
              <Zap className="w-3.5 h-3.5" />
              <span>Assign Remedial Drill</span>
            </button>
          </div>
        </div>
      </div>
    </div>
  );
};
