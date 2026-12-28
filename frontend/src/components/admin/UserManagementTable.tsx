import React, { useState } from 'react';
import { Search, Shield, ShieldCheck, GraduationCap, Users, UserX, RotateCcw, AlertTriangle } from 'lucide-react';
import type { AdminUserRecord } from '../../services/mockAdminData';

interface UserManagementTableProps {
  users: AdminUserRecord[];
  onInitiateDeactivation: (user: AdminUserRecord) => void;
  onRestoreUser: (user: AdminUserRecord) => void;
  onEditUser: (user: AdminUserRecord) => void;
  activeTab?: 'ALL' | 'STUDENT' | 'FACULTY' | 'DEPT_ADMIN' | 'INACTIVE';
  onTabChange?: (tab: 'ALL' | 'STUDENT' | 'FACULTY' | 'DEPT_ADMIN' | 'INACTIVE') => void;
  searchQuery?: string;
  userRole?: string;
  userDepartment?: string;
  availableDepartments?: { id: number; name: string; code: string }[];
  title?: string;
  subtitle?: string;
  allowedTabs?: ('ALL' | 'STUDENT' | 'FACULTY' | 'DEPT_ADMIN' | 'INACTIVE')[];
  hideTabs?: boolean;
}

export const UserManagementTable: React.FC<UserManagementTableProps> = ({
  users,
  onInitiateDeactivation,
  onRestoreUser,
  onEditUser,
  activeTab: controlledActiveTab,
  onTabChange,
  searchQuery: externalSearchQuery,
  userRole,
  userDepartment,
  availableDepartments = [],
  title,
  subtitle,
  allowedTabs = ['ALL', 'STUDENT', 'FACULTY', 'INACTIVE'],
  hideTabs = false
}) => {
  const [internalActiveTab, setInternalActiveTab] = useState<'ALL' | 'STUDENT' | 'FACULTY' | 'DEPT_ADMIN' | 'INACTIVE'>('ALL');
  const [localSearchQuery, setLocalSearchQuery] = useState('');
  const [departmentFilter, setDepartmentFilter] = useState('ALL');

  const activeTab = controlledActiveTab !== undefined ? controlledActiveTab : internalActiveTab;
  const currentSearch = externalSearchQuery || localSearchQuery;
  const isDeptAdmin = userRole === 'DEPT_ADMIN';

  const handleTabClick = (tab: 'ALL' | 'STUDENT' | 'FACULTY' | 'DEPT_ADMIN' | 'INACTIVE') => {
    setInternalActiveTab(tab);
    if (onTabChange) {
      onTabChange(tab);
    }
  };

  // Department scoping is enforced by the backend (/admin/users only returns users in the
  // department admin's assigned department). Re-filtering here by a free-text department name
  // hid valid users whenever the two names differed slightly, so only hide admin accounts.
  const scopedUsers = isDeptAdmin ? users.filter((u) => u.role !== 'Admin') : users;

  const filtered = scopedUsers.filter((u) => {
    const matchesSearch =
      u.name.toLowerCase().includes(currentSearch.toLowerCase()) ||
      u.email.toLowerCase().includes(currentSearch.toLowerCase()) ||
      u.identifier.toLowerCase().includes(currentSearch.toLowerCase());

    const matchesDept = isDeptAdmin || departmentFilter === 'ALL' || u.department.toLowerCase().includes(departmentFilter.toLowerCase());

    let matchesTab = true;
    if (activeTab === 'STUDENT') matchesTab = u.role === 'Student' && u.status === 'Active';
    else if (activeTab === 'FACULTY') matchesTab = (u.role === 'Faculty' || u.roles?.includes('ROLE_FACULTY') === true) && u.status === 'Active';
    else if (activeTab === 'DEPT_ADMIN') matchesTab = u.role === 'Dept Admin' && u.status === 'Active';
    else if (activeTab === 'INACTIVE') matchesTab = u.status === 'Inactive';

    return matchesSearch && matchesDept && matchesTab;
  });

  const studentsCount = scopedUsers.filter((u) => u.role === 'Student' && u.status === 'Active').length;
  const facultyCount = scopedUsers.filter((u) => (u.role === 'Faculty' || u.roles?.includes('ROLE_FACULTY') === true) && u.status === 'Active').length;
  const deptAdminCount = scopedUsers.filter((u) => u.role === 'Dept Admin' && u.status === 'Active').length;
  const inactiveCount = scopedUsers.filter((u) => u.status === 'Inactive').length;

  return (
    <div className="bg-white rounded-xl border border-[#E2E2DE] shadow-card overflow-hidden">
      {/* Top Header & Tabs */}
      <div className="p-4 border-b border-[#E2E2DE] bg-[#F7F7F4]/60 space-y-3">
        <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-3">
          <div>
            <h3 className="text-sm font-bold text-[#1E1F20] font-heading">
              {title || 'User Lifecycle & Account Registry'}
            </h3>
            <p className="text-[11px] text-[#737775]">
              {subtitle || (isDeptAdmin 
                ? `Authorized scope: ${userDepartment || 'Your Department'} · Managing departmental student & faculty accounts`
                : 'Administrative control over Student, Faculty, and System credentials')}
            </p>
          </div>

          <div className="flex items-center gap-2 w-full sm:w-auto">
            <div className="relative flex-1 sm:w-64">
              <Search className="w-3.5 h-3.5 text-[#737775] absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none" />
              <input
                type="text"
                value={localSearchQuery}
                onChange={(e) => setLocalSearchQuery(e.target.value)}
                placeholder="Search name, email, ID..."
                className="w-full bg-white text-xs text-[#1E1F20] pl-8 pr-3 py-1.5 rounded-lg border border-[#E2E2DE] focus:border-jit-red focus:outline-none transition-all"
              />
            </div>

            {isDeptAdmin ? (
              <div className="bg-amber-50 border border-amber-200 text-amber-800 text-[11px] font-semibold px-2.5 py-1.5 rounded-lg flex items-center gap-1.5 whitespace-nowrap">
                <Shield className="w-3.5 h-3.5 text-amber-600" />
                <span>Dept: {userDepartment || 'Assigned'}</span>
              </div>
            ) : (
              <select
                value={departmentFilter}
                onChange={(e) => setDepartmentFilter(e.target.value)}
                className="bg-white text-xs text-[#454746] px-2.5 py-1.5 rounded-lg border border-[#E2E2DE] focus:border-jit-red focus:outline-none cursor-pointer"
              >
                <option value="ALL">All Departments</option>
                {availableDepartments.length > 0 ? (
                  availableDepartments.map((d) => (
                    <option key={d.id} value={d.name}>
                      {d.name}
                    </option>
                  ))
                ) : (
                  <>
                    <option value="Computer">Computer Eng</option>
                    <option value="Mechanical">Mechanical Eng</option>
                    <option value="Information">Info Tech</option>
                    <option value="Electronics">Electronics</option>
                    <option value="Civil">Civil Eng</option>
                  </>
                )}
              </select>
            )}
          </div>
        </div>

        {/* Tab Pills */}
        {!hideTabs && allowedTabs.length > 1 && (
          <div className="flex items-center gap-2 border-t border-[#E2E2DE] pt-3 overflow-x-auto">
            {allowedTabs.includes('ALL') && (
              <button
                type="button"
                onClick={() => handleTabClick('ALL')}
                className={`px-3 py-1.5 rounded-lg text-xs font-semibold transition-all cursor-pointer ${
                  activeTab === 'ALL'
                    ? 'bg-jit-red text-white shadow-xs'
                    : 'bg-white text-[#737775] hover:text-[#1E1F20] border border-[#E2E2DE]'
                }`}
              >
                All Accounts ({scopedUsers.length})
              </button>
            )}

            {allowedTabs.includes('STUDENT') && (
              <button
                type="button"
                onClick={() => handleTabClick('STUDENT')}
                className={`px-3 py-1.5 rounded-lg text-xs font-semibold flex items-center gap-1.5 transition-all cursor-pointer ${
                  activeTab === 'STUDENT'
                    ? 'bg-jit-red text-white shadow-xs'
                    : 'bg-white text-[#737775] hover:text-[#1E1F20] border border-[#E2E2DE]'
                }`}
              >
                <GraduationCap className="w-3.5 h-3.5" />
                Students ({studentsCount})
              </button>
            )}

            {allowedTabs.includes('FACULTY') && (
              <button
                type="button"
                onClick={() => handleTabClick('FACULTY')}
                className={`px-3 py-1.5 rounded-lg text-xs font-semibold flex items-center gap-1.5 transition-all cursor-pointer ${
                  activeTab === 'FACULTY'
                    ? 'bg-jit-red text-white shadow-xs'
                    : 'bg-white text-[#737775] hover:text-[#1E1F20] border border-[#E2E2DE]'
                }`}
              >
                <Users className="w-3.5 h-3.5" />
                Faculty Members ({facultyCount})
              </button>
            )}

            {allowedTabs.includes('DEPT_ADMIN') && (
              <button
                type="button"
                onClick={() => handleTabClick('DEPT_ADMIN')}
                className={`px-3 py-1.5 rounded-lg text-xs font-semibold flex items-center gap-1.5 transition-all cursor-pointer ${
                  activeTab === 'DEPT_ADMIN'
                    ? 'bg-jit-red text-white shadow-xs'
                    : 'bg-white text-[#737775] hover:text-[#1E1F20] border border-[#E2E2DE]'
                }`}
              >
                <ShieldCheck className="w-3.5 h-3.5 text-amber-600" />
                Dept Admins ({deptAdminCount})
              </button>
            )}

            {allowedTabs.includes('INACTIVE') && (
              <button
                type="button"
                onClick={() => handleTabClick('INACTIVE')}
                className={`px-3 py-1.5 rounded-lg text-xs font-semibold flex items-center gap-1.5 transition-all cursor-pointer ${
                  activeTab === 'INACTIVE'
                    ? 'bg-jit-red text-white shadow-xs'
                    : 'bg-white text-[#737775] hover:text-[#1E1F20] border border-[#E2E2DE]'
                }`}
              >
                <AlertTriangle className="w-3.5 h-3.5 text-amber-600" />
                Archived / Inactive ({inactiveCount})
              </button>
            )}
          </div>
        )}
      </div>

      {/* User Records Table */}
      <div className="overflow-x-auto">
        <table className="w-full text-left border-collapse">
          <thead>
            <tr className="bg-[#F7F7F4] text-[11px] font-semibold text-[#737775] uppercase tracking-wider border-b border-[#E2E2DE]">
              <th className="py-3 px-4">Identifier</th>
              <th className="py-3 px-4">User Name</th>
              <th className="py-3 px-4">System Role</th>
              <th className="py-3 px-4">Department / Scope</th>
              <th className="py-3 px-4">Status</th>
              <th className="py-3 px-4">Enrolled / Registered</th>
              <th className="py-3 px-4 text-right">Actions</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-[#E2E2DE] text-xs text-[#454746]">
            {filtered.length === 0 ? (
              <tr>
                <td colSpan={7} className="py-8 text-center text-xs text-[#737775]">
                  No matching user accounts located.
                </td>
              </tr>
            ) : (
              filtered.map((user, idx) => (
                <tr key={`${user.id}-${user.identifier || idx}`} className="hover:bg-[#F7F7F4]/50 transition-colors">
                  <td className="py-3 px-4 font-mono font-medium text-[#1E1F20]">
                    {user.identifier}
                  </td>
                  <td className="py-3 px-4">
                    <div className="font-semibold text-[#1E1F20]">{user.name}</div>
                    <div className="text-[10px] text-[#737775]">{user.email}</div>
                  </td>
                  <td className="py-3 px-4">
                    <span
                      className={`text-[11px] font-semibold px-2 py-0.5 rounded-full inline-flex items-center gap-1 ${
                        user.role === 'Admin'
                          ? 'bg-jit-red text-white'
                          : user.role === 'Dept Admin'
                          ? 'bg-amber-100 text-amber-900 border border-amber-300'
                          : user.role === 'Faculty'
                          ? 'bg-academic-green-light text-academic-green-dark border border-academic-green/20'
                          : 'bg-[#E5E5E2] text-[#454746]'
                      }`}
                    >
                      {user.role === 'Admin' && <Shield className="w-3 h-3" />}
                      {user.role === 'Dept Admin' && <ShieldCheck className="w-3 h-3 text-amber-700" />}
                      {user.role === 'Faculty' && <Users className="w-3 h-3" />}
                      {user.role === 'Student' && <GraduationCap className="w-3 h-3" />}
                      {user.role}{user.role === 'Dept Admin' && user.roles?.includes('ROLE_FACULTY') && ' + Faculty'}
                    </span>
                  </td>
                  <td className="py-3 px-4">{user.department}</td>
                  <td className="py-3 px-4">
                    <span
                      className={`text-[11px] font-semibold px-2 py-0.5 rounded-full inline-flex items-center gap-1 ${
                        user.status === 'Active'
                          ? 'bg-academic-green-light text-academic-green-dark'
                          : 'bg-zinc-100 text-zinc-600 border border-zinc-200'
                      }`}
                    >
                      <span
                        className={`w-1.5 h-1.5 rounded-full ${
                          user.status === 'Active' ? 'bg-academic-green' : 'bg-zinc-400'
                        }`}
                      />
                      {user.status}
                    </span>
                    {user.deactivationReason && (
                      <div className="text-[10px] text-zinc-500 mt-0.5 max-w-[180px] truncate" title={user.deactivationReason}>
                        Reason: {user.deactivationReason}
                      </div>
                    )}
                  </td>
                  <td className="py-3 px-4 text-[#737775]">{user.registeredDate}</td>
                  <td className="py-3 px-4 text-right">
                    <div className="flex items-center justify-end gap-1.5">
                      <button
                        type="button"
                        onClick={() => onEditUser(user)}
                        disabled={isDeptAdmin && ((user.role as string) === 'Admin' || (user.role as string) === 'Dept Admin')}
                        className="px-2 py-1 rounded bg-[#E5E5E2] hover:bg-[#D5D5D0] text-[#1E1F20] text-[11px] font-medium transition-colors cursor-pointer disabled:opacity-30 disabled:cursor-not-allowed"
                      >
                        Edit
                      </button>

                      {user.status === 'Active' ? (
                        <button
                          type="button"
                          onClick={() => onInitiateDeactivation(user)}
                          disabled={(user.role as string) === 'Admin' || (isDeptAdmin && (user.role as string) === 'Dept Admin')}
                          className="px-2 py-1 rounded border border-jit-red/30 hover:bg-jit-red hover:text-white text-jit-red text-[11px] font-medium transition-colors flex items-center gap-1 cursor-pointer disabled:opacity-30 disabled:cursor-not-allowed"
                          title="Safely deactivates account while preserving 4-year transcript records"
                        >
                          <UserX className="w-3 h-3" />
                          <span>Deactivate</span>
                        </button>
                      ) : (
                        <button
                          type="button"
                          onClick={() => onRestoreUser(user)}
                          disabled={isDeptAdmin && ((user.role as string) === 'Admin' || (user.role as string) === 'Dept Admin')}
                          className="px-2 py-1 rounded bg-academic-green-light hover:bg-academic-green-dark hover:text-white text-academic-green-dark text-[11px] font-semibold transition-colors flex items-center gap-1 cursor-pointer disabled:opacity-30 disabled:cursor-not-allowed"
                        >
                          <RotateCcw className="w-3 h-3" />
                          <span>Restore</span>
                        </button>
                      )}
                    </div>
                  </td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>

      <div className="p-3 border-t border-[#E2E2DE] bg-[#F7F7F4]/40 flex items-center justify-between text-[11px] text-[#737775]">
        <span>Showing {filtered.length} of {scopedUsers.length} accounts in registry</span>
        <span className="font-medium text-[#454746]">Soft Deactivation Policy: Academic history preserved permanently</span>
      </div>
    </div>
  );
};
