import React from 'react';
import { 
  BookOpen, 
  Stethoscope, 
  ClipboardCheck, 
  TrendingUp, 
  RotateCw, 
  GraduationCap, 
  Compass, 
  History,
  ChevronDown,
  Quote,
  Users,
  ShieldCheck,
  FileSpreadsheet,
  Terminal,
  Settings,
  AlertTriangle,
  Building2,
  Calculator,
  CalendarCheck,
  Library,
  Award
} from 'lucide-react';
import { useAuth } from '../../context/AuthContext';

export type NavTab = 
  | 'dashboard' 
  | 'diagnostics' 
  | 'tasks' 
  | 'progress' 
  | 'reassessment' 
  | 'learning-hub' 
  | 'career-guidance' 
  | 'academic-history'
  | 'exam-assessments'
  | 'attendance'
  // Faculty & Admin tabs
  | 'faculty-overview'
  | 'faculty-students'
  | 'faculty-interventions'
  | 'faculty-grades'
  | 'faculty-assignments'
  | 'faculty-attendance'
  | 'faculty-question-bank'
  | 'faculty-opportunities'
  | 'admin-overview'
  | 'admin-students'
  | 'admin-faculty'
  | 'admin-departments'
  | 'admin-curriculum'
  | 'admin-assessments'
  | 'admin-question-bank'
  | 'admin-opportunities'
  | 'admin-attendance'
  | 'admin-audit'
  | 'admin-settings';

interface SidebarProps {
  currentTab: NavTab;
  onSelectTab: (tab: NavTab) => void;
  isOpen: boolean;
  onCloseMobile?: () => void;
  selectedYear: string;
  onYearChange: (year: string) => void;
  selectedBatch?: string;
  onBatchChange?: (batch: string) => void;
}

export const Sidebar: React.FC<SidebarProps> = ({
  currentTab,
  onSelectTab,
  isOpen,
  onCloseMobile,
  selectedYear,
  onYearChange,
  selectedBatch,
  onBatchChange
}) => {
  const { user } = useAuth();
  const currentRole = user?.role || 'STUDENT';

  // Role-specific navigation arrays
  const studentNavItems = [
    { id: 'dashboard' as NavTab, label: 'Dashboard Overview', icon: BookOpen },
    { id: 'exam-assessments' as NavTab, label: 'Exam Results & Remedial', icon: FileSpreadsheet },
    { id: 'attendance' as NavTab, label: 'My Attendance', icon: CalendarCheck },
    { id: 'diagnostics' as NavTab, label: 'Diagnostic Tests', icon: Stethoscope },
    { id: 'tasks' as NavTab, label: 'Daily Micro-Tasks', icon: ClipboardCheck },
    { id: 'progress' as NavTab, label: 'Academic & Points', icon: TrendingUp },
    { id: 'reassessment' as NavTab, label: 'Re-assessment Hub', icon: RotateCw },
    { id: 'learning-hub' as NavTab, label: 'Learning Hub', icon: GraduationCap },
    { id: 'career-guidance' as NavTab, label: 'Career Guidance (BE)', icon: Compass },
    { id: 'academic-history' as NavTab, label: '4-Year Transcript', icon: History },
  ];

  const facultyNavItems = [
    { id: 'faculty-overview' as NavTab, label: 'Cohort Overview', icon: BookOpen },
    { id: 'faculty-students' as NavTab, label: 'Authorized Students', icon: Users },
    { id: 'faculty-attendance' as NavTab, label: 'Attendance & Alerts', icon: CalendarCheck },
    { id: 'faculty-assignments' as NavTab, label: 'Exam Results & Remedial Tracker', icon: ClipboardCheck },
    { id: 'diagnostics' as NavTab, label: 'Diagnostics & Clusters', icon: Stethoscope },
    { id: 'faculty-question-bank' as NavTab, label: 'Question Bank', icon: Library },
    { id: 'faculty-opportunities' as NavTab, label: 'Learning Opportunities', icon: Award },
    { id: 'faculty-interventions' as NavTab, label: 'At-Risk Interventions', icon: AlertTriangle },
    { id: 'faculty-grades' as NavTab, label: 'Official Grade Sheet', icon: FileSpreadsheet },
    { id: 'academic-history' as NavTab, label: 'Longitudinal Profiles', icon: History },
  ];

  const adminNavItems = [
    { id: 'admin-overview' as NavTab, label: 'Institutional Console', icon: ShieldCheck },
    { id: 'admin-students' as NavTab, label: 'Student Management', icon: GraduationCap },
    { id: 'admin-faculty' as NavTab, label: 'Faculty Management', icon: Users },
    { id: 'admin-departments' as NavTab, label: 'Departments & HODs', icon: Building2 },
    { id: 'admin-curriculum' as NavTab, label: 'Curriculum & Syllabus', icon: BookOpen },
    { id: 'admin-assessments' as NavTab, label: 'Assessment Schemes', icon: Calculator },
    { id: 'admin-question-bank' as NavTab, label: 'Question Bank', icon: Library },
    { id: 'admin-opportunities' as NavTab, label: 'Learning Opportunities', icon: Award },
    { id: 'admin-attendance' as NavTab, label: 'Attendance & Corrections', icon: CalendarCheck },
    { id: 'admin-audit' as NavTab, label: 'Security & Audit Logs', icon: Terminal },
    { id: 'admin-settings' as NavTab, label: 'System Settings', icon: Settings },
  ];

  const navItems = currentRole === 'ADMIN'
    ? adminNavItems
    : currentRole === 'DEPT_ADMIN'
    ? adminNavItems.filter((item) => item.id !== 'admin-departments')
    : currentRole === 'FACULTY' 
    ? facultyNavItems 
    : studentNavItems;

  const academicStages = [
    'FE (2025 - 26)',
    'SE (2025 - 26)',
    'TE (2025 - 26)',
    'BE (2025 - 26)'
  ];

  const deptName = user?.department || 'Computer Engineering';
  const getDeptShortName = (d: string) => {
    const lower = d.toLowerCase();
    if (lower.includes('robot')) return 'Robotics';
    if (lower.includes('ai') || lower.includes('data')) return 'AIDS';
    if (lower.includes('information') || lower.includes('it')) return 'IT';
    if (lower.includes('mech')) return 'Mech';
    if (lower.includes('civil')) return 'Civil';
    if (lower.includes('entc') || lower.includes('telecom') || lower.includes('elec')) return 'ENTC';
    return 'Comp';
  };
  const shortDept = getDeptShortName(deptName);

  const facultyBatches = [
    'All Authorized Cohorts',
    ...['FE', 'SE', 'TE', 'BE'].flatMap((y) => [`${y} ${shortDept} - Div A`, `${y} ${shortDept} - Div B`])
  ];

  return (
    <>
      {/* Mobile backdrop */}
      {isOpen && (
        <div 
          className="fixed inset-0 bg-black/40 z-40 md:hidden"
          onClick={onCloseMobile}
        />
      )}

      <aside className={`
        fixed md:static inset-y-0 left-0 z-40 shrink-0 h-full overflow-y-auto
        w-64 bg-[#FBFBFA] border-r border-[#E2E2DE] flex flex-col justify-between
        transform transition-transform duration-200 ease-in-out
        ${isOpen ? 'translate-x-0' : '-translate-x-full md:translate-x-0'}
      `}>
        <div className="p-4 flex flex-col min-h-full">
          {/* Role-specific section label */}
          <div className="mb-2 px-3 flex items-center justify-between">
            <span className="text-[10px] font-bold tracking-wider text-[#737775] uppercase">
              {currentRole === 'ADMIN' || currentRole === 'DEPT_ADMIN' 
                ? 'Institutional Governance' 
                : currentRole === 'FACULTY' 
                ? 'Faculty Instruction' 
                : 'Student Navigation'}
            </span>
            {currentRole !== 'STUDENT' && (
              <span className="text-[10px] font-bold px-1.5 py-0.5 rounded bg-jit-red-light text-jit-red uppercase tracking-wide">
                {currentRole}
              </span>
            )}
          </div>

          {/* Navigation Links */}
          <nav className="space-y-1 mb-4 flex-1">
            {navItems.map((item) => {
              const Icon = item.icon;
              const isActive = currentTab === item.id;
              return (
                <button
                  key={item.id}
                  onClick={() => {
                    onSelectTab(item.id);
                    if (onCloseMobile) onCloseMobile();
                  }}
                  className={`
                    w-full flex items-center gap-3 px-3.5 py-2.5 rounded-xl text-xs font-semibold
                    transition-all duration-150 cursor-pointer text-left
                    ${isActive 
                      ? 'bg-white text-jit-red shadow-2xs border-l-3 border-jit-red font-bold' 
                      : 'text-[#454746] hover:bg-[#F0F0EC] hover:text-[#1E1F20]'}
                  `}
                >
                  <Icon className={`w-4 h-4 shrink-0 ${isActive ? 'text-jit-red' : 'text-[#737775]'}`} />
                  <span className="truncate">{item.label}</span>
                </button>
              );
            })}
          </nav>

          {/* Filter Dropdown Area */}
          <div className="pt-3 border-t border-[#E2E2DE] mb-3">
            {currentRole === 'FACULTY' ? (
              <div>
                <label className="text-[10px] font-bold tracking-wider text-[#737775] uppercase block mb-1.5 px-1">
                  Active Instruction Cohort
                </label>
                <div className="relative">
                  <select 
                    value={selectedBatch}
                    onChange={(e) => onBatchChange && onBatchChange(e.target.value)}
                    aria-label="Active Instruction Cohort"
                    className="w-full appearance-none bg-white border border-[#E2E2DE] rounded-xl px-3 py-2 text-xs font-medium text-[#1E1F20] focus:outline-none focus:border-jit-red shadow-2xs cursor-pointer"
                  >
                    {facultyBatches.map(batch => (
                      <option key={batch} value={batch}>{batch}</option>
                    ))}
                  </select>
                  <ChevronDown className="w-3.5 h-3.5 text-[#737775] absolute right-3 top-2.5 pointer-events-none" />
                </div>
              </div>
            ) : currentRole === 'STUDENT' ? (
              <div>
                <label className="text-[10px] font-bold tracking-wider text-[#737775] uppercase block mb-1.5 px-1">
                  Academic Stage
                </label>
                <div className="relative">
                  <select 
                    value={selectedYear}
                    onChange={(e) => onYearChange(e.target.value)}
                    aria-label="Academic Stage"
                    className="w-full appearance-none bg-white border border-[#E2E2DE] rounded-xl px-3 py-2 text-xs font-medium text-[#1E1F20] focus:outline-none focus:border-jit-red shadow-2xs cursor-pointer"
                  >
                    {academicStages.map(stage => (
                      <option key={stage} value={stage}>Stage: {stage}</option>
                    ))}
                  </select>
                  <ChevronDown className="w-3.5 h-3.5 text-[#737775] absolute right-3 top-2.5 pointer-events-none" />
                </div>
              </div>
            ) : (
              <div className="px-1 text-[11px] text-[#737775] font-mono">
                System Mode: Super Administrator
              </div>
            )}
          </div>

          {/* Institutional Quote card */}
          <div className="bg-white/80 rounded-xl p-3 border border-[#E2E2DE] shadow-2xs">
            <div className="flex items-center justify-between mb-1">
              <Quote className="w-3.5 h-3.5 text-jit-red" />
              <span className="text-[10px] font-bold text-academic-green-dark bg-academic-green-light px-1.5 py-0.5 rounded">
                Autonomous
              </span>
            </div>
            <p className="text-[11px] italic text-[#454746] leading-relaxed">
              {currentRole === 'STUDENT' 
                ? '"Consistent daily progress today, greater career opportunities tomorrow."'
                : currentRole === 'FACULTY'
                ? '"Early diagnostic intervention ensures zero academic backlogs across our cohorts."'
                : '"Institutional standards driven by transparent diagnostic metrics."'}
            </p>
          </div>
        </div>
      </aside>
    </>
  );
};
