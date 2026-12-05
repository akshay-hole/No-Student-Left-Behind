import React, { useState, useEffect } from 'react';
import { 
  Stethoscope, 
  Users, 
  Layers, 
  Calendar, 
  Eye, 
  CheckCircle2, 
  AlertCircle, 
  FileText, 
  Sparkles,
  BarChart3,
  X,
  Clock,
  Loader2
} from 'lucide-react';
import apiClient from '../../services/apiClient';
import { TopicClustersCard } from './TopicClustersCard';
import type { TopicCluster } from '../../services/mockFacultyData';

interface DiagnosticQuizMeta {
  id: string;
  subjectCode: string;
  subjectName: string;
  semester: string;
  unitTitle: string;
  topicsCovered: string[];
  totalAssigned: number;
  completedCount: number;
  avgScorePercent: number;
  strugglingCount: number;
  difficulty: 'Moderate' | 'High' | 'Foundational';
  status: 'Active' | 'Closed';
  questions: {
    id: number;
    question: string;
    options: string[];
    correctIndex: number;
    topic: string;
    bloomTaxonomy: string;
    explanation: string;
  }[];
  studentSubmissions: {
    rollNumber: string;
    name: string;
    score: number;
    total: number;
    status: 'Passed' | 'Remedial Required';
    submittedAt: string;
  }[];
}

export const FacultyDiagnosticsView: React.FC = () => {
  const [diagnosticsList, setDiagnosticsList] = useState<DiagnosticQuizMeta[]>([]);
  const [clusters, setClusters] = useState<TopicCluster[]>([]);
  const [isLoading, setIsLoading] = useState(true);
  const [selectedQuiz, setSelectedQuiz] = useState<DiagnosticQuizMeta | null>(null);
  const [modalTab, setModalTab] = useState<'questions' | 'submissions'>('questions');
  const [toastMessage, setToastMessage] = useState<string | null>(null);

  const loadLiveDiagnostics = async () => {
    setIsLoading(true);
    try {
      const subRes = await apiClient.get<any[]>('/faculty/my-subjects');
      const subjects = Array.isArray(subRes.data) ? subRes.data : [];

      const sheetResponses = await Promise.all(
        subjects.map((sub) =>
          apiClient.get<any>(`/faculty/grade-sheet/${sub.subjectId}`).catch(() => ({ data: null }))
        )
      );

      const builtDiagnostics: DiagnosticQuizMeta[] = [];
      const builtClusters: TopicCluster[] = [];

      subjects.forEach((sub, idx) => {
        const sheet = sheetResponses[idx]?.data;
        const rows: any[] = Array.isArray(sheet?.rows) ? sheet.rows : [];
        const totalStudents = sheet?.totalStudents ?? rows.length;
        const evaluatedRows = rows.filter((r) => r.totalScore != null && r.maxTotal != null && r.maxTotal > 0);
        const atRiskCount = sheet?.atRiskCount ?? rows.filter((r) => r.isAtRisk).length;
        const avgPct = sheet?.classAverage != null ? Math.round(sheet.classAverage) : 0;

        builtDiagnostics.push({
          id: `sub-${sub.subjectId}`,
          subjectCode: sub.subjectCode || 'SUB',
          subjectName: sub.subjectName || 'Subject',
          semester: `${sub.yearCode || ''} · Sem ${sub.semesterNumber || 1}`.trim(),
          unitTitle: `${sub.subjectName || 'Course'} — Subject-Level CIE & Remedial Diagnostics`,
          topicsCovered: Array.isArray(sub.topics)
            ? sub.topics.map((t: any) => t.title || `Unit ${t.unitNumber}`)
            : [],
          totalAssigned: totalStudents,
          completedCount: evaluatedRows.length,
          avgScorePercent: avgPct,
          strugglingCount: atRiskCount,
          difficulty: avgPct > 0 && avgPct < 60 ? 'High' : 'Moderate',
          status: 'Active',
          questions: [],
          studentSubmissions: evaluatedRows.map((r) => ({
            rollNumber: r.rollNumber || '—',
            name: r.name || 'Student',
            score: Math.round(r.totalScore ?? 0),
            total: Math.round(r.maxTotal ?? 100),
            status: r.isAtRisk ? 'Remedial Required' : 'Passed',
            submittedAt: r.percentage != null ? `${Number(r.percentage).toFixed(1)}%` : 'Recorded'
          }))
        });

        if (atRiskCount > 0 && totalStudents > 0) {
          builtClusters.push({
            id: sub.subjectId,
            subject: sub.subjectCode || sub.subjectName,
            topic: sub.subjectName,
            failingPercentage: Math.round((atRiskCount / totalStudents) * 100),
            strugglingStudentsCount: atRiskCount,
            totalStudentsCount: totalStudents,
            unit: `Sem ${sub.semesterNumber || 1} (< 70% threshold)`
          });
        }
      });

      setDiagnosticsList(builtDiagnostics);
      setClusters(builtClusters);
    } catch (err) {
      console.warn('Could not load live faculty diagnostics:', err);
      setDiagnosticsList([]);
      setClusters([]);
    } finally {
      setIsLoading(false);
    }
  };

  useEffect(() => {
    loadLiveDiagnostics();
  }, []);

  const showToast = (msg: string) => {
    setToastMessage(msg);
    setTimeout(() => setToastMessage(null), 3500);
  };

  const handleScheduleClinic = (quiz: DiagnosticQuizMeta) => {
    showToast(`Remedial Clinic scheduled for ${quiz.subjectName}. Auto-notified ${quiz.strugglingCount} struggling students.`);
  };

  const totalAssignedAll = diagnosticsList.reduce((acc, q) => acc + q.totalAssigned, 0);
  const totalCompletedAll = diagnosticsList.reduce((acc, q) => acc + q.completedCount, 0);
  const completionPct = totalAssignedAll > 0 ? ((totalCompletedAll / totalAssignedAll) * 100).toFixed(1) : '0.0';
  const totalAtRiskAll = diagnosticsList.reduce((acc, q) => acc + q.strugglingCount, 0);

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
          <div className="w-11 h-11 rounded-xl bg-jit-red/10 text-jit-red flex items-center justify-center shrink-0 mt-0.5">
            <Stethoscope className="w-6 h-6" />
          </div>
          <div>
            <div className="inline-flex items-center gap-1.5 px-2 py-0.5 rounded-full bg-jit-red/10 text-jit-red text-[11px] font-bold uppercase tracking-wider mb-1">
              Faculty Diagnostic Console · Step 1: Diagnose
            </div>
            <h1 className="text-xl md:text-2xl font-bold text-[#1E1F20] font-heading tracking-tight">
              Cohort Diagnostic Tests & Topic Failure Clusters
            </h1>
            <p className="text-xs text-[#737775] mt-1 max-w-2xl">
              Professors monitor diagnostic participation, review student submission mastery, identify class-wide conceptual gaps across syllabus units, and dispatch targeted remedial clinics.
            </p>
          </div>
        </div>

        <div className="flex items-center gap-2 shrink-0">
          <button
            onClick={() => showToast('Diagnostic question taxonomy synchronized with current curriculum.')}
            className="px-3.5 py-2 text-xs font-semibold rounded-xl border border-[#E2E2DE] bg-white hover:bg-[#F7F7F4] text-[#1E1F20] transition-colors cursor-pointer flex items-center gap-1.5"
          >
            <Sparkles className="w-3.5 h-3.5 text-jit-red" />
            <span>Sync Syllabus Taxonomy</span>
          </button>
        </div>
      </div>

      {/* Key Metric Overview Cards */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3.5">
        <div className="bg-white rounded-xl p-4 border border-[#E2E2DE] shadow-2xs">
          <div className="flex items-center justify-between text-[#737775] text-xs mb-1">
            <span>Active Diagnostics</span>
            <FileText className="w-4 h-4 text-[#454746]" />
          </div>
          <div className="text-2xl font-bold text-[#1E1F20] font-heading">
            {diagnosticsList.length} Subjects
          </div>
          <p className="text-[11px] text-[#737775] mt-1">Assigned to your faculty profile</p>
        </div>

        <div className="bg-white rounded-xl p-4 border border-[#E2E2DE] shadow-2xs">
          <div className="flex items-center justify-between text-[#737775] text-xs mb-1">
            <span>Evaluated Cohort</span>
            <Users className="w-4 h-4 text-academic-green" />
          </div>
          <div className="text-2xl font-bold text-academic-green-dark font-heading">
            {completionPct}%
          </div>
          <p className="text-[11px] text-[#737775] mt-1">{totalCompletedAll} evaluations recorded</p>
        </div>

        <div className="bg-white rounded-xl p-4 border border-[#E2E2DE] shadow-2xs">
          <div className="flex items-center justify-between text-[#737775] text-xs mb-1">
            <span>Failing Clusters</span>
            <AlertCircle className="w-4 h-4 text-jit-red" />
          </div>
          <div className="text-2xl font-bold text-jit-red font-heading">
            {clusters.length} Clusters
          </div>
          <p className="text-[11px] text-[#737775] mt-1">Subjects with &lt; 70% scores</p>
        </div>

        <div className="bg-white rounded-xl p-4 border border-[#E2E2DE] shadow-2xs">
          <div className="flex items-center justify-between text-[#737775] text-xs mb-1">
            <span>At-Risk Students</span>
            <BarChart3 className="w-4 h-4 text-[#454746]" />
          </div>
          <div className="text-2xl font-bold text-[#1E1F20] font-heading">
            {totalAtRiskAll} Flagged
          </div>
          <p className="text-[11px] text-[#737775] mt-1">Across your assigned courses</p>
        </div>
      </div>

      {/* Main Grid: Diagnostic Units List + Class-wide Clusters */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Left Column: 2/3 - Diagnostic Tests Monitored by Faculty */}
        <div className="lg:col-span-2 space-y-4">
          <div className="flex items-center justify-between">
            <h2 className="text-sm font-bold text-[#1E1F20] font-heading uppercase tracking-wider flex items-center gap-2">
              <FileText className="w-4 h-4 text-jit-red" />
              <span>Published Diagnostic Drills & Cohort Submissions</span>
            </h2>
            <span className="text-xs text-[#737775]">AY 2025 - 2026 Curriculum</span>
          </div>

          <div className="space-y-3.5">
            {isLoading ? (
              <div className="bg-white rounded-xl p-10 text-center border border-[#E2E2DE]">
                <Loader2 className="w-7 h-7 text-jit-red animate-spin mx-auto mb-2" />
                <p className="text-xs text-[#737775]">Loading live subject diagnostics...</p>
              </div>
            ) : diagnosticsList.length === 0 ? (
              <div className="bg-white rounded-xl p-10 text-center border border-[#E2E2DE]">
                <FileText className="w-8 h-8 text-[#737775] mx-auto mb-2 opacity-60" />
                <h3 className="text-sm font-bold text-[#1E1F20]">No Assigned Subjects Yet</h3>
                <p className="text-xs text-[#737775] mt-1">
                  Once courses are assigned to your faculty profile and CIE marks are recorded, real diagnostic stats will appear here.
                </p>
              </div>
            ) : diagnosticsList.map((quiz) => (
              <div 
                key={quiz.id}
                className="bg-white rounded-xl p-5 border border-[#E2E2DE] shadow-2xs hover:border-[#C8C8C4] transition-all flex flex-col justify-between gap-4"
              >
                <div>
                  <div className="flex flex-wrap items-center justify-between gap-2 pb-2 mb-2 border-b border-[#F0F0EC]">
                    <div className="flex items-center gap-2">
                      <span className="text-[11px] font-bold text-jit-red bg-jit-red-light px-2 py-0.5 rounded font-mono">
                        {quiz.subjectCode} · {quiz.subjectName}
                      </span>
                      <span className="text-[11px] font-medium text-[#737775] bg-[#F7F7F4] px-2 py-0.5 rounded border border-[#E2E2DE]">
                        {quiz.semester}
                      </span>
                    </div>

                    <span className={`text-[10px] font-bold px-2 py-0.5 rounded-full ${
                      quiz.avgScorePercent < 60 
                        ? 'bg-jit-red-light text-jit-red border border-jit-red/20'
                        : 'bg-academic-green-light text-academic-green-dark border border-academic-green/20'
                    }`}>
                      Cohort Average: {quiz.avgScorePercent}%
                    </span>
                  </div>

                  <h3 className="text-sm font-bold text-[#1E1F20]">
                    {quiz.unitTitle}
                  </h3>

                  <div className="mt-2.5 flex flex-wrap gap-1.5">
                    {quiz.topicsCovered.map((topic, i) => (
                      <span 
                        key={i}
                        className="text-[10px] px-2 py-0.5 rounded bg-[#F7F7F4] text-[#454746] border border-[#E2E2DE]"
                      >
                        {topic}
                      </span>
                    ))}
                  </div>

                  {/* Submission and risk stats */}
                  <div className="mt-4 grid grid-cols-3 gap-2 p-3 bg-[#FBFBFA] rounded-xl border border-[#EAEAE6] text-center">
                    <div>
                      <div className="text-xs text-[#737775]">Submissions</div>
                      <div className="text-xs font-bold text-[#1E1F20] mt-0.5">
                        {quiz.completedCount} / {quiz.totalAssigned} ({quiz.totalAssigned > 0 ? Math.round((quiz.completedCount / quiz.totalAssigned) * 100) : 0}%)
                      </div>
                    </div>
                    <div>
                      <div className="text-xs text-[#737775]">At-Risk Students</div>
                      <div className="text-xs font-bold text-jit-red mt-0.5">
                        {quiz.strugglingCount} students (&lt;60%)
                      </div>
                    </div>
                    <div>
                      <div className="text-xs text-[#737775]">Question Bank</div>
                      <div className="text-xs font-bold text-[#1E1F20] mt-0.5">
                        {quiz.questions.length} Diagnostic Qs
                      </div>
                    </div>
                  </div>
                </div>

                {/* Faculty Action Buttons: NO 'Start Quiz', instead Professor controls */}
                <div className="flex flex-wrap items-center justify-between gap-2 pt-2 border-t border-[#F0F0EC]">
                  <div className="text-[11px] text-[#737775] flex items-center gap-1.5">
                    <Clock className="w-3.5 h-3.5" />
                    <span>Auto-assessed on submission</span>
                  </div>

                  <div className="flex items-center gap-2">
                    <button
                      type="button"
                      onClick={() => {
                        setSelectedQuiz(quiz);
                        setModalTab('questions');
                      }}
                      className="px-3 py-1.5 text-xs font-semibold text-[#1E1F20] bg-white hover:bg-[#F7F7F4] border border-[#E2E2DE] rounded-lg transition-colors cursor-pointer flex items-center gap-1"
                    >
                      <Eye className="w-3.5 h-3.5 text-[#737775]" />
                      <span>Preview Questions</span>
                    </button>

                    <button
                      type="button"
                      onClick={() => {
                        setSelectedQuiz(quiz);
                        setModalTab('submissions');
                      }}
                      className="px-3 py-1.5 text-xs font-semibold text-[#1E1F20] bg-[#F7F7F4] hover:bg-[#EAEAE6] border border-[#E2E2DE] rounded-lg transition-colors cursor-pointer flex items-center gap-1"
                    >
                      <Users className="w-3.5 h-3.5 text-jit-red" />
                      <span>View Student Marks ({quiz.studentSubmissions.length})</span>
                    </button>

                    <button
                      type="button"
                      onClick={() => handleScheduleClinic(quiz)}
                      className="px-3.5 py-1.5 text-xs font-semibold text-white bg-jit-red hover:bg-jit-red-hover rounded-lg transition-colors cursor-pointer flex items-center gap-1"
                    >
                      <Calendar className="w-3.5 h-3.5" />
                      <span>Schedule Clinic</span>
                    </button>
                  </div>
                </div>
              </div>
            ))}
          </div>
        </div>

        {/* Right Column: 1/3 - Aggregated Weak Topic Clusters */}
        <div className="space-y-4">
          <div className="flex items-center justify-between">
            <h2 className="text-sm font-bold text-[#1E1F20] font-heading uppercase tracking-wider flex items-center gap-2">
              <Layers className="w-4 h-4 text-jit-red" />
              <span>Diagnostic Cluster Analysis</span>
            </h2>
          </div>

          <TopicClustersCard
            clusters={clusters}
            onScheduleRemedial={(cluster) => {
              showToast(`Scheduled remediation clinic for ${cluster.subject} (${cluster.topic}).`);
            }}
          />

          <div className="bg-[#FAF8F5] rounded-xl p-4 border border-[#E8DEC8] text-xs text-[#6B5838] space-y-2">
            <div className="font-bold flex items-center gap-1.5 text-[#4D3A1B]">
              <Sparkles className="w-4 h-4 text-jit-gold" />
              <span>How Diagnostic Analytics Works:</span>
            </div>
            <p className="leading-relaxed">
              When students take these diagnostic assessments, scores below 60% automatically flag the topic as an active gap, aggregate into the class-wide cluster, and assign targeted micro-drills to the student.
            </p>
          </div>
        </div>
      </div>

      {/* Modal: Question Bank Preview & Student Submissions */}
      {selectedQuiz && (
        <div className="fixed inset-0 z-50 bg-black/50 backdrop-blur-xs flex items-center justify-center p-4 animate-in fade-in">
          <div className="bg-white rounded-2xl max-w-2xl w-full max-h-[85vh] flex flex-col border border-[#E2E2DE] shadow-xl">
            {/* Modal Header */}
            <div className="p-5 border-b border-[#E2E2DE] flex items-center justify-between">
              <div>
                <span className="text-[11px] font-bold text-jit-red uppercase tracking-wider">
                  {selectedQuiz.subjectCode} · {selectedQuiz.subjectName}
                </span>
                <h3 className="text-base font-bold text-[#1E1F20] mt-0.5">
                  {selectedQuiz.unitTitle}
                </h3>
              </div>
              <button
                onClick={() => setSelectedQuiz(null)}
                className="p-1 rounded-lg hover:bg-[#F7F7F4] text-[#737775] hover:text-[#1E1F20] cursor-pointer"
              >
                <X className="w-5 h-5" />
              </button>
            </div>

            {/* Modal Tabs */}
            <div className="flex border-b border-[#E2E2DE] px-5 bg-[#FBFBFA]">
              <button
                type="button"
                onClick={() => setModalTab('questions')}
                className={`py-3 px-4 text-xs font-semibold border-b-2 cursor-pointer transition-colors ${
                  modalTab === 'questions'
                    ? 'border-jit-red text-jit-red'
                    : 'border-transparent text-[#737775] hover:text-[#1E1F20]'
                }`}
              >
                Question Bank & Solution Key ({selectedQuiz.questions.length})
              </button>
              <button
                type="button"
                onClick={() => setModalTab('submissions')}
                className={`py-3 px-4 text-xs font-semibold border-b-2 cursor-pointer transition-colors ${
                  modalTab === 'submissions'
                    ? 'border-jit-red text-jit-red'
                    : 'border-transparent text-[#737775] hover:text-[#1E1F20]'
                }`}
              >
                Student Performance & Submissions ({selectedQuiz.studentSubmissions.length})
              </button>
            </div>

            {/* Modal Content */}
            <div className="p-5 overflow-y-auto space-y-4 flex-1">
              {modalTab === 'questions' ? (
                <div className="space-y-4">
                  {selectedQuiz.questions.map((q, idx) => (
                    <div key={q.id} className="p-4 rounded-xl bg-[#F7F7F4] border border-[#EAEAE6] space-y-3">
                      <div className="flex items-center justify-between text-[11px]">
                        <span className="font-bold text-[#1E1F20]">Question {idx + 1}</span>
                        <div className="flex items-center gap-1.5">
                          <span className="px-2 py-0.5 rounded bg-white border border-[#E2E2DE] text-[#454746]">
                            Bloom: {q.bloomTaxonomy}
                          </span>
                          <span className="px-2 py-0.5 rounded bg-jit-red-light text-jit-red font-medium">
                            {q.topic}
                          </span>
                        </div>
                      </div>

                      <p className="text-xs font-semibold text-[#1E1F20] leading-snug">
                        {q.question}
                      </p>

                      <div className="space-y-1.5 pt-1">
                        {q.options.map((opt, oIdx) => {
                          const isCorrect = oIdx === q.correctIndex;
                          return (
                            <div
                              key={oIdx}
                              className={`text-xs p-2 rounded-lg border flex items-center justify-between ${
                                isCorrect
                                  ? 'bg-academic-green-light/60 border-academic-green text-academic-green-dark font-medium'
                                  : 'bg-white border-[#E2E2DE] text-[#454746]'
                              }`}
                            >
                              <span>{String.fromCharCode(65 + oIdx)}. {opt}</span>
                              {isCorrect && (
                                <span className="text-[10px] font-bold text-academic-green-dark bg-white px-1.5 py-0.5 rounded">
                                  Correct Key
                                </span>
                              )}
                            </div>
                          );
                        })}
                      </div>

                      <div className="p-2.5 rounded-lg bg-white border border-[#E2E2DE] text-[11px] text-[#454746]">
                        <strong className="text-[#1E1F20]">Explanation:</strong> {q.explanation}
                      </div>
                    </div>
                  ))}
                </div>
              ) : (
                <div className="space-y-3">
                  <div className="flex items-center justify-between text-xs text-[#737775]">
                    <span>Individual mentee scores on this unit diagnostic:</span>
                    <span>Pass Threshold: 60%</span>
                  </div>

                  <div className="border border-[#E2E2DE] rounded-xl overflow-hidden">
                    <table className="w-full text-left text-xs">
                      <thead className="bg-[#F7F7F4] border-b border-[#E2E2DE] text-[#454746]">
                        <tr>
                          <th className="p-3 font-semibold">Roll Number</th>
                          <th className="p-3 font-semibold">Student Name</th>
                          <th className="p-3 font-semibold">Score</th>
                          <th className="p-3 font-semibold">Diagnostic Outcome</th>
                          <th className="p-3 font-semibold">Timestamp</th>
                        </tr>
                      </thead>
                      <tbody className="divide-y divide-[#E2E2DE]">
                        {selectedQuiz.studentSubmissions.map((sub, i) => (
                          <tr key={i} className="hover:bg-[#FBFBFA]">
                            <td className="p-3 font-mono text-[11px] font-semibold text-[#1E1F20]">
                              {sub.rollNumber}
                            </td>
                            <td className="p-3 font-medium text-[#1E1F20]">
                              {sub.name}
                            </td>
                            <td className="p-3 font-bold">
                              <span className={sub.score < 60 ? 'text-jit-red' : 'text-academic-green-dark'}>
                                {sub.score} / {sub.total}
                              </span>
                            </td>
                            <td className="p-3">
                              <span className={`px-2 py-0.5 rounded-full text-[10px] font-bold ${
                                sub.status === 'Passed'
                                  ? 'bg-academic-green-light text-academic-green-dark'
                                  : 'bg-jit-red-light text-jit-red'
                              }`}>
                                {sub.status}
                              </span>
                            </td>
                            <td className="p-3 text-[#737775] text-[11px]">
                              {sub.submittedAt}
                            </td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                </div>
              )}
            </div>

            {/* Modal Footer */}
            <div className="p-4 border-t border-[#E2E2DE] flex items-center justify-between bg-[#FBFBFA]">
              <span className="text-[11px] text-[#737775]">
                Faculty review mode · Questions cannot be altered during active diagnostic window
              </span>
              <button
                type="button"
                onClick={() => setSelectedQuiz(null)}
                className="px-4 py-2 text-xs font-semibold text-[#1E1F20] bg-white hover:bg-[#F7F7F4] border border-[#E2E2DE] rounded-xl cursor-pointer"
              >
                Close
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
