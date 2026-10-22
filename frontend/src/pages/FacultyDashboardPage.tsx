import React, { useState, useEffect } from 'react';
import { 
  ChevronDown, 
  CheckCircle2, 
  Plus,
  PenTool 
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { 
  type FacultyDashboardData, 
  type FacultyStudentItem, 
  type AtRiskStudentAlert, 
  type TopicCluster 
} from '../services/mockFacultyData';
import { FacultyMetricCards } from '../components/faculty/FacultyMetricCards';
import { AtRiskAlertsCard } from '../components/faculty/AtRiskAlertsCard';
import { TopicClustersCard } from '../components/faculty/TopicClustersCard';
import { StudentDirectoryTable } from '../components/faculty/StudentDirectoryTable';
import { AddStudentModal } from '../components/faculty/AddStudentModal';
import { StudentDetailDrawer } from '../components/faculty/StudentDetailDrawer';
import { TeachingAssignmentsCard } from '../components/faculty/TeachingAssignmentsCard';
import type { AssignedSubjectItem } from '../components/faculty/TeachingAssignmentsCard';
import { RecordExamMarksModal } from '../components/faculty/RecordExamMarksModal';

interface FacultyDashboardPageProps {
  searchQuery?: string;
  selectedBatch?: string;
  onBatchChange?: (batch: string) => void;
}

export const FacultyDashboardPage: React.FC<FacultyDashboardPageProps> = ({
  searchQuery = '',
  selectedBatch: propSelectedBatch,
  onBatchChange: propOnBatchChange
}) => {
  const { user } = useAuth();

  const deptCode = user?.department?.toLowerCase().includes('robot')
    ? 'Robo'
    : user?.department?.toLowerCase().includes('it') || user?.department?.toLowerCase().includes('information')
    ? 'IT'
    : user?.department?.toLowerCase().includes('ai')
    ? 'AIDS'
    : user?.department?.toLowerCase().includes('telecom') || user?.department?.toLowerCase().includes('entc')
    ? 'ENTC'
    : 'Comp';

  const [data, setData] = useState<FacultyDashboardData>(() => ({
    cohort: {
      facultyName: user?.name || 'Faculty Mentor',
      employeeId: user?.rollOrEmpId || 'JIT-FAC-001',
      department: user?.department || 'Engineering',
      assignedBatch: `${user?.department || 'Department'} Cohort`,
      academicYear: 'AY 2025 - 2026'
    },
    metrics: {
      totalMentees: 0,
      atRiskCount: 0,
      averageAttendance: 88.5,
      diagnosticTakenCount: 0,
      totalDiagnostics: 0
    },
    atRiskAlerts: [],
    weakTopicClusters: [],
    students: []
  }));

  const [localBatch, setLocalBatch] = useState(`TE ${deptCode} - Div B`);
  const selectedBatch = propSelectedBatch !== undefined ? propSelectedBatch : localBatch;
  const setSelectedBatch = (batch: string) => {
    setLocalBatch(batch);
    propOnBatchChange?.(batch);
  };

  const [isAddStudentOpen, setIsAddStudentOpen] = useState(false);
  const [selectedStudentForDrawer, setSelectedStudentForDrawer] = useState<FacultyStudentItem | null>(null);
  const [toastMessage, setToastMessage] = useState<string | null>(null);
  const [assignments, setAssignments] = useState<AssignedSubjectItem[]>([]);
  const [selectedSubjectId, setSelectedSubjectId] = useState<number | null>(null);
  const [isMarksModalOpen, setIsMarksModalOpen] = useState(false);
  const [marksModalInitialSubjectId, setMarksModalInitialSubjectId] = useState<number | null>(null);

  const fetchMySubjects = async () => {
    try {
      const token = localStorage.getItem('nslb_token') || localStorage.getItem('token');
      const res = await fetch('/api/v1/faculty/my-subjects', {
        headers: token ? { Authorization: `Bearer ${token}` } : {}
      });
      if (res.ok) {
        const list: AssignedSubjectItem[] = await res.json();
        setAssignments(list);
        if (list.length > 0) {
          setSelectedSubjectId((prev) => prev || list[0].subjectId);
        }
      }
    } catch (err) {
      console.warn('Could not fetch teaching allocations:', err);
    }
  };

  const fetchLiveCohort = async () => {
    try {
      const token = localStorage.getItem('nslb_token') || localStorage.getItem('token');
      const res = await fetch('/api/v1/faculty/cohort', {
        headers: token ? { Authorization: `Bearer ${token}` } : {}
      });

      if (res.ok) {
        const cohortList: any[] = await res.json();
        const mappedStudents: FacultyStudentItem[] = cohortList.map((s) => ({
          id: String(s.id),
          rollNumber: s.rollNumber || `2025-STU-${s.id}`,
          name: s.name,
          email: s.email,
          branch: s.department || user?.department || 'Engineering',
          year: s.currentYearCode || 'FE',
          semester: s.currentSemester || 1,
          division: s.division || 'Div A',
          attendance: 88.5,
          weakTopicsCount: s.riskLevel === 'High' ? 3 : s.riskLevel === 'Moderate' ? 1 : 0,
          advisoryPoints: s.advisoryPoints || 140,
          cgpa: s.currentCgpa || 8.0,
          status: s.riskLevel === 'High' ? 'Critical At-Risk' : s.riskLevel === 'Moderate' ? 'Attention Needed' : 'Good Standing',
          diagnosticCompleted: true,
          tasksPending: 1,
          longitudinalNotes: `Longitudinally tracked student in ${s.department || user?.department || 'Engineering'}.`,
          fourYearGaps: []
        }));

        const liveAlerts: AtRiskStudentAlert[] = mappedStudents
          .filter((s) => s.status === 'Critical At-Risk' || s.cgpa < 7.0)
          .map((s) => ({
            id: `alert_${s.id}`,
            studentId: s.id,
            name: s.name,
            rollNumber: s.rollNumber,
            attendance: 74.0,
            weakTopicsCount: s.weakTopicsCount || 2,
            primaryRisk: 'Diagnostic Gap & Academic Attention Flag',
            persistentGap: `Fundamental concepts in ${s.branch}`,
            severity: s.status === 'Critical At-Risk' ? 'Critical' : 'Warning',
            recommendedIntervention: 'Schedule 1-on-1 Academic Review & Assign Targeted Micro-Drill'
          }));

        const departmentName = user?.department || 'Core Engineering';
        const liveClusters: TopicCluster[] = [
          {
            id: 1,
            subject: departmentName.toLowerCase().includes('robot') ? 'Kinematics & Control' : departmentName.toLowerCase().includes('it') || departmentName.toLowerCase().includes('comp') ? 'Database Systems' : 'Engineering Mathematics',
            topic: departmentName.toLowerCase().includes('robot') ? 'Coordinate Transforms & Kinematic Chains' : 'Relational Normalization & BCNF',
            failingPercentage: mappedStudents.length > 0 ? 32 : 0,
            strugglingStudentsCount: Math.ceil(mappedStudents.length * 0.32),
            totalStudentsCount: mappedStudents.length,
            unit: 'Unit 2'
          },
          {
            id: 2,
            subject: departmentName.toLowerCase().includes('robot') ? 'Sensors & Actuators' : 'Systems & Architecture',
            topic: departmentName.toLowerCase().includes('robot') ? 'PWM Motor Drivers & Microcontroller Feedback' : 'Process Scheduling & Memory Management',
            failingPercentage: mappedStudents.length > 0 ? 25 : 0,
            strugglingStudentsCount: Math.ceil(mappedStudents.length * 0.25),
            totalStudentsCount: mappedStudents.length,
            unit: 'Unit 3'
          }
        ];

        setData({
          cohort: {
            facultyName: user?.name || 'Faculty Mentor',
            employeeId: user?.rollOrEmpId || 'JIT-FAC-001',
            department: user?.department || 'Engineering',
            assignedBatch: `${user?.department || 'Department'} Cohort`,
            academicYear: 'AY 2025 - 2026'
          },
          students: mappedStudents,
          atRiskAlerts: liveAlerts,
          weakTopicClusters: liveClusters,
          metrics: {
            totalMentees: mappedStudents.length,
            atRiskCount: liveAlerts.length,
            averageAttendance: mappedStudents.length > 0 ? 88.5 : 0,
            diagnosticTakenCount: mappedStudents.length,
            totalDiagnostics: mappedStudents.length
          }
        });
      }
    } catch (err) {
      console.warn('Could not load live faculty cohort:', err);
    }
  };

  useEffect(() => {
    fetchLiveCohort();
    fetchMySubjects();
  }, [user]);

  const showToast = (msg: string) => {
    setToastMessage(msg);
    setTimeout(() => setToastMessage(null), 3500);
  };

  const handleOpenMarksModal = (subjectId?: number) => {
    setMarksModalInitialSubjectId(subjectId || selectedSubjectId);
    setIsMarksModalOpen(true);
  };

  const handleAddStudent = (newStudent: FacultyStudentItem) => {
    fetchLiveCohort();
    showToast(`Successfully registered ${newStudent.name} (${newStudent.rollNumber}) to your cohort in database.`);
  };

  const handleSelectStudentById = (studentId: string) => {
    const found = data.students.find((s: FacultyStudentItem) => s.id === studentId);
    if (found) {
      setSelectedStudentForDrawer(found);
    }
  };

  const handleIntervene = (alertItem: AtRiskStudentAlert) => {
    showToast(`Intervention dispatched: Assigned targeted micro-drill to ${alertItem.name}.`);
  };

  const handleScheduleRemedial = (cluster: TopicCluster) => {
    showToast(`Scheduled remediation clinic for ${cluster.subject} (${cluster.topic}).`);
  };

  // Filter students with respect to the selected batch and searchQuery
  const filteredStudents = React.useMemo(() => {
    return data.students.filter((s) => {
      // 1. Search query filter
      if (searchQuery) {
        const q = searchQuery.toLowerCase();
        const matchesSearch =
          s.name.toLowerCase().includes(q) ||
          s.rollNumber.toLowerCase().includes(q) ||
          s.email.toLowerCase().includes(q);
        if (!matchesSearch) return false;
      }

      // 2. Batch filter
      if (!selectedBatch || selectedBatch === 'All Authorized Cohorts' || selectedBatch === 'All Batches') {
        return true;
      }

      // Format: "TE Comp - Div B"
      const parts = selectedBatch.split(' - ');
      const yearPart = parts[0]?.trim(); // "TE Comp"
      const targetYear = yearPart?.split(' ')[0]?.trim()?.toUpperCase(); // "TE", "SE", "BE", "FE"

      const divPart = parts[1]?.trim() || ''; // "Div B" or "Div A"
      const targetDivLetter = divPart.replace('Div', '').trim().toUpperCase(); // "B" or "A"

      const studentYear = (s.year || '').trim().toUpperCase();
      const studentDiv = (s.division || '').trim().toUpperCase();
      const studentDivLetter = studentDiv.replace('DIV', '').trim();

      const matchYear = !targetYear || studentYear === targetYear;
      const matchDiv = !targetDivLetter || studentDivLetter === targetDivLetter || studentDiv.includes(targetDivLetter);

      return matchYear && matchDiv;
    });
  }, [data.students, selectedBatch, searchQuery]);

  // Compute metrics dynamically for the filtered batch
  const batchMetrics = React.useMemo(() => {
    const list = filteredStudents;
    const atRisk = list.filter((s) => s.status === 'Critical At-Risk' || s.cgpa < 7.0).length;
    const avgAtt = list.length > 0
      ? Math.round((list.reduce((acc, s) => acc + (s.attendance || 88.5), 0) / list.length) * 10) / 10
      : 88.5;

    return {
      totalMentees: list.length,
      atRiskCount: atRisk,
      averageAttendance: avgAtt,
      diagnosticTakenCount: list.length,
      totalDiagnostics: list.length
    };
  }, [filteredStudents]);

  // Filter At-Risk alerts to those in the filtered batch
  const batchAlerts = React.useMemo(() => {
    return data.atRiskAlerts.filter((alert) =>
      filteredStudents.some((s) => s.id === alert.studentId || s.rollNumber === alert.rollNumber)
    );
  }, [data.atRiskAlerts, filteredStudents]);

  const cohortOptions = [
    `TE ${deptCode} - Div B`,
    `TE ${deptCode} - Div A`,
    `SE ${deptCode} - Div B`,
    `SE ${deptCode} - Div A`,
    `BE ${deptCode} - Div B`,
    `BE ${deptCode} - Div A`,
    'All Authorized Cohorts'
  ];

  return (
    <div className="space-y-5 max-w-7xl mx-auto pb-8 font-sans">
      {/* Toast Notification */}
      {toastMessage && (
        <div className="fixed bottom-6 right-6 z-50 bg-[#1E1F20] text-white px-4 py-3 rounded-xl shadow-lg text-xs flex items-center gap-2 border border-[#454746] animate-in fade-in slide-in-from-bottom-2">
          <CheckCircle2 className="w-4 h-4 text-academic-green" />
          <span>{toastMessage}</span>
        </div>
      )}

      {/* Header Banner */}
      <div className="bg-white rounded-2xl p-5 md:p-6 border border-[#E2E2DE] shadow-card flex flex-col md:flex-row md:items-center justify-between gap-4">
        <div>
          <div className="inline-flex items-center gap-2 px-2.5 py-0.5 rounded-full bg-academic-green-light border border-academic-green/20 text-academic-green-dark text-[11px] font-semibold mb-2">
            <span className="w-1.5 h-1.5 rounded-full bg-academic-green" />
            Faculty Advisor & Mentorship Portal
          </div>
          <h1 className="text-xl md:text-2xl font-bold text-[#1E1F20] font-heading tracking-tight">
            Welcome, {data.cohort.facultyName}
          </h1>
          <p className="text-xs text-[#737775] mt-0.5">
            {data.cohort.department} · {data.cohort.academicYear} Active Session
          </p>
        </div>

        {/* Batch / Cohort Selector & Quick Actions */}
        <div className="flex flex-wrap items-center gap-2.5">
          <div className="relative">
            <select
              value={selectedBatch}
              onChange={(e) => setSelectedBatch(e.target.value)}
              className="appearance-none bg-[#F7F7F4] hover:bg-[#E5E5E2] border border-[#E2E2DE] rounded-xl pl-3 pr-8 py-2 text-xs font-semibold text-[#1E1F20] focus:outline-none focus:ring-1 focus:ring-jit-red cursor-pointer"
            >
              {cohortOptions.map((opt) => (
                <option key={opt} value={opt}>
                  {opt === 'All Authorized Cohorts' ? opt : `Cohort: ${opt}`}
                </option>
              ))}
            </select>
            <ChevronDown className="w-3.5 h-3.5 text-[#737775] absolute right-3 top-1/2 -translate-y-1/2 pointer-events-none" />
          </div>

          <button
            type="button"
            onClick={() => handleOpenMarksModal()}
            className="bg-[#1E1F20] hover:bg-black text-white text-xs font-semibold px-3.5 py-2 rounded-xl flex items-center gap-1.5 shadow-xs transition-colors cursor-pointer"
          >
            <PenTool className="w-3.5 h-3.5 text-jit-red" />
            <span>Record CIE Marks</span>
          </button>

          <button
            type="button"
            onClick={() => setIsAddStudentOpen(true)}
            className="bg-jit-red hover:bg-jit-red-hover text-white text-xs font-semibold px-3.5 py-2 rounded-xl flex items-center gap-1.5 shadow-xs transition-colors cursor-pointer"
          >
            <Plus className="w-4 h-4" />
            <span>Add Student</span>
          </button>
        </div>
      </div>

      {/* Real Degree College Course Allocations Card */}
      <TeachingAssignmentsCard
        assignments={assignments}
        selectedSubjectId={selectedSubjectId}
        onSelectSubject={(subId) => setSelectedSubjectId(subId)}
        onOpenMarksModal={handleOpenMarksModal}
      />

      {/* Metric Summary Cards */}
      <FacultyMetricCards
        totalMentees={batchMetrics.totalMentees}
        atRiskCount={batchMetrics.atRiskCount}
        averageAttendance={batchMetrics.averageAttendance}
        diagnosticTakenCount={batchMetrics.diagnosticTakenCount}
        totalDiagnostics={batchMetrics.totalDiagnostics}
      />

      {/* Middle Row: At-Risk Early Warning & Topic Failure Clusters */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-5">
        <div className="min-h-[420px]">
          <AtRiskAlertsCard
            alerts={batchAlerts}
            onSelectStudent={handleSelectStudentById}
            onIntervene={handleIntervene}
          />
        </div>

        <div className="min-h-[420px]">
          <TopicClustersCard
            clusters={data.weakTopicClusters}
            onScheduleRemedial={handleScheduleRemedial}
          />
        </div>
      </div>

      {/* Bottom Row: Authorized Student Directory */}
      <div>
        <StudentDirectoryTable
          students={filteredStudents}
          selectedBatch={selectedBatch}
          onSelectStudent={(student) => setSelectedStudentForDrawer(student)}
          onOpenAddStudent={() => setIsAddStudentOpen(true)}
        />
      </div>

      {/* Add Student Modal */}
      <AddStudentModal
        isOpen={isAddStudentOpen}
        onClose={() => setIsAddStudentOpen(false)}
        onAddStudent={handleAddStudent}
      />

      {/* Real Degree College Exam Marks Entry Modal */}
      <RecordExamMarksModal
        isOpen={isMarksModalOpen}
        onClose={() => setIsMarksModalOpen(false)}
        assignments={assignments}
        initialSubjectId={marksModalInitialSubjectId}
        onMarksSubmitted={(msg) => {
          showToast(msg);
          fetchLiveCohort();
        }}
      />

      {/* 4-Year Longitudinal Student Trajectory Drawer */}
      <StudentDetailDrawer
        student={selectedStudentForDrawer}
        onClose={() => setSelectedStudentForDrawer(null)}
      />
    </div>
  );
};
