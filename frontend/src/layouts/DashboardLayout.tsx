import React, { useState } from 'react';
import { Navbar } from '../components/layout/Navbar';
import { Sidebar } from '../components/layout/Sidebar';
import type { NavTab } from '../components/layout/Sidebar';
import { createEmptyDashboardData } from '../services/mockOptionBData';
import { DashboardPage } from '../pages/DashboardPage';
import { FacultyDashboardPage } from '../pages/FacultyDashboardPage';
import { AdminDashboardPage } from '../pages/AdminDashboardPage';
import { LoginPage } from '../pages/LoginPage';
import { DiagnosticsView } from '../components/views/DiagnosticsView';
import { FacultyDiagnosticsView } from '../components/faculty/FacultyDiagnosticsView';
import { FacultyInterventionsView } from '../components/faculty/FacultyInterventionsView';
import { FacultyGradesView } from '../components/faculty/FacultyGradesView';
import { FacultyLongitudinalView } from '../components/faculty/FacultyLongitudinalView';
import { FacultyExamTrackerView } from '../components/faculty/FacultyExamTrackerView';
import { TasksView } from '../components/views/TasksView';
import { ProgressView } from '../components/views/ProgressView';
import { ReassessmentView } from '../components/views/ReassessmentView';
import { LearningHubView } from '../components/views/LearningHubView';
import { CareerGuidanceView } from '../components/views/CareerGuidanceView';
import { AcademicHistoryView } from '../components/views/AcademicHistoryView';
import { StudentExamAssessmentsView } from '../components/student/StudentExamAssessmentsView';
import { useAuth } from '../context/AuthContext';
import { FacultyAttendanceView } from '../components/faculty/FacultyAttendanceView';
import { StudentAttendanceView } from '../components/student/StudentAttendanceView';
import { QuestionBankView } from '../components/faculty/QuestionBankView';
import { OpportunityCatalogView } from '../components/faculty/OpportunityCatalogView';
import { ChangePasswordModal } from '../components/layout/ChangePasswordModal';

export const TAB_TO_PATH: Record<NavTab, string> = {
  // Student views
  'dashboard': '/student/dashboard',
  'exam-assessments': '/student/exam-assessments',
  'attendance': '/student/attendance',
  'diagnostics': '/student/diagnostics',
  'tasks': '/student/tasks',
  'progress': '/student/progress',
  'reassessment': '/student/reassessment',
  'learning-hub': '/student/learning-hub',
  'career-guidance': '/student/career-guidance',
  'academic-history': '/student/academic-history',
  // Faculty views
  'faculty-overview': '/faculty/overview',
  'faculty-students': '/faculty/students',
  'faculty-assignments': '/faculty/assignments',
  'faculty-interventions': '/faculty/interventions',
  'faculty-grades': '/faculty/grades',
  'faculty-attendance': '/faculty/attendance',
  'faculty-question-bank': '/faculty/question-bank',
  'faculty-opportunities': '/faculty/opportunities',
  // Admin & Department Admin views
  'admin-overview': '/admin/overview',
  'admin-students': '/admin/students',
  'admin-faculty': '/admin/faculty',
  'admin-departments': '/admin/departments',
  'admin-curriculum': '/admin/curriculum',
  'admin-assessments': '/admin/assessments',
  'admin-question-bank': '/admin/question-bank',
  'admin-opportunities': '/admin/opportunities',
  'admin-attendance': '/admin/attendance',
  'admin-audit': '/admin/audit',
  'admin-settings': '/admin/settings',
};

export const PATH_TO_TAB: Record<string, NavTab> = Object.entries(TAB_TO_PATH).reduce((acc, [tab, path]) => {
  acc[path] = tab as NavTab;
  return acc;
}, {} as Record<string, NavTab>);

/**
 * Auth gate. The signed-in workspace is a separate component keyed by user, so every
 * login mounts it fresh: hook order stays stable across login/logout (no blank screen)
 * and per-user UI state (tab, year, batch) never leaks between accounts.
 */
export const DashboardLayout: React.FC = () => {
  const { user } = useAuth();

  if (!user) {
    return (
      <LoginPage
        onLoginSuccess={() => {
          const stored = localStorage.getItem('nslb_user');
          if (stored) {
            try {
              const u = JSON.parse(stored);
              const path = u.role === 'ADMIN' || u.role === 'DEPT_ADMIN'
                ? '/admin/overview'
                : u.role === 'FACULTY'
                ? '/faculty/students'
                : '/student/dashboard';
              window.history.pushState({}, '', path);
            } catch (ignored) {}
          }
        }}
      />
    );
  }

  return <AuthenticatedLayout key={`${user.id}:${user.role}`} />;
};

const AuthenticatedLayout: React.FC = () => {
  const { user } = useAuth();
  const [data] = useState(() => createEmptyDashboardData(user));
  const mainRef = React.useRef<HTMLElement>(null);

  const getInitialTab = (): NavTab => {
    const currentPath = window.location.pathname;
    const mapped = PATH_TO_TAB[currentPath];
    if (mapped) {
      if (user?.role === 'ADMIN' || user?.role === 'DEPT_ADMIN') {
        if (mapped === 'admin-departments' && user?.role === 'DEPT_ADMIN') return 'admin-overview';
        if (mapped.startsWith('admin-')) return mapped;
        return 'admin-overview';
      }
      if (user?.role === 'FACULTY') {
        if (mapped.startsWith('faculty-') || mapped === 'diagnostics' || mapped === 'academic-history') return mapped;
        return 'faculty-students';
      }
      if (user?.role === 'STUDENT') {
        if (!mapped.startsWith('admin-') && !mapped.startsWith('faculty-')) return mapped;
        return 'dashboard';
      }
    }
    if (user?.role === 'ADMIN' || user?.role === 'DEPT_ADMIN') return 'admin-overview';
    if (user?.role === 'FACULTY') return 'faculty-students';
    return 'dashboard';
  };

  const [currentTab, setCurrentTab] = useState<NavTab>(getInitialTab);
  const [isSidebarOpen, setIsSidebarOpen] = useState(false);
  const [searchQuery, setSearchQuery] = useState('');
  const [selectedYear, setSelectedYear] = useState(() => user?.titleOrYear || 'FE (2025 - 26)');
  const [facultyBatch, setFacultyBatch] = useState('All Authorized Cohorts');

  // Updates the browser URL address bar dynamically as tabs change
  const handleSelectTab = (tab: NavTab) => {
    setCurrentTab(tab);
    const targetPath = TAB_TO_PATH[tab] || '/dashboard';
    if (window.location.pathname !== targetPath) {
      window.history.pushState({ tab }, '', targetPath);
    }
  };

  // Sync initial URL and support browser Back/Forward navigation with strict role-scoping
  React.useEffect(() => {
    if (!user) {
      if (window.location.pathname !== '/login') {
        window.history.replaceState({}, '', '/login');
      }
      return;
    }

    const currentPath = window.location.pathname;
    const mappedTab = PATH_TO_TAB[currentPath];
    let validTab: NavTab;

    if (user.role === 'ADMIN' || user.role === 'DEPT_ADMIN') {
      validTab = (mappedTab && mappedTab.startsWith('admin-')) ? mappedTab : 'admin-overview';
    } else if (user.role === 'FACULTY') {
      validTab = (mappedTab && (mappedTab.startsWith('faculty-') || mappedTab === 'diagnostics' || mappedTab === 'academic-history'))
        ? mappedTab 
        : 'faculty-students';
    } else {
      validTab = (mappedTab && !mappedTab.startsWith('admin-') && !mappedTab.startsWith('faculty-')) 
        ? mappedTab 
        : 'dashboard';
    }

    setCurrentTab(validTab);
    const targetPath = TAB_TO_PATH[validTab];
    if (currentPath !== targetPath) {
      window.history.replaceState({ tab: validTab }, '', targetPath);
    }

    const handlePopState = (event: PopStateEvent) => {
      const path = window.location.pathname;
      const tabFromPath = PATH_TO_TAB[path];
      if (tabFromPath) {
        if (user.role === 'ADMIN' || user.role === 'DEPT_ADMIN') {
          if (tabFromPath.startsWith('admin-')) setCurrentTab(tabFromPath);
        } else if (user.role === 'FACULTY') {
          if (tabFromPath.startsWith('faculty-') || tabFromPath === 'diagnostics' || tabFromPath === 'academic-history') {
            setCurrentTab(tabFromPath);
          }
        } else {
          if (!tabFromPath.startsWith('admin-') && !tabFromPath.startsWith('faculty-')) {
            setCurrentTab(tabFromPath);
          }
        }
      } else if (event.state?.tab) {
        setCurrentTab(event.state.tab);
      }
    };

    window.addEventListener('popstate', handlePopState);
    return () => window.removeEventListener('popstate', handlePopState);
  }, [user]);

  // All hooks are above this line; the gate in DashboardLayout guarantees a user here.
  if (!user) return null;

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
        case 'faculty-assignments':
          return <FacultyExamTrackerView />;
        case 'faculty-attendance':
          return <FacultyAttendanceView />;
        case 'faculty-question-bank':
          return <QuestionBankView />;
        case 'faculty-opportunities':
          return <OpportunityCatalogView />;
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
          onSelectTab={handleSelectTab}
          searchQuery={searchQuery}
        />
      );
    }

    // 3. If active role is STUDENT
    switch (currentTab) {
      case 'dashboard':
        return <DashboardPage searchQuery={searchQuery} onNavigateTab={(t) => handleSelectTab(t as NavTab)} />;
      case 'exam-assessments':
        return <StudentExamAssessmentsView />;
      case 'attendance':
        return <StudentAttendanceView />;
      case 'diagnostics':
        return <DiagnosticsView />;
      case 'tasks':
        return <TasksView />;
      case 'progress':
        return <ProgressView />;
      case 'reassessment':
        return <ReassessmentView />;
      case 'learning-hub':
        return <LearningHubView />;
      case 'career-guidance':
        return <CareerGuidanceView />;
      case 'academic-history':
        return <AcademicHistoryView onNavigateTab={(t) => handleSelectTab(t as NavTab)} />;
      default:
        return <DashboardPage searchQuery={searchQuery} onNavigateTab={(t) => handleSelectTab(t as NavTab)} />;
    }
  };

  return (
    <div className="h-screen overflow-hidden bg-[#F7F7F4] flex flex-col font-sans">
      <Navbar
        data={data}
        onToggleSidebar={() => setIsSidebarOpen(!isSidebarOpen)}
        isSidebarOpen={isSidebarOpen}
        searchQuery={searchQuery}
        onSearchChange={setSearchQuery}
        onNavigateLogin={() => {}}
        onNavigateTab={(tab) => {
          handleSelectTab(tab);
          mainRef.current?.scrollTo({ top: 0, behavior: 'smooth' });
        }}
      />

      <div className="flex-1 flex min-h-0 overflow-hidden">
        <Sidebar
          currentTab={currentTab}
          onSelectTab={(tab) => {
            handleSelectTab(tab);
            mainRef.current?.scrollTo({ top: 0, behavior: 'smooth' });
          }}
          isOpen={isSidebarOpen}
          onCloseMobile={() => setIsSidebarOpen(false)}
          selectedYear={selectedYear}
          onYearChange={setSelectedYear}
          selectedBatch={facultyBatch}
          onBatchChange={setFacultyBatch}
        />

        <main ref={mainRef} className="flex-1 h-full p-4 md:p-6 lg:p-7 overflow-y-auto">
          {renderActiveView()}
        </main>
      </div>

      {/* Accounts created by staff or CSV import must replace their temporary password first. */}
      {user.passwordChangeRequired && <ChangePasswordModal required />}
    </div>
  );
};
