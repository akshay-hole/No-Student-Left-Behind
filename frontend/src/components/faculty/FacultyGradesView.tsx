import React, { useState, useEffect } from 'react';
import { 
  ClipboardCheck,
  FileSpreadsheet, 
  Download, 
  Printer, 
  PenTool, 
  Search, 
  ChevronDown,
  Layers
} from 'lucide-react';
import { RecordExamMarksModal } from './RecordExamMarksModal';
import type { AssignedSubjectItem } from './TeachingAssignmentsCard';
import apiClient from '../../services/apiClient';
import { notify } from '../ui/notify';
import { AnimatedNumber } from '../ui/AnimatedNumber';

interface GradeRow {
  studentId: number;
  rollNumber: string;
  name: string;
  division: string;
  components: Array<{componentCode: string; displayName: string; obtainedMarks: number | null; maxMarks: number; status: string}>;
  standing: string;
  totalScore: number | null;
  maxTotal: number | null;
  percent: number | null;
  grade: string;
  isAtRisk: boolean;
  weakTopicAlert?: string | null;
}

export const FacultyGradesView = ({ departmentMode = false }: { departmentMode?: boolean }) => {
  const [subjects, setSubjects] = useState<AssignedSubjectItem[]>([]);
  const [selectedSubjectId, setSelectedSubjectId] = useState<number | null>(null);
  const [gradeRows, setGradeRows] = useState<GradeRow[]>([]);
  const [classAverage, setClassAverage] = useState<number | null>(null);
  const [atRiskCount, setAtRiskCount] = useState<number | null>(null);
  const [isLoadingGrades, setIsLoadingGrades] = useState<boolean>(false);
  const [isMarksModalOpen, setIsMarksModalOpen] = useState(false);
  const [searchQuery, setSearchQuery] = useState('');

  const showToast = notify;

  const latestRequest = React.useRef(0);
  const fetchGradeSheet = async (subjectId: number) => {
    const request = ++latestRequest.current;
    setGradeRows([]);
    setClassAverage(null);
    setAtRiskCount(null);
    setIsLoadingGrades(true);
    try {
      const res = await apiClient.get<any>(`/faculty/grade-sheet/${subjectId}`);
      if (request !== latestRequest.current) return;
      const data = res.data;
      // Always replace the previous course's figures, even when this course has no marks yet.
      const mapped: GradeRow[] = (data.rows ?? []).map((r: any) => ({
            studentId: r.studentProfileId,
            rollNumber: r.rollNumber,
            name: r.name,
            division: r.division || '—',
            components: r.components ?? [],
            standing: r.standing ?? 'Pending Evaluation',
            totalScore: r.totalScore ?? null,
            maxTotal: r.maxTotal ?? null,
            percent: r.percentage ?? null,
            grade: r.grade ?? 'PENDING',
            isAtRisk: !!r.isAtRisk,
            weakTopicAlert: r.weakTopicAlert
          }));
      setGradeRows(mapped);
      setClassAverage(mapped.length > 0 ? data.classAverage ?? null : null);
      setAtRiskCount(mapped.length > 0 ? data.atRiskCount ?? null : null);
    } catch (err) {
      if (request !== latestRequest.current) return;
      console.warn('Could not load live grade sheet:', err);
      setGradeRows([]);
      setClassAverage(null);
      setAtRiskCount(null);
    }
    setIsLoadingGrades(false);
  };

  const [subjectError, setSubjectError] = useState('');
  useEffect(() => {
    const controller = new AbortController();
    const load = async () => {
      try {
        const res = await apiClient.get<AssignedSubjectItem[]>(departmentMode ? '/faculty/department-mark-subjects' : '/faculty/my-subjects', { signal: controller.signal });
        if (controller.signal.aborted) return;
        const grouped = new Map<number, AssignedSubjectItem>();
        for (const item of res.data) {
          const current = grouped.get(item.subjectId);
          if (!current) grouped.set(item.subjectId, { ...item });
          else if (!current.division.split(', ').includes(item.division)) current.division += ', ' + item.division;
        }
        const list = [...grouped.values()];
        setSubjects(list);
        if (list.length > 0) {
          setSelectedSubjectId(list[0].subjectId);
          fetchGradeSheet(list[0].subjectId);
        }
      } catch {
        if (!controller.signal.aborted) setSubjectError('Could not load courses. Refresh to try again.');
      }
    };
    void load();
    return () => controller.abort();
  }, [departmentMode]);


  const currentSubject = subjects.find(s => s.subjectId === selectedSubjectId) || subjects[0] || {
    subjectId: 0,
    subjectCode: '—',
    subjectName: 'No subject selected',
    semesterCode: '',
    semesterNumber: 0,
    yearCode: '',
    division: '',
    syllabusUnitsCount: 0
  };

  const filteredRows = gradeRows.filter(r => 
    !searchQuery || 
    r.name.toLowerCase().includes(searchQuery.toLowerCase()) ||
    r.rollNumber.toLowerCase().includes(searchQuery.toLowerCase())
  );

  const columns = gradeRows[0]?.components ?? [];
  const cell = (item: GradeRow['components'][number]) =>
    item.status === 'RECORDED' ? item.obtainedMarks + ' / ' + item.maxMarks : item.status;

  const handleExportCSV = () => {
    const csvLine = (values: unknown[]) => values.map(value =>
      '"' + String(value ?? '').replaceAll('"', '""') + '"').join(',');
    const csvHeader = csvLine(['Roll Number', 'Student Name', 'Division', ...columns.map(c => c.displayName),
      'Total', 'Maximum', 'Percentage', 'Grade', 'Standing']) + '\n';
    const csvContent = filteredRows.map(r => csvLine([r.rollNumber, r.name, r.division,
      ...r.components.map(cell), r.totalScore, r.maxTotal, r.percent, r.grade, r.standing])).join('\n');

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
      {subjectError && <p role="alert" className="text-sm text-jit-red">{subjectError}</p>}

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
              {departmentMode ? 'Department Marks' : 'Official Course Grade Sheet & Assessment Ledger'}
            </h1>
            <p className="text-xs text-[#737775] mt-1 max-w-2xl">
              Grades are calculated from the active assessments published for this subject.
            </p>
          </div>
        </div>

        <div className="flex flex-wrap items-center gap-2.5">
          {!departmentMode && <button
            type="button"
            onClick={() => {
              window.history.pushState({ tab: 'faculty-assignments' }, '', '/faculty/assignments');
              window.dispatchEvent(new PopStateEvent('popstate', { state: { tab: 'faculty-assignments' } }));
            }}
            className="px-4 py-2 text-xs font-semibold rounded-xl bg-jit-red hover:bg-jit-red-dark text-white transition-colors cursor-pointer flex items-center gap-1.5 shadow-xs"
          >
            <ClipboardCheck className="w-3.5 h-3.5" />
            <span>Remedial Tracker →</span>
          </button>}

          <button
            type="button"
            disabled={!selectedSubjectId}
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
              {departmentMode ? 'Department subject' : 'Allocated course'}
            </span>
            <div className="relative mt-1.5">
              <select
                value={selectedSubjectId || ''}
                disabled={subjects.length === 0}
                onChange={(e) => {
                  const id = Number(e.target.value);
                  setSelectedSubjectId(id);
                  void fetchGradeSheet(id);
                }}
                className="w-full appearance-none bg-[#F7F7F4] border border-[#E2E2DE] rounded-xl pl-3 pr-8 py-2 text-xs font-bold text-[#1E1F20] focus:outline-none focus:ring-1 focus:ring-jit-red cursor-pointer"
              >
                {subjects.length > 0 ? (
                  subjects.map((s) => (
                    <option key={s.subjectId} value={s.subjectId}>
                      {s.subjectCode}: {s.subjectName} ({s.yearCode} - Sem {s.semesterNumber} · {s.division})
                    </option>
                  ))
                ) : (
                  <option value="">{departmentMode ? 'No published department subjects' : 'No allocated courses yet'}</option>
                )}
              </select>
              <ChevronDown className="w-4 h-4 text-[#737775] absolute right-3 top-1/2 -translate-y-1/2 pointer-events-none" />
            </div>
          </div>
          <div className="text-[11px] text-[#737775] mt-2 flex items-center gap-2">
            <Layers className="w-3.5 h-3.5 text-jit-red" />
            <span>Only courses allocated to you are listed.</span>
          </div>
        </div>

        <div className="bg-white rounded-xl p-4 border border-[#E2E2DE] shadow-2xs flex flex-col justify-between">
          <span className="text-[11px] font-bold text-[#737775] uppercase tracking-wider">
            Class Average CIE
          </span>
          <div className="text-2xl font-bold text-academic-green-dark font-heading mt-1">
            {classAverage != null ? <AnimatedNumber value={classAverage} suffix="%" /> : '—'}
          </div>
          <span className="text-[11px] text-[#737775]">{gradeRows.filter(row => row.percent != null).length} of {gradeRows.length} students evaluated</span>
        </div>

        <div className="bg-white rounded-xl p-4 border border-[#E2E2DE] shadow-2xs flex flex-col justify-between">
          <span className="text-[11px] font-bold text-[#737775] uppercase tracking-wider">
            Internal Backlog Risk
          </span>
          <div className="text-2xl font-bold text-jit-red font-heading mt-1">
            {atRiskCount != null ? (
              <>
                <AnimatedNumber value={atRiskCount} /> {atRiskCount === 1 ? 'Student' : 'Students'}
              </>
            ) : '—'}
          </div>
          <span className="text-[11px] text-jit-red font-semibold">Failed or absent</span>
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
                {columns.map(c => <th key={c.componentCode} className="p-3.5 font-bold text-center">{c.displayName}</th>)}
                <th className="p-3.5 font-bold text-center">Total</th>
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
                  {row.components.map(c => <td key={c.componentCode} className="p-3.5 text-center font-bold">{cell(c)}</td>)}
                  <td className="p-3.5 text-center font-bold">
                    {row.totalScore == null ? '—' : row.totalScore + ' / ' + row.maxTotal}
                  </td>
                  <td className="p-3.5 text-center font-bold">
                    <span className={row.isAtRisk ? 'text-jit-red' : 'text-academic-green-dark'}>
                      {row.percent == null ? '—' : row.percent + '%'}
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
                      {row.standing}
                    </span>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>

        <div className="p-4 border-t border-[#E2E2DE] bg-[#FBFBFA] flex flex-wrap items-center justify-between text-xs text-[#737775] gap-2">
          <span>Official JIT Examination Cell Ledger Format · Subject to final University moderation</span>
          {!departmentMode && <button
            type="button"
            onClick={() => {
              window.history.pushState({ tab: 'faculty-assignments' }, '', '/faculty/assignments');
              window.dispatchEvent(new PopStateEvent('popstate', { state: { tab: 'faculty-assignments' } }));
            }}
            className="px-4 py-2 text-xs font-semibold rounded-xl bg-jit-red hover:bg-jit-red-dark text-white transition-colors cursor-pointer flex items-center gap-1.5 shadow-xs"
          >
            <ClipboardCheck className="w-3.5 h-3.5" />
            <span>Remedial Tracker →</span>
          </button>}

          <button
            type="button"
            disabled={!selectedSubjectId}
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
          }}
        />
      )}
    </div>
  );
};
