import React, { useState, useEffect } from 'react';
import { 
  ClipboardCheck,
  FileSpreadsheet, 
  Download, 
  Printer, 
  PenTool, 
  Search, 
  CheckCircle2, 
  ChevronDown,
  Layers
} from 'lucide-react';
import { RecordExamMarksModal } from './RecordExamMarksModal';
import type { AssignedSubjectItem } from './TeachingAssignmentsCard';
import apiClient from '../../services/apiClient';

interface GradeRow {
  studentId: number;
  rollNumber: string;
  name: string;
  division: string;
  unitTest1: number;
  inSem: number;
  unitTest2: number;
  termWork: number;
  prelim: number;
  totalScore: number;
  maxTotal: number;
  percent: number;
  grade: string;
  isAtRisk: boolean;
  weakTopicAlert?: string | null;
}

export const FacultyGradesView: React.FC = () => {
  const [subjects, setSubjects] = useState<AssignedSubjectItem[]>([]);
  const [selectedSubjectId, setSelectedSubjectId] = useState<number | null>(null);
  const [gradeRows, setGradeRows] = useState<GradeRow[]>([]);
  const [classAverage, setClassAverage] = useState<number>(74.4);
  const [atRiskCount, setAtRiskCount] = useState<number>(1);
  const [isLoadingGrades, setIsLoadingGrades] = useState<boolean>(false);
  const [isMarksModalOpen, setIsMarksModalOpen] = useState(false);
  const [searchQuery, setSearchQuery] = useState('');
  const [toastMessage, setToastMessage] = useState<string | null>(null);

  const showToast = (msg: string) => {
    setToastMessage(msg);
    setTimeout(() => setToastMessage(null), 3500);
  };

  const fetchGradeSheet = async (subjectId: number) => {
    setIsLoadingGrades(true);
    try {
      const res = await apiClient.get<any>(`/faculty/grade-sheet/${subjectId}`);
      const data = res.data;
        if (data.rows && data.rows.length > 0) {
          const mapped: GradeRow[] = data.rows.map((r: any) => ({
            studentId: r.studentProfileId,
            rollNumber: r.rollNumber,
            name: r.name,
            division: r.division || 'Div A',
            unitTest1: r.unitTest1 ?? 0,
            inSem: r.inSem ?? 0,
            unitTest2: r.unitTest2 ?? 0,
            termWork: r.termWork ?? 0,
            prelim: r.prelim ?? 0,
            totalScore: r.totalScore ?? 0,
            maxTotal: r.maxTotal ?? 185,
            percent: r.percentage ?? 0,
            grade: r.grade || 'F',
            isAtRisk: !!r.isAtRisk,
            weakTopicAlert: r.weakTopicAlert
          }));
          setGradeRows(mapped);
          if (data.classAverage != null) setClassAverage(data.classAverage);
          if (data.atRiskCount != null) setAtRiskCount(data.atRiskCount);
          setIsLoadingGrades(false);
          return;
        }
    } catch (err) {
      console.warn('Could not load live grade sheet:', err);
    }
    setIsLoadingGrades(false);
  };

  const fetchSubjects = async () => {
    try {
      const res = await apiClient.get<AssignedSubjectItem[]>('/faculty/my-subjects');
      const list = res.data;
      setSubjects(list);
      if (list.length > 0) {
        setSelectedSubjectId(list[0].subjectId);
        fetchGradeSheet(list[0].subjectId);
      }
    } catch (err) {
      console.warn('Could not load subjects for grade sheet:', err);
    }
  };

  useEffect(() => {
    fetchSubjects();
  }, []);

  useEffect(() => {
    if (selectedSubjectId) {
      fetchGradeSheet(selectedSubjectId);
    }
  }, [selectedSubjectId]);

  const currentSubject = subjects.find(s => s.subjectId === selectedSubjectId) || {
    subjectId: 1,
    subjectCode: 'CS502',
    subjectName: 'Data Structures & Algorithms',
    semesterCode: 'SEM_5',
    semesterNumber: 5,
    yearCode: 'TE',
    division: 'Div A',
    syllabusUnitsCount: 6
  };

  const filteredRows = gradeRows.filter(r => 
    !searchQuery || 
    r.name.toLowerCase().includes(searchQuery.toLowerCase()) ||
    r.rollNumber.toLowerCase().includes(searchQuery.toLowerCase())
  );

  const handleExportCSV = () => {
    const csvHeader = 'Roll Number,Student Name,Division,Unit Test 1 (30),In-Sem (30),Unit Test 2 (30),Term Work (25),Prelim (70),Total Marks (185),Percentage,Grade,Status\n';
    const csvContent = filteredRows.map(r => 
      `"${r.rollNumber}","${r.name}","${r.division}",${r.unitTest1},${r.inSem},${r.unitTest2},${r.termWork},${r.prelim},${r.totalScore},${r.percent}%,${r.grade},"${r.isAtRisk ? 'Backlog Risk' : 'Clear'}"`
    ).join('\n');

    const blob = new Blob([csvHeader + csvContent], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.setAttribute('download', `${currentSubject.subjectCode}_Official_Grade_Sheet.csv`);
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);

    showToast(`Official Grade Sheet downloaded for ${currentSubject.subjectCode}.`);
  };

  const handlePrint = () => {
    window.print();
  };

  return (
    <div className="space-y-6 max-w-7xl mx-auto pb-8 font-sans animate-in fade-in">
      {/* Toast */}
      {toastMessage && (
        <div className="fixed bottom-6 right-6 z-50 bg-[#1E1F20] text-white px-4 py-3 rounded-xl shadow-lg text-xs flex items-center gap-2 border border-[#454746] animate-in fade-in slide-in-from-bottom-2">
          <CheckCircle2 className="w-4 h-4 text-academic-green" />
          <span>{toastMessage}</span>
        </div>
      )}

      {/* Header Banner */}
      <div className="bg-white rounded-2xl p-5 md:p-6 border border-[#E2E2DE] shadow-card flex flex-col md:flex-row md:items-center justify-between gap-4">
        <div className="flex items-start gap-3.5">
          <div className="w-11 h-11 rounded-xl bg-academic-green-light text-academic-green-dark flex items-center justify-center shrink-0 mt-0.5">
            <FileSpreadsheet className="w-6 h-6" />
          </div>
          <div>
            <div className="inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-full bg-academic-green-light text-academic-green-dark text-[11px] font-bold uppercase tracking-wider mb-1">
              Internal Examination Board · Continuous Evaluation (CIE)
            </div>
            <h1 className="text-xl md:text-2xl font-bold text-[#1E1F20] font-heading tracking-tight">
              Official Course Grade Sheet & Assessment Ledger
            </h1>
            <p className="text-xs text-[#737775] mt-1 max-w-2xl">
              Consolidated internal assessment ledger across semester unit tests, in-sem examinations, term work evaluations, and preliminary exam benchmarks.
            </p>
          </div>
        </div>

        <div className="flex flex-wrap items-center gap-2.5">
                    <button
            type="button"
            onClick={() => {
              window.history.pushState({ tab: 'faculty-assignments' }, '', '/faculty/assignments');
              window.dispatchEvent(new PopStateEvent('popstate', { state: { tab: 'faculty-assignments' } }));
            }}
            className="px-4 py-2 text-xs font-semibold rounded-xl bg-jit-red hover:bg-jit-red-dark text-white transition-colors cursor-pointer flex items-center gap-1.5 shadow-xs"
          >
            <ClipboardCheck className="w-3.5 h-3.5" />
            <span>Remedial Tracker (&lt; 70%) →</span>
          </button>

          <button
            type="button"
            onClick={() => setIsMarksModalOpen(true)}
            className="px-4 py-2 text-xs font-semibold rounded-xl bg-[#1E1F20] hover:bg-black text-white transition-colors cursor-pointer flex items-center gap-1.5 shadow-xs"
          >
            <PenTool className="w-3.5 h-3.5 text-jit-red" />
            <span>Record / Edit CIE Marks</span>
          </button>

          <button
            type="button"
            onClick={handleExportCSV}
            className="px-3.5 py-2 text-xs font-semibold rounded-xl border border-[#E2E2DE] bg-white hover:bg-[#F7F7F4] text-[#1E1F20] transition-colors cursor-pointer flex items-center gap-1.5"
          >
            <Download className="w-3.5 h-3.5 text-[#737775]" />
            <span>Export CSV</span>
          </button>

          <button
            type="button"
            onClick={handlePrint}
            className="px-3.5 py-2 text-xs font-semibold rounded-xl border border-[#E2E2DE] bg-white hover:bg-[#F7F7F4] text-[#1E1F20] transition-colors cursor-pointer flex items-center gap-1.5"
          >
            <Printer className="w-3.5 h-3.5 text-[#737775]" />
            <span>Print</span>
          </button>
        </div>
      </div>

      {/* Subject Filter Selector & Cohort Summary */}
      <div className="grid grid-cols-1 md:grid-cols-4 gap-4">
        <div className="md:col-span-2 bg-white rounded-xl p-4 border border-[#E2E2DE] shadow-2xs flex flex-col justify-between">
          <div>
            <span className="text-[11px] font-bold text-[#737775] uppercase tracking-wider">
              Select Allocated Course:
            </span>
            <div className="relative mt-1.5">
              <select
                value={selectedSubjectId || ''}
                onChange={(e) => setSelectedSubjectId(Number(e.target.value))}
                className="w-full appearance-none bg-[#F7F7F4] border border-[#E2E2DE] rounded-xl pl-3 pr-8 py-2 text-xs font-bold text-[#1E1F20] focus:outline-none focus:ring-1 focus:ring-jit-red cursor-pointer"
              >
                {subjects.length > 0 ? (
                  subjects.map((s) => (
                    <option key={s.subjectId} value={s.subjectId}>
                      {s.subjectCode}: {s.subjectName} ({s.yearCode} - Sem {s.semesterNumber} · {s.division})
                    </option>
                  ))
                ) : (
                  <option value={1}>CS502: Data Structures & Algorithms (TE - Sem 5 · Div A)</option>
                )}
              </select>
              <ChevronDown className="w-4 h-4 text-[#737775] absolute right-3 top-1/2 -translate-y-1/2 pointer-events-none" />
            </div>
          </div>
          <div className="text-[11px] text-[#737775] mt-2 flex items-center gap-2">
            <Layers className="w-3.5 h-3.5 text-jit-red" />
            <span>6 Units in Course Syllabus · Passing Mark: 50%</span>
          </div>
        </div>

        <div className="bg-white rounded-xl p-4 border border-[#E2E2DE] shadow-2xs flex flex-col justify-between">
          <span className="text-[11px] font-bold text-[#737775] uppercase tracking-wider">
            Class Average CIE
          </span>
          <div className="text-2xl font-bold text-academic-green-dark font-heading mt-1">
            {classAverage}%
          </div>
          <span className="text-[11px] text-[#737775]">Above university qualifying mark</span>
        </div>

        <div className="bg-white rounded-xl p-4 border border-[#E2E2DE] shadow-2xs flex flex-col justify-between">
          <span className="text-[11px] font-bold text-[#737775] uppercase tracking-wider">
            Internal Backlog Risk
          </span>
          <div className="text-2xl font-bold text-jit-red font-heading mt-1">
            {atRiskCount} {atRiskCount === 1 ? 'Student' : 'Students'}
          </div>
          <span className="text-[11px] text-jit-red font-semibold">&lt; 50% continuous marks</span>
        </div>
      </div>

      {/* Grade Sheet Table */}
      <div className="bg-white rounded-xl border border-[#E2E2DE] shadow-2xs overflow-hidden">
        <div className="p-4 border-b border-[#E2E2DE] flex flex-col sm:flex-row sm:items-center justify-between gap-3 bg-[#FBFBFA]">
          <div className="flex items-center gap-2">
            <h2 className="text-sm font-bold text-[#1E1F20] font-heading">
              Official Assessment Roster: {currentSubject.subjectCode} - {currentSubject.subjectName}
            </h2>
            <span className="text-xs bg-[#E5E5E2] text-[#454746] font-medium px-2 py-0.5 rounded">
              {filteredRows.length} Students
            </span>
            {isLoadingGrades && (
              <span className="text-[11px] text-[#737775] animate-pulse">
                Syncing ledger...
              </span>
            )}
          </div>

          <div className="relative w-full sm:w-64">
            <input
              type="text"
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              placeholder="Search by student name or roll..."
              className="w-full bg-white border border-[#E2E2DE] rounded-xl pl-8 pr-3 py-1.5 text-xs text-[#1E1F20] placeholder-[#737775] focus:outline-none focus:ring-1 focus:ring-jit-red"
            />
            <Search className="w-3.5 h-3.5 text-[#737775] absolute left-2.5 top-1/2 -translate-y-1/2 pointer-events-none" />
          </div>
        </div>

        <div className="overflow-x-auto">
          <table className="w-full text-left text-xs">
            <thead className="bg-[#F7F7F4] border-b border-[#E2E2DE] text-[#454746]">
              <tr>
                <th className="p-3.5 font-bold">Roll No.</th>
                <th className="p-3.5 font-bold">Student Name</th>
                <th className="p-3.5 font-bold text-center">Unit Test 1 (30)</th>
                <th className="p-3.5 font-bold text-center">In-Sem Exam (30)</th>
                <th className="p-3.5 font-bold text-center">Unit Test 2 (30)</th>
                <th className="p-3.5 font-bold text-center">Term Work (25)</th>
                <th className="p-3.5 font-bold text-center">Prelim (70)</th>
                <th className="p-3.5 font-bold text-center">Total (185)</th>
                <th className="p-3.5 font-bold text-center">CIE %</th>
                <th className="p-3.5 font-bold text-center">Grade</th>
                <th className="p-3.5 font-bold text-center">Standing</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[#E2E2DE]">
              {filteredRows.map((row) => (
                <tr key={row.studentId} className="hover:bg-[#FBFBFA] transition-colors">
                  <td className="p-3.5 font-mono text-[11px] font-bold text-[#1E1F20]">
                    {row.rollNumber}
                  </td>
                  <td className="p-3.5 font-semibold text-[#1E1F20]">
                    <div className="flex items-center gap-1.5">
                      <span>{row.name}</span>
                      {row.weakTopicAlert && (
                        <span 
                          title={row.weakTopicAlert} 
                          className="px-1.5 py-0.5 rounded text-[10px] bg-amber-50 text-amber-700 border border-amber-200 shrink-0 font-medium cursor-help"
                        >
                          Gap Flagged
                        </span>
                      )}
                    </div>
                  </td>
                  <td className={`p-3.5 text-center font-bold ${row.unitTest1 < 15 ? 'text-jit-red bg-jit-red-light/30' : 'text-[#1E1F20]'}`}>
                    {row.unitTest1} / 30
                  </td>
                  <td className={`p-3.5 text-center font-bold ${row.inSem < 15 ? 'text-jit-red bg-jit-red-light/30' : 'text-[#1E1F20]'}`}>
                    {row.inSem} / 30
                  </td>
                  <td className={`p-3.5 text-center font-bold ${row.unitTest2 < 15 ? 'text-jit-red bg-jit-red-light/30' : 'text-[#1E1F20]'}`}>
                    {row.unitTest2} / 30
                  </td>
                  <td className="p-3.5 text-center font-bold text-[#1E1F20]">
                    {row.termWork} / 25
                  </td>
                  <td className={`p-3.5 text-center font-bold ${row.prelim < 35 ? 'text-jit-red bg-jit-red-light/30' : 'text-[#1E1F20]'}`}>
                    {row.prelim} / 70
                  </td>
                  <td className="p-3.5 text-center font-bold text-[#1E1F20]">
                    {row.totalScore} / 185
                  </td>
                  <td className="p-3.5 text-center font-bold">
                    <span className={row.percent < 60 ? 'text-jit-red' : 'text-academic-green-dark'}>
                      {row.percent}%
                    </span>
                  </td>
                  <td className="p-3.5 text-center font-bold text-[#1E1F20]">
                    <span className="px-2 py-0.5 rounded bg-[#F0F0EC] border border-[#E2E2DE]">
                      {row.grade}
                    </span>
                  </td>
                  <td className="p-3.5 text-center">
                    <span className={`px-2 py-0.5 rounded-full text-[10px] font-bold ${
                      row.isAtRisk 
                        ? 'bg-jit-red-light text-jit-red border border-jit-red/20'
                        : 'bg-academic-green-light text-academic-green-dark border border-academic-green/20'
                    }`}>
                      {row.isAtRisk ? 'Backlog Risk' : 'Cleared CIE'}
                    </span>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>

        <div className="p-4 border-t border-[#E2E2DE] bg-[#FBFBFA] flex flex-wrap items-center justify-between text-xs text-[#737775] gap-2">
          <span>Official JIT Examination Cell Ledger Format · Subject to final University moderation</span>
                    <button
            type="button"
            onClick={() => {
              window.history.pushState({ tab: 'faculty-assignments' }, '', '/faculty/assignments');
              window.dispatchEvent(new PopStateEvent('popstate', { state: { tab: 'faculty-assignments' } }));
            }}
            className="px-4 py-2 text-xs font-semibold rounded-xl bg-jit-red hover:bg-jit-red-dark text-white transition-colors cursor-pointer flex items-center gap-1.5 shadow-xs"
          >
            <ClipboardCheck className="w-3.5 h-3.5" />
            <span>Remedial Tracker (&lt; 70%) →</span>
          </button>

          <button
            type="button"
            onClick={() => setIsMarksModalOpen(true)}
            className="text-jit-red font-semibold hover:underline flex items-center gap-1 cursor-pointer"
          >
            <PenTool className="w-3.5 h-3.5" />
            <span>Open Interactive Marks Recording Modal →</span>
          </button>
        </div>
      </div>

      {/* Marks Modal */}
      {isMarksModalOpen && (
        <RecordExamMarksModal
          initialSubjectId={selectedSubjectId || null}
          isOpen={isMarksModalOpen}
          assignments={subjects}
          onClose={() => setIsMarksModalOpen(false)}
          onMarksSubmitted={(msg) => {
            showToast(msg);
            if (selectedSubjectId) {
              fetchGradeSheet(selectedSubjectId);
            }
            fetchSubjects();
          }}
        />
      )}
    </div>
  );
};
