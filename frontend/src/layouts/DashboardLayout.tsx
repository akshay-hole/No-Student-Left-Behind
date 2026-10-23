import React, { useState } from 'react';
import { Navbar } from '../components/layout/Navbar';
import { Sidebar } from '../components/layout/Sidebar';
import type { NavTab } from '../components/layout/Sidebar';
import { OPTION_B_DATA } from '../services/mockOptionBData';
import { DashboardPage } from '../pages/DashboardPage';
import { FacultyDashboardPage } from '../pages/FacultyDashboardPage';
import { AdminDashboardPage } from '../pages/AdminDashboardPage';
import { LoginPage } from '../pages/LoginPage';
import { DiagnosticsView } from '../components/views/DiagnosticsView';
import { FacultyDiagnosticsView } from '../components/faculty/FacultyDiagnosticsView';
import { FacultyInterventionsView } from '../components/faculty/FacultyInterventionsView';
import { FacultyGradesView } from '../components/faculty/FacultyGradesView';
import { FacultyLongitudinalView } from '../components/faculty/FacultyLongitudinalView';
import { TasksView } from '../components/views/TasksView';
import { ProgressView } from '../components/views/ProgressView';
import { ReassessmentView } from '../components/views/ReassessmentView';
import { LearningHubView } from '../components/views/LearningHubView';
import { CareerGuidanceView } from '../components/views/CareerGuidanceView';
import { AcademicHistoryView } from '../components/views/AcademicHistoryView';
import { useAuth } from '../context/AuthContext';

export const DashboardLayout: React.FC = () => {
  const { user } = useAuth();
  const [data, setData] = useState(OPTION_B_DATA);
  const [currentTab, setCurrentTab] = useState<NavTab>(() => {
    if (user?.role === 'ADMIN' || user?.role === 'DEPT_ADMIN') return 'admin-overview';
    if (user?.role === 'FACULTY') return 'faculty-overview';
    return 'dashboard';
  });
  const [isSidebarOpen, setIsSidebarOpen] = useState(false);
  const [searchQuery, setSearchQuery] = useState('');
  const [selectedYear, setSelectedYear] = useState(() => user?.titleOrYear || 'FE (2025 - 26)');
  const [facultyBatch, setFacultyBatch] = useState(() => {
    const dept = user?.department?.toLowerCase() || '';
    const deptCode = dept.includes('robot')
      ? 'Robo'
      : dept.includes('it') || dept.includes('information')
      ? 'IT'
      : dept.includes('ai')
      ? 'AIDS'
      : dept.includes('telecom') || dept.includes('entc')
      ? 'ENTC'
      : 'Comp';
    return `TE ${deptCode} - Div B`;
  });

  React.useEffect(() => {
    if (user?.titleOrYear) {
      setSelectedYear(user.titleOrYear);
    }
    if (user?.department) {
      const dept = user.department.toLowerCase();
      const deptCode = dept.includes('robot')
        ? 'Robo'
        : dept.includes('it') || dept.includes('information')
        ? 'IT'
        : dept.includes('ai')
        ? 'AIDS'
        : dept.includes('telecom') || dept.includes('entc')
        ? 'ENTC'
        : 'Comp';
      setFacultyBatch(`TE ${deptCode} - Div B`);
    }
  }, [user?.titleOrYear, user?.department]);

  // If user is not authenticated, render Login Page
  if (!user) {
    return <LoginPage onLoginSuccess={() => setCurrentTab('dashboard')} />;
  }

  const handleToggleTask = (taskId: string) => {
    setData((prev) => {
      const updatedTasks = prev.upcomingTasks.map((t) => {
        if (t.id === taskId) {
          const nextStatus = t.status === 'Completed' ? 'Pending' : 'Completed';
          return { ...t, status: nextStatus as 'Pending' | 'Completed' };
        }
        return t;
      });

      const pendingCount = updatedTasks.filter((t) => t.status === 'Pending').length;
      const completedCount = updatedTasks.filter((t) => t.status === 'Completed').length;
      const baseMastered = 24;
      const newTopicsMastered = Math.min(prev.metrics.totalTopics, baseMastered + completedCount);

      return {
        ...prev,
        upcomingTasks: updatedTasks,
        metrics: {
          ...prev.metrics,
          pendingTasksCount: pendingCount,
          topicsMastered: newTopicsMastered,
          overallProgressPercent: Math.round((newTopicsMastered / prev.metrics.totalTopics) * 100)
        }
      };
    });
  };

  const renderActiveView = () => {
    // 1. If active role is FACULTY
    if (user.role === 'FACULTY') {
      switch (currentTab) {
        case 'faculty-overview':
        case 'faculty-students':
          return (
            <FacultyDashboardPage
              searchQuery={searchQuery}
              selectedBatch={facultyBatch}
              onBatchChange={setFacultyBatch}
            />
          );
        case 'diagnostics':
          return <FacultyDiagnosticsView />;
        case 'faculty-interventions':
          return <FacultyInterventionsView />;
        case 'faculty-grades':
          return <FacultyGradesView />;
        case 'academic-history':
          return <FacultyLongitudinalView />;
        default:
          return (
            <FacultyDashboardPage
              searchQuery={searchQuery}
              selectedBatch={facultyBatch}
              onBatchChange={setFacultyBatch}
            />
          );
      }
    }

    // 2. If active role is ADMIN or DEPT_ADMIN
    if (user.role === 'ADMIN' || user.role === 'DEPT_ADMIN') {
      return (
        <AdminDashboardPage
          currentTab={currentTab}
          onSelectTab={setCurrentTab}
          searchQuery={searchQuery}
        />
      );
    }

    // 3. If active role is STUDENT
    switch (currentTab) {
      case 'dashboard':
        return <DashboardPage searchQuery={searchQuery} />;
      case 'diagnostics':
        return <DiagnosticsView />;
      case 'tasks':
        return <TasksView tasks={data.upcomingTasks} onToggleTask={handleToggleTask} />;
      case 'progress':
        return <ProgressView />;
      case 'reassessment':
        return <ReassessmentView />;
      case 'learning-hub':
        return (
          <LearningHubView
            opportunities={data.learningOpportunities}
            onExplore={() => {}}
          />
        );
      case 'career-guidance':
        return <CareerGuidanceView />;
      case 'academic-history':
        return <AcademicHistoryView onNavigateTab={(t) => setCurrentTab(t as NavTab)} />;
      default:
        return <DashboardPage searchQuery={searchQuery} />;
    }
  };

  return (
    <div className="min-h-screen bg-[#F7F7F4] flex flex-col font-sans">
      <Navbar
        data={data}
        onToggleSidebar={() => setIsSidebarOpen(!isSidebarOpen)}
        isSidebarOpen={isSidebarOpen}
        searchQuery={searchQuery}
        onSearchChange={setSearchQuery}
        onNavigateLogin={() => {}}
      />

      <div className="flex-1 flex">
        <Sidebar
          currentTab={currentTab}
          onSelectTab={(tab) => {
            setCurrentTab(tab);
            window.scrollTo({ top: 0, behavior: 'smooth' });
          }}
          isOpen={isSidebarOpen}
          onCloseMobile={() => setIsSidebarOpen(false)}
          selectedYear={selectedYear}
          onYearChange={setSelectedYear}
          selectedBatch={facultyBatch}
          onBatchChange={setFacultyBatch}
        />

        <main className="flex-1 p-4 md:p-6 lg:p-7 overflow-y-auto">
          {renderActiveView()}
        </main>
      </div>
    </div>
  );
};
