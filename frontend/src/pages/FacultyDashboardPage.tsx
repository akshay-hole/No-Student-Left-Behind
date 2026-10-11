import React, { useState } from 'react';
import { 
  ChevronDown, 
  CheckCircle2, 
  Plus 
} from 'lucide-react';
import { FACULTY_DATA, type FacultyStudentItem, type AtRiskStudentAlert, type TopicCluster } from '../services/mockFacultyData';
import { FacultyMetricCards } from '../components/faculty/FacultyMetricCards';
import { AtRiskAlertsCard } from '../components/faculty/AtRiskAlertsCard';
import { TopicClustersCard } from '../components/faculty/TopicClustersCard';
import { StudentDirectoryTable } from '../components/faculty/StudentDirectoryTable';
import { AddStudentModal } from '../components/faculty/AddStudentModal';
import { StudentDetailDrawer } from '../components/faculty/StudentDetailDrawer';

interface FacultyDashboardPageProps {
  searchQuery?: string;
}

export const FacultyDashboardPage: React.FC<FacultyDashboardPageProps> = () => {
  const [data, setData] = useState(FACULTY_DATA);
  const [selectedBatch, setSelectedBatch] = useState('TE Comp - Div B');
  const [isAddStudentOpen, setIsAddStudentOpen] = useState(false);
  const [selectedStudentForDrawer, setSelectedStudentForDrawer] = useState<FacultyStudentItem | null>(null);
  const [toastMessage, setToastMessage] = useState<string | null>(null);

  const showToast = (msg: string) => {
    setToastMessage(msg);
    setTimeout(() => setToastMessage(null), 3500);
  };

  const handleAddStudent = (newStudent: FacultyStudentItem) => {
    setData((prev) => ({
      ...prev,
      students: [newStudent, ...prev.students],
      metrics: {
        ...prev.metrics,
        totalMentees: prev.metrics.totalMentees + 1
      }
    }));
    showToast(`Successfully registered ${newStudent.name} (${newStudent.rollNumber}) to your cohort.`);
  };

  const handleSelectStudentById = (studentId: string) => {
    const found = data.students.find((s) => s.id === studentId);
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
              <option value="TE Comp - Div B">Current Cohort: TE Comp - Div B</option>
              <option value="TE Comp - Div A">Switch Cohort: TE Comp - Div A</option>
              <option value="SE Comp - Div B">Switch Cohort: SE Comp - Div B</option>
              <option value="BE Comp - Div B">Switch Cohort: BE Comp - Div B</option>
            </select>
            <ChevronDown className="w-3.5 h-3.5 text-[#737775] absolute right-3 top-1/2 -translate-y-1/2 pointer-events-none" />
          </div>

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

      {/* Metric Summary Cards */}
      <FacultyMetricCards
        totalMentees={data.metrics.totalMentees}
        atRiskCount={data.metrics.atRiskCount}
        averageAttendance={data.metrics.averageAttendance}
        diagnosticTakenCount={data.metrics.diagnosticTakenCount}
        totalDiagnostics={data.metrics.totalDiagnostics}
      />

      {/* Middle Row: At-Risk Early Warning & Topic Failure Clusters */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-5">
        <div className="min-h-[420px]">
          <AtRiskAlertsCard
            alerts={data.atRiskAlerts}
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
          students={data.students}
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

      {/* 4-Year Longitudinal Student Trajectory Drawer */}
      <StudentDetailDrawer
        student={selectedStudentForDrawer}
        onClose={() => setSelectedStudentForDrawer(null)}
      />
    </div>
  );
};
