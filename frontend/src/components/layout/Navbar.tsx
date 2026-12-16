import React, { useState } from 'react';
import {
  Search,
  Bell,
  ChevronDown,
  Menu,
  X,
  CheckCircle2,
  LogOut,
  KeyRound
} from 'lucide-react';
import { useAuth } from '../../context/AuthContext';
import type { OptionBDashboardData } from '../../services/mockOptionBData';
import type { NavTab } from './Sidebar';
import { ChangePasswordModal } from './ChangePasswordModal';
import { useAttendanceNotices, type NoticeTone } from './useAttendanceNotices';
import { requestAttendanceView } from '../faculty/attendanceViewRequest';

interface NavbarProps {
  data: OptionBDashboardData;
  onToggleSidebar?: () => void;
  isSidebarOpen?: boolean;
  searchQuery: string;
  onSearchChange: (query: string) => void;
  onNavigateLogin?: () => void;
  onNavigateTab?: (tab: NavTab) => void;
}

const NOTICE_TONE: Record<NoticeTone, string> = {
  critical: 'border-l-jit-red',
  warning: 'border-l-amber-500',
  info: 'border-l-[#9A9C9A]',
  good: 'border-l-academic-green',
};

export const Navbar: React.FC<NavbarProps> = ({
  data,
  onToggleSidebar,
  isSidebarOpen,
  searchQuery,
  onSearchChange,
  onNavigateLogin,
  onNavigateTab
}) => {
  const { user, logout } = useAuth();
  const [showNotifications, setShowNotifications] = useState(false);
  const [showUserMenu, setShowUserMenu] = useState(false);
  const [showChangePassword, setShowChangePassword] = useState(false);
  const { notices, loaded: noticesLoaded, refresh: refreshNotices } = useAttendanceNotices(user?.role);

  const currentRole = user?.role || 'STUDENT';

  return (
    <>
    <header className="sticky top-0 z-30 bg-[#F7F7F4] border-b border-[#E2E2DE] px-4 md:px-6 py-2.5 font-sans">
      <div className="flex items-center justify-between gap-4">
        {/* Left: Mobile Toggle & Brand Logo */}
        <div className="flex items-center gap-3 min-w-[240px]">
          <button
            onClick={onToggleSidebar}
            className="p-1.5 rounded-md hover:bg-[#E5E5E2] text-[#454746] transition-colors focus:outline-none md:hidden cursor-pointer"
            aria-label="Toggle navigation"
          >
            {isSidebarOpen ? <X className="w-5 h-5" /> : <Menu className="w-5 h-5" />}
          </button>

          <div className="flex items-center gap-2.5">
            <div className="text-jit-red font-black tracking-tight text-2xl font-heading">
              JIT
            </div>
            <div className="border-l border-[#C8C8C4] pl-2.5 flex flex-col justify-center">
              <span className="text-[10px] tracking-wider font-bold text-[#1E1F20] leading-tight uppercase font-heading">
                Jawahar Institute
              </span>
              <span className="text-[9px] tracking-widest text-[#737775] font-medium uppercase">
                Of Technology
              </span>
            </div>
          </div>
        </div>

        {/* Center: Search Field */}
        <div className="flex-1 max-w-xl mx-2 hidden sm:block">
          <div className="relative">
            <Search className="w-4 h-4 text-[#737775] absolute left-3.5 top-1/2 -translate-y-1/2 pointer-events-none" />
            <input
              type="text"
              value={searchQuery}
              onChange={(e) => onSearchChange(e.target.value)}
              placeholder={
                currentRole === 'STUDENT'
                  ? 'Search subjects, topics, micro-tasks...'
                  : currentRole === 'FACULTY'
                  ? 'Search mentee name, roll number, topic...'
                  : 'Search user registry, departments, audit logs...'
              }
              className="w-full bg-[#E5E5E2]/70 hover:bg-[#E5E5E2] focus:bg-white text-xs text-[#1E1F20] placeholder-[#737775] rounded-full pl-9 pr-4 py-2 border border-transparent focus:border-[#C8C8C4] focus:outline-none transition-all"
            />
          </div>
        </div>

        {/* Right: Alerts & Profile */}
        <div className="flex items-center gap-2 md:gap-3 relative">

          {/* Notification Button */}
          <div className="relative">
            <button
              onClick={() => {
                if (!showNotifications) refreshNotices();
                setShowNotifications(!showNotifications);
              }}
              className="p-2 rounded-full hover:bg-[#E5E5E2] text-[#454746] transition-colors relative cursor-pointer"
              aria-label={notices.length > 0 ? `Notifications (${notices.length})` : 'Notifications'}
            >
              <Bell className="w-4 h-4" />
              {notices.length > 0 && (
                <span className="absolute top-1.5 right-1.5 w-2 h-2 bg-jit-red rounded-full ring-2 ring-[#F7F7F4]"></span>
              )}
            </button>

            {/* Notifications Dropdown */}
            {showNotifications && (
              <div className="absolute right-0 mt-2 w-80 bg-white rounded-xl shadow-lg border border-[#E2E2DE] p-3 z-50 animate-in fade-in slide-in-from-top-2">
                <div className="flex items-center justify-between pb-2 mb-2 border-b border-[#E2E2DE]">
                  <span className="font-semibold text-xs text-[#1E1F20] uppercase tracking-wider">
                    {currentRole === 'STUDENT' ? 'Attendance Alerts' : 'Attendance Follow-ups'}
                  </span>
                  {notices.length > 0 && (
                    <span className="text-[10px] bg-jit-red/10 text-jit-red px-2 py-0.5 rounded-full font-medium">{notices.length}</span>
                  )}
                </div>
                <div className="space-y-2 text-xs text-[#454746] max-h-80 overflow-y-auto">
                  {notices.length === 0 ? (
                    <p className="p-2 text-[11px] text-[#737775]">
                      {noticesLoaded ? 'Nothing needs your attention right now.' : 'Loading…'}
                    </p>
                  ) : (
                    notices.map((n) => (
                      <button
                        key={n.key}
                        type="button"
                        onClick={() => {
                          if (n.view) requestAttendanceView(n.view);
                          onNavigateTab?.(n.tab);
                          setShowNotifications(false);
                        }}
                        className={`w-full text-left p-2 bg-[#F7F7F4] hover:bg-[#EFEFEC] rounded-lg border-l-4 ${NOTICE_TONE[n.tone]} cursor-pointer`}
                      >
                        <p className="font-medium text-[#1E1F20]">{n.title}</p>
                        <p className="text-[11px] text-[#737775]">{n.text}</p>
                      </button>
                    ))
                  )}
                </div>
              </div>
            )}
          </div>

          {/* User Profile Pill */}
          <div className="relative">
            <button
              onClick={() => setShowUserMenu(!showUserMenu)}
              className="flex items-center gap-2.5 pl-1.5 pr-2 py-1 rounded-full hover:bg-[#E5E5E2] transition-colors focus:outline-none cursor-pointer"
            >
              <div 
                className="w-8 h-8 rounded-full text-white flex items-center justify-center font-bold text-xs shadow-inner"
                style={{ backgroundColor: user?.avatarBg || '#353738' }}
              >
                {user?.initials || 'U'}
              </div>
              <div className="text-left hidden md:block">
                <div className="text-xs font-semibold text-[#1E1F20] leading-tight">
                  {user?.name || data.student.name}
                </div>
                <div className="text-[10px] text-[#737775] leading-tight">
                  {user?.department || data.student.branch}
                </div>
              </div>
              <ChevronDown className="w-3.5 h-3.5 text-[#737775]" />
            </button>

            {/* Profile Dropdown */}
            {showUserMenu && (
              <div className="absolute right-0 mt-2 w-64 bg-white rounded-xl shadow-lg border border-[#E2E2DE] p-3 z-50 animate-in fade-in slide-in-from-top-2">
                <div className="flex items-center gap-2.5 pb-3 border-b border-[#E2E2DE]">
                  <div 
                    className="w-10 h-10 rounded-full text-white flex items-center justify-center font-bold text-sm"
                    style={{ backgroundColor: user?.avatarBg || '#353738' }}
                  >
                    {user?.initials || 'U'}
                  </div>
                  <div>
                    <p className="text-xs font-bold text-[#1E1F20]">{user?.name || data.student.name}</p>
                    <p className="text-[10px] text-[#737775]">ID: {user?.rollOrEmpId || '2023-AIDS-042'}</p>
                    <p className="text-[10px] text-academic-green-dark font-medium flex items-center gap-1">
                      <CheckCircle2 className="w-3 h-3 text-academic-green" /> {currentRole} Access
                    </p>
                  </div>
                </div>

                <div className="pt-2 text-xs space-y-1">
                  <div className="px-2 py-1.5 hover:bg-[#F7F7F4] rounded-lg flex items-center justify-between text-[#454746]">
                    <span>Current Scope</span>
                    <span className="font-semibold text-[#1E1F20]">{user?.titleOrYear || data.student.year}</span>
                  </div>
                  


                  <button
                    onClick={() => {
                      setShowUserMenu(false);
                      setShowChangePassword(true);
                    }}
                    className="w-full flex items-center gap-2 px-2 py-1.5 text-xs text-[#454746] hover:bg-[#F7F7F4] rounded-lg transition-colors cursor-pointer"
                  >
                    <KeyRound className="w-3.5 h-3.5" />
                    <span>Change password</span>
                  </button>

                  <div className="border-t border-[#E2E2DE] pt-1.5">
                    <button
                      onClick={() => {
                        logout();
                        setShowUserMenu(false);
                        if (onNavigateLogin) onNavigateLogin();
                      }}
                      className="w-full flex items-center gap-2 px-2 py-1.5 text-xs text-jit-red hover:bg-jit-red-light rounded-lg transition-colors cursor-pointer font-medium"
                    >
                      <LogOut className="w-3.5 h-3.5" />
                      <span>Sign Out to Login Page</span>
                    </button>
                  </div>
                </div>
              </div>
            )}
          </div>
        </div>
      </div>
    </header>
    {showChangePassword && <ChangePasswordModal onClose={() => setShowChangePassword(false)} />}
    </>
  );
};
