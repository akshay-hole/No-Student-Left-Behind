import React from 'react';
import { ChevronDown, Quote } from 'lucide-react';
import { AnimatePresence, motion } from 'motion/react';
import { navItemsFor, type NavTab } from './navItems';
import { useAuth } from '../../context/AuthContext';

export type { NavTab } from './navItems';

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

  const navItems = navItemsFor(currentRole);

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
      <AnimatePresence>
        {isOpen && (
          <motion.div
            key="sidebar-backdrop"
            className="fixed inset-0 bg-black/40 backdrop-blur-xs z-40 md:hidden nslb-overlay"
            onClick={onCloseMobile}
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            transition={{ duration: 0.18 }}
          />
        )}
      </AnimatePresence>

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
          <nav className="space-y-1 mb-4 flex-1" aria-label="Main navigation">
            {navItems.map((item, index) => {
              const Icon = item.icon;
              const isActive = currentTab === item.id;
              return (
                <motion.button
                  key={item.id}
                  type="button"
                  aria-current={isActive ? 'page' : undefined}
                  onClick={() => {
                    onSelectTab(item.id);
                    if (onCloseMobile) onCloseMobile();
                  }}
                  initial={{ opacity: 0, x: -8 }}
                  animate={{ opacity: 1, x: 0 }}
                  transition={{ delay: 0.03 * index, duration: 0.25, ease: [0.16, 1, 0.3, 1] }}
                  whileTap={{ scale: 0.98 }}
                  className={`
                    group relative w-full flex items-center gap-3 px-3.5 py-2.5 rounded-xl text-xs
                    transition-colors duration-150 cursor-pointer text-left
                    ${isActive
                      ? 'text-jit-red font-bold'
                      : 'font-semibold text-[#454746] hover:bg-[#F0F0EC] hover:text-[#1E1F20]'}
                  `}
                >
                  {isActive && (
                    <motion.span
                      layoutId="sidebar-active"
                      className="absolute inset-0 rounded-xl bg-white shadow-xs border border-[#ECECE8]"
                      transition={{ type: 'spring', stiffness: 500, damping: 38 }}
                    >
                      <span className="absolute left-0 top-2 bottom-2 w-[3px] rounded-r-full bg-jit-red" />
                    </motion.span>
                  )}
                  <Icon
                    className={`relative w-4 h-4 shrink-0 transition-transform duration-200 group-hover:scale-110 ${isActive ? 'text-jit-red' : 'text-[#737775]'}`}
                  />
                  <span className="relative truncate">{item.label}</span>
                </motion.button>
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
