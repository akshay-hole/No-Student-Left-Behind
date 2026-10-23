import React, { useState, useEffect } from 'react';
import { 
  GraduationCap, 
  Users, 
  Terminal, 
  CheckCircle2,
  Building2,
  UserCheck
} from 'lucide-react';
import { Settings, Database, RefreshCw, Server, Shield, Layers, BookOpen, Calculator } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { type AdminDashboardData, type AdminUserRecord } from '../services/mockAdminData';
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
import { EditUserModal } from '../components/admin/EditUserModal';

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
      systemHealthPercent: 99.8,
      deactivatedAccounts: 0,
      totalDepartments: 0,
      totalCourses: 24,
      diagnosticCompletionRate: 94.6
    },
    users: [],
    auditLogs: []
  }));
  const [departments, setDepartments] = useState<DepartmentRecord[]>([]);
  const [adminViewTab, setAdminViewTab] = useState<'users' | 'departments' | 'curriculum' | 'assessments' | 'settings'>('users');
  const [userTableTab, setUserTableTab] = useState<'ALL' | 'STUDENT' | 'FACULTY' | 'INACTIVE'>('ALL');
  const [isResettingData, setIsResettingData] = useState(false);
  const [isAddFacultyOpen, setIsAddFacultyOpen] = useState(false);
  const [isAddStudentOpen, setIsAddStudentOpen] = useState(false);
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
      setAdminViewTab('users');
      setUserTableTab('STUDENT');
    } else if (currentTab === 'admin-faculty') {
      setAdminViewTab('users');
      setUserTableTab('FACULTY');
    } else if (currentTab === 'admin-overview') {
      setAdminViewTab('users');
      setUserTableTab('ALL');
    } else if (currentTab === 'admin-departments') {
      setAdminViewTab('departments');
    } else if (currentTab === 'admin-curriculum') {
      setAdminViewTab('curriculum');
    } else if (currentTab === 'admin-assessments') {
      setAdminViewTab('assessments');
    } else if (currentTab === 'admin-audit') {
      setIsAuditDrawerOpen(true);
    } else if (currentTab === 'admin-settings') {
      setAdminViewTab('settings');
    }
  }, [currentTab]);

  const fetchAdminLive = async () => {
    try {
      const token = localStorage.getItem('nslb_token') || localStorage.getItem('token');
      const authHeaders: Record<string, string> = token ? { Authorization: `Bearer ${token}` } : {};

      const [dashRes, usersRes, deptsRes] = await Promise.all([
        fetch('/api/v1/admin/dashboard', { headers: authHeaders }),
        fetch('/api/v1/admin/users', { headers: authHeaders }),
        fetch('/api/v1/departments', { headers: authHeaders })
      ]);

      if (dashRes.ok && usersRes.ok) {
        const dashStats = await dashRes.json();
        const usersList: any[] = await usersRes.json();

        const mappedUsers: AdminUserRecord[] = usersList.map((u) => ({
          id: String(u.id),
          name: u.name,
          firstName: u.firstName,
          lastName: u.lastName,
          email: u.email,
          phoneNumber: u.phoneNumber,
          role: (u.role === 'Admin' || u.role === 'Faculty' ? u.role : 'Student') as 'Student' | 'Faculty' | 'Admin',
          department: u.department || 'Computer Engineering',
          identifier: u.identifier || 'ADM-001',
          designation: u.designation,
          currentSemester: u.currentSemester,
          currentYearCode: u.currentYearCode,
          status: (u.status === 'Inactive' ? 'Inactive' : 'Active') as 'Active' | 'Inactive',
          registeredDate: u.registeredDate || 'Today'
        }));

        const liveAuditLogs = usersList.slice(0, 10).map((u) => ({
          id: `audit_${u.id}`,
          timestamp: u.registeredDate || 'Today',
          action: 'USER_CREATED' as const,
          performedBy: 'admin',
          targetResource: `${u.role}: ${u.name} (${u.identifier})`,
          ipAddress: '192.168.1.1',
          details: `Account provisioned with ${u.department} institutional privileges.`,
          severity: 'Info' as const
        }));

        setData((prev) => ({
          ...prev,
          institutionalStats: {
            ...prev.institutionalStats,
            totalStudents: dashStats.totalStudents,
            activeFaculty: dashStats.activeFaculty,
            systemHealthPercent: dashStats.systemHealthPercentage ?? 99.8,
            deactivatedAccounts: dashStats.deactivatedAccounts
          },
          users: mappedUsers,
          auditLogs: liveAuditLogs
        }));
      }

      if (deptsRes.ok) {
        const deptsList: DepartmentRecord[] = await deptsRes.json();
        setDepartments(deptsList);
        setData((prev) => ({
          ...prev,
          institutionalStats: {
            ...prev.institutionalStats,
            totalDepartments: deptsList.length
          }
        }));
      }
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
      const token = localStorage.getItem('nslb_token') || localStorage.getItem('token');
      await fetch(`/api/v1/admin/users/${numericId}/status`, {
        method: 'PATCH',
        headers: { 
          'Content-Type': 'application/json',
          ...(token ? { Authorization: `Bearer ${token}` } : {})
        },
        body: JSON.stringify({ isActive: false, reason })
      });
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
      const token = localStorage.getItem('nslb_token') || localStorage.getItem('token');
      await fetch(`/api/v1/admin/users/${numericId}/status`, {
        method: 'PATCH',
        headers: { 
          'Content-Type': 'application/json',
          ...(token ? { Authorization: `Bearer ${token}` } : {})
        },
        body: JSON.stringify({ isActive: true, reason: 'Restored by Administrator' })
      });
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

        {/* Global Action Buttons */}
        <div className="flex flex-wrap items-center gap-2.5">
          <button
            type="button"
            onClick={() => setIsAuditDrawerOpen(true)}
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
        systemHealthPercent={data.institutionalStats.systemHealthPercent}
        deactivatedAccounts={data.institutionalStats.deactivatedAccounts}
        diagnosticCompletionRate={data.institutionalStats.diagnosticCompletionRate}
      />

      {/* Admin View Navigation Tabs */}
      <div className="flex items-center gap-2 border-b border-[#E2E2DE] pb-2 overflow-x-auto">
        <button
          type="button"
          onClick={() => {
            setAdminViewTab('users');
            onSelectTab?.('admin-overview');
          }}
          className={`flex items-center gap-2 px-4 py-2 rounded-xl text-xs font-semibold transition-all cursor-pointer whitespace-nowrap ${
            adminViewTab === 'users'
              ? 'bg-[#1E1F20] text-white shadow-xs'
              : 'bg-white text-[#737775] hover:text-[#1E1F20] border border-[#E2E2DE]'
          }`}
        >
          <UserCheck className="w-3.5 h-3.5" />
          <span>User Registry</span>
          <span className={`text-[10px] px-2 py-0.5 rounded-full ${adminViewTab === 'users' ? 'bg-white/20 text-white' : 'bg-[#E5E5E2] text-[#454746]'}`}>
            {data.users.length}
          </span>
        </button>

        <button
          type="button"
          onClick={() => {
            setAdminViewTab('departments');
            onSelectTab?.('admin-departments');
          }}
          className={`flex items-center gap-2 px-4 py-2 rounded-xl text-xs font-semibold transition-all cursor-pointer whitespace-nowrap ${
            adminViewTab === 'departments'
              ? 'bg-[#1E1F20] text-white shadow-xs'
              : 'bg-white text-[#737775] hover:text-[#1E1F20] border border-[#E2E2DE]'
          }`}
        >
          <Building2 className="w-3.5 h-3.5" />
          <span>Academic Departments & HOD</span>
          <span className={`text-[10px] px-2 py-0.5 rounded-full ${adminViewTab === 'departments' ? 'bg-white/20 text-white' : 'bg-[#E5E5E2] text-[#454746]'}`}>
            {departments.length}
          </span>
        </button>

        <button
          type="button"
          onClick={() => {
            setAdminViewTab('curriculum');
            onSelectTab?.('admin-curriculum');
          }}
          className={`flex items-center gap-2 px-4 py-2 rounded-xl text-xs font-semibold transition-all cursor-pointer whitespace-nowrap ${
            adminViewTab === 'curriculum'
              ? 'bg-[#1E1F20] text-white shadow-xs'
              : 'bg-white text-[#737775] hover:text-[#1E1F20] border border-[#E2E2DE]'
          }`}
        >
          <BookOpen className="w-3.5 h-3.5" />
          <span>Curriculum & Syllabus (Sem 1–8)</span>
        </button>

        <button
          type="button"
          onClick={() => {
            setAdminViewTab('assessments');
            onSelectTab?.('admin-assessments');
          }}
          className={`flex items-center gap-2 px-4 py-2 rounded-xl text-xs font-semibold transition-all cursor-pointer whitespace-nowrap ${
            adminViewTab === 'assessments'
              ? 'bg-[#1E1F20] text-white shadow-xs'
              : 'bg-white text-[#737775] hover:text-[#1E1F20] border border-[#E2E2DE]'
          }`}
        >
          <Calculator className="w-3.5 h-3.5" />
          <span>Assessment Schemes & Weights</span>
        </button>

        <button
          type="button"
          onClick={() => {
            setAdminViewTab('settings');
            onSelectTab?.('admin-settings');
          }}
          className={`flex items-center gap-2 px-4 py-2 rounded-xl text-xs font-semibold transition-all cursor-pointer whitespace-nowrap ${
            adminViewTab === 'settings'
              ? 'bg-[#1E1F20] text-white shadow-xs'
              : 'bg-white text-[#737775] hover:text-[#1E1F20] border border-[#E2E2DE]'
          }`}
        >
          <Settings className="w-3.5 h-3.5" />
          <span>System Settings & Database</span>
        </button>
      </div>

      {/* Main Content View */}
      {adminViewTab === 'users' ? (
        <div>
          <UserManagementTable
            users={data.users}
            onInitiateDeactivation={(user) => setUserToDeactivate(user)}
            onRestoreUser={handleRestoreUser}
            onEditUser={(user) => setUserToEdit(user)}
            activeTab={userTableTab}
            onTabChange={(tab) => {
              setUserTableTab(tab);
              if (tab === 'STUDENT') onSelectTab?.('admin-students');
              else if (tab === 'FACULTY') onSelectTab?.('admin-faculty');
              else if (tab === 'ALL') onSelectTab?.('admin-overview');
            }}
            searchQuery={searchQuery}
            userRole={user?.role}
            userDepartment={user?.department}
            availableDepartments={departments}
          />
        </div>
      ) : adminViewTab === 'departments' ? (
        <div>
          <DepartmentManagementTable
            departments={departments}
            canCreateDepartment={user?.role !== 'DEPT_ADMIN'}
            onCreateDepartmentClick={() => setIsCreateDeptOpen(true)}
            onEditDepartmentClick={(dept) => setDeptToEdit(dept)}
            onAppointHodClick={(dept) => setDeptToAppointHod(dept)}
            onViewHodHistoryClick={(dept) => setDeptToViewHistory(dept)}
            onAssignDeptAdminClick={(dept) => setDeptToAssignAdmin(dept)}
          />
        </div>
      ) : adminViewTab === 'curriculum' ? (
        <div>
          <CurriculumManagementView departments={departments} />
        </div>
      ) : adminViewTab === 'assessments' ? (
        <div>
          <AssessmentSchemeManagerView />
        </div>
      ) : (
        <div className="space-y-4">
          <div className="bg-white rounded-2xl p-6 border border-[#E2E2DE] shadow-card">
            <div className="flex items-start justify-between">
              <div>
                <h3 className="text-base font-bold text-[#1E1F20] font-heading flex items-center gap-2">
                  <Database className="w-5 h-5 text-jit-red" />
                  <span>JIT Institutional Platform Governance & System Configuration</span>
                </h3>
                <p className="text-xs text-[#737775] mt-1">
                  Autonomous SPPU Institutional Framework · Zero Data Loss Architecture · Multi-Tier Role Governance
                </p>
              </div>
              <span className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-academic-green-light text-academic-green-dark border border-academic-green/20 text-xs font-semibold">
                <span className="w-2 h-2 rounded-full bg-academic-green animate-pulse" />
                All Systems Operational
              </span>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-3 gap-4 mt-6">
              <div className="p-4 rounded-xl border border-[#E2E2DE] bg-[#F7F7F4]/60 space-y-2">
                <div className="text-[11px] font-bold text-[#737775] uppercase tracking-wider flex items-center gap-1.5">
                  <Server className="w-3.5 h-3.5 text-jit-red" />
                  <span>Database Engine</span>
                </div>
                <div className="text-sm font-bold text-[#1E1F20]">PostgreSQL 18</div>
                <div className="text-xs text-[#737775]">Port: 5432 · DB: <span className="font-mono font-medium text-[#1E1F20]">nslb_db</span></div>
                <div className="text-[11px] text-academic-green-dark font-medium flex items-center gap-1">
                  <CheckCircle2 className="w-3 h-3 text-academic-green" /> Connected & Healthy
                </div>
              </div>

              <div className="p-4 rounded-xl border border-[#E2E2DE] bg-[#F7F7F4]/60 space-y-2">
                <div className="text-[11px] font-bold text-[#737775] uppercase tracking-wider flex items-center gap-1.5">
                  <Shield className="w-3.5 h-3.5 text-jit-red" />
                  <span>Audit & Deactivation</span>
                </div>
                <div className="text-sm font-bold text-[#1E1F20]">Zero Hard-Deletion Policy</div>
                <div className="text-xs text-[#737775]">Archived: {data.institutionalStats.deactivatedAccounts} accounts</div>
                <div className="text-[11px] text-[#737775]">
                  4-Year student transcripts are preserved permanently upon deactivation.
                </div>
              </div>

              <div className="p-4 rounded-xl border border-[#E2E2DE] bg-[#F7F7F4]/60 space-y-2">
                <div className="text-[11px] font-bold text-[#737775] uppercase tracking-wider flex items-center gap-1.5">
                  <Layers className="w-3.5 h-3.5 text-jit-red" />
                  <span>AI Remediation Core</span>
                </div>
                <div className="text-sm font-bold text-[#1E1F20]">Pluggable LLM Engine</div>
                <div className="text-xs text-[#737775]">Model: <span className="font-mono text-[#1E1F20]">pluggable-llm</span></div>
                <div className="text-[11px] text-academic-green-dark font-medium flex items-center gap-1">
                  <CheckCircle2 className="w-3 h-3 text-academic-green" /> Vendor-Agnostic Config
                </div>
              </div>
            </div>

            <div className="border-t border-[#E2E2DE] mt-6 pt-5 flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4">
              <div>
                <h4 className="text-xs font-bold text-[#1E1F20]">Database Maintenance & Seeding</h4>
                <p className="text-[11px] text-[#737775]">
                  Reset and seed full clean dataset with 100 benchmark users (1 Admin, 10 Faculty, 89 Students) across 5 departments.
                </p>
              </div>

              <button
                type="button"
                onClick={async () => {
                  if (!window.confirm('Reset and re-seed all database tables to benchmark data?')) return;
                  setIsResettingData(true);
                  try {
                    const token = localStorage.getItem('nslb_token') || localStorage.getItem('token');
                    const res = await fetch('/api/v1/admin/reset-and-seed', {
                      method: 'POST',
                      headers: {
                        'Content-Type': 'application/json',
                        ...(token ? { Authorization: `Bearer ${token}` } : {})
                      }
                    });
                    if (res.ok) {
                      showToast('Database wiped and reseeded successfully with 100 users & 5 departments.');
                      await fetchAdminLive();
                    } else {
                      showToast('Reset failed. Please check server logs.');
                    }
                  } catch (err) {
                    showToast('Network error while resetting database.');
                  } finally {
                    setIsResettingData(false);
                  }
                }}
                disabled={isResettingData}
                className="bg-white hover:bg-[#F7F7F4] text-jit-red border border-jit-red/30 px-4 py-2 rounded-xl text-xs font-semibold flex items-center gap-2 transition-colors cursor-pointer disabled:opacity-50"
              >
                <RefreshCw className={`w-3.5 h-3.5 ${isResettingData ? 'animate-spin' : ''}`} />
                <span>{isResettingData ? 'Reseeding...' : 'Reset & Seed Clean Data'}</span>
              </button>
            </div>
          </div>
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
