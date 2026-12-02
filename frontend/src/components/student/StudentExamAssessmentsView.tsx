import React, { useState, useEffect } from 'react';
import { 
  FileSpreadsheet, 
  CheckCircle2, 
  AlertTriangle, 
  Clock, 
  FileText, 
  Check, 
  RefreshCw,
  UserCheck,
  Calendar,
  AlertCircle
} from 'lucide-react';
import { apiService } from '../../services/api';

interface StudentExamItem {
  subjectId: number;
  subjectCode: string;
  subjectName: string;
  instructorName: string;
  examType: string;
  examDisplayName: string;
  maxMarks: number;
  obtainedMarks: number;
  percentage: number;
  scoredBelow70: boolean;
  remedialAssigned: boolean;
  taskId: number | null;
  assignmentId: number | null;
  assignmentTitle: string | null;
  assignmentDescription: string | null;
  questions: string[];
  pointsReward: number;
  status: 'NONE' | 'PENDING' | 'SUBMITTED_FOR_REVIEW' | 'COMPLETED_VERIFIED';
  isPhysicallyVerified: boolean;
  verifiedByFacultyName: string | null;
  verificationRemarks: string | null;
  dueDate: string | null;
}

export const StudentExamAssessmentsView: React.FC = () => {
  const [assessments, setAssessments] = useState<StudentExamItem[]>([]);
  const [selectedExamFilter, setSelectedExamFilter] = useState<string>('ALL');
  const [isLoading, setIsLoading] = useState<boolean>(true);
  const [toastMessage, setToastMessage] = useState<string | null>(null);

  // Modal to inspect 10 questions
  const [inspectItem, setInspectItem] = useState<StudentExamItem | null>(null);
  
  // Hand-in physical submission modal
  const [handInItem, setHandInItem] = useState<StudentExamItem | null>(null);
  const [submissionNotes, setSubmissionNotes] = useState('Submitted handwritten assignment notebook to faculty during lab session.');
  const [isSubmittingHandIn, setIsSubmittingHandIn] = useState(false);

  const showToast = (msg: string) => {
    setToastMessage(msg);
    setTimeout(() => setToastMessage(null), 4000);
  };

  const fetchAssessments = async () => {
    setIsLoading(true);
    try {
      const data = await apiService.getStudentExamAssessments();
      setAssessments(data);
    } catch (err) {
      console.warn('Could not load student exam assessments:', err);
    } finally {
      setIsLoading(false);
    }
  };

  useEffect(() => {
    fetchAssessments();
  }, []);

  const handleConfirmHandIn = async () => {
    if (!handInItem || !handInItem.taskId) return;
    setIsSubmittingHandIn(true);
    try {
      const res = await apiService.submitPhysicalAssignmentByStudent(handInItem.taskId, submissionNotes);
      showToast(res.message || 'Marked as handed in! Awaiting physical verification by course faculty.');
      setHandInItem(null);
      fetchAssessments();
    } catch (err: any) {
      showToast(err.response?.data?.message || err.message || 'Failed to submit assignment.');
    } finally {
      setIsSubmittingHandIn(false);
    }
  };

  const filteredItems = assessments.filter(item => {
    if (selectedExamFilter === 'ALL') return true;
    if (selectedExamFilter === 'BELOW_70') return item.scoredBelow70;
    return item.examType === selectedExamFilter;
  });

  // KPI Calculations
  const recordedExams = assessments.filter(a => a.percentage != null);
  const totalExams = assessments.length;
  const clearedCount = recordedExams.filter(a => !a.scoredBelow70).length;
  const remedialNeededCount = assessments.filter(a => a.scoredBelow70).length;
  const completedRemedials = assessments.filter(a => a.isPhysicallyVerified).length;

  return (
    <div className="space-y-6 max-w-7xl mx-auto pb-10 font-sans animate-in fade-in">
      
      {/* Toast Notification */}
      {toastMessage && (
        <div className="fixed top-5 right-5 z-50 px-4 py-3 rounded-xl bg-[#1E1F20] text-white text-xs font-semibold shadow-xl border border-white/10 flex items-center gap-2 animate-in slide-in-from-top-2">
          <CheckCircle2 className="w-4 h-4 text-academic-green shrink-0" />
          <span>{toastMessage}</span>
        </div>
      )}

      {/* Header Banner */}
      <div className="bg-white p-5 rounded-2xl border border-[#E2E2DE] shadow-2xs flex flex-col md:flex-row md:items-center justify-between gap-4">
        <div>
          <div className="inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-full bg-jit-red-light text-jit-red text-[11px] font-bold uppercase tracking-wider mb-1.5">
            Internal Examination Cell · Student Continuous Assessment Ledger
          </div>
          <h1 className="text-xl md:text-2xl font-bold text-[#1E1F20] font-heading tracking-tight">
            My Exam Performance & Remedial Assignments
          </h1>
          <p className="text-xs text-[#737775] mt-1 max-w-2xl leading-relaxed">
            Review test and exam results exam-wise. If your score is <strong>below 70%</strong>, the 10-question remedial assignment uploaded by faculty is automatically assigned. Submit your physical notebook to faculty for verification.
          </p>
        </div>

        <button
          type="button"
          onClick={fetchAssessments}
          className="px-3.5 py-2 text-xs font-bold rounded-xl border border-[#E2E2DE] bg-white hover:bg-[#F7F7F4] text-[#1E1F20] transition-colors cursor-pointer flex items-center gap-1.5 shrink-0 self-start md:self-auto"
        >
          <RefreshCw className={`w-3.5 h-3.5 ${isLoading ? 'animate-spin text-jit-red' : ''}`} />
          <span>Refresh Scores</span>
        </button>
      </div>

      {/* KPI Stats Strip */}
      <div className="grid grid-cols-2 sm:grid-cols-4 gap-3">
        <div className="bg-white p-3.5 rounded-xl border border-[#E2E2DE] shadow-2xs">
          <span className="text-[10px] font-bold text-[#737775] uppercase tracking-wider block">Total Recorded Exams</span>
          <div className="text-xl font-bold text-[#1E1F20] font-heading mt-0.5">{totalExams}</div>
          <span className="text-[11px] text-[#737775]">Continuous internal evaluations</span>
        </div>

        <div className="bg-white p-3.5 rounded-xl border border-[#E2E2DE] shadow-2xs">
          <span className="text-[10px] font-bold text-academic-green-dark uppercase tracking-wider block">Exams &ge; 70% (Competency Met)</span>
          <div className="text-xl font-bold text-academic-green-dark font-heading mt-0.5">{clearedCount}</div>
          <span className="text-[11px] text-academic-green font-medium">No remediation required</span>
        </div>

        <div className="bg-white p-3.5 rounded-xl border border-jit-red/20 bg-jit-red-light/20 shadow-2xs">
          <span className="text-[10px] font-bold text-jit-red uppercase tracking-wider block">Exams &lt; 70% (Remedial Assigned)</span>
          <div className="text-xl font-bold text-jit-red font-heading mt-0.5">{remedialNeededCount}</div>
          <span className="text-[11px] text-jit-red font-medium">10-Question assignments</span>
        </div>

        <div className="bg-white p-3.5 rounded-xl border border-academic-green/20 bg-academic-green-light/20 shadow-2xs">
          <span className="text-[10px] font-bold text-academic-green-dark uppercase tracking-wider block">Physically Checked by Faculty</span>
          <div className="text-xl font-bold text-academic-green-dark font-heading mt-0.5">{completedRemedials}</div>
          <span className="text-[11px] text-academic-green-dark font-medium">Completed & Verified (+100 Pts)</span>
        </div>
      </div>

      {/* Filter Tabs */}
      <div className="flex flex-wrap items-center gap-2 border-b border-[#E2E2DE] pb-2 text-xs">
        <button
          type="button"
          onClick={() => setSelectedExamFilter('ALL')}
          className={`px-3.5 py-1.5 rounded-xl font-bold transition-all cursor-pointer ${
            selectedExamFilter === 'ALL'
              ? 'bg-[#1E1F20] text-white shadow-xs'
              : 'bg-white hover:bg-[#F0F0EC] text-[#454746] border border-[#E2E2DE]'
          }`}
        >
          All Examinations ({assessments.length})
        </button>

        <button
          type="button"
          onClick={() => setSelectedExamFilter('BELOW_70')}
          className={`px-3.5 py-1.5 rounded-xl font-bold transition-all cursor-pointer flex items-center gap-1.5 ${
            selectedExamFilter === 'BELOW_70'
              ? 'bg-jit-red text-white shadow-xs'
              : 'bg-white hover:bg-jit-red-light text-jit-red border border-jit-red/30'
          }`}
        >
          <AlertTriangle className="w-3.5 h-3.5" />
          <span>Require Remedial (&lt; 70%) ({remedialNeededCount})</span>
        </button>

        <button
          type="button"
          onClick={() => setSelectedExamFilter('UNIT_TEST_1')}
          className={`px-3.5 py-1.5 rounded-xl font-bold transition-all cursor-pointer ${
            selectedExamFilter === 'UNIT_TEST_1'
              ? 'bg-[#1E1F20] text-white shadow-xs'
              : 'bg-white hover:bg-[#F0F0EC] text-[#454746] border border-[#E2E2DE]'
          }`}
        >
          Unit Test 1 (UT1)
        </button>

        <button
          type="button"
          onClick={() => setSelectedExamFilter('IN_SEM')}
          className={`px-3.5 py-1.5 rounded-xl font-bold transition-all cursor-pointer ${
            selectedExamFilter === 'IN_SEM'
              ? 'bg-[#1E1F20] text-white shadow-xs'
              : 'bg-white hover:bg-[#F0F0EC] text-[#454746] border border-[#E2E2DE]'
          }`}
        >
          In-Sem Exam
        </button>

        <button
          type="button"
          onClick={() => setSelectedExamFilter('UNIT_TEST_2')}
          className={`px-3.5 py-1.5 rounded-xl font-bold transition-all cursor-pointer ${
            selectedExamFilter === 'UNIT_TEST_2'
              ? 'bg-[#1E1F20] text-white shadow-xs'
              : 'bg-white hover:bg-[#F0F0EC] text-[#454746] border border-[#E2E2DE]'
          }`}
        >
          Unit Test 2 (UT2)
        </button>

        <button
          type="button"
          onClick={() => setSelectedExamFilter('PRELIM')}
          className={`px-3.5 py-1.5 rounded-xl font-bold transition-all cursor-pointer ${
            selectedExamFilter === 'PRELIM'
              ? 'bg-[#1E1F20] text-white shadow-xs'
              : 'bg-white hover:bg-[#F0F0EC] text-[#454746] border border-[#E2E2DE]'
          }`}
        >
          Prelim Exam
        </button>
      </div>

      {/* Grid of Exam Assessment Cards */}
      {isLoading ? (
        <div className="bg-white rounded-2xl p-12 text-center border border-[#E2E2DE] shadow-2xs">
          <div className="animate-spin w-6 h-6 border-2 border-jit-red border-t-transparent rounded-full mx-auto mb-2" />
          <p className="text-xs text-[#737775]">Loading your continuous evaluation records...</p>
        </div>
      ) : filteredItems.length === 0 ? (
        <div className="bg-white rounded-2xl p-12 text-center border border-[#E2E2DE] shadow-2xs">
          <FileSpreadsheet className="w-8 h-8 text-[#737775] mx-auto mb-2 opacity-50" />
          <p className="text-xs text-[#737775]">No exam records found matching the selected filter.</p>
        </div>
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          {filteredItems.map((item, idx) => (
            <div 
              key={idx} 
              className={`bg-white rounded-2xl p-5 border shadow-2xs transition-all flex flex-col justify-between ${
                item.scoredBelow70 
                  ? 'border-jit-red/30 ring-1 ring-jit-red/10 hover:shadow-md' 
                  : 'border-[#E2E2DE] hover:border-[#1E1F20]/20'
              }`}
            >
              <div>
                
                {/* Card Header */}
                <div className="flex items-start justify-between gap-2 mb-3">
                  <div>
                    <div className="flex items-center gap-2">
                      <span className="font-mono text-xs font-bold text-[#1E1F20]">{item.subjectCode}</span>
                      <span className="text-[11px] font-medium text-[#737775]">· {item.examDisplayName}</span>
                    </div>
                    <h3 className="font-bold text-sm text-[#1E1F20] font-heading mt-0.5">
                      {item.subjectName}
                    </h3>
                  </div>

                  {(item as any).evaluationState === 'ABSENT' ? (
                    <span className="px-2.5 py-1 rounded-full text-[10px] font-bold bg-amber-50 text-amber-700 border border-amber-200 inline-flex items-center gap-1 shrink-0">
                      <Clock className="w-3 h-3 text-amber-700" />
                      <span>Absent</span>
                    </span>
                  ) : (item as any).evaluationState === 'EXEMPT' ? (
                    <span className="px-2.5 py-1 rounded-full text-[10px] font-bold bg-blue-50 text-blue-700 border border-blue-200 inline-flex items-center gap-1 shrink-0">
                      <CheckCircle2 className="w-3 h-3 text-blue-700" />
                      <span>Exempt</span>
                    </span>
                  ) : item.percentage == null ? (
                    <span className="px-2.5 py-1 rounded-full text-[10px] font-bold bg-[#F0F0EC] text-[#737775] border border-[#E2E2DE] inline-flex items-center gap-1 shrink-0">
                      <Clock className="w-3 h-3 text-[#737775]" />
                      <span>Pending Evaluation</span>
                    </span>
                  ) : item.scoredBelow70 ? (
                    <span className="px-2.5 py-1 rounded-full text-[10px] font-bold bg-jit-red-light text-jit-red border border-jit-red/20 inline-flex items-center gap-1 shrink-0">
                      <AlertTriangle className="w-3 h-3" />
                      <span>&lt; 70% Remedial</span>
                    </span>
                  ) : (
                    <span className="px-2.5 py-1 rounded-full text-[10px] font-bold bg-academic-green-light text-academic-green-dark border border-academic-green/20 inline-flex items-center gap-1 shrink-0">
                      <CheckCircle2 className="w-3 h-3 text-academic-green" />
                      <span>Competency Met</span>
                    </span>
                  )}
                </div>

                {/* Score and Percentage Progress Bar */}
                <div className="p-3.5 rounded-xl bg-[#FBFBFA] border border-[#E2E2DE] mb-4 space-y-2">
                  <div className="flex items-center justify-between text-xs">
                    <span className="text-[#737775] font-medium">Marks Obtained:</span>
                    <span className="font-bold text-[#1E1F20]">
                      {item.obtainedMarks != null ? `${item.obtainedMarks} / ${item.maxMarks != null ? item.maxMarks : '—'}` : <span className="text-amber-700 bg-amber-50 px-2 py-0.5 rounded text-[10px] font-bold border border-amber-200">NOT_RECORDED</span>}
                    </span>
                  </div>

                  <div className="flex items-center justify-between text-xs">
                    <span className="text-[#737775] font-medium">Percentage:</span>
                    <span className={`font-bold ${item.percentage == null ? 'text-[#737775]' : item.scoredBelow70 ? 'text-jit-red' : 'text-academic-green-dark'}`}>
                      {item.percentage != null ? `${item.percentage.toFixed(1)}%` : 'Pending Evaluation'}
                    </span>
                  </div>

                  {/* Progress bar */}
                  <div className="w-full bg-[#E2E2DE] rounded-full h-2 overflow-hidden">
                    <div 
                      className={`h-2 rounded-full transition-all duration-500 ${
                        item.percentage == null ? 'bg-transparent' : item.scoredBelow70 ? 'bg-jit-red' : 'bg-academic-green'
                      }`}
                      style={{ width: `${item.percentage != null ? Math.min(100, Math.max(0, item.percentage)) : 0}%` }}
                    />
                  </div>

                  <div className="flex items-center justify-between text-[11px] text-[#737775] pt-1 border-t border-[#E2E2DE]/50">
                    <span className="flex items-center gap-1">
                      <UserCheck className="w-3 h-3" />
                      <span>Faculty: {item.instructorName}</span>
                    </span>
                    <span>Passing: 50% · Benchmark: 70%</span>
                  </div>
                </div>

                {/* Remedial Assignment Details (if < 70%) */}
                {item.scoredBelow70 && (
                  <div className="p-3.5 rounded-xl border border-amber-200 bg-amber-50/50 mb-3 space-y-2">
                    <div className="flex items-start justify-between gap-2">
                      <div className="flex items-center gap-1.5 text-xs font-bold text-amber-900">
                        <FileText className="w-3.5 h-3.5 text-amber-700" />
                        <span>{item.assignmentTitle || 'Remedial 10-Question Assignment'}</span>
                      </div>
                      <span className="text-[10px] font-bold px-2 py-0.5 rounded bg-amber-100 text-amber-800 border border-amber-300 shrink-0">
                        +100 Points
                      </span>
                    </div>

                    <p className="text-[11px] text-[#454746] leading-relaxed">
                      {item.assignmentDescription || 'Solve all 10 problem statements in your notebook and submit physically to course faculty.'}
                    </p>

                    <div className="flex flex-wrap items-center justify-between gap-2 pt-2 border-t border-amber-200/60 text-[11px]">
                      <span className="text-[#737775] flex items-center gap-1">
                        <Calendar className="w-3 h-3" />
                        <span>Due: {item.dueDate || 'Within 5 days'}</span>
                      </span>

                      <button
                        type="button"
                        onClick={() => setInspectItem(item)}
                        className="font-bold text-jit-red hover:underline inline-flex items-center gap-1 cursor-pointer"
                      >
                        <FileText className="w-3 h-3" />
                        <span>View 10 Questions →</span>
                      </button>
                    </div>
                  </div>
                )}

              </div>

              {/* Status & Action Footer */}
              <div className="pt-3 border-t border-[#E2E2DE] flex items-center justify-between gap-2">
                
                {item.percentage == null ? (
                  <span className="text-[11px] text-[#737775] font-medium flex items-center gap-1">
                    <Clock className="w-3.5 h-3.5 text-[#737775]" />
                    <span>Continuous internal assessment scheduled or pending entry.</span>
                  </span>
                ) : !item.scoredBelow70 ? (
                  <span className="text-[11px] text-academic-green-dark font-medium flex items-center gap-1">
                    <CheckCircle2 className="w-3.5 h-3.5 text-academic-green" />
                    <span>No assignment required. Keep up the great work!</span>
                  </span>
                ) : item.isPhysicallyVerified ? (
                  <div className="flex items-center justify-between w-full">
                    <span className="inline-flex items-center gap-1 text-xs font-bold text-academic-green-dark bg-academic-green-light px-2.5 py-1 rounded-full border border-academic-green/30">
                      <CheckCircle2 className="w-3.5 h-3.5 text-academic-green" />
                      <span>Physically Verified by Faculty (+100 Pts Earned)</span>
                    </span>
                    <button
                      type="button"
                      onClick={() => setInspectItem(item)}
                      className="text-xs text-[#737775] hover:text-[#1E1F20] font-medium underline cursor-pointer"
                    >
                      View Details
                    </button>
                  </div>
                ) : item.status === 'SUBMITTED_FOR_REVIEW' ? (
                  <div className="flex items-center justify-between w-full">
                    <span className="inline-flex items-center gap-1 text-[11px] font-bold text-blue-700 bg-blue-50 px-2.5 py-1 rounded-full border border-blue-200">
                      <Clock className="w-3.5 h-3.5" />
                      <span>Handed In Physically (Awaiting Faculty Check)</span>
                    </span>
                    <span className="text-[10px] text-[#737775]">Pending Sign-Off</span>
                  </div>
                ) : (
                  <div className="flex items-center justify-between w-full">
                    <span className="inline-flex items-center gap-1 text-[11px] font-bold text-amber-800 bg-amber-50 px-2 py-0.5 rounded border border-amber-300">
                      <AlertCircle className="w-3 h-3 text-amber-700" />
                      <span>Pending Physical Submission</span>
                    </span>

                    <button
                      type="button"
                      onClick={() => setHandInItem(item)}
                      className="px-3 py-1.5 text-xs font-bold rounded-xl bg-jit-red text-white hover:bg-jit-red-dark shadow-2xs transition-colors cursor-pointer flex items-center gap-1"
                    >
                      <Check className="w-3.5 h-3.5" />
                      <span>I Have Handed This In</span>
                    </button>
                  </div>
                )}

              </div>

            </div>
          ))}
        </div>
      )}

      {/* 10 Questions Modal */}
      {inspectItem && (
        <div className="fixed inset-0 z-50 bg-black/60 backdrop-blur-xs flex items-center justify-center p-4">
          <div className="bg-white rounded-2xl max-w-2xl w-full max-h-[85vh] flex flex-col shadow-2xl border border-[#E2E2DE] animate-in fade-in zoom-in-95">
            
            <div className="p-4 border-b border-[#E2E2DE] bg-[#FBFBFA] flex items-center justify-between rounded-t-2xl">
              <div>
                <h3 className="font-bold text-sm text-[#1E1F20] font-heading">
                  {inspectItem.assignmentTitle || `${inspectItem.subjectName} Remedial Assignment`}
                </h3>
                <p className="text-xs text-[#737775]">
                  {inspectItem.examDisplayName} · Instructor: {inspectItem.instructorName} · Due: {inspectItem.dueDate || '5 days'}
                </p>
              </div>
              <button
                type="button"
                onClick={() => setInspectItem(null)}
                className="p-1.5 rounded-lg text-[#737775] hover:bg-[#F0F0EC] cursor-pointer"
              >
                ✕
              </button>
            </div>

            <div className="p-5 overflow-y-auto space-y-3 text-xs">
              <div className="p-3.5 rounded-xl bg-amber-50 border border-amber-200 text-amber-900 space-y-1">
                <div className="font-bold flex items-center gap-1">
                  <AlertTriangle className="w-3.5 h-3.5 text-amber-700" />
                  <span>Physical Notebook Submission Requirement</span>
                </div>
                <p className="text-[11px] text-amber-800">
                  Because you scored {inspectItem.percentage != null ? `${inspectItem.percentage.toFixed(1)}%` : "below benchmark"} in {inspectItem.examDisplayName} (below the 70% competency benchmark), solve all 10 problem statements below in your official assignment notebook. Faculty will physically inspect and sign off on completion.
                </p>
              </div>

              {inspectItem.verificationRemarks && (
                <div className="p-3 rounded-xl bg-academic-green-light border border-academic-green/30 text-academic-green-dark">
                  <span className="font-bold">Faculty Inspection Remarks:</span> {inspectItem.verificationRemarks}
                </div>
              )}

              <div className="space-y-2 pt-2">
                <span className="font-bold text-xs text-[#1E1F20] uppercase tracking-wider block">
                  Assignment Problem Statements (10 Questions)
                </span>
                {inspectItem.questions && inspectItem.questions.length > 0 ? (
                  inspectItem.questions.map((q, idx) => (
                    <div key={idx} className="flex items-start gap-2.5 p-3 rounded-xl bg-[#FBFBFA] border border-[#E2E2DE]">
                      <span className="w-5 h-5 rounded-md bg-[#1E1F20] text-white font-bold flex items-center justify-center text-[10px] shrink-0 mt-0.5">
                        {idx + 1}
                      </span>
                      <span className="text-[#1E1F20] font-medium leading-relaxed">{q}</span>
                    </div>
                  ))
                ) : (
                  <div className="p-6 text-center text-[#737775]">
                    No questions populated yet for this assignment.
                  </div>
                )}
              </div>
            </div>

            <div className="p-4 border-t border-[#E2E2DE] flex items-center justify-between">
              <span className="text-xs font-semibold text-academic-green-dark">
                Award: +{inspectItem.pointsReward || 100} Advisory Points
              </span>

              <button
                type="button"
                onClick={() => setInspectItem(null)}
                className="px-4 py-2 text-xs font-bold rounded-xl bg-[#1E1F20] text-white hover:bg-black cursor-pointer"
              >
                Close
              </button>
            </div>

          </div>
        </div>
      )}

      {/* Hand-in Confirmation Modal */}
      {handInItem && (
        <div className="fixed inset-0 z-50 bg-black/60 backdrop-blur-xs flex items-center justify-center p-4">
          <div className="bg-white rounded-2xl max-w-md w-full flex flex-col shadow-2xl border border-[#E2E2DE] animate-in fade-in zoom-in-95">
            
            <div className="p-4 border-b border-[#E2E2DE] bg-[#FBFBFA] flex items-center justify-between rounded-t-2xl">
              <h3 className="font-bold text-sm text-[#1E1F20] font-heading">
                Confirm Physical Assignment Hand-In
              </h3>
              <button
                type="button"
                onClick={() => setHandInItem(null)}
                className="p-1.5 rounded-lg text-[#737775] hover:bg-[#F0F0EC] cursor-pointer"
              >
                ✕
              </button>
            </div>

            <div className="p-5 space-y-3 text-xs">
              <p className="text-[#454746]">
                Have you completed all 10 questions for <strong>{handInItem.subjectName} ({handInItem.examDisplayName})</strong> and handed your notebook to {handInItem.instructorName}?
              </p>

              <div>
                <label className="block text-xs font-bold text-[#1E1F20] mb-1">
                  Submission Note for Faculty
                </label>
                <textarea
                  value={submissionNotes}
                  onChange={(e) => setSubmissionNotes(e.target.value)}
                  rows={2}
                  className="w-full px-3 py-2 text-xs rounded-xl border border-[#E2E2DE] bg-white focus:outline-none focus:border-jit-red text-[#1E1F20]"
                />
              </div>

              <div className="p-3 rounded-xl bg-blue-50 border border-blue-200 text-blue-900 text-[11px]">
                Faculty will physically review your solution notebook and mark it verified from their dashboard, which automatically awards 100 points.
              </div>
            </div>

            <div className="p-4 border-t border-[#E2E2DE] flex items-center justify-end gap-2.5">
              <button
                type="button"
                onClick={() => setHandInItem(null)}
                className="px-4 py-2 text-xs font-bold rounded-xl border border-[#E2E2DE] hover:bg-[#F0F0EC] text-[#454746] cursor-pointer"
              >
                Cancel
              </button>

              <button
                type="button"
                onClick={handleConfirmHandIn}
                disabled={isSubmittingHandIn}
                className="px-4 py-2 text-xs font-bold rounded-xl bg-jit-red text-white hover:bg-jit-red-dark shadow-xs cursor-pointer flex items-center gap-1.5"
              >
                {isSubmittingHandIn ? (
                  <>
                    <div className="animate-spin w-3.5 h-3.5 border-2 border-white border-t-transparent rounded-full" />
                    <span>Submitting...</span>
                  </>
                ) : (
                  <>
                    <Check className="w-3.5 h-3.5" />
                    <span>Yes, Mark as Handed In</span>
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
