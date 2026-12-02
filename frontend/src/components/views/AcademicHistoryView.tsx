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
  UserCheck,
  Calendar
} from 'lucide-react';
import { apiService } from '../../services/api';
import { StudentExamAssessmentsView } from '../student/StudentExamAssessmentsView';

export interface AssessmentComponentScore {
  componentCode: string;
  displayName: string;
  category: string;
  maxMarks: number;
  obtainedMarks: number | null;
  percentage: number | null;
  weightagePercent: number;
  status: 'RECORDED' | 'PENDING' | 'ABSENT' | 'EXEMPT';
  isMandatory: boolean;
  passingMarks: number;
  isPassed: boolean | null;
  remarks: string | null;
}

export interface CourseMarks {
  subjectId: number;
  subjectCode: string;
  subjectName: string;
  semesterNumber: number;
  yearCode: string;
  instructorName: string;
  credits?: number;
  gradePoint?: number | null;
  unitTest1?: number | null;
  unitTest1Max?: number | null;
  inSem?: number | null;
  inSemMax?: number | null;
  unitTest2?: number | null;
  unitTest2Max?: number | null;
  termWork?: number | null;
  termWorkMax?: number | null;
  prelim?: number | null;
  prelimMax?: number | null;
  totalObtained?: number | null;
  totalMax?: number | null;
  overallPercentage?: number | null;
  grade: string;
  standing: string;
  assessmentStatus?: string;
  attendancePercentage?: number | null;
  hasAttendanceDeficit?: boolean;
  weakTopicId?: number | null;
  weakTopicName?: string | null;
  remedialDrillRequired: boolean;
  calculationMethod?: string;
  components?: AssessmentComponentScore[];
}

export interface SemesterRecord {
  semesterNumber: number;
  yearCode: string;
  academicYearName: string;
  academicSession: string;
  termType: string;
  status: 'CLEARED' | 'ATKT' | 'IN_PROGRESS' | 'UPCOMING';
  sgpa: number | null;
  cumulativeCgpa: number | null;
  attendancePercentage: number | null;
  hasAttendanceDeficit: boolean;
  totalCredits: number;
  earnedCredits: number;
  coursesCount: number;
  clearedCoursesCount: number;
  remarks: string;
  events: string[];
  courses: CourseMarks[];
}

export interface YearSummary {
  yearCode: string;
  yearTitle: string;
  period: string;
  sgpa: string;
  status: string;
  notes: string;
  events: string[];
  semesterNumbers: number[];
}

export interface StudentLongitudinalHistory {
  studentProfileId: number;
  rollNumber: string;
  studentName: string;
  branch: string;
  admissionYear: number;
  graduationYearExpected: number;
  currentYearCode: string;
  currentSemester: number;
  currentCgpa: number | null;
  totalAdvisoryPoints: number;
  academicStanding: string;
  totalDegreeCredits: number;
  completedDegreeCredits: number;
  overallAttendancePercentage: number | null;
  semesters: SemesterRecord[];
  years: YearSummary[];
}

export interface StudentTranscript {
  studentProfileId: number;
  rollNumber: string;
  studentName: string;
  branch: string;
  currentYearCode: string;
  currentSemester: number;
  currentCgpa: number | null;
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
  const [history, setHistory] = useState<StudentLongitudinalHistory | null>(null);
  const [selectedSemester, setSelectedSemester] = useState<number | 'ALL'>('ALL');
  const [isLoading, setIsLoading] = useState<boolean>(true);

  const loadData = async () => {
    setIsLoading(true);
    try {
      const [histData, transData] = await Promise.all([
        apiService.getAcademicHistory(),
        apiService.getTranscript()
      ]);
      setHistory(histData);
      setTranscript(transData);
      if (transData?.currentSemester) {
        setSelectedSemester(transData.currentSemester);
      }
    } catch (err) {
      console.warn('Could not load student longitudinal academic history:', err);
    } finally {
      setIsLoading(false);
    }
  };

  useEffect(() => {
    loadData();
  }, []);

  const handleSemesterChange = async (sem: number | 'ALL') => {
    setSelectedSemester(sem);
    if (sem === 'ALL') {
      try {
        const transData = await apiService.getTranscript();
        setTranscript(transData);
      } catch (err) {
        console.warn('Error fetching all courses transcript:', err);
      }
    } else {
      try {
        const transData = await apiService.getTranscript(undefined, sem);
        setTranscript(transData);
      } catch (err) {
        console.warn(`Error fetching semester ${sem} transcript:`, err);
      }
    }
  };

  const handleExportCSV = () => {
    if (!transcript || !transcript.courses) return;
    const header = 'Subject Code,Subject Name,Semester,Instructor,Credits,Attendance %,UT-1,In-Sem,UT-2,Term Work,Prelim,Total,Percentage,Grade,Standing,Remedial Status\n';
    const rows = transcript.courses.map(c => 
      `"${c.subjectCode}","${c.subjectName}","Sem ${c.semesterNumber}","${c.instructorName}",${c.credits || 4},${c.attendancePercentage != null ? c.attendancePercentage + '%' : 'N/A'},${c.unitTest1 ?? 'N/A'},${c.inSem ?? 'N/A'},${c.unitTest2 ?? 'N/A'},${c.termWork ?? 'N/A'},${c.prelim ?? 'N/A'},${c.totalObtained ?? 'Pending'},${c.overallPercentage ? c.overallPercentage + '%' : 'Pending'},${c.grade},"${c.standing}","${c.remedialDrillRequired ? 'Remedial Required (< 70%)' : 'Competency Met'}"`
    ).join('\n');

    const blob = new Blob([header + rows], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.setAttribute('download', `${transcript.rollNumber}_Academic_Transcript.csv`);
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
              Internal Examination Board · Continuous 4-Year Academic Memory
            </div>
            <h1 className="text-xl md:text-2xl font-bold text-[#1E1F20] font-heading tracking-tight">
              Longitudinal Academic History & Continuous Evaluation (CIE)
            </h1>
            <p className="text-xs text-[#737775] mt-1 max-w-2xl">
              Authentic multi-semester records across FE, SE, TE, and BE. Official marks, attendance percentages, and SGPA/CGPA calculated via verified institutional grading regulations.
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
              {transcript.currentCgpa != null ? transcript.currentCgpa.toFixed(2) : '—'}
            </div>
            <span className="text-[11px] text-[#737775]">Institutional 10.0 Scale</span>
          </div>

          <div className="bg-white rounded-xl p-3.5 border border-[#E2E2DE] shadow-2xs">
            <span className="text-[10px] font-bold text-[#737775] uppercase tracking-wider block">Degree Credits</span>
            <div className="text-lg font-bold text-[#1E1F20] font-heading mt-0.5">
              {history ? history.completedDegreeCredits : 0} <span className="text-xs font-normal text-[#737775]">/ {history ? history.totalDegreeCredits : 160}</span>
            </div>
            <span className="text-[11px] text-[#737775]">Verified Earned Credits</span>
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
          <span>Continuous Evaluation (CIE) Marksheet</span>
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
          {/* Semester Selector Bar */}
          <div className="bg-white rounded-xl p-3 border border-[#E2E2DE] shadow-2xs flex flex-wrap items-center justify-between gap-3">
            <div className="flex items-center gap-2">
              <Calendar className="w-4 h-4 text-[#737775]" />
              <span className="text-xs font-bold text-[#1E1F20]">Academic Semester:</span>
            </div>

            <div className="flex flex-wrap items-center gap-1.5">
              <button
                type="button"
                onClick={() => handleSemesterChange('ALL')}
                className={`px-2.5 py-1 text-xs font-semibold rounded-lg transition-colors cursor-pointer ${
                  selectedSemester === 'ALL'
                    ? 'bg-[#1E1F20] text-white'
                    : 'bg-[#F0F0EC] hover:bg-[#E5E5E0] text-[#454746]'
                }`}
              >
                All Allocated
              </button>
              {[1, 2, 3, 4, 5, 6, 7, 8].map(num => (
                <button
                  key={num}
                  type="button"
                  onClick={() => handleSemesterChange(num)}
                  className={`px-2.5 py-1 text-xs font-semibold rounded-lg transition-colors cursor-pointer ${
                    selectedSemester === num
                      ? 'bg-jit-red text-white'
                      : 'bg-[#F0F0EC] hover:bg-[#E5E5E0] text-[#454746]'
                  }`}
                >
                  Sem {num}
                </button>
              ))}
            </div>
          </div>

          <div className="bg-white rounded-xl border border-[#E2E2DE] shadow-2xs overflow-hidden">
            <div className="p-4 border-b border-[#E2E2DE] bg-[#FBFBFA] flex flex-wrap items-center justify-between gap-3">
              <div>
                <h2 className="text-sm font-bold text-[#1E1F20] font-heading">
                  Continuous Internal Evaluation (CIE) Ledger · {selectedSemester === 'ALL' ? 'All Enrolled Courses' : `Semester ${selectedSemester}`}
                </h2>
                <p className="text-xs text-[#737775] mt-0.5">
                  Exam components recorded directly by allocated faculty. Passing threshold: 50% composite. Subject remediation required below 70%.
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
                    <th className="p-3.5 font-bold text-center">Attendance</th>
                    <th className="p-3.5 font-bold text-center">Assessment Components</th>
                    <th className="p-3.5 font-bold text-center">Total Score</th>
                    <th className="p-3.5 font-bold text-center">CIE %</th>
                    <th className="p-3.5 font-bold text-center">Grade</th>
                    <th className="p-3.5 font-bold text-center">Standing</th>
                    <th className="p-3.5 font-bold">Diagnostic Status</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-[#E2E2DE]">
                  {isLoading ? (
                    <tr>
                      <td colSpan={9} className="p-8 text-center text-xs text-[#737775]">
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
                          <div className="text-[10px] text-[#737775]">Sem {c.semesterNumber} · {c.credits || 4} Credits</div>
                        </td>
                        <td className="p-3.5">
                          <div className="flex items-center gap-1.5 text-[#1E1F20] font-medium">
                            <UserCheck className="w-3.5 h-3.5 text-[#737775]" />
                            <span>{c.instructorName}</span>
                          </div>
                        </td>
                        <td className="p-3.5 text-center">
                          {c.attendancePercentage != null ? (
                            <div className="inline-flex flex-col items-center">
                              <span className={`font-bold ${c.attendancePercentage < 75.0 ? 'text-jit-red' : 'text-academic-green-dark'}`}>
                                {c.attendancePercentage}%
                              </span>
                              {c.attendancePercentage < 75.0 && (
                                <span className="text-[9px] font-bold text-jit-red bg-jit-red-light/50 px-1 rounded mt-0.5">
                                  Deficit (&lt; 75%)
                                </span>
                              )}
                            </div>
                          ) : (
                            <span className="text-[#737775]">—</span>
                          )}
                        </td>
                        {/* Dynamic or Legacy Assessment Components */}
                        <td className="p-3.5 text-center">
                          {c.components && c.components.length > 0 ? (
                            <div className="flex flex-wrap gap-1 justify-center max-w-xs mx-auto">
                              {c.components.map((comp, compIdx) => (
                                <span
                                  key={compIdx}
                                  className={`inline-flex items-center gap-1 px-1.5 py-0.5 rounded text-[10px] font-medium border ${
                                    comp.status === 'RECORDED'
                                      ? (comp.percentage != null && comp.percentage < 50.0
                                          ? 'bg-jit-red-light/40 border-jit-red/20 text-jit-red font-bold'
                                          : 'bg-white border-[#E2E2DE] text-[#1E1F20]')
                                      : comp.status === 'ABSENT'
                                      ? 'bg-red-50 border-red-200 text-red-700 font-bold'
                                      : comp.status === 'EXEMPT'
                                      ? 'bg-gray-50 border-gray-200 text-gray-500'
                                      : 'bg-amber-50 border-amber-200 text-amber-700'
                                  }`}
                                  title={`${comp.displayName} (${comp.category})`}
                                >
                                  <span className="font-bold">{comp.componentCode}:</span>
                                  {comp.status === 'RECORDED' ? (
                                    <span>{comp.obtainedMarks}/{comp.maxMarks}</span>
                                  ) : (
                                    <span className="italic">{comp.status}</span>
                                  )}
                                </span>
                              ))}
                            </div>
                          ) : (
                            <div className="flex flex-wrap gap-1 justify-center text-[10px] text-[#737775]">
                              {c.unitTest1 != null && <span>UT1: {c.unitTest1}/{c.unitTest1Max}</span>}
                              {c.inSem != null && <span>InSem: {c.inSem}/{c.inSemMax}</span>}
                              {c.unitTest2 != null && <span>UT2: {c.unitTest2}/{c.unitTest2Max}</span>}
                              {c.termWork != null && <span>TW: {c.termWork}/{c.termWorkMax}</span>}
                              {c.prelim != null && <span>Prelim: {c.prelim}/{c.prelimMax}</span>}
                              {c.unitTest1 == null && c.inSem == null && <span>Pending Evaluation</span>}
                            </div>
                          )}
                        </td>
                        <td className="p-3.5 text-center font-bold text-[#1E1F20]">
                          {c.totalObtained != null ? (
                            <span>{c.totalObtained} / {c.totalMax}</span>
                          ) : (
                            <span className="text-[#737775] font-normal italic">Pending</span>
                          )}
                        </td>
                        <td className="p-3.5 text-center font-bold">
                          {c.overallPercentage != null ? (
                            <span className={c.overallPercentage < 50.0 ? 'text-jit-red' : (c.overallPercentage < 70.0 ? 'text-amber-600' : 'text-academic-green-dark')}>
                              {c.overallPercentage}%
                            </span>
                          ) : (
                            <span className="text-[#737775] font-normal italic">Pending</span>
                          )}
                        </td>
                        <td className="p-3.5 text-center font-bold text-[#1E1F20]">
                          <span className={`px-2 py-0.5 rounded border ${
                            c.grade === 'O' || c.grade === 'A+' || c.grade === 'A'
                              ? 'bg-academic-green-light text-academic-green-dark border-academic-green/20'
                              : c.grade === 'F' || c.grade === 'AB'
                              ? 'bg-jit-red-light text-jit-red border-jit-red/20'
                              : 'bg-[#F0F0EC] border-[#E2E2DE] text-[#454746]'
                          }`}>
                            {c.grade}
                          </span>
                        </td>
                        <td className="p-3.5 text-center">
                          <span className={`px-2 py-0.5 rounded-full text-[10px] font-bold ${
                            c.standing === 'Cleared CIE'
                              ? 'bg-academic-green-light text-academic-green-dark border border-academic-green/20'
                              : c.standing.includes('Absent')
                              ? 'bg-red-50 text-red-700 border border-red-200'
                              : c.standing.includes('Backlog')
                              ? 'bg-jit-red-light text-jit-red border border-jit-red/20'
                              : 'bg-amber-50 text-amber-700 border border-amber-200'
                          }`}>
                            {c.standing}
                          </span>
                        </td>
                        <td className="p-3.5">
                          {c.remedialDrillRequired && c.weakTopicName ? (
                            <div className="flex flex-col gap-1 items-start">
                              <span className="inline-flex items-center gap-1 text-[10px] font-bold text-amber-700 bg-amber-50 border border-amber-200 px-1.5 py-0.5 rounded">
                                <AlertTriangle className="w-3 h-3" />
                                <span>Remedial Gap: &lt; 70%</span>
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
                          ) : c.grade !== 'PENDING' ? (
                            <span className="inline-flex items-center gap-1 text-[10px] font-medium text-academic-green-dark">
                              <CheckCircle2 className="w-3 h-3 text-academic-green" />
                              <span>Competency Met</span>
                            </span>
                          ) : (
                            <span className="text-[10px] text-[#737775] italic">
                              Awaiting faculty evaluation
                            </span>
                          )}
                        </td>
                      </tr>
                    ))
                  ) : (
                    <tr>
                      <td colSpan={9} className="p-6 text-center text-xs text-[#737775]">
                        No course records registered for this semester.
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
                onClick={loadData}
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
                  One continuous unbroken record across all 8 semesters. Diagnostic trends and credit milestones are preserved across the entire 4-year degree.
                </p>
              </div>
            </div>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            {history && history.years && history.years.length > 0 ? (
              history.years.map((y, idx) => (
                <div key={idx} className="bg-white border border-[#E2E2DE] rounded-xl p-5 shadow-2xs space-y-3 relative overflow-hidden">
                  <div className="flex items-center justify-between pb-2 border-b border-[#E2E2DE]">
                    <div>
                      <span className="text-[10px] font-bold uppercase tracking-wider text-jit-red">
                        {y.period}
                      </span>
                      <h3 className="text-base font-bold text-[#1E1F20]">
                        {y.yearTitle}
                      </h3>
                    </div>
                    <div className="flex items-center gap-2">
                      {y.sgpa && y.sgpa !== 'Upcoming' && y.sgpa !== 'In Progress' && (
                        <span className="text-xs font-bold px-2 py-0.5 rounded bg-academic-green-light text-academic-green-dark border border-academic-green/20">
                          {y.sgpa} SGPA
                        </span>
                      )}
                      <span className={`text-[11px] font-semibold px-2.5 py-1 rounded-full ${
                        y.status === 'Completed'
                          ? 'bg-academic-green-light text-academic-green-dark border border-academic-green/20'
                          : y.status.includes('Active') || y.status.includes('In Progress')
                          ? 'bg-jit-red/10 text-jit-red border border-jit-red/20'
                          : 'bg-[#E5E5E2] text-[#454746]'
                      }`}>
                        {y.status}
                      </span>
                    </div>
                  </div>

                  <p className="text-xs text-[#454746] leading-relaxed">
                    {y.notes}
                  </p>

                  {/* Semesters mini cards */}
                  {history.semesters && (
                    <div className="grid grid-cols-2 gap-2 pt-2 border-t border-[#F0F0EC]">
                      {y.semesterNumbers.map(semNum => {
                        const semRec = history.semesters.find(s => s.semesterNumber === semNum);
                        if (!semRec) return null;
                        return (
                          <div key={semNum} className="p-2.5 rounded-lg bg-[#FBFBFA] border border-[#E2E2DE]">
                            <div className="flex items-center justify-between text-[11px] font-bold">
                              <span>Semester {semNum}</span>
                              <span className={`text-[10px] px-1.5 py-0.2 rounded ${
                                semRec.status === 'CLEARED'
                                  ? 'bg-academic-green-light text-academic-green-dark'
                                  : semRec.status === 'ATKT'
                                  ? 'bg-jit-red-light text-jit-red'
                                  : semRec.status === 'IN_PROGRESS'
                                  ? 'bg-amber-50 text-amber-700'
                                  : 'bg-gray-100 text-gray-500'
                              }`}>
                                {semRec.status}
                              </span>
                            </div>
                            <div className="mt-1 flex items-center justify-between text-xs text-[#737775]">
                              <span>SGPA: {semRec.sgpa != null ? semRec.sgpa.toFixed(2) : '—'}</span>
                              <span>Att: {semRec.attendancePercentage != null ? semRec.attendancePercentage + '%' : '—'}</span>
                            </div>
                          </div>
                        );
                      })}
                    </div>
                  )}

                  <div className="pt-2 border-t border-[#F0F0EC] space-y-1.5">
                    <span className="text-[11px] font-semibold text-[#1E1F20]">Verified Milestones:</span>
                    {y.events.map((ev, eIdx) => (
                      <div key={eIdx} className="text-xs text-[#737775] flex items-center gap-2">
                        <CheckCircle2 className="w-3.5 h-3.5 text-academic-green shrink-0" />
                        <span>{ev}</span>
                      </div>
                    ))}
                  </div>
                </div>
              ))
            ) : (
              <div className="col-span-2 p-8 text-center text-xs text-[#737775]">
                Loading longitudinal memory...
              </div>
            )}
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
