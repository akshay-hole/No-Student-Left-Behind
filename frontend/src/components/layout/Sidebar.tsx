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
  Calculator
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
  // Faculty & Admin tabs
  | 'faculty-overview'
  | 'faculty-students'
  | 'faculty-interventions'
  | 'faculty-grades'
  | 'admin-overview'
  | 'admin-students'
  | 'admin-faculty'
  | 'admin-departments'
  | 'admin-curriculum'
  | 'admin-assessments'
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
    { id: 'diagnostics' as NavTab, label: 'Diagnostics & Clusters', icon: Stethoscope },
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
    { id: 'admin-audit' as NavTab, label: 'Security & Audit Logs', icon: Terminal },
    { id: 'admin-settings' as NavTab, label: 'System Settings', icon: Settings },
  ];

  const activeNavItems = 
    currentRole === 'STUDENT'
      ? studentNavItems
      : currentRole === 'FACULTY'
      ? facultyNavItems
      : adminNavItems;

  const standardYears = [
    'FE (2025 - 26)',
    'SE (2025 - 26)',
    'TE (2025 - 26)',
    'BE (2025 - 26)'
  ];
  const yearOptions = standardYears.includes(selectedYear)
    ? standardYears
    : [selectedYear, ...standardYears];

  const deptCode = user?.department?.toLowerCase().includes('robot')
    ? 'Robo'
    : user?.department?.toLowerCase().includes('it') || user?.department?.toLowerCase().includes('information')
    ? 'IT'
    : user?.department?.toLowerCase().includes('ai')
    ? 'AIDS'
    : user?.department?.toLowerCase().includes('telecom') || user?.department?.toLowerCase().includes('entc')
    ? 'ENTC'
    : 'Comp';

  const facultyCohortOptions = [
    `TE ${deptCode} - Div B`,
    `TE ${deptCode} - Div A`,
    `SE ${deptCode} - Div B`,
    `SE ${deptCode} - Div A`,
    `BE ${deptCode} - Div B`,
    `BE ${deptCode} - Div A`,
    'All Authorized Cohorts'
  ];

  const adminSessionOptions = [
    'AY 2025 - 2026 Active',
    'AY 2024 - 2025 Archived'
  ];

  return (
    <>
      {/* Mobile Backdrop */}
      {isOpen && (
        <div 
          onClick={onCloseMobile}
          className="fixed inset-0 bg-black/20 z-20 md:hidden backdrop-blur-xs"
        />
      )}

      {/* Persistent Sidebar */}
      <aside className={`
        fixed md:sticky top-0 md:top-[57px] left-0 h-screen md:h-[calc(100vh-57px)]
        w-64 bg-[#F7F7F4] border-r border-[#E2E2DE] p-4 flex flex-col justify-between
        z-30 transition-transform duration-200 ease-in-out
        ${isOpen ? 'translate-x-0' : '-translate-x-full md:translate-x-0'}
      `}>
        {/* Navigation Items */}
        <div className="space-y-1 pt-2 overflow-y-auto">
          <div className="text-[10px] font-bold text-[#737775] uppercase px-3 pb-1 tracking-wider">
            {currentRole === 'STUDENT'
              ? 'Student Navigation'
              : currentRole === 'FACULTY'
              ? 'Advisor Navigation'
              : 'Governance Navigation'}
          </div>

          {activeNavItems.map((item) => {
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
                  w-full flex items-center gap-3 px-3.5 py-2.5 rounded-lg text-xs font-medium transition-all text-left relative group cursor-pointer
                  ${isActive 
                    ? 'text-jit-red font-semibold bg-white shadow-xs' 
                    : 'text-[#454746] hover:text-[#1E1F20] hover:bg-[#E5E5E2]/60'
                  }
                `}
              >
                {isActive && (
                  <span className="absolute left-0 top-1.5 bottom-1.5 w-1 bg-jit-red rounded-r-md" />
                )}
                <Icon className={`w-4 h-4 transition-colors ${isActive ? 'text-jit-red' : 'text-[#737775] group-hover:text-[#454746]'}`} />
                <span>{item.label}</span>
              </button>
            );
          })}
        </div>

        {/* Bottom Section: Stage / Scope Selector & Quote */}
        <div className="pt-4 border-t border-[#E2E2DE] space-y-4">
          <div>
            <label className="block text-[11px] font-semibold text-[#737775] mb-1.5 uppercase tracking-wider">
              {currentRole === 'STUDENT'
                ? 'Academic Stage'
                : currentRole === 'FACULTY'
                ? 'Assigned Batch'
                : 'Session Period'}
            </label>
            <div className="relative">
              {currentRole === 'STUDENT' ? (
                <select
                  value={selectedYear}
                  onChange={(e) => onYearChange(e.target.value)}
                  className="w-full appearance-none bg-white border border-[#E2E2DE] hover:border-[#C8C8C4] rounded-lg px-3 py-2 text-xs font-medium text-[#1E1F20] focus:outline-none focus:ring-1 focus:ring-jit-red cursor-pointer"
                >
                  {yearOptions.map((opt) => (
                    <option key={opt} value={opt}>
                      Stage: {opt}
                    </option>
                  ))}
                </select>
              ) : currentRole === 'FACULTY' ? (
                <select
                  value={selectedBatch || `TE ${deptCode} - Div B`}
                  onChange={(e) => onBatchChange?.(e.target.value)}
                  className="w-full appearance-none bg-white border border-[#E2E2DE] hover:border-[#C8C8C4] rounded-lg px-3 py-2 text-xs font-medium text-[#1E1F20] focus:outline-none focus:ring-1 focus:ring-academic-green-dark cursor-pointer"
                >
                  {facultyCohortOptions.map((opt) => (
                    <option key={opt} value={opt}>
                      {opt}
                    </option>
                  ))}
                </select>
              ) : (
                <select
                  defaultValue="AY 2025 - 2026 Active"
                  className="w-full appearance-none bg-white border border-[#E2E2DE] hover:border-[#C8C8C4] rounded-lg px-3 py-2 text-xs font-medium text-[#1E1F20] focus:outline-none focus:ring-1 focus:ring-jit-red cursor-pointer"
                >
                  {adminSessionOptions.map((opt) => (
                    <option key={opt} value={opt}>
                      {opt}
                    </option>
                  ))}
                </select>
              )}
              <ChevronDown className="w-3.5 h-3.5 text-[#737775] absolute right-3 top-1/2 -translate-y-1/2 pointer-events-none" />
            </div>
          </div>

          <div className="bg-white/70 border border-[#E2E2DE] rounded-xl p-3 text-center shadow-2xs">
            <Quote className="w-3.5 h-3.5 text-jit-red mx-auto mb-1 opacity-70" />
            <p className="text-[11px] italic text-[#454746] leading-relaxed">
              {currentRole === 'STUDENT'
                ? '"Consistent daily progress today, greater career opportunities tomorrow."'
                : currentRole === 'FACULTY'
                ? '"Timely academic diagnosis prevents final-year engineering backlog."'
                : '"Institutional longitudinal memory ensures no student is left behind."'}
            </p>
          </div>
        </div>
      </aside>
    </>
  );
};
