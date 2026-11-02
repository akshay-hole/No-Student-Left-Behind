import React, { useState, useEffect } from 'react';
import { 
  History, 
  ShieldCheck, 
  CheckCircle2, 
  FileSpreadsheet, 
  GraduationCap, 
  AlertTriangle, 
  Sparkles, 
  Download, 
  Printer, 
  UserCheck
} from 'lucide-react';
import apiClient from '../../services/apiClient';
import { StudentExamAssessmentsView } from '../student/StudentExamAssessmentsView';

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

interface AcademicHistoryViewProps {
  onNavigateTab?: (tab: string) => void;
}

export const AcademicHistoryView: React.FC<AcademicHistoryViewProps> = ({ onNavigateTab: _onNavigateTab }) => {
  const [activeTab, setActiveTab] = useState<'exam-assessments' | 'cie-marks' | 'four-year'>('exam-assessments');
  const [transcript, setTranscript] = useState<StudentTranscript | null>(null);
  const [isLoading, setIsLoading] = useState<boolean>(true);

  const fetchTranscript = async () => {
    setIsLoading(true);
    try {
      const res = await apiClient.get<StudentTranscript>('/students/transcript');
      setTranscript(res.data);
    } catch (err) {
      console.warn('Could not load student transcript:', err);
    } finally {
      setIsLoading(false);
    }
  };

  useEffect(() => {
    fetchTranscript();
  }, []);

  const years = [
    {
      year: 'First Year (FE)',
      period: '2023 - 2024',
      sgpa: '8.00',
      status: 'Completed',
      notes: 'Fundamental programming logic diagnosed. Basic algorithms verified.',
      events: ['Sem 1: 7.90 SGPA', 'Sem 2: 8.10 SGPA', 'Diagnostic Baseline Established']
    },
    {
      year: 'Second Year (SE)',
      period: '2024 - 2025',
      sgpa: '8.20',
      status: 'Completed',
      notes: 'Pointers & dynamic memory diagnostic gap flagged in Data Structures. 38 micro-tasks logged.',
      events: ['Sem 3: 8.05 SGPA (Flagged: Pointers)', 'Sem 4: 8.35 SGPA', 'ACM Pointer Workshop Attended']
    },
    {
      year: 'Third Year (TE)',
      period: '2025 - 2026',
      sgpa: '8.42',
      status: 'In Progress (Active Term)',
      notes: 'System linked SE Pointers gap with TE Virtual Memory Management. Persistent low-level gap addressed.',
      events: ['Sem 5: Active Term (68% Progress)', 'Advisory Points: 485 / 600', 'Normalization & Scheduling Micro-drills Active']
    },
    {
      year: 'Final Year (BE)',
      period: '2026 - 2027',
      sgpa: 'Upcoming',
      status: 'Scheduled',
      notes: 'Longitudinal record will formulate placement readiness score and specialized domain electives.',
      events: ['AI Systems Career Path Mapped', 'Skill-gap recommendations active']
    }
  ];

  const handleExportCSV = () => {
    if (!transcript || !transcript.courses) return;
    const header = 'Subject Code,Subject Name,Semester,Instructor,UT-1 (30),In-Sem (30),UT-2 (30),Term Work (25),Prelim (70),Total (185),Percentage,Grade,Standing,Remedial Status\n';
    const rows = transcript.courses.map(c => 
      `"${c.subjectCode}","${c.subjectName}","Sem ${c.semesterNumber}","${c.instructorName}",${c.unitTest1},${c.inSem},${c.unitTest2},${c.termWork},${c.prelim},${c.totalObtained},${c.overallPercentage}%,${c.grade},"${c.standing}","${c.remedialDrillRequired ? 'Gap Flagged: ' + c.weakTopicName : 'Competency Met'}"`
    ).join('\n');

    const blob = new Blob([header + rows], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.setAttribute('download', `${transcript.rollNumber}_CIE_Transcript.csv`);
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
  };

  return (
    <div className="space-y-6 max-w-7xl mx-auto pb-10 font-sans animate-in fade-in">
      {/* Header Banner */}
      <div className="bg-white rounded-2xl p-5 md:p-6 border border-[#E2E2DE] shadow-card flex flex-col md:flex-row md:items-center justify-between gap-4">
        <div className="flex items-start gap-3.5">
          <div className="w-11 h-11 rounded-xl bg-academic-green-light text-academic-green-dark flex items-center justify-center shrink-0 mt-0.5">
            <GraduationCap className="w-6 h-6" />
          </div>
          <div>
            <div className="inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-full bg-academic-green-light text-academic-green-dark text-[11px] font-bold uppercase tracking-wider mb-1">
              Internal Examination Board · Student Academic Memory
            </div>
            <h1 className="text-xl md:text-2xl font-bold text-[#1E1F20] font-heading tracking-tight">
              Academic Transcript & Continuous Evaluation (CIE)
            </h1>
            <p className="text-xs text-[#737775] mt-1 max-w-2xl">
              Live continuous internal assessment scores recorded by allocated course faculty. Longitudinal records link your foundational diagnostic gaps across semesters.
            </p>
          </div>
        </div>

        <div className="flex items-center gap-2.5">
          <button
            type="button"
            onClick={handleExportCSV}
            className="px-3.5 py-2 text-xs font-semibold rounded-xl border border-[#E2E2DE] bg-white hover:bg-[#F7F7F4] text-[#1E1F20] transition-colors cursor-pointer flex items-center gap-1.5"
          >
            <Download className="w-3.5 h-3.5 text-[#737775]" />
            <span>Export Marksheet</span>
          </button>

          <button
            type="button"
            onClick={() => window.print()}
            className="px-3.5 py-2 text-xs font-semibold rounded-xl border border-[#E2E2DE] bg-white hover:bg-[#F7F7F4] text-[#1E1F20] transition-colors cursor-pointer flex items-center gap-1.5"
          >
            <Printer className="w-3.5 h-3.5 text-[#737775]" />
            <span>Print</span>
          </button>
        </div>
      </div>

      {/* Student Academic Identity Profile Strip */}
      {transcript && (
        <div className="grid grid-cols-2 md:grid-cols-5 gap-3">
          <div className="bg-white rounded-xl p-3.5 border border-[#E2E2DE] shadow-2xs">
            <span className="text-[10px] font-bold text-[#737775] uppercase tracking-wider block">Student</span>
            <div className="text-sm font-bold text-[#1E1F20] truncate mt-0.5">{transcript.studentName}</div>
            <span className="text-[11px] text-[#737775] font-mono">Roll: {transcript.rollNumber}</span>
          </div>

          <div className="bg-white rounded-xl p-3.5 border border-[#E2E2DE] shadow-2xs">
            <span className="text-[10px] font-bold text-[#737775] uppercase tracking-wider block">Branch & Term</span>
            <div className="text-sm font-bold text-[#1E1F20] truncate mt-0.5">{transcript.branch}</div>
            <span className="text-[11px] text-[#737775]">Sem {transcript.currentSemester} · {transcript.currentYearCode} Year</span>
          </div>

          <div className="bg-white rounded-xl p-3.5 border border-[#E2E2DE] shadow-2xs">
            <span className="text-[10px] font-bold text-[#737775] uppercase tracking-wider block">Cumulative CGPA</span>
            <div className="text-lg font-bold text-academic-green-dark font-heading mt-0.5">
              {transcript.currentCgpa ? transcript.currentCgpa.toFixed(2) : '8.42'}
            </div>
            <span className="text-[11px] text-[#737775]">University Benchmark</span>
          </div>

          <div className="bg-white rounded-xl p-3.5 border border-[#E2E2DE] shadow-2xs">
            <span className="text-[10px] font-bold text-[#737775] uppercase tracking-wider block">Advisory Points</span>
            <div className="text-lg font-bold text-[#1E1F20] font-heading mt-0.5">
              {transcript.totalAdvisoryPoints || 485} <span className="text-xs font-normal text-[#737775]">/ 600</span>
            </div>
            <span className="text-[11px] text-[#737775]">Continuous Engagement</span>
          </div>

          <div className="col-span-2 md:col-span-1 bg-white rounded-xl p-3.5 border border-[#E2E2DE] shadow-2xs flex flex-col justify-between">
            <span className="text-[10px] font-bold text-[#737775] uppercase tracking-wider block">Academic Standing</span>
            <div className="mt-1">
              <span className={`inline-flex items-center gap-1 px-2.5 py-1 rounded-full text-[11px] font-bold ${
                transcript.academicStanding === 'Good Standing'
                  ? 'bg-academic-green-light text-academic-green-dark border border-academic-green/20'
                  : transcript.academicStanding.includes('Attention')
                  ? 'bg-amber-50 text-amber-700 border border-amber-200'
                  : 'bg-jit-red-light text-jit-red border border-jit-red/20'
              }`}>
                {transcript.academicStanding === 'Good Standing' ? (
                  <CheckCircle2 className="w-3 h-3 shrink-0" />
                ) : (
                  <AlertTriangle className="w-3 h-3 shrink-0" />
                )}
                <span>{transcript.academicStanding}</span>
              </span>
            </div>
          </div>
        </div>
      )}

      {/* View Switcher Tabs */}
      <div className="flex flex-wrap items-center gap-2 border-b border-[#E2E2DE] pb-2">
        <button
          type="button"
          onClick={() => setActiveTab('exam-assessments')}
          className={`px-4 py-2 text-xs font-bold rounded-xl transition-colors cursor-pointer flex items-center gap-2 ${
            activeTab === 'exam-assessments'
              ? 'bg-jit-red text-white shadow-xs'
              : 'bg-white hover:bg-[#F0F0EC] text-[#454746] border border-[#E2E2DE]'
          }`}
        >
          <FileSpreadsheet className="w-3.5 h-3.5" />
          <span>Exam-Wise Marks & Remedial Assignments (&lt; 70%)</span>
        </button>

        <button
          type="button"
          onClick={() => setActiveTab('cie-marks')}
          className={`px-4 py-2 text-xs font-bold rounded-xl transition-colors cursor-pointer flex items-center gap-2 ${
            activeTab === 'cie-marks'
              ? 'bg-[#1E1F20] text-white shadow-xs'
              : 'bg-white hover:bg-[#F0F0EC] text-[#454746] border border-[#E2E2DE]'
          }`}
        >
          <FileSpreadsheet className="w-3.5 h-3.5" />
          <span>Active Term CIE Marksheet</span>
        </button>

        <button
          type="button"
          onClick={() => setActiveTab('four-year')}
          className={`px-4 py-2 text-xs font-bold rounded-xl transition-colors cursor-pointer flex items-center gap-2 ${
            activeTab === 'four-year'
              ? 'bg-[#1E1F20] text-white shadow-xs'
              : 'bg-white hover:bg-[#F0F0EC] text-[#454746] border border-[#E2E2DE]'
          }`}
        >
          <History className="w-3.5 h-3.5" />
          <span>4-Year Longitudinal Memory (FE → SE → TE → BE)</span>
        </button>
      </div>

            {/* Tab 0: Exam-Wise Assessments & Remedial Assignments */}
      {activeTab === 'exam-assessments' && (
        <div className="space-y-4 animate-in fade-in">
          <StudentExamAssessmentsView />
        </div>
      )}

      {/* Tab 1: CIE Marksheet */}
      {activeTab === 'cie-marks' && (
        <div className="space-y-4 animate-in fade-in">
          <div className="bg-white rounded-xl border border-[#E2E2DE] shadow-2xs overflow-hidden">
            <div className="p-4 border-b border-[#E2E2DE] bg-[#FBFBFA] flex flex-wrap items-center justify-between gap-3">
              <div>
                <h2 className="text-sm font-bold text-[#1E1F20] font-heading">
                  Continuous Internal Evaluation (CIE) Ledger · Semester Subjects
                </h2>
                <p className="text-xs text-[#737775] mt-0.5">
                  Exam components recorded directly by allocated faculty. Passing threshold: 50% composite.
                </p>
              </div>

              {transcript && transcript.courses && (
                <div className="text-xs font-semibold px-2.5 py-1 rounded-lg bg-[#F0F0EC] text-[#1E1F20] border border-[#E2E2DE]">
                  {transcript.courses.length} Allocated Courses
                </div>
              )}
            </div>

            <div className="overflow-x-auto">
              <table className="w-full text-left text-xs">
                <thead className="bg-[#F7F7F4] border-b border-[#E2E2DE] text-[#454746]">
                  <tr>
                    <th className="p-3.5 font-bold">Course</th>
                    <th className="p-3.5 font-bold">Faculty Instructor</th>
                    <th className="p-3.5 font-bold text-center">Unit Test 1 (30)</th>
                    <th className="p-3.5 font-bold text-center">In-Sem (30)</th>
                    <th className="p-3.5 font-bold text-center">Unit Test 2 (30)</th>
                    <th className="p-3.5 font-bold text-center">Term Work (25)</th>
                    <th className="p-3.5 font-bold text-center">Prelim (70)</th>
                    <th className="p-3.5 font-bold text-center">Total (185)</th>
                    <th className="p-3.5 font-bold text-center">CIE %</th>
                    <th className="p-3.5 font-bold text-center">Grade</th>
                    <th className="p-3.5 font-bold text-center">Standing</th>
                    <th className="p-3.5 font-bold">Diagnostic Status</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-[#E2E2DE]">
                  {isLoading ? (
                    <tr>
                      <td colSpan={12} className="p-8 text-center text-xs text-[#737775]">
                        <div className="animate-spin w-5 h-5 border-2 border-jit-red border-t-transparent rounded-full mx-auto mb-2" />
                        Loading live CIE marks from database...
                      </td>
                    </tr>
                  ) : transcript && transcript.courses && transcript.courses.length > 0 ? (
                    transcript.courses.map((c) => (
                      <tr key={c.subjectId} className="hover:bg-[#FBFBFA] transition-colors">
                        <td className="p-3.5">
                          <div className="font-mono text-[11px] font-bold text-[#1E1F20]">{c.subjectCode}</div>
                          <div className="font-semibold text-[#454746] text-xs">{c.subjectName}</div>
                          <div className="text-[10px] text-[#737775]">Sem {c.semesterNumber}</div>
                        </td>
                        <td className="p-3.5">
                          <div className="flex items-center gap-1.5 text-[#1E1F20] font-medium">
                            <UserCheck className="w-3.5 h-3.5 text-[#737775]" />
                            <span>{c.instructorName}</span>
                          </div>
                        </td>
                        <td className={`p-3.5 text-center font-bold ${c.unitTest1 < 15 ? 'text-jit-red bg-jit-red-light/30' : 'text-[#1E1F20]'}`}>
                          {c.unitTest1} / {c.unitTest1Max}
                        </td>
                        <td className={`p-3.5 text-center font-bold ${c.inSem < 15 ? 'text-jit-red bg-jit-red-light/30' : 'text-[#1E1F20]'}`}>
                          {c.inSem} / {c.inSemMax}
                        </td>
                        <td className={`p-3.5 text-center font-bold ${c.unitTest2 < 15 ? 'text-jit-red bg-jit-red-light/30' : 'text-[#1E1F20]'}`}>
                          {c.unitTest2} / {c.unitTest2Max}
                        </td>
                        <td className="p-3.5 text-center font-bold text-[#1E1F20]">
                          {c.termWork} / {c.termWorkMax}
                        </td>
                        <td className={`p-3.5 text-center font-bold ${c.prelim < 35 ? 'text-jit-red bg-jit-red-light/30' : 'text-[#1E1F20]'}`}>
                          {c.prelim} / {c.prelimMax}
                        </td>
                        <td className="p-3.5 text-center font-bold text-[#1E1F20]">
                          {c.totalObtained} / {c.totalMax}
                        </td>
                        <td className="p-3.5 text-center font-bold">
                          <span className={c.overallPercentage < 60 ? 'text-jit-red' : 'text-academic-green-dark'}>
                            {c.overallPercentage}%
                          </span>
                        </td>
                        <td className="p-3.5 text-center font-bold text-[#1E1F20]">
                          <span className="px-2 py-0.5 rounded bg-[#F0F0EC] border border-[#E2E2DE]">
                            {c.grade}
                          </span>
                        </td>
                        <td className="p-3.5 text-center">
                          <span className={`px-2 py-0.5 rounded-full text-[10px] font-bold ${
                            c.standing === 'Cleared CIE'
                              ? 'bg-academic-green-light text-academic-green-dark border border-academic-green/20'
                              : 'bg-jit-red-light text-jit-red border border-jit-red/20'
                          }`}>
                            {c.standing}
                          </span>
                        </td>
                        <td className="p-3.5">
                          {c.remedialDrillRequired && c.weakTopicName ? (
                            <div className="flex flex-col gap-1 items-start">
                              <span className="inline-flex items-center gap-1 text-[10px] font-bold text-amber-700 bg-amber-50 border border-amber-200 px-1.5 py-0.5 rounded">
                                <AlertTriangle className="w-3 h-3" />
                                <span>Gap: {c.weakTopicName}</span>
                              </span>
                              <button
                                type="button"
                                onClick={() => setActiveTab('exam-assessments')}
                                className="inline-flex items-center gap-1 text-[10px] font-bold text-jit-red hover:underline cursor-pointer"
                              >
                                <Sparkles className="w-3 h-3" />
                                <span>View 10-Question Remedial Assignment →</span>
                              </button>
                            </div>
                          ) : (
                            <span className="inline-flex items-center gap-1 text-[10px] font-medium text-academic-green-dark">
                              <CheckCircle2 className="w-3 h-3 text-academic-green" />
                              <span>Competency Met</span>
                            </span>
                          )}
                        </td>
                      </tr>
                    ))
                  ) : (
                    <tr>
                      <td colSpan={12} className="p-6 text-center text-xs text-[#737775]">
                        No course marks registered yet.
                      </td>
                    </tr>
                  )}
                </tbody>
              </table>
            </div>

            <div className="p-4 border-t border-[#E2E2DE] bg-[#FBFBFA] flex flex-wrap items-center justify-between text-xs text-[#737775] gap-2">
              <span className="flex items-center gap-1.5">
                <ShieldCheck className="w-4 h-4 text-academic-green" />
                <span>Internal Examination Cell certified scores. Connected directly to faculty assessment ledger.</span>
              </span>
              <button
                type="button"
                onClick={fetchTranscript}
                className="text-jit-red font-semibold hover:underline cursor-pointer"
              >
                ↻ Refresh Live Scores
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Tab 2: 4-Year Longitudinal Memory */}
      {activeTab === 'four-year' && (
        <div className="space-y-4 animate-in fade-in">
          <div className="bg-white border border-[#E2E2DE] rounded-xl p-5 shadow-2xs">
            <div className="flex items-center gap-3">
              <div className="w-10 h-10 rounded-lg bg-jit-red/10 text-jit-red flex items-center justify-center">
                <History className="w-5 h-5" />
              </div>
              <div>
                <h2 className="text-base font-bold text-[#1E1F20] font-heading">
                  Four-Year Academic Memory (FE → SE → TE → BE)
                </h2>
                <p className="text-xs text-[#737775]">
                  One continuous unbroken record. Diagnostic gaps and micro-task trends are never purged when semesters conclude.
                </p>
              </div>
            </div>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            {years.map((y, idx) => (
              <div key={idx} className="bg-white border border-[#E2E2DE] rounded-xl p-5 shadow-2xs space-y-3 relative overflow-hidden">
                <div className="flex items-center justify-between pb-2 border-b border-[#E2E2DE]">
                  <div>
                    <span className="text-[10px] font-bold uppercase tracking-wider text-jit-red">
                      {y.period}
                    </span>
                    <h3 className="text-base font-bold text-[#1E1F20]">
                      {y.year}
                    </h3>
                  </div>
                  <span className={`text-[11px] font-semibold px-2.5 py-1 rounded-full ${
                    y.status === 'Completed'
                      ? 'bg-academic-green-light text-academic-green-dark border border-academic-green/20'
                      : y.status.includes('Active')
                      ? 'bg-jit-red/10 text-jit-red border border-jit-red/20'
                      : 'bg-[#E5E5E2] text-[#454746]'
                  }`}>
                    {y.status}
                  </span>
                </div>

                <p className="text-xs text-[#454746] leading-relaxed">
                  {y.notes}
                </p>

                <div className="pt-2 border-t border-[#F0F0EC] space-y-1.5">
                  <span className="text-[11px] font-semibold text-[#1E1F20]">Milestones:</span>
                  {y.events.map((ev, eIdx) => (
                    <div key={eIdx} className="text-xs text-[#737775] flex items-center gap-2">
                      <CheckCircle2 className="w-3.5 h-3.5 text-academic-green shrink-0" />
                      <span>{ev}</span>
                    </div>
                  ))}
                </div>
              </div>
            ))}
          </div>
        </div>
      )}

      {/* Non-Negotiable Principle Footer */}
      <div className="p-4 rounded-xl bg-[#F7F7F4] border border-[#E2E2DE] flex items-center gap-3">
        <ShieldCheck className="w-5 h-5 text-jit-red shrink-0" />
        <p className="text-xs text-[#454746] leading-relaxed">
          <strong>Non-Negotiable Principle:</strong> Official faculty-assigned grades remain sovereign and permanent. Advisory performance points run parallel to support learning without modifying university grading authorities.
        </p>
      </div>
    </div>
  );
};
