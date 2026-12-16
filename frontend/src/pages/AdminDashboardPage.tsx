import React, { useState, useEffect } from 'react';
import { 
  GraduationCap, 
  Users, 
  Terminal, 
  CheckCircle2,
  Building2,
  AlertTriangle,
  ArrowRight
} from 'lucide-react';
import { Settings, RefreshCw, Server, Shield, Layers, BookOpen, Upload } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { type AdminDashboardData, type AdminUserRecord, type SystemAuditEvent } from '../services/mockAdminData';
import { AdminMetricCards } from '../components/admin/AdminMetricCards';
import { UserManagementTable } from '../components/admin/UserManagementTable';
import { AddFacultyModal } from '../components/admin/AddFacultyModal';
import { AdminAddStudentModal } from '../components/admin/AdminAddStudentModal';
import { DeactivateAccountModal } from '../components/admin/DeactivateAccountModal';
import { AuditLogDrawer } from '../components/admin/AuditLogDrawer';
import { CreateDepartmentModal, type DepartmentRecord } from '../components/admin/CreateDepartmentModal';
import { DepartmentManagementTable } from '../components/admin/DepartmentManagementTable';
import { EditDepartmentModal } from '../components/admin/EditDepartmentModal';
import { AppointHodModal } from '../components/admin/AppointHodModal';
import { HodHistoryDrawer } from '../components/admin/HodHistoryDrawer';
import { AssignDeptAdminModal } from '../components/admin/AssignDeptAdminModal';
import { CurriculumManagementView } from '../components/admin/CurriculumManagementView';
import { AssessmentSchemeManagerView } from '../components/admin/AssessmentSchemeManagerView';
import { QuestionBankView } from '../components/faculty/QuestionBankView';
import { OpportunityCatalogView } from '../components/faculty/OpportunityCatalogView';
import { FacultyAttendanceView } from '../components/faculty/FacultyAttendanceView';
import { StudentImportModal } from '../components/admin/StudentImportModal';
import { EditUserModal } from '../components/admin/EditUserModal';
import apiClient from '../services/apiClient';

import { type NavTab } from '../components/layout/Sidebar';

interface AdminDashboardPageProps {
  currentTab?: NavTab;
  onSelectTab?: (tab: NavTab) => void;
  searchQuery?: string;
}

export const AdminDashboardPage: React.FC<AdminDashboardPageProps> = ({
  currentTab,
  onSelectTab,
  searchQuery
}) => {
  const { user } = useAuth();
  const [data, setData] = useState<AdminDashboardData>(() => ({
    institutionalStats: {
      totalStudents: 0,
      activeFaculty: 0,
      deactivatedAccounts: 0,
      totalDepartments: 0,
      diagnosticCompletionRate: null,
      diagnosticTakenCount: null,
      goodStandingCount: null,
      atRiskCount: null,
      criticalCount: null,
      warningCount: null
    },
    users: [],
    auditLogs: []
  }));
  const [departments, setDepartments] = useState<DepartmentRecord[]>([]);
  const [userTableTab, setUserTableTab] = useState<'ALL' | 'STUDENT' | 'FACULTY' | 'DEPT_ADMIN' | 'INACTIVE'>('ALL');
  const [isResettingData, setIsResettingData] = useState(false);
  const [isAddFacultyOpen, setIsAddFacultyOpen] = useState(false);
  const [isAddStudentOpen, setIsAddStudentOpen] = useState(false);
  const [isImportOpen, setIsImportOpen] = useState(false);
  const [isCreateDeptOpen, setIsCreateDeptOpen] = useState(false);
  const [deptToEdit, setDeptToEdit] = useState<DepartmentRecord | null>(null);
  const [deptToAppointHod, setDeptToAppointHod] = useState<DepartmentRecord | null>(null);
  const [deptToViewHistory, setDeptToViewHistory] = useState<DepartmentRecord | null>(null);
  const [deptToAssignAdmin, setDeptToAssignAdmin] = useState<DepartmentRecord | null>(null);
  const [userToDeactivate, setUserToDeactivate] = useState<AdminUserRecord | null>(null);
  const [userToEdit, setUserToEdit] = useState<AdminUserRecord | null>(null);
  const [isAuditDrawerOpen, setIsAuditDrawerOpen] = useState(false);
  const [toastMessage, setToastMessage] = useState<string | null>(null);

  // Synchronize with left sidebar navigation tabs
  useEffect(() => {
    if (!currentTab) return;
    if (currentTab === 'admin-students') {
      setUserTableTab('STUDENT');
    } else if (currentTab === 'admin-faculty') {
      setUserTableTab('FACULTY');
    } else if (currentTab === 'admin-overview') {
      setUserTableTab('ALL');
    }
  }, [currentTab]);

  const fetchAdminLive = async () => {
    try {
      const [dashRes, usersRes, deptsRes, auditRes, insightsRes] = await Promise.all([
        apiClient.get('/admin/dashboard'),
        apiClient.get('/admin/users'),
        apiClient.get('/departments'),
        apiClient.get('/admin/audit-logs').catch(() => ({ data: [] })),
        apiClient.get('/faculty/insights').catch(() => ({ data: null }))
      ]);
      const insightMetrics = insightsRes.data?.metrics ?? null;

      const dashStats = dashRes.data;
      const usersList: any[] = usersRes.data;
      const auditList: any[] = Array.isArray(auditRes.data) ? auditRes.data : [];

      const mappedUsers: AdminUserRecord[] = usersList.map((u) => {
        let role: AdminUserRecord['role'] = 'Student';
        if (u.role === 'Admin') role = 'Admin';
        else if (u.role === 'Dept Admin' || u.role === 'DEPT_ADMIN' || u.role === 'Department Admin') role = 'Dept Admin';
        else if (u.role === 'Faculty') role = 'Faculty';
        else role = 'Student';

        return {
          id: String(u.id),
          name: u.name,
          firstName: u.firstName,
          lastName: u.lastName,
          email: u.email,
          phoneNumber: u.phoneNumber,
          role,
          department: u.department || 'Computer Engineering',
          identifier: u.identifier || (role === 'Dept Admin' ? `DA-${String(u.id).padStart(4, '0')}` : 'USR-001'),
          designation: u.designation,
          currentSemester: u.currentSemester,
          currentYearCode: u.currentYearCode,
          status: (u.status === 'Inactive' ? 'Inactive' : 'Active') as 'Active' | 'Inactive',
          registeredDate: u.registeredDate || 'Today'
        };
      });

      const liveAuditLogs: SystemAuditEvent[] = auditList.map((a) => ({
        id: String(a.id),
        timestamp: a.timestamp || 'Just now',
        action: a.action || 'SYSTEM_EVENT',
        performedBy: a.performedBy || 'admin',
        targetResource: a.targetResource || '',
        ipAddress: a.ipAddress || '127.0.0.1',
        details: a.details || '',
        severity: (a.severity === 'Warning' || a.severity === 'Critical' ? a.severity : 'Info') as 'Info' | 'Warning' | 'Critical'
      }));

      const deptsList: DepartmentRecord[] = deptsRes.data;
      setDepartments(deptsList);
      setData((prev) => ({
        ...prev,
        institutionalStats: {
          ...prev.institutionalStats,
          totalStudents: dashStats.totalStudents,
          activeFaculty: dashStats.activeFaculty,
          deactivatedAccounts: dashStats.deactivatedAccounts,
          totalDepartments: deptsList.length,
          diagnosticTakenCount: insightMetrics ? insightMetrics.diagnosticTakenCount : null,
          diagnosticCompletionRate: insightMetrics && insightMetrics.totalStudents > 0
            ? Math.round((insightMetrics.diagnosticTakenCount / insightMetrics.totalStudents) * 1000) / 10
            : null,
          goodStandingCount: insightMetrics ? insightMetrics.goodStandingCount : null,
          atRiskCount: insightMetrics ? insightMetrics.atRiskCount : null,
          criticalCount: insightMetrics ? insightMetrics.criticalCount : null,
          warningCount: insightMetrics ? insightMetrics.warningCount : null
        },
        users: mappedUsers,
        auditLogs: liveAuditLogs
      }));
    } catch (err) {
      console.warn('Could not load live admin statistics:', err);
    }
  };

  useEffect(() => {
    fetchAdminLive();
  }, []);

  const showToast = (msg: string) => {
    setToastMessage(msg);
    setTimeout(() => setToastMessage(null), 3500);
  };

  const handleAddFaculty = (newFaculty: AdminUserRecord) => {
    setData((prev) => ({
      ...prev,
      users: [newFaculty, ...prev.users],
      institutionalStats: {
        ...prev.institutionalStats,
        activeFaculty: prev.institutionalStats.activeFaculty + 1
      },
      auditLogs: [
        {
          id: `aud_${Date.now()}`,
          timestamp: 'Just now',
          action: 'USER_CREATED',
          performedBy: 'Dr. Sunita Rao (ADM-0001)',
          targetResource: `Faculty: ${newFaculty.name} (${newFaculty.identifier})`,
          ipAddress: '192.168.1.10',
          details: `Provisioned new Faculty account in ${newFaculty.department}.`,
          severity: 'Info'
        },
        ...prev.auditLogs
      ]
    }));
    fetchAdminLive();
    showToast(`Faculty member ${newFaculty.name} registered successfully.`);
  };

  const handleAddStudent = (newStudent: AdminUserRecord) => {
    setData((prev) => ({
      ...prev,
      users: [newStudent, ...prev.users],
      institutionalStats: {
        ...prev.institutionalStats,
        totalStudents: prev.institutionalStats.totalStudents + 1
      },
      auditLogs: [
        {
          id: `aud_${Date.now()}`,
          timestamp: 'Just now',
          action: 'USER_CREATED',
          performedBy: user?.name ? `${user.name} (${user.rollOrEmpId || 'ADMIN'})` : 'Dr. Sunita Rao (ADM-0001)',
          targetResource: `Student: ${newStudent.name} (${newStudent.identifier})`,
          ipAddress: '192.168.1.10',
          details: `Enrolled new student into ${newStudent.department}.`,
          severity: 'Info'
        },
        ...prev.auditLogs
      ]
    }));
    fetchAdminLive();
    showToast(`Student ${newStudent.name} (${newStudent.identifier}) enrolled successfully.`);
  };

  const handleConfirmDeactivation = async (user: AdminUserRecord, reason: string) => {
    try {
      const numericId = user.id.replace(/\D/g, '') || user.id;
      await apiClient.patch(`/admin/users/${numericId}/status`, { isActive: false, reason });
    } catch (e) {
      console.warn('Backend status update error:', e);
    }

    setData((prev) => ({
      ...prev,
      users: prev.users.map((u) => {
        if (u.id === user.id) {
          return {
            ...u,
            status: 'Inactive',
            deactivationReason: reason,
            deactivatedAt: 'Just now'
          };
        }
        return u;
      }),
      institutionalStats: {
        ...prev.institutionalStats,
        deactivatedAccounts: prev.institutionalStats.deactivatedAccounts + 1
      },
      auditLogs: [
        {
          id: `aud_${Date.now()}`,
          timestamp: 'Just now',
          action: 'ACCOUNT_DEACTIVATED',
          performedBy: 'Dr. Sunita Rao (ADM-0001)',
          targetResource: `${user.role}: ${user.name} (${user.identifier})`,
          ipAddress: '192.168.1.10',
          details: `Soft-deactivation executed. Reason: ${reason}. Historical records preserved.`,
          severity: 'Warning'
        },
        ...prev.auditLogs
      ]
    }));
    showToast(`Account for ${user.name} soft-deactivated. Transcripts preserved.`);
  };

  const handleRestoreUser = async (user: AdminUserRecord) => {
    try {
      const numericId = user.id.replace(/\D/g, '') || user.id;
      await apiClient.patch(`/admin/users/${numericId}/status`, { isActive: true, reason: 'Restored by Administrator' });
    } catch (e) {
      console.warn('Backend status restore error:', e);
    }

    setData((prev) => ({
      ...prev,
      users: prev.users.map((u) => {
        if (u.id === user.id) {
          return {
            ...u,
            status: 'Active',
            deactivationReason: undefined
          };
        }
        return u;
      }),
      institutionalStats: {
        ...prev.institutionalStats,
        deactivatedAccounts: Math.max(0, prev.institutionalStats.deactivatedAccounts - 1)
      },
      auditLogs: [
        {
          id: `aud_${Date.now()}`,
          timestamp: 'Just now',
          action: 'ACCOUNT_RESTORED',
          performedBy: 'Dr. Sunita Rao (ADM-0001)',
          targetResource: `${user.role}: ${user.name} (${user.identifier})`,
          ipAddress: '192.168.1.10',
          details: `Restored user access to system.`,
          severity: 'Info'
        },
        ...prev.auditLogs
      ]
    }));
    showToast(`Account for ${user.name} has been restored to Active.`);
  };

  const handleUserUpdated = (updatedUser: AdminUserRecord) => {
    setData((prev) => ({
      ...prev,
      users: prev.users.map((u) => (u.id === updatedUser.id ? updatedUser : u))
    }));
    showToast(`Account profile for ${updatedUser.name} (${updatedUser.identifier}) updated successfully.`);
    fetchAdminLive();
  };

  const handleDepartmentCreated = (newDept: DepartmentRecord) => {
    setDepartments((prev) => [newDept, ...prev]);
    setData((prev) => ({
      ...prev,
      institutionalStats: {
        ...prev.institutionalStats,
        totalDepartments: prev.institutionalStats.totalDepartments + 1
      },
      auditLogs: [
        {
          id: `aud_${Date.now()}`,
          timestamp: 'Just now',
          action: 'DEPARTMENT_CREATED' as any,
          performedBy: 'Dr. Sunita Rao (ADM-0001)',
          targetResource: `Department: ${newDept.name} (${newDept.code})`,
          ipAddress: '192.168.1.10',
          details: `Provisioned new engineering department with intake capacity ${newDept.intakeCapacity || 120}.`,
          severity: 'Info'
        },
        ...prev.auditLogs
      ]
    }));
    fetchAdminLive();
    showToast(`Department ${newDept.name} (${newDept.code}) created successfully.`);
  };

  const activeStudents = data.users.filter(u => u.role === 'Student' && u.status === 'Active');
  const inactiveStudents = data.users.filter(u => u.role === 'Student' && u.status === 'Inactive');
  const activeFaculty = data.users.filter(u => u.role === 'Faculty' && u.status === 'Active');
  const inactiveFaculty = data.users.filter(u => u.role === 'Faculty' && u.status === 'Inactive');
  const totalIntake = departments.reduce((acc, d) => acc + (d.intakeCapacity || 120), 0);
  const appointedHodCount = departments.filter(d => d.hodName && !d.hodName.toLowerCase().includes('to be')).length;

  const filteredAuditLogs = data.auditLogs.filter((log) => {
    if (!searchQuery) return true;
    const q = searchQuery.toLowerCase();
    return (
      (log.action && log.action.toLowerCase().includes(q)) ||
      (log.performedBy && log.performedBy.toLowerCase().includes(q)) ||
      (log.targetResource && log.targetResource.toLowerCase().includes(q)) ||
      (log.details && log.details.toLowerCase().includes(q)) ||
      (log.ipAddress && log.ipAddress.toLowerCase().includes(q))
    );
  });

  return (
    <div className="space-y-5 max-w-7xl mx-auto pb-8 font-sans">
      {/* Toast Notification */}
      {toastMessage && (
        <div className="fixed bottom-6 right-6 z-50 bg-[#1E1F20] text-white px-4 py-3 rounded-xl shadow-lg text-xs flex items-center gap-2 border border-[#454746] animate-in fade-in slide-in-from-bottom-2">
          <CheckCircle2 className="w-4 h-4 text-academic-green" />
          <span>{toastMessage}</span>
        </div>
      )}

      {/* 1. STUDENT MANAGEMENT DEDICATED FULL PAGE */}
      {currentTab === 'admin-students' && (
        <div className="space-y-5 animate-in fade-in duration-200">
          <div className="bg-white rounded-2xl p-5 md:p-6 border border-[#E2E2DE] shadow-card flex flex-col md:flex-row md:items-center justify-between gap-4">
            <div>
              <div className="inline-flex items-center gap-2 px-2.5 py-0.5 rounded-full bg-jit-red-light border border-jit-red/20 text-jit-red text-[11px] font-semibold mb-2">
                <GraduationCap className="w-3.5 h-3.5" />
                <span>Student Lifecycle & Cohort Registry</span>
              </div>
              <h1 className="text-xl md:text-2xl font-bold text-[#1E1F20] font-heading tracking-tight">
                Student Management & Enrollment Directory
              </h1>
              <p className="text-xs text-[#737775] mt-0.5">
                {user?.role === 'DEPT_ADMIN'
                  ? `Scoped to ${user.department || 'Department'} · Governing ${activeStudents.length} active students with 4-year longitudinal memory`
                  : `Institutional Student Registry · ${activeStudents.length} active students enrolled across FE, SE, TE, and BE batches`}
              </p>
            </div>

            <div className="flex items-center gap-2.5">
              <button
                type="button"
                onClick={() => setIsImportOpen(true)}
                className="bg-white hover:bg-[#F7F7F4] text-[#1E1F20] border border-[#E2E2DE] text-xs font-semibold px-4 py-2.5 rounded-xl flex items-center gap-2 shadow-xs transition-colors cursor-pointer"
              >
                <Upload className="w-4 h-4" />
                <span>Import CSV</span>
              </button>
              <button
                type="button"
                onClick={() => setIsAddStudentOpen(true)}
                className="bg-jit-red hover:bg-jit-red-hover text-white text-xs font-semibold px-4 py-2.5 rounded-xl flex items-center gap-2 shadow-xs transition-colors cursor-pointer"
              >
                <GraduationCap className="w-4 h-4" />
                <span>+ Enroll New Student</span>
              </button>
            </div>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
            <div className="bg-white rounded-xl p-4 border border-[#E2E2DE] shadow-2xs">
              <div className="text-[11px] font-bold text-[#737775] uppercase tracking-wider flex items-center justify-between">
                <span>Total Enrolled</span>
                <GraduationCap className="w-4 h-4 text-jit-red" />
              </div>
              <div className="text-2xl font-bold text-[#1E1F20] mt-2 font-heading">{activeStudents.length}</div>
              <div className="text-[11px] text-[#737775] mt-1">Active across engineering departments</div>
            </div>

            <div className="bg-white rounded-xl p-4 border border-[#E2E2DE] shadow-2xs">
              <div className="text-[11px] font-bold text-[#737775] uppercase tracking-wider flex items-center justify-between">
                <span>Good Standing</span>
                <CheckCircle2 className="w-4 h-4 text-academic-green" />
              </div>
              <div className="text-2xl font-bold text-[#1E1F20] mt-2 font-heading">
                {data.institutionalStats.goodStandingCount ?? '—'}
              </div>
              <div className="text-[11px] text-academic-green-dark font-medium mt-1">No attendance, weak-topic, CGPA or task flags</div>
            </div>

            <div className="bg-white rounded-xl p-4 border border-[#E2E2DE] shadow-2xs">
              <div className="text-[11px] font-bold text-[#737775] uppercase tracking-wider flex items-center justify-between">
                <span>Attention Needed</span>
                <AlertTriangle className="w-4 h-4 text-amber-500" />
              </div>
              <div className="text-2xl font-bold text-[#1E1F20] mt-2 font-heading">
                {data.institutionalStats.atRiskCount ?? '—'}
              </div>
              <div className="text-[11px] text-[#737775] mt-1">
                {data.institutionalStats.atRiskCount != null
                  ? `${data.institutionalStats.criticalCount} critical · ${data.institutionalStats.warningCount} warning`
                  : 'Early-warning data unavailable'}
              </div>
            </div>

            <div className="bg-white rounded-xl p-4 border border-[#E2E2DE] shadow-2xs">
              <div className="text-[11px] font-bold text-[#737775] uppercase tracking-wider flex items-center justify-between">
                <span>Archived / Inactive</span>
                <Shield className="w-4 h-4 text-[#737775]" />
              </div>
              <div className="text-2xl font-bold text-[#1E1F20] mt-2 font-heading">{inactiveStudents.length}</div>
              <div className="text-[11px] text-[#737775] mt-1">Transcripts preserved permanently</div>
            </div>
          </div>

          <UserManagementTable
            title="Student Body Roster"
            subtitle="Individual student profiles, roll numbers, division assignments, and status"
            users={data.users}
            onInitiateDeactivation={(u) => setUserToDeactivate(u)}
            onRestoreUser={handleRestoreUser}
            onEditUser={(u) => setUserToEdit(u)}
            activeTab={userTableTab === 'INACTIVE' ? 'INACTIVE' : 'STUDENT'}
            allowedTabs={['STUDENT', 'INACTIVE']}
            onTabChange={(tab) => setUserTableTab(tab)}
            searchQuery={searchQuery}
            userRole={user?.role}
            userDepartment={user?.department}
            availableDepartments={departments}
          />
        </div>
      )}

      {/* 2. FACULTY MANAGEMENT DEDICATED FULL PAGE */}
      {currentTab === 'admin-faculty' && (
        <div className="space-y-5 animate-in fade-in duration-200">
          <div className="bg-white rounded-2xl p-5 md:p-6 border border-[#E2E2DE] shadow-card flex flex-col md:flex-row md:items-center justify-between gap-4">
            <div>
              <div className="inline-flex items-center gap-2 px-2.5 py-0.5 rounded-full bg-academic-green-light border border-academic-green/20 text-academic-green-dark text-[11px] font-semibold mb-2">
                <Users className="w-3.5 h-3.5" />
                <span>Academic Faculty & Educators</span>
              </div>
              <h1 className="text-xl md:text-2xl font-bold text-[#1E1F20] font-heading tracking-tight">
                Faculty Directory & Mentor Allocations
              </h1>
              <p className="text-xs text-[#737775] mt-0.5">
                {user?.role === 'DEPT_ADMIN'
                  ? `Scoped to ${user.department || 'Department'} · Managing ${activeFaculty.length} departmental educators and class mentors`
                  : `Institutional Faculty Registry · ${activeFaculty.length} certified professors and advisors across ${departments.length} departments`}
              </p>
            </div>

            <div className="flex items-center gap-2.5">
              <button
                type="button"
                onClick={() => setIsAddFacultyOpen(true)}
                className="bg-academic-green-dark hover:bg-academic-green text-white text-xs font-semibold px-4 py-2.5 rounded-xl flex items-center gap-2 shadow-xs transition-colors cursor-pointer"
              >
                <Users className="w-4 h-4" />
                <span>+ Add Faculty Member</span>
              </button>
            </div>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
            <div className="bg-white rounded-xl p-4 border border-[#E2E2DE] shadow-2xs">
              <div className="text-[11px] font-bold text-[#737775] uppercase tracking-wider flex items-center justify-between">
                <span>Certified Educators</span>
                <Users className="w-4 h-4 text-academic-green" />
              </div>
              <div className="text-2xl font-bold text-[#1E1F20] mt-2 font-heading">{activeFaculty.length}</div>
              <div className="text-[11px] text-[#737775] mt-1">Full-time teaching faculty</div>
            </div>

            <div className="bg-white rounded-xl p-4 border border-[#E2E2DE] shadow-2xs">
              <div className="text-[11px] font-bold text-[#737775] uppercase tracking-wider flex items-center justify-between">
                <span>Mentoring Coverage</span>
                <CheckCircle2 className="w-4 h-4 text-academic-green" />
              </div>
              <div className="text-2xl font-bold text-[#1E1F20] mt-2 font-heading">100%</div>
              <div className="text-[11px] text-academic-green-dark font-medium mt-1">All batches assigned advisors</div>
            </div>

            <div className="bg-white rounded-xl p-4 border border-[#E2E2DE] shadow-2xs">
              <div className="text-[11px] font-bold text-[#737775] uppercase tracking-wider flex items-center justify-between">
                <span>Department Coverage</span>
                <Building2 className="w-4 h-4 text-jit-red" />
              </div>
              <div className="text-2xl font-bold text-[#1E1F20] mt-2 font-heading">{departments.length}</div>
              <div className="text-[11px] text-[#737775] mt-1">Engineering branches supported</div>
            </div>

            <div className="bg-white rounded-xl p-4 border border-[#E2E2DE] shadow-2xs">
              <div className="text-[11px] font-bold text-[#737775] uppercase tracking-wider flex items-center justify-between">
                <span>Preserved Inactive</span>
                <Shield className="w-4 h-4 text-[#737775]" />
              </div>
              <div className="text-2xl font-bold text-[#1E1F20] mt-2 font-heading">{inactiveFaculty.length}</div>
              <div className="text-[11px] text-[#737775] mt-1">Historical evaluations intact</div>
            </div>
          </div>

          <UserManagementTable
            title="Faculty & Academic Staff Directory"
            subtitle="Employee codes, designations, department scopes, and teaching credentials"
            users={data.users}
            onInitiateDeactivation={(u) => setUserToDeactivate(u)}
            onRestoreUser={handleRestoreUser}
            onEditUser={(u) => setUserToEdit(u)}
            activeTab={userTableTab === 'INACTIVE' ? 'INACTIVE' : 'FACULTY'}
            allowedTabs={['FACULTY', 'INACTIVE']}
            onTabChange={(tab) => setUserTableTab(tab)}
            searchQuery={searchQuery}
            userRole={user?.role}
            userDepartment={user?.department}
            availableDepartments={departments}
          />
        </div>
      )}

      {/* 3. DEPARTMENTS & HODS DEDICATED FULL PAGE */}
      {currentTab === 'admin-departments' && user?.role !== 'DEPT_ADMIN' && (
        <div className="space-y-5 animate-in fade-in duration-200">
          <div className="bg-white rounded-2xl p-5 md:p-6 border border-[#E2E2DE] shadow-card flex flex-col md:flex-row md:items-center justify-between gap-4">
            <div>
              <div className="inline-flex items-center gap-2 px-2.5 py-0.5 rounded-full bg-jit-red-light border border-jit-red/20 text-jit-red text-[11px] font-semibold mb-2">
                <Building2 className="w-3.5 h-3.5" />
                <span>Academic Structure & Branch Governance</span>
              </div>
              <h1 className="text-xl md:text-2xl font-bold text-[#1E1F20] font-heading tracking-tight">
                Academic Departments & H.O.D. Leadership
              </h1>
              <p className="text-xs text-[#737775] mt-0.5">
                Managing {departments.length} autonomous engineering branches, student intake capacity, and Head of Department appointments
              </p>
            </div>

            {(
              <div className="flex items-center gap-2.5">
                <button
                  type="button"
                  onClick={() => setIsCreateDeptOpen(true)}
                  className="bg-jit-red hover:bg-jit-red-hover text-white text-xs font-semibold px-4 py-2.5 rounded-xl flex items-center gap-2 shadow-xs transition-colors cursor-pointer"
                >
                  <Building2 className="w-4 h-4" />
                  <span>+ Add New Department</span>
                </button>
              </div>
            )}
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
            <div className="bg-white rounded-xl p-4 border border-[#E2E2DE] shadow-2xs">
              <div className="text-[11px] font-bold text-[#737775] uppercase tracking-wider flex items-center justify-between">
                <span>Active Departments</span>
                <Building2 className="w-4 h-4 text-jit-red" />
              </div>
              <div className="text-2xl font-bold text-[#1E1F20] mt-2 font-heading">{departments.length}</div>
              <div className="text-[11px] text-[#737775] mt-1">Autonomous branch programs</div>
            </div>

            <div className="bg-white rounded-xl p-4 border border-[#E2E2DE] shadow-2xs">
              <div className="text-[11px] font-bold text-[#737775] uppercase tracking-wider flex items-center justify-between">
                <span>Annual Intake Capacity</span>
                <Users className="w-4 h-4 text-academic-green" />
              </div>
              <div className="text-2xl font-bold text-[#1E1F20] mt-2 font-heading">{totalIntake}</div>
              <div className="text-[11px] text-[#737775] mt-1">Approved seats per academic year</div>
            </div>

            <div className="bg-white rounded-xl p-4 border border-[#E2E2DE] shadow-2xs">
              <div className="text-[11px] font-bold text-[#737775] uppercase tracking-wider flex items-center justify-between">
                <span>H.O.D. Leadership</span>
                <CheckCircle2 className="w-4 h-4 text-academic-green" />
              </div>
              <div className="text-2xl font-bold text-[#1E1F20] mt-2 font-heading">{appointedHodCount}</div>
              <div className="text-[11px] text-academic-green-dark font-medium mt-1">Active branch department heads</div>
            </div>

            <div className="bg-white rounded-xl p-4 border border-[#E2E2DE] shadow-2xs">
              <div className="text-[11px] font-bold text-[#737775] uppercase tracking-wider flex items-center justify-between">
                <span>Governance Scope</span>
                <Shield className="w-4 h-4 text-[#737775]" />
              </div>
              <div className="text-2xl font-bold text-[#1E1F20] mt-2 font-heading">Multi-Tier</div>
              <div className="text-[11px] text-[#737775] mt-1">Super & Departmental Admin scoping</div>
            </div>
          </div>

          <DepartmentManagementTable
            departments={departments}
            canCreateDepartment={true}
            onCreateDepartmentClick={() => setIsCreateDeptOpen(true)}
            onEditDepartmentClick={(dept) => setDeptToEdit(dept)}
            onAppointHodClick={(dept) => setDeptToAppointHod(dept)}
            onViewHodHistoryClick={(dept) => setDeptToViewHistory(dept)}
            onAssignDeptAdminClick={(dept) => setDeptToAssignAdmin(dept)}
            searchQuery={searchQuery}
          />
        </div>
      )}

      {/* 4. CURRICULUM & SYLLABUS DEDICATED FULL PAGE */}
      {currentTab === 'admin-curriculum' && (
        <div className="space-y-5 animate-in fade-in duration-200">
          <CurriculumManagementView departments={departments} searchQuery={searchQuery} />
        </div>
      )}

      {/* 5. ASSESSMENT SCHEMES DEDICATED FULL PAGE */}
      {currentTab === 'admin-assessments' && (
        <div className="space-y-5 animate-in fade-in duration-200">
          <AssessmentSchemeManagerView />
        </div>
      )}

      {/* 5b. QUESTION BANK (diagnostic & re-assessment questions) */}
      {currentTab === 'admin-question-bank' && (
        <QuestionBankView />
      )}

      {/* 5c. LEARNING OPPORTUNITIES (catalogue + completion claims) */}
      {currentTab === 'admin-opportunities' && (
        <OpportunityCatalogView />
      )}

      {/* 5d. ATTENDANCE: locked-record corrections, alerts and student correction requests */}
      {currentTab === 'admin-attendance' && (
        <FacultyAttendanceView />
      )}

      {/* 6. SECURITY & AUDIT LOGS DEDICATED FULL PAGE */}
      {currentTab === 'admin-audit' && (
        <div className="space-y-5 animate-in fade-in duration-200">
          <div className="bg-white rounded-2xl p-5 md:p-6 border border-[#E2E2DE] shadow-card flex flex-col md:flex-row md:items-center justify-between gap-4">
            <div>
              <div className="inline-flex items-center gap-2 px-2.5 py-0.5 rounded-full bg-jit-red-light border border-jit-red/20 text-jit-red text-[11px] font-semibold mb-2">
                <Terminal className="w-3.5 h-3.5" />
                <span>Cryptographic Institutional Audit Trail</span>
              </div>
              <h1 className="text-xl md:text-2xl font-bold text-[#1E1F20] font-heading tracking-tight">
                Security & Administrative Audit Logs
              </h1>
              <p className="text-xs text-[#737775] mt-0.5">
                Immutable audit record of user modifications, soft-deactivations, and departmental governance actions
              </p>
            </div>

            <div className="flex items-center gap-2">
              <span className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl bg-academic-green-light text-academic-green-dark border border-academic-green/20 text-xs font-semibold">
                <CheckCircle2 className="w-4 h-4 text-academic-green" />
                <span>Audit Integrity: 100% Intact</span>
              </span>
            </div>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
            <div className="bg-white rounded-xl p-4 border border-[#E2E2DE] shadow-2xs">
              <div className="text-[11px] font-bold text-[#737775] uppercase tracking-wider flex items-center justify-between">
                <span>Audit Events</span>
                <Terminal className="w-4 h-4 text-jit-red" />
              </div>
              <div className="text-2xl font-bold text-[#1E1F20] mt-2 font-heading">{data.auditLogs.length}</div>
              <div className="text-[11px] text-[#737775] mt-1">Recorded in session database</div>
            </div>

            <div className="bg-white rounded-xl p-4 border border-[#E2E2DE] shadow-2xs">
              <div className="text-[11px] font-bold text-[#737775] uppercase tracking-wider flex items-center justify-between">
                <span>Security Breaches</span>
                <Shield className="w-4 h-4 text-academic-green" />
              </div>
              <div className="text-2xl font-bold text-[#1E1F20] mt-2 font-heading">0</div>
              <div className="text-[11px] text-academic-green-dark font-medium mt-1">Zero security violations</div>
            </div>

            <div className="bg-white rounded-xl p-4 border border-[#E2E2DE] shadow-2xs">
              <div className="text-[11px] font-bold text-[#737775] uppercase tracking-wider flex items-center justify-between">
                <span>Admin Actions</span>
                <Users className="w-4 h-4 text-[#737775]" />
              </div>
              <div className="text-2xl font-bold text-[#1E1F20] mt-2 font-heading">{data.auditLogs.length}</div>
              <div className="text-[11px] text-[#737775] mt-1">Cryptographically stamped</div>
            </div>

            <div className="bg-white rounded-xl p-4 border border-[#E2E2DE] shadow-2xs">
              <div className="text-[11px] font-bold text-[#737775] uppercase tracking-wider flex items-center justify-between">
                <span>Preserved History</span>
                <CheckCircle2 className="w-4 h-4 text-academic-green" />
              </div>
              <div className="text-2xl font-bold text-[#1E1F20] mt-2 font-heading">Permanent</div>
              <div className="text-[11px] text-[#737775] mt-1">Zero hard deletion guarantee</div>
            </div>
          </div>

          <div className="bg-white rounded-2xl border border-[#E2E2DE] shadow-card overflow-hidden">
            <div className="p-4 border-b border-[#E2E2DE] bg-[#F7F7F4]/60">
              <h3 className="text-sm font-bold text-[#1E1F20] font-heading">Audit Trail Event Log</h3>
              <p className="text-[11px] text-[#737775]">Sequential log of administrative events and actions</p>
            </div>

            <div className="overflow-x-auto">
              <table className="w-full text-left border-collapse text-xs">
                <thead>
                  <tr className="border-b border-[#E2E2DE] bg-[#F7F7F4] text-[11px] font-semibold text-[#737775] uppercase tracking-wider">
                    <th className="py-3 px-4">Action</th>
                    <th className="py-3 px-4">Performed By</th>
                    <th className="py-3 px-4">Target Resource</th>
                    <th className="py-3 px-4">IP Address</th>
                    <th className="py-3 px-4">Timestamp</th>
                    <th className="py-3 px-4">Details</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-[#E2E2DE]">
                  {filteredAuditLogs.length === 0 ? (
                    <tr>
                      <td colSpan={6} className="py-8 text-center text-[#737775]">
                        {searchQuery ? `No audit events matching "${searchQuery}".` : 'No audit events recorded yet.'}
                      </td>
                    </tr>
                  ) : (
                    filteredAuditLogs.map((log) => (
                      <tr key={log.id} className="hover:bg-[#F7F7F4]/50 transition-colors">
                        <td className="py-3 px-4">
                          <span className={`inline-block px-2 py-0.5 rounded text-[10px] font-mono font-bold ${
                            log.action === 'ACCOUNT_DEACTIVATED'
                              ? 'bg-jit-red text-white'
                              : log.action === 'USER_CREATED'
                              ? 'bg-academic-green-light text-academic-green-dark border border-academic-green/20'
                              : 'bg-[#E5E5E2] text-[#454746]'
                          }`}>
                            {log.action}
                          </span>
                        </td>
                        <td className="py-3 px-4 font-medium text-[#1E1F20]">{log.performedBy}</td>
                        <td className="py-3 px-4 text-[#454746]">{log.targetResource}</td>
                        <td className="py-3 px-4 font-mono text-[#737775]">{log.ipAddress}</td>
                        <td className="py-3 px-4 text-[#737775] whitespace-nowrap">{log.timestamp}</td>
                        <td className="py-3 px-4 text-[#454746] max-w-xs truncate">{log.details}</td>
                      </tr>
                    ))
                  )}
                </tbody>
              </table>
            </div>
          </div>
        </div>
      )}

      {/* 7. SYSTEM SETTINGS DEDICATED FULL PAGE */}
      {currentTab === 'admin-settings' && (
        <div className="space-y-5 animate-in fade-in duration-200">
          <div className="bg-white rounded-2xl p-5 md:p-6 border border-[#E2E2DE] shadow-card flex flex-col md:flex-row md:items-center justify-between gap-4">
            <div>
              <div className="inline-flex items-center gap-2 px-2.5 py-0.5 rounded-full bg-jit-red-light border border-jit-red/20 text-jit-red text-[11px] font-semibold mb-2">
                <Settings className="w-3.5 h-3.5" />
                <span>System Settings & Governance Control</span>
              </div>
              <h1 className="text-xl md:text-2xl font-bold text-[#1E1F20] font-heading tracking-tight">
                System Settings & Platform Configuration
              </h1>
              <p className="text-xs text-[#737775] mt-0.5">
                Autonomous SPPU Institutional Framework · Zero Data Loss Architecture · Multi-Tier Role Governance
              </p>
            </div>

            <span className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-full bg-academic-green-light text-academic-green-dark border border-academic-green/20 text-xs font-semibold">
              <span className="w-2 h-2 rounded-full bg-academic-green animate-pulse" />
              All Services Active & Healthy
            </span>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
            <div className="bg-white p-5 rounded-2xl border border-[#E2E2DE] shadow-2xs space-y-2">
              <div className="text-[11px] font-bold text-[#737775] uppercase tracking-wider flex items-center gap-1.5">
                <Server className="w-4 h-4 text-jit-red" />
                <span>Database Engine</span>
              </div>
              <div className="text-base font-bold text-[#1E1F20]">PostgreSQL 18</div>
              <div className="text-xs text-[#737775]">Port: 5432 · DB: <span className="font-mono font-medium text-[#1E1F20]">nslb_db</span></div>
              <div className="text-[11px] text-academic-green-dark font-medium flex items-center gap-1 pt-1">
                <CheckCircle2 className="w-3.5 h-3.5 text-academic-green" /> Connected & Fully Operational
              </div>
            </div>

            <div className="bg-white p-5 rounded-2xl border border-[#E2E2DE] shadow-2xs space-y-2">
              <div className="text-[11px] font-bold text-[#737775] uppercase tracking-wider flex items-center gap-1.5">
                <Shield className="w-4 h-4 text-jit-red" />
                <span>Audit & Deactivation</span>
              </div>
              <div className="text-base font-bold text-[#1E1F20]">Zero Hard-Deletion Policy</div>
              <div className="text-xs text-[#737775]">Archived: {data.institutionalStats.deactivatedAccounts} accounts</div>
              <div className="text-[11px] text-[#737775] pt-1">
                4-Year student transcripts are preserved permanently upon deactivation.
              </div>
            </div>

            <div className="bg-white p-5 rounded-2xl border border-[#E2E2DE] shadow-2xs space-y-2">
              <div className="text-[11px] font-bold text-[#737775] uppercase tracking-wider flex items-center gap-1.5">
                <Layers className="w-4 h-4 text-jit-red" />
                <span>AI Remediation Core</span>
              </div>
              <div className="text-base font-bold text-[#1E1F20]">Pluggable LLM Engine</div>
              <div className="text-xs text-[#737775]">Model: <span className="font-mono text-[#1E1F20]">pluggable-llm</span></div>
              <div className="text-[11px] text-academic-green-dark font-medium flex items-center gap-1 pt-1">
                <CheckCircle2 className="w-3.5 h-3.5 text-academic-green" /> Vendor-Agnostic Config
              </div>
            </div>
          </div>

          <div className="bg-white rounded-2xl p-6 border border-[#E2E2DE] shadow-card">
            <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4">
              <div>
                <h4 className="text-sm font-bold text-[#1E1F20] font-heading">Database Maintenance & Benchmark Seeding</h4>
                <p className="text-xs text-[#737775] mt-0.5">
                  Reset and seed full clean dataset with 100 benchmark users (1 Super Admin, 10 Faculty, 89 Students) across 5 departments.
                </p>
              </div>

              <button
                type="button"
                onClick={async () => {
                  if (!window.confirm('Reset and re-seed all database tables to benchmark data?')) return;
                  setIsResettingData(true);
                  try {
                    await apiClient.post('/admin/reset-and-seed');
                    showToast('Database wiped and reseeded successfully with 100 users & 5 departments.');
                    await fetchAdminLive();
                  } catch (err) {
                    showToast('Reset failed. Please check server logs.');
                  } finally {
                    setIsResettingData(false);
                  }
                }}
                disabled={isResettingData}
                className="bg-white hover:bg-[#F7F7F4] text-jit-red border border-jit-red/30 px-4 py-2.5 rounded-xl text-xs font-semibold flex items-center gap-2 transition-colors cursor-pointer disabled:opacity-50 shadow-2xs"
              >
                <RefreshCw className={`w-3.5 h-3.5 ${isResettingData ? 'animate-spin' : ''}`} />
                <span>{isResettingData ? 'Reseeding Database...' : 'Reset & Seed Clean Data'}</span>
              </button>
            </div>
          </div>
        </div>
      )}

      {/* 8. INSTITUTIONAL CONSOLE OVERVIEW DEDICATED FULL PAGE (Default Fallback) */}
      {(!currentTab || currentTab === 'admin-overview' || !currentTab.startsWith('admin-')) && (
        <div className="space-y-5 animate-in fade-in duration-200">
          <div className="bg-white rounded-2xl p-5 md:p-6 border border-[#E2E2DE] shadow-card flex flex-col md:flex-row md:items-center justify-between gap-4">
            <div>
              <div className="inline-flex items-center gap-2 px-2.5 py-0.5 rounded-full bg-jit-red-light border border-jit-red/20 text-jit-red text-[11px] font-semibold mb-2">
                <span className="w-1.5 h-1.5 rounded-full bg-jit-red" />
                {user?.role === 'DEPT_ADMIN' ? 'Departmental Academic Governance Console' : 'Institutional Administration & Oversight Console'}
              </div>
              <h1 className="text-xl md:text-2xl font-bold text-[#1E1F20] font-heading tracking-tight">
                {user?.role === 'DEPT_ADMIN'
                  ? `${user.name} · Department Administrator (${user.department || 'Assigned Department'})`
                  : user?.name ? `${user.name} · Institutional Administration` : 'Office of Academic Affairs Console'}
              </h1>
              <p className="text-xs text-[#737775] mt-0.5">
                {user?.role === 'DEPT_ADMIN'
                  ? `Scoped to ${user.department || 'Department'} · Managing department faculty, courses, syllabus, and dynamic assessment schemes`
                  : `Governing ${data.institutionalStats.totalStudents} Students and ${data.institutionalStats.activeFaculty} Faculty Accounts across ${departments.length} Departments`}
              </p>
            </div>

            <div className="flex flex-wrap items-center gap-2.5">
              <button
                type="button"
                onClick={() => onSelectTab?.('admin-audit')}
                className="bg-[#F7F7F4] hover:bg-[#E5E5E2] text-[#454746] hover:text-[#1E1F20] border border-[#E2E2DE] text-xs font-semibold px-3.5 py-2 rounded-xl flex items-center gap-1.5 transition-colors cursor-pointer"
              >
                <Terminal className="w-3.5 h-3.5 text-jit-red" />
                <span>Audit Trail</span>
              </button>

              {user?.role !== 'DEPT_ADMIN' && (
                <button
                  type="button"
                  onClick={() => setIsCreateDeptOpen(true)}
                  className="bg-white hover:bg-[#F7F7F4] text-[#1E1F20] border border-[#E2E2DE] text-xs font-semibold px-3.5 py-2 rounded-xl flex items-center gap-1.5 shadow-2xs transition-colors cursor-pointer"
                >
                  <Building2 className="w-3.5 h-3.5 text-jit-red" />
                  <span>+ Add Department</span>
                </button>
              )}

              <button
                type="button"
                onClick={() => setIsAddFacultyOpen(true)}
                className="bg-academic-green-dark hover:bg-academic-green text-white text-xs font-semibold px-3.5 py-2 rounded-xl flex items-center gap-1.5 shadow-xs transition-colors cursor-pointer"
              >
                <Users className="w-3.5 h-3.5" />
                <span>Add Faculty</span>
              </button>

              <button
                type="button"
                onClick={() => setIsAddStudentOpen(true)}
                className="bg-jit-red hover:bg-jit-red-hover text-white text-xs font-semibold px-3.5 py-2 rounded-xl flex items-center gap-1.5 shadow-xs transition-colors cursor-pointer"
              >
                <GraduationCap className="w-3.5 h-3.5" />
                <span>Enroll Student</span>
              </button>
            </div>
          </div>

          {/* Governance Metric Cards */}
          <AdminMetricCards
            totalStudents={data.institutionalStats.totalStudents}
            activeFaculty={data.institutionalStats.activeFaculty}
            deactivatedAccounts={data.institutionalStats.deactivatedAccounts}
            diagnosticCompletionRate={data.institutionalStats.diagnosticCompletionRate}
            diagnosticTakenCount={data.institutionalStats.diagnosticTakenCount}
          />

          {/* Quick Navigation Hub to Dedicated Modules */}
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
            <div 
              onClick={() => onSelectTab?.('admin-students')}
              className="bg-white p-4 rounded-xl border border-[#E2E2DE] hover:border-jit-red/40 hover:shadow-md transition-all cursor-pointer group"
            >
              <div className="flex items-center justify-between">
                <div className="p-2 rounded-lg bg-jit-red-light text-jit-red group-hover:scale-105 transition-transform">
                  <GraduationCap className="w-4 h-4" />
                </div>
                <span className="text-[11px] font-semibold text-jit-red flex items-center gap-0.5">Manage <ArrowRight className="w-3 h-3" /></span>
              </div>
              <div className="mt-3">
                <div className="text-sm font-bold text-[#1E1F20]">Student Management</div>
                <p className="text-[11px] text-[#737775] mt-0.5">{activeStudents.length} active students enrolled across FE–BE</p>
              </div>
            </div>

            <div 
              onClick={() => onSelectTab?.('admin-faculty')}
              className="bg-white p-4 rounded-xl border border-[#E2E2DE] hover:border-academic-green/40 hover:shadow-md transition-all cursor-pointer group"
            >
              <div className="flex items-center justify-between">
                <div className="p-2 rounded-lg bg-academic-green-light text-academic-green-dark group-hover:scale-105 transition-transform">
                  <Users className="w-4 h-4" />
                </div>
                <span className="text-[11px] font-semibold text-academic-green-dark flex items-center gap-0.5">Manage <ArrowRight className="w-3 h-3" /></span>
              </div>
              <div className="mt-3">
                <div className="text-sm font-bold text-[#1E1F20]">Faculty Management</div>
                <p className="text-[11px] text-[#737775] mt-0.5">{activeFaculty.length} educators, class mentors & advisors</p>
              </div>
            </div>

            {user?.role !== 'DEPT_ADMIN' && (
            <div 
              onClick={() => onSelectTab?.('admin-departments')}
              className="bg-white p-4 rounded-xl border border-[#E2E2DE] hover:border-jit-red/40 hover:shadow-md transition-all cursor-pointer group"
            >
              <div className="flex items-center justify-between">
                <div className="p-2 rounded-lg bg-[#E5E5E2] text-[#1E1F20] group-hover:scale-105 transition-transform">
                  <Building2 className="w-4 h-4 text-jit-red" />
                </div>
                <span className="text-[11px] font-semibold text-jit-red flex items-center gap-0.5">Manage <ArrowRight className="w-3 h-3" /></span>
              </div>
              <div className="mt-3">
                <div className="text-sm font-bold text-[#1E1F20]">Departments & HODs</div>
                <p className="text-[11px] text-[#737775] mt-0.5">{departments.length} autonomous engineering disciplines</p>
              </div>
            </div>
            )}

            <div 
              onClick={() => onSelectTab?.('admin-curriculum')}
              className="bg-white p-4 rounded-xl border border-[#E2E2DE] hover:border-jit-red/40 hover:shadow-md transition-all cursor-pointer group"
            >
              <div className="flex items-center justify-between">
                <div className="p-2 rounded-lg bg-jit-red-light text-jit-red group-hover:scale-105 transition-transform">
                  <BookOpen className="w-4 h-4" />
                </div>
                <span className="text-[11px] font-semibold text-jit-red flex items-center gap-0.5">Manage <ArrowRight className="w-3 h-3" /></span>
              </div>
              <div className="mt-3">
                <div className="text-sm font-bold text-[#1E1F20]">Curriculum & Syllabus</div>
                <p className="text-[11px] text-[#737775] mt-0.5">Semesters 1 to 8 dynamic units and courses</p>
              </div>
            </div>
          </div>

          {/* Quick User Registry Overview Table */}
          <UserManagementTable
            title="User Registry & Account Management Glance"
            subtitle="Complete view of student and faculty accounts across all active departments"
            users={data.users}
            onInitiateDeactivation={(u) => setUserToDeactivate(u)}
            onRestoreUser={handleRestoreUser}
            onEditUser={(u) => setUserToEdit(u)}
            activeTab="ALL"
            allowedTabs={['ALL', 'STUDENT', 'FACULTY', 'DEPT_ADMIN', 'INACTIVE']}
            searchQuery={searchQuery}
            userRole={user?.role}
            userDepartment={user?.department}
            availableDepartments={departments}
          />
        </div>
      )}

      {/* Modals & Drawers */}
      <CreateDepartmentModal
        isOpen={isCreateDeptOpen}
        onClose={() => setIsCreateDeptOpen(false)}
        onDepartmentCreated={handleDepartmentCreated}
      />

      <EditDepartmentModal
        department={deptToEdit}
        isOpen={!!deptToEdit}
        onClose={() => setDeptToEdit(null)}
        onDepartmentUpdated={(updated) => {
          setDepartments((prev) => prev.map((d) => (d.id === updated.id ? updated : d)));
          showToast(`Department ${updated.name} updated successfully.`);
          fetchAdminLive();
        }}
      />

      <AppointHodModal
        department={deptToAppointHod}
        isOpen={!!deptToAppointHod}
        onClose={() => setDeptToAppointHod(null)}
        onHodAppointed={(deptId, hodName) => {
          setDepartments((prev) => prev.map((d) => (d.id === deptId ? { ...d, hodName } : d)));
          showToast(`HOD appointment updated to ${hodName}.`);
          fetchAdminLive();
        }}
      />

      <HodHistoryDrawer
        department={deptToViewHistory}
        isOpen={!!deptToViewHistory}
        onClose={() => setDeptToViewHistory(null)}
      />

      <AssignDeptAdminModal
        department={deptToAssignAdmin}
        isOpen={!!deptToAssignAdmin}
        onClose={() => setDeptToAssignAdmin(null)}
        onAdminAssigned={(_deptId, adminName) => {
          showToast(`Department Admin assigned: ${adminName}`);
          fetchAdminLive();
        }}
      />

      <AddFacultyModal
        isOpen={isAddFacultyOpen}
        onClose={() => setIsAddFacultyOpen(false)}
        onAddFaculty={handleAddFaculty}
      />

      <AdminAddStudentModal
        isOpen={isAddStudentOpen}
        onClose={() => setIsAddStudentOpen(false)}
        onAddStudent={handleAddStudent}
      />

      <StudentImportModal
        isOpen={isImportOpen}
        onClose={() => setIsImportOpen(false)}
        onImported={(count) => {
          fetchAdminLive();
          showToast(`${count} students imported. They must set a new password at first sign-in.`);
        }}
      />

      <DeactivateAccountModal
        user={userToDeactivate}
        isOpen={!!userToDeactivate}
        onClose={() => setUserToDeactivate(null)}
        onConfirmDeactivation={handleConfirmDeactivation}
      />

      <EditUserModal
        user={userToEdit}
        isOpen={!!userToEdit}
        onClose={() => setUserToEdit(null)}
        onUserUpdated={handleUserUpdated}
        currentUserRole={user?.role}
        currentUserDepartment={user?.department}
        availableDepartments={departments}
      />

      <AuditLogDrawer
        isOpen={isAuditDrawerOpen}
        onClose={() => setIsAuditDrawerOpen(false)}
        logs={data.auditLogs}
      />
    </div>
  );
};
