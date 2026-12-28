import React, { useState } from 'react';
import { Navbar } from '../components/layout/Navbar';
import { Sidebar } from '../components/layout/Sidebar';
import type { NavTab } from '../components/layout/Sidebar';
import { createEmptyDashboardData } from '../services/mockOptionBData';
const DashboardPage = React.lazy(() => import('../pages/DashboardPage').then(m => ({ default: m.DashboardPage })));
const FacultyDashboardPage = React.lazy(() => import('../pages/FacultyDashboardPage').then(m => ({ default: m.FacultyDashboardPage })));
const AdminDashboardPage = React.lazy(() => import('../pages/AdminDashboardPage').then(m => ({ default: m.AdminDashboardPage })));
import { LoginPage } from '../pages/LoginPage';
const DiagnosticsView = React.lazy(() => import('../components/views/DiagnosticsView').then(m => ({ default: m.DiagnosticsView })));
const FacultyDiagnosticsView = React.lazy(() => import('../components/faculty/FacultyDiagnosticsView').then(m => ({ default: m.FacultyDiagnosticsView })));
const FacultyInterventionsView = React.lazy(() => import('../components/faculty/FacultyInterventionsView').then(m => ({ default: m.FacultyInterventionsView })));
const FacultyGradesView = React.lazy(() => import('../components/faculty/FacultyGradesView').then(m => ({ default: m.FacultyGradesView })));
const FacultyLongitudinalView = React.lazy(() => import('../components/faculty/FacultyLongitudinalView').then(m => ({ default: m.FacultyLongitudinalView })));
const FacultyExamTrackerView = React.lazy(() => import('../components/faculty/FacultyExamTrackerView').then(m => ({ default: m.FacultyExamTrackerView })));
const FacultyAllocations = React.lazy(() => import('../components/admin/FacultyAllocations'));
const Escalations = React.lazy(() => import('../components/tasks/Escalations'));
const TaskBoard = React.lazy(() => import('../components/tasks/TaskBoard').then(m => ({ default: m.TaskBoard })));
const TasksView = React.lazy(() => import('../components/views/TasksView').then(m => ({ default: m.TasksView })));
const ProgressView = React.lazy(() => import('../components/views/ProgressView').then(m => ({ default: m.ProgressView })));
const ReassessmentView = React.lazy(() => import('../components/views/ReassessmentView').then(m => ({ default: m.ReassessmentView })));
const LearningHubView = React.lazy(() => import('../components/views/LearningHubView').then(m => ({ default: m.LearningHubView })));
const CareerGuidanceView = React.lazy(() => import('../components/views/CareerGuidanceView').then(m => ({ default: m.CareerGuidanceView })));
const AcademicHistoryView = React.lazy(() => import('../components/views/AcademicHistoryView').then(m => ({ default: m.AcademicHistoryView })));
const StudentExamAssessmentsView = React.lazy(() => import('../components/student/StudentExamAssessmentsView').then(m => ({ default: m.StudentExamAssessmentsView })));
import { useAuth } from '../context/AuthContext';
const FacultyAttendanceView = React.lazy(() => import('../components/faculty/FacultyAttendanceView').then(m => ({ default: m.FacultyAttendanceView })));
const StudentAttendanceView = React.lazy(() => import('../components/student/StudentAttendanceView').then(m => ({ default: m.StudentAttendanceView })));
const QuestionBankView = React.lazy(() => import('../components/faculty/QuestionBankView').then(m => ({ default: m.QuestionBankView })));
const OpportunityCatalogView = React.lazy(() => import('../components/faculty/OpportunityCatalogView').then(m => ({ default: m.OpportunityCatalogView })));
import { ChangePasswordModal } from '../components/layout/ChangePasswordModal';
import { PageTransition } from '../components/ui/PageTransition';
import { ScrollToTopButton } from '../components/ui/ScrollToTopButton';
import { toast } from 'sonner';

export const TAB_TO_PATH: Record<NavTab, string> = {
  // Student views
  'dashboard': '/student/dashboard',
  'exam-assessments': '/student/exam-assessments',
  'attendance': '/student/attendance',
  'diagnostics': '/student/diagnostics',
  'assignments': '/student/assignments',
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
  'faculty-tasks': '/faculty/tasks',
  'faculty-interventions': '/faculty/interventions',
  'faculty-grades': '/faculty/grades',
  'faculty-attendance': '/faculty/attendance',
  'faculty-question-bank': '/faculty/question-bank',
  'faculty-opportunities': '/faculty/opportunities',
  // Admin & Department Admin views
  'admin-overview': '/admin/overview',
  'admin-students': '/admin/students',
  'admin-faculty': '/admin/faculty',
  'admin-allocations': '/admin/allocations',
  'admin-marks': '/admin/marks',
  'admin-departments': '/admin/departments',
  'admin-curriculum': '/admin/curriculum',
  'admin-assessments': '/admin/assessments',
  'admin-question-bank': '/admin/question-bank',
  'admin-opportunities': '/admin/opportunities',
  'admin-attendance': '/admin/attendance',
  'admin-escalations': '/admin/task-escalations',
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
              const firstName = String(u.name || '').trim().split(/\s+/)[0];
              toast.success(firstName ? `Welcome back, ${firstName}` : 'Signed in', {
                description: 'Tip: press Ctrl K (⌘K on Mac) to jump to any page.',
              });
              const path = u.role === 'ADMIN' || u.role === 'DEPT_ADMIN'
                ? '/admin/overview'
                : u.role === 'FACULTY'
                ? '/faculty/students'
                : '/student/dashboard';
              window.history.pushState({}, '', path);
            } catch { /* Storage may be unavailable. */ }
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
        case 'faculty-tasks':
          return <TaskBoard faculty />;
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
      if (currentTab === 'admin-marks' && user.role === 'DEPT_ADMIN') return <FacultyGradesView departmentMode />;
      if (currentTab === 'admin-allocations') return <FacultyAllocations />;
      if (currentTab === 'admin-escalations') return <Escalations />;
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
      case 'assignments':
        return <TaskBoard />;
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
        currentTab={currentTab}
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
          <React.Suspense fallback={<div className="p-6 text-sm" role="status">Loading page…</div>}>
            <PageTransition transitionKey={currentTab}>{renderActiveView()}</PageTransition>
          </React.Suspense>
        </main>
        <ScrollToTopButton scrollRef={mainRef} />
      </div>

      {/* Accounts created by staff or CSV import must replace their temporary password first. */}
      {user.passwordChangeRequired && <ChangePasswordModal required />}
    </div>
  );
};
