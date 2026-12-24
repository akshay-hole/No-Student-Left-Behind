import { usePublishedAssessments } from './usePublishedAssessments';
import React, { useState, useEffect } from 'react';
import { 
  ClipboardCheck, 
  Upload, 
  Search, 
  CheckCircle2, 
  AlertTriangle, 
  Clock, 
  PenTool, 
  FileText, 
  RefreshCw, 
  Check, 
  Download,
  AlertCircle
} from 'lucide-react';
import { apiService } from '../../services/api';
import apiClient from '../../services/apiClient';
import { UploadAssignmentModal } from './UploadAssignmentModal';
import { RecordExamMarksModal } from './RecordExamMarksModal';
import type { AssignedSubjectItem } from './TeachingAssignmentsCard';
import { notify } from '../ui/notify';

interface TrackerRow {
  studentProfileId: number;
  rollNumber: string;
  name: string;
  currentYearCode?: string;
  semester?: number;
  branch?: string;
  division: string;
  subjectId: number;
  subjectCode: string;
  subjectName: string;
  examType: string;
  maxMarks: number;
  obtainedMarks: number;
  percentage: number | null;
  attendance?: number | null;
  isEnrolled?: boolean;
  evaluationState?: string;
  assessmentComponentName?: string;
  remedialEligible?: boolean;
  scoredBelow70: boolean;
  taskId: number | null;
  assignmentId: number | null;
  assignmentTitle: string | null;
  assignmentStatus: 'NOT_ASSIGNED' | 'PENDING' | 'SUBMITTED_FOR_REVIEW' | 'COMPLETED_VERIFIED';
  isPhysicallyVerified: boolean;
  verifiedByFacultyName: string | null;
  verificationRemarks: string | null;
  dueDate: string | null;
  questions: string[];
}

export const FacultyExamTrackerView: React.FC = () => {
  const [subjects, setSubjects] = useState<AssignedSubjectItem[]>([]);
  const [selectedSubjectId, setSelectedSubjectId] = useState<number | null>(null);
  const { components, selected, examType: selectedExamType, setExamType: setSelectedExamType, emptyMessage } =
    usePublishedAssessments(selectedSubjectId);
  const revision = React.useRef(0);
  const [statusFilter, setStatusFilter] = useState<'ALL' | 'INCOMPLETE' | 'SUBMITTED' | 'VERIFIED' | 'BELOW_70'>('ALL');
  const [searchQuery, setSearchQuery] = useState('');
  
  const [rows, setRows] = useState<TrackerRow[]>([]);
  const [isLoading, setIsLoading] = useState(false);

  // Modals
  const [isUploadModalOpen, setIsUploadModalOpen] = useState(false);
  const [isMarksModalOpen, setIsMarksModalOpen] = useState(false);
  const [inspectQuestionsRow, setInspectQuestionsRow] = useState<TrackerRow | null>(null);

  // Physical Verification Modal
  const [verifyingRow, setVerifyingRow] = useState<TrackerRow | null>(null);
  const [verificationRemarks, setVerificationRemarks] = useState('Checked physically in assignment notebook. All 10 problem statements solved accurately.');
  const [isVerifyingSubmitting, setIsVerifyingSubmitting] = useState(false);

  const showToast = notify;

  const fetchSubjects = React.useCallback(async () => {
    try {
      const res = await apiClient.get<AssignedSubjectItem[]>('/faculty/my-subjects');
      const list = res.data;
      setSubjects(list);
      if (list.length) setSelectedSubjectId(current => current || list[0].subjectId);
    } catch (err) {
      console.warn('Could not load subjects for tracker:', err);
    }
  }, []);

  const fetchTrackerData = React.useCallback(async () => {
    const request = ++revision.current;
    setRows([]);
    if (!selectedSubjectId || !selectedExamType) {
      setIsLoading(false);
      return;
    }
    setIsLoading(true);
    try {
      const data = await apiService.getFacultyExamTracker(selectedSubjectId, selectedExamType, statusFilter);
      if (request === revision.current) setRows(data);
    } catch (err) {
      console.warn('Could not load exam tracker rows:', err);
    } finally {
      if (request === revision.current) setIsLoading(false);
    }
  }, [selectedSubjectId, selectedExamType, statusFilter]);

  useEffect(() => {
    fetchSubjects();
  }, [fetchSubjects]);

  useEffect(() => {
    void fetchTrackerData();
  }, [fetchTrackerData]);

  const currentSubject = subjects.find(s => s.subjectId === selectedSubjectId) || subjects[0] || {
    subjectId: 1,
    subjectCode: 'CS501',
    subjectName: 'Operating Systems',
    semesterNumber: 5,
    division: 'Div A'
  };

  const filteredRows = rows.filter(r => 
    !searchQuery ||
    r.name.toLowerCase().includes(searchQuery.toLowerCase()) ||
    r.rollNumber.toLowerCase().includes(searchQuery.toLowerCase())
  );

  // KPI Calculations
  const totalEvaluated = rows.filter(r => r.percentage != null).length;
  const scoredAbove70 = rows.filter(r => r.percentage != null && !r.scoredBelow70).length;
  const scoredBelow70Count = rows.filter(r => r.scoredBelow70).length;
  const incompleteCount = rows.filter(r => r.scoredBelow70 && !r.isPhysicallyVerified).length;
  const verifiedCount = rows.filter(r => r.isPhysicallyVerified).length;

  const handleOpenVerifyModal = (row: TrackerRow) => {
    setVerifyingRow(row);
    setVerificationRemarks(`Physically inspected student assignment notebook for ${row.name} (${row.rollNumber}). All 10 problem statements completed accurately.`);
  };

  const handleConfirmVerification = async () => {
    if (!verifyingRow) {
      showToast('No student selected for physical verification.');
      return;
    }

    setIsVerifyingSubmitting(true);
    try {
      const res = await apiService.verifyPhysicalAssignment(
        verifyingRow.taskId,
        verificationRemarks,
        {
          studentProfileId: verifyingRow.studentProfileId,
          subjectId: selectedSubjectId || undefined,
          examType: selectedExamType
        }
      );
      showToast(res.message || `Assignment physically checked and verified for ${verifyingRow.name}! +100 Points awarded.`);
      setVerifyingRow(null);
      fetchTrackerData();
    } catch (err: any) {
      showToast(err.response?.data?.message || err.message || 'Failed to verify assignment.');
    } finally {
      setIsVerifyingSubmitting(false);
    }
  };

  const handleExportCSV = () => {
    const csvHeader = 'Roll Number,Student Name,Division,Subject,Exam Type,Marks Obtained,Max Marks,Percentage,Below Benchmark,Assignment Status,Physically Verified,Verified By,Remarks\n';
    const csvContent = filteredRows.map(r => 
      `"${r.rollNumber}","${r.name}","${r.division}","${r.subjectCode} - ${r.subjectName}","${r.examType}",${r.obtainedMarks ?? ''},${r.maxMarks ?? ''},${r.percentage == null ? '' : r.percentage + '%'},${r.percentage == null ? '' : r.scoredBelow70 ? 'YES' : 'NO'},"${r.assignmentStatus}","${r.isPhysicallyVerified ? 'YES' : 'NO'}","${r.verifiedByFacultyName || 'N/A'}","${r.verificationRemarks || 'N/A'}"`
    ).join('\n');

    const blob = new Blob([csvHeader + csvContent], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.setAttribute('download', `${currentSubject.subjectCode}_${selectedExamType}_Remedial_Tracker.csv`);
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);

    showToast(`Exam Results & Remedial Tracker downloaded.`);
  };

  return (
    <div className="space-y-6 max-w-7xl mx-auto pb-10 font-sans animate-in fade-in">
      
      {/* Toast Notification */}

      {/* Header Strip */}
      <div className="flex flex-col md:flex-row md:items-center justify-between gap-4 bg-white p-5 rounded-2xl border border-[#E2E2DE] shadow-2xs">
        <div>
          <div className="inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-full bg-jit-red-light text-jit-red text-[11px] font-bold uppercase tracking-wider mb-1.5">
            Internal Examination Cell · Continuous Evaluation & Remedial Hub
          </div>
          <h1 className="text-xl md:text-2xl font-bold text-[#1E1F20] font-heading tracking-tight">
            Exam Results & Remedial Assignment Tracker
          </h1>
          <p className="text-xs text-[#737775] mt-1 max-w-2xl leading-relaxed">
            Track student exam results test-wise. Students scoring below the course benchmark are automatically assigned remedial assignments. Review physical notebook submissions and mark them verified in one click.
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2.5">
          <button
            type="button"
            onClick={() => setIsUploadModalOpen(true)}
            className="px-3.5 py-2 text-xs font-bold rounded-xl bg-jit-red text-white hover:bg-jit-red-dark shadow-xs transition-colors cursor-pointer flex items-center gap-1.5"
          >
            <Upload className="w-3.5 h-3.5" />
            <span>+ Upload Assignment</span>
          </button>

          <button
            type="button"
            onClick={() => setIsMarksModalOpen(true)}
            className="px-3.5 py-2 text-xs font-bold rounded-xl border border-[#E2E2DE] bg-white hover:bg-[#F7F7F4] text-[#1E1F20] transition-colors cursor-pointer flex items-center gap-1.5"
          >
            <PenTool className="w-3.5 h-3.5 text-[#737775]" />
            <span>Record / Edit Marks</span>
          </button>

          <button
            type="button"
            onClick={handleExportCSV}
            className="px-3 py-2 text-xs font-bold rounded-xl border border-[#E2E2DE] bg-white hover:bg-[#F7F7F4] text-[#454746] transition-colors cursor-pointer flex items-center gap-1"
          >
            <Download className="w-3.5 h-3.5" />
            <span>Export CSV</span>
          </button>
        </div>
      </div>

      {/* KPI Cards Strip */}
      <div className="grid grid-cols-2 sm:grid-cols-5 gap-3">
        <div className="bg-white p-3.5 rounded-xl border border-[#E2E2DE] shadow-2xs">
          <span className="text-[10px] font-bold text-[#737775] uppercase tracking-wider block">Total Evaluated</span>
          <div className="text-xl font-bold text-[#1E1F20] font-heading mt-0.5">{totalEvaluated}</div>
          <span className="text-[11px] text-[#737775]">Recorded results</span>
        </div>

        <div className="bg-white p-3.5 rounded-xl border border-[#E2E2DE] shadow-2xs">
          <span className="text-[10px] font-bold text-academic-green-dark uppercase tracking-wider block">Benchmark met</span>
          <div className="text-xl font-bold text-academic-green-dark font-heading mt-0.5">{scoredAbove70}</div>
          <span className="text-[11px] text-academic-green font-medium">No remedial required</span>
        </div>

        <div className="bg-white p-3.5 rounded-xl border border-jit-red/20 bg-jit-red-light/20 shadow-2xs">
          <span className="text-[10px] font-bold text-jit-red uppercase tracking-wider block">Scored below benchmark</span>
          <div className="text-xl font-bold text-jit-red font-heading mt-0.5">{scoredBelow70Count}</div>
          <span className="text-[11px] text-jit-red font-medium">Remedial Triggered</span>
        </div>

        <div className="bg-white p-3.5 rounded-xl border border-amber-200 bg-amber-50/40 shadow-2xs">
          <span className="text-[10px] font-bold text-amber-800 uppercase tracking-wider block">Incomplete Tasks</span>
          <div className="text-xl font-bold text-amber-700 font-heading mt-0.5">{incompleteCount}</div>
          <span className="text-[11px] text-amber-700 font-medium">Awaiting physical check</span>
        </div>

        <div className="bg-white p-3.5 rounded-xl border border-academic-green/20 bg-academic-green-light/20 shadow-2xs">
          <span className="text-[10px] font-bold text-academic-green-dark uppercase tracking-wider block">Physically Verified</span>
          <div className="text-xl font-bold text-academic-green-dark font-heading mt-0.5">{verifiedCount}</div>
          <span className="text-[11px] text-academic-green-dark font-medium">Completed & Verified</span>
        </div>
      </div>

      {/* Filter and Selection Controls */}
      <div className="bg-white p-4 rounded-xl border border-[#E2E2DE] shadow-2xs flex flex-wrap items-center justify-between gap-3 text-xs">
        <div className="flex flex-wrap items-center gap-3">
          
          {/* Subject Dropdown */}
          <div className="flex items-center gap-1.5">
            <span className="font-bold text-[#737775]">Subject:</span>
            <select
              value={selectedSubjectId || ''}
              onChange={(e) => setSelectedSubjectId(Number(e.target.value))}
              className="px-3 py-1.5 rounded-lg border border-[#E2E2DE] bg-white font-semibold text-[#1E1F20] focus:outline-none focus:border-jit-red text-xs"
            >
              {subjects.map(s => (
                <option key={s.subjectId} value={s.subjectId}>
                  {s.subjectCode} - {s.subjectName}{s.division ? ` (${s.division})` : ''}
                </option>
              ))}
            </select>
          </div>

          {/* Exam Type Dropdown */}
          <div className="flex items-center gap-1.5">
            <span className="font-bold text-[#737775]">Exam / Test:</span>
            <select
              value={selectedExamType}
              disabled={!components.length}
              onChange={(e) => setSelectedExamType(e.target.value)}
              className="px-3 py-1.5 rounded-lg border border-[#E2E2DE] bg-white font-semibold text-[#1E1F20] focus:outline-none focus:border-jit-red text-xs"
            >
              {!components.length && <option value="">{emptyMessage}</option>}
              {components.map(item => <option key={item.id} value={item.componentCode}>{item.displayName}</option>)}
            </select>
          </div>

          {/* Status Filter */}
          <div className="flex items-center gap-1.5">
            <span className="font-bold text-[#737775]">Status Filter:</span>
            <select
              value={statusFilter}
              onChange={(e) => setStatusFilter(e.target.value as any)}
              className="px-3 py-1.5 rounded-lg border border-[#E2E2DE] bg-[#FBFBFA] font-bold text-[#1E1F20] focus:outline-none focus:border-jit-red text-xs"
            >
              <option value="ALL">All Students</option>
              <option value="INCOMPLETE">⚠️ Only Incomplete (pending verification)</option>
              <option value="SUBMITTED">Submitted for Physical Check</option>
              <option value="VERIFIED">Physically Verified</option>
              <option value="BELOW_70">All Scored below benchmark</option>
            </select>
          </div>

        </div>

        {/* Search Bar & Refresh */}
        <div className="flex items-center gap-2 w-full md:w-auto">
          <div className="relative flex-1 md:w-56">
            <Search className="w-3.5 h-3.5 text-[#737775] absolute left-3 top-2.5" />
            <input
              type="text"
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              placeholder="Search by student or roll..."
              className="w-full pl-8 pr-3 py-1.5 rounded-lg border border-[#E2E2DE] text-xs focus:outline-none focus:border-jit-red bg-white font-medium"
            />
          </div>

          <button
            type="button"
            onClick={fetchTrackerData}
            title="Refresh Table"
            className="p-2 rounded-lg border border-[#E2E2DE] hover:bg-[#F0F0EC] text-[#454746] transition-colors cursor-pointer"
          >
            <RefreshCw className={`w-3.5 h-3.5 ${isLoading ? 'animate-spin text-jit-red' : ''}`} />
          </button>
        </div>
      </div>

      {/* Main Tracking Table */}
      <div className="bg-white rounded-2xl border border-[#E2E2DE] shadow-2xs overflow-hidden">
        
        <div className="p-4 border-b border-[#E2E2DE] bg-[#FBFBFA] flex flex-wrap items-center justify-between gap-3 text-xs">
          <div>
            <h2 className="font-bold text-[#1E1F20] font-heading text-sm">
              {currentSubject.subjectCode} - {currentSubject.subjectName} · {selected?.displayName ?? emptyMessage}
            </h2>
            <p className="text-[#737775] text-[11px] mt-0.5">
              Automated 10-question remedial assignment triggers for any student scoring below the course benchmark.
            </p>
          </div>
          <div className="text-[11px] font-semibold px-2.5 py-1 rounded-lg bg-[#F0F0EC] text-[#1E1F20] border border-[#E2E2DE]">
            Showing {filteredRows.length} of {rows.length} Students
          </div>
        </div>

        <div className="overflow-x-auto">
          <table className="w-full text-left text-xs">
            <thead className="bg-[#F7F7F4] border-b border-[#E2E2DE] text-[#454746]">
              <tr>
                <th className="p-3.5 font-bold">Student</th>
                <th className="p-3.5 font-bold text-center">Attendance</th>
                <th className="p-3.5 font-bold text-center">Exam Score</th>
                <th className="p-3.5 font-bold text-center">Score %</th>
                <th className="p-3.5 font-bold">Remedial Status</th>
                <th className="p-3.5 font-bold">Assigned Assignment (10 Questions)</th>
                <th className="p-3.5 font-bold text-center">Physical Verification</th>
                <th className="p-3.5 font-bold text-right">Faculty Action</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[#E2E2DE]">
              {isLoading ? (
                <tr>
                  <td colSpan={8} className="p-8 text-center text-xs text-[#737775]">
                    <div className="animate-spin w-5 h-5 border-2 border-jit-red border-t-transparent rounded-full mx-auto mb-2" />
                    Loading exam scores and remedial assignments...
                  </td>
                </tr>
              ) : filteredRows.length === 0 ? (
                <tr>
                  <td colSpan={8} className="p-8 text-center text-xs text-[#737775]">
                    {selectedExamType ? 'No students match the selected filter criteria.' : emptyMessage}
                  </td>
                </tr>
              ) : (
                filteredRows.map((r) => (
                  <tr key={r.studentProfileId} className={`hover:bg-[#FBFBFA] transition-colors ${r.scoredBelow70 && !r.isPhysicallyVerified ? 'bg-amber-50/20' : ''}`}>
                    
                    {/* Student Info */}
                    <td className="p-3.5">
                      <div className="font-bold text-[#1E1F20] text-xs">{r.name}</div>
                      <div className="text-[11px] text-[#737775] font-mono mt-0.5">Roll: {r.rollNumber}</div>
                      <div className="flex flex-wrap items-center gap-1.5 mt-1.5">
                        <span className="px-2 py-0.5 rounded text-[10px] font-bold bg-purple-100 text-purple-800 border border-purple-200">
                          Class: {r.currentYearCode ? `${r.currentYearCode} (Sem ${r.semester})` : 'Unassigned'}
                        </span>
                        <span className="px-2 py-0.5 rounded text-[10px] font-bold bg-blue-100 text-blue-800 border border-blue-200">
                          {r.division?.startsWith('Div') ? r.division : (r.division ? `Division ${r.division}` : '—')}
                        </span>
                        {r.branch && (
                          <span className="px-1.5 py-0.5 rounded text-[9px] font-semibold bg-gray-100 text-[#454746] border border-gray-200">
                            {r.branch}
                          </span>
                        )}
                      </div>
                    </td>

                    {/* Attendance */}
                    <td className="p-3.5 text-center text-xs font-semibold text-[#1E1F20]">
                      {r.attendance != null ? `${r.attendance.toFixed(1)}%` : '—'}
                    </td>

                    {/* Marks Obtained */}
                    <td className="p-3.5 text-center font-bold text-[#1E1F20]">
                      {r.isEnrolled === false ? <span className="px-2 py-0.5 rounded text-[10px] font-bold bg-gray-100 text-gray-600 border border-gray-200">NOT_ENROLLED</span> : r.obtainedMarks != null ? `${r.obtainedMarks} / ${r.maxMarks != null ? r.maxMarks : '—'}` : <span className="px-2 py-0.5 rounded text-[10px] font-bold bg-amber-50 text-amber-700 border border-amber-200">NOT_RECORDED</span>}
                    </td>

                    {/* Percentage and remediation */}
                    <td className="p-3.5 text-center">
                      <div className="flex flex-col items-center gap-1">
                        <span className={`font-bold text-xs ${r.percentage == null ? 'text-gray-500' : r.scoredBelow70 ? 'text-jit-red' : 'text-academic-green-dark'}`}>
                          {r.percentage != null ? `${r.percentage.toFixed(1)}%` : '--'}
                        </span>
                        {r.percentage == null ? null : r.scoredBelow70 ? (
                          <span className="px-1.5 py-0.5 rounded text-[10px] font-bold bg-jit-red-light text-jit-red border border-jit-red/20 inline-flex items-center gap-0.5">
                            <AlertTriangle className="w-2.5 h-2.5" />
                            <span>Remedial required</span>
                          </span>
                        ) : (
                          <span className="px-1.5 py-0.5 rounded text-[10px] font-bold bg-academic-green-light text-academic-green-dark border border-academic-green/20">
                            Benchmark met
                          </span>
                        )}
                      </div>
                    </td>

                    {/* Remedial Status */}
                    <td className="p-3.5">
                      {r.percentage == null ? '—' : !r.scoredBelow70 ? (
                        <span className="inline-flex items-center gap-1 text-[11px] font-medium text-[#737775]">
                          <Check className="w-3.5 h-3.5 text-academic-green" />
                          <span>Not Required</span>
                        </span>
                      ) : r.isPhysicallyVerified ? (
                        <span className="inline-flex items-center gap-1 px-2.5 py-1 rounded-full text-[10px] font-bold bg-academic-green-light text-academic-green-dark border border-academic-green/30">
                          <CheckCircle2 className="w-3 h-3 text-academic-green" />
                          <span>Physically Completed</span>
                        </span>
                      ) : r.assignmentStatus === 'SUBMITTED_FOR_REVIEW' ? (
                        <span className="inline-flex items-center gap-1 px-2.5 py-1 rounded-full text-[10px] font-bold bg-blue-50 text-blue-700 border border-blue-200">
                          <Clock className="w-3 h-3" />
                          <span>Handed In (Check Pending)</span>
                        </span>
                      ) : (
                        <span className="inline-flex items-center gap-1 px-2.5 py-1 rounded-full text-[10px] font-bold bg-amber-50 text-amber-800 border border-amber-300 animate-pulse">
                          <AlertCircle className="w-3 h-3 text-amber-600" />
                          <span>Incomplete (Pending Submission)</span>
                        </span>
                      )}
                    </td>

                    {/* Assigned Assignment */}
                    <td className="p-3.5">
                      {r.scoredBelow70 ? (
                        <div>
                          <div className="font-semibold text-[#1E1F20] text-xs truncate max-w-xs">
                            {r.assignmentTitle || `Remedial Set: ${r.subjectName}`}
                          </div>
                          <div className="flex items-center gap-2 mt-1">
                            <button
                              type="button"
                              onClick={() => setInspectQuestionsRow(r)}
                              className="text-[11px] text-jit-red font-semibold hover:underline inline-flex items-center gap-1 cursor-pointer"
                            >
                              <FileText className="w-3 h-3" />
                              <span>View 10 Questions</span>
                            </button>
                            <span className="text-[10px] text-[#737775]">· Due: {r.dueDate || '5 days'}</span>
                          </div>
                        </div>
                      ) : (
                        <span className="text-[11px] text-[#737775]">--</span>
                      )}
                    </td>

                    {/* Physical Verification Status */}
                    <td className="p-3.5 text-center">
                      {r.isPhysicallyVerified ? (
                        <div className="flex flex-col items-center">
                          <div className="inline-flex items-center gap-1 text-[11px] font-bold text-academic-green-dark">
                            <CheckCircle2 className="w-3.5 h-3.5 text-academic-green" />
                            <span>Checked & Verified</span>
                          </div>
                          {r.verifiedByFacultyName && (
                            <span className="text-[10px] text-[#737775]">{r.verifiedByFacultyName}</span>
                          )}
                        </div>
                      ) : r.scoredBelow70 ? (
                        <span className="text-[11px] font-medium text-amber-800">
                          Awaiting Inspection
                        </span>
                      ) : (
                        <span className="text-[11px] text-[#737775]">Exempt</span>
                      )}
                    </td>

                    {/* Faculty Action */}
                    <td className="p-3.5 text-right">
                      {r.scoredBelow70 && !r.isPhysicallyVerified ? (
                        <button
                          type="button"
                          onClick={() => handleOpenVerifyModal(r)}
                          className="px-3 py-1.5 text-xs font-bold rounded-xl bg-academic-green text-white hover:bg-academic-green-dark shadow-xs transition-all cursor-pointer inline-flex items-center gap-1.5"
                        >
                          <Check className="w-3.5 h-3.5" />
                          <span>Mark Completed</span>
                        </button>
                      ) : r.isPhysicallyVerified ? (
                        <span className="px-2.5 py-1 rounded-lg bg-[#F0F0EC] text-[11px] font-semibold text-[#737775] border border-[#E2E2DE]">
                          Verified ✓
                        </span>
                      ) : (
                        <span className="text-[11px] text-[#737775]">None</span>
                      )}
                    </td>

                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>

        {/* Footer info */}
        <div className="p-4 border-t border-[#E2E2DE] bg-[#FBFBFA] flex flex-wrap items-center justify-between text-xs text-[#737775] gap-2">
          <span className="flex items-center gap-1.5">
            <ClipboardCheck className="w-4 h-4 text-academic-green" />
            <span>Faculty verified completions automatically award 100 advisory points to the student ledger.</span>
          </span>
          <button
            type="button"
            onClick={fetchTrackerData}
            className="text-jit-red font-semibold hover:underline cursor-pointer"
          >
            ↻ Refresh Tracker
          </button>
        </div>

      </div>

      {/* Upload Assignment Modal */}
      {isUploadModalOpen && (
        <UploadAssignmentModal
          isOpen={isUploadModalOpen}
          onClose={() => setIsUploadModalOpen(false)}
          subjects={subjects}
          defaultSubjectId={selectedSubjectId}
          onSuccess={(msg) => {
            showToast(msg);
            fetchTrackerData();
          }}
        />
      )}

      {/* Record Marks Modal */}
      {isMarksModalOpen && (
        <RecordExamMarksModal
          isOpen={isMarksModalOpen}
          onClose={() => setIsMarksModalOpen(false)}
          assignments={subjects}
          initialSubjectId={selectedSubjectId}
          onMarksSubmitted={(summary) => {
            showToast(summary || 'Exam marks recorded successfully! Remedial assignments updated.');
            fetchTrackerData();
          }}
        />
      )}

      {/* 10 Questions Preview Modal */}
      {inspectQuestionsRow && (
        <div className="fixed inset-0 z-50 bg-black/60 backdrop-blur-xs flex items-center justify-center p-4 nslb-overlay animate-in fade-in duration-200">
          <div className="bg-white rounded-2xl max-w-2xl w-full max-h-[85vh] flex flex-col shadow-2xl border border-[#E2E2DE] animate-in fade-in zoom-in-95">
            
            <div className="p-4 border-b border-[#E2E2DE] bg-[#FBFBFA] flex items-center justify-between rounded-t-2xl">
              <div>
                <h3 className="font-bold text-sm text-[#1E1F20] font-heading">
                  {inspectQuestionsRow.assignmentTitle || 'Remedial Assignment 10 Questions'}
                </h3>
                <p className="text-xs text-[#737775]">
                  Student: {inspectQuestionsRow.name} ({inspectQuestionsRow.rollNumber}) · Score: {inspectQuestionsRow.percentage}% (below benchmark)
                </p>
              </div>
              <button
                type="button"
                onClick={() => setInspectQuestionsRow(null)}
                className="p-1.5 rounded-lg text-[#737775] hover:bg-[#F0F0EC] cursor-pointer"
              >
                ✕
              </button>
            </div>

            <div className="p-5 overflow-y-auto space-y-2.5 text-xs">
              <div className="p-3 rounded-xl bg-amber-50 border border-amber-200 text-amber-900 mb-3">
                <span className="font-bold">Instructions:</span> Student must solve each of the 10 questions below in their assignment notebook and submit physically to faculty for sign-off.
              </div>

              {inspectQuestionsRow.questions && inspectQuestionsRow.questions.length > 0 ? (
                inspectQuestionsRow.questions.map((q, idx) => (
                  <div key={idx} className="flex items-start gap-2.5 p-3 rounded-xl bg-[#FBFBFA] border border-[#E2E2DE]">
                    <span className="w-5 h-5 rounded-md bg-[#1E1F20] text-white font-bold flex items-center justify-center text-[10px] shrink-0 mt-0.5">
                      {idx + 1}
                    </span>
                    <span className="text-[#1E1F20] font-medium leading-relaxed">{q}</span>
                  </div>
                ))
              ) : (
                <div className="p-6 text-center text-[#737775]">
                  Standard 10 university syllabus core questions generated for this subject.
                </div>
              )}
            </div>

            <div className="p-4 border-t border-[#E2E2DE] flex justify-end">
              <button
                type="button"
                onClick={() => setInspectQuestionsRow(null)}
                className="px-4 py-2 text-xs font-bold rounded-xl bg-[#1E1F20] text-white hover:bg-black cursor-pointer"
              >
                Close
              </button>
            </div>

          </div>
        </div>
      )}

      {/* Physical Verification Confirm Modal */}
      {verifyingRow && (
        <div className="fixed inset-0 z-50 bg-black/60 backdrop-blur-xs flex items-center justify-center p-4 nslb-overlay animate-in fade-in duration-200">
          <div className="bg-white rounded-2xl max-w-lg w-full flex flex-col shadow-2xl border border-[#E2E2DE] animate-in fade-in zoom-in-95">
            
            <div className="p-4 border-b border-[#E2E2DE] bg-[#FBFBFA] flex items-center justify-between rounded-t-2xl">
              <div className="flex items-center gap-2">
                <div className="w-8 h-8 rounded-lg bg-academic-green-light text-academic-green-dark flex items-center justify-center font-bold">
                  <CheckCircle2 className="w-4 h-4 text-academic-green" />
                </div>
                <h3 className="font-bold text-sm text-[#1E1F20] font-heading">
                  Confirm Physical Assignment Verification
                </h3>
              </div>
              <button
                type="button"
                onClick={() => setVerifyingRow(null)}
                className="p-1.5 rounded-lg text-[#737775] hover:bg-[#F0F0EC] cursor-pointer"
              >
                ✕
              </button>
            </div>

            <div className="p-5 space-y-4 text-xs">
              <div className="p-3.5 rounded-xl bg-[#FBFBFA] border border-[#E2E2DE] space-y-1.5">
                <div className="flex justify-between">
                  <span className="text-[#737775]">Student:</span>
                  <span className="font-bold text-[#1E1F20]">{verifyingRow.name} ({verifyingRow.rollNumber})</span>
                </div>
                <div className="flex justify-between">
                  <span className="text-[#737775]">Class & Division:</span>
                  <span className="font-semibold text-purple-800">
                    Class: {verifyingRow.currentYearCode ? `${verifyingRow.currentYearCode} (Sem ${verifyingRow.semester})` : 'Unassigned'} · {verifyingRow.division ? (verifyingRow.division.startsWith('Div') ? verifyingRow.division : `Div ${verifyingRow.division}`) : '—'}{verifyingRow.branch ? ` (${verifyingRow.branch})` : ''}
                  </span>
                </div>
                <div className="flex justify-between">
                  <span className="text-[#737775]">Exam & Subject:</span>
                  <span className="font-bold text-[#1E1F20]">{verifyingRow.examType} · {verifyingRow.subjectCode}</span>
                </div>
                <div className="flex justify-between">
                  <span className="text-[#737775]">Exam Score:</span>
                  <span className="font-bold text-jit-red">{verifyingRow.percentage}% (below benchmark)</span>
                </div>
                <div className="flex justify-between">
                  <span className="text-[#737775]">Remedial Points Reward:</span>
                  <span className="font-bold text-academic-green-dark">+100 Advisory Points</span>
                </div>
              </div>

              <div>
                <label className="block text-xs font-bold text-[#1E1F20] mb-1.5">
                  Faculty Physical Inspection Remarks
                </label>
                <textarea
                  value={verificationRemarks}
                  onChange={(e) => setVerificationRemarks(e.target.value)}
                  rows={3}
                  className="w-full px-3 py-2 text-xs rounded-xl border border-[#E2E2DE] bg-white focus:outline-none focus:border-academic-green text-[#1E1F20]"
                />
                <span className="text-[10px] text-[#737775] mt-1 block">
                  Confirming will mark the assignment as COMPLETED, record your verification in the student academic transcript, and award 100 points.
                </span>
              </div>
            </div>

            <div className="p-4 border-t border-[#E2E2DE] flex items-center justify-end gap-2.5">
              <button
                type="button"
                onClick={() => setVerifyingRow(null)}
                disabled={isVerifyingSubmitting}
                className="px-4 py-2 text-xs font-bold rounded-xl border border-[#E2E2DE] hover:bg-[#F0F0EC] text-[#454746] cursor-pointer"
              >
                Cancel
              </button>
              
              <button
                type="button"
                onClick={handleConfirmVerification}
                disabled={isVerifyingSubmitting}
                className="px-4 py-2 text-xs font-bold rounded-xl bg-academic-green text-white hover:bg-academic-green-dark shadow-xs cursor-pointer flex items-center gap-1.5"
              >
                {isVerifyingSubmitting ? (
                  <>
                    <div className="animate-spin w-3.5 h-3.5 border-2 border-white border-t-transparent rounded-full" />
                    <span>Verifying...</span>
                  </>
                ) : (
                  <>
                    <Check className="w-3.5 h-3.5" />
                    <span>Confirm & Mark Completed</span>
                  </>
                )}
              </button>
            </div>

          </div>
        </div>
      )}

    </div>
  );
};
