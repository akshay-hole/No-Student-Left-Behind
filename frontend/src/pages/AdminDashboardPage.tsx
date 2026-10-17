import React, { useState, useEffect } from 'react';
import { 
  GraduationCap, 
  Users, 
  Terminal, 
  CheckCircle2 
} from 'lucide-react';
import { ADMIN_DATA, type AdminUserRecord } from '../services/mockAdminData';
import { AdminMetricCards } from '../components/admin/AdminMetricCards';
import { UserManagementTable } from '../components/admin/UserManagementTable';
import { AddFacultyModal } from '../components/admin/AddFacultyModal';
import { AdminAddStudentModal } from '../components/admin/AdminAddStudentModal';
import { DeactivateAccountModal } from '../components/admin/DeactivateAccountModal';
import { AuditLogDrawer } from '../components/admin/AuditLogDrawer';

export const AdminDashboardPage: React.FC = () => {
  const [data, setData] = useState(ADMIN_DATA);
  const [isAddFacultyOpen, setIsAddFacultyOpen] = useState(false);
  const [isAddStudentOpen, setIsAddStudentOpen] = useState(false);
  const [userToDeactivate, setUserToDeactivate] = useState<AdminUserRecord | null>(null);
  const [isAuditDrawerOpen, setIsAuditDrawerOpen] = useState(false);
  const [toastMessage, setToastMessage] = useState<string | null>(null);

  useEffect(() => {
    let isMounted = true;
    const fetchAdminLive = async () => {
      try {
        const [dashRes, usersRes] = await Promise.all([
          fetch('/api/v1/admin/dashboard'),
          fetch('/api/v1/admin/users')
        ]);

        if (!isMounted) return;

        if (dashRes.ok && usersRes.ok) {
          const dashStats = await dashRes.json();
          const usersList: any[] = await usersRes.json();

          const mappedUsers: AdminUserRecord[] = usersList.map((u) => ({
            id: String(u.id),
            name: u.name,
            email: u.email,
            role: (u.role === 'Admin' || u.role === 'Faculty' ? u.role : 'Student') as 'Student' | 'Faculty' | 'Admin',
            department: u.department || 'Computer Engineering',
            identifier: u.identifier || 'ADM-001',
            status: (u.status === 'Inactive' ? 'Inactive' : 'Active') as 'Active' | 'Inactive',
            registeredDate: u.registeredDate || 'Today'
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
            users: mappedUsers
          }));
        }
      } catch (err) {
        console.warn('Could not load live admin statistics, using fallback mock data:', err);
      }
    };

    fetchAdminLive();
    return () => { isMounted = false; };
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
          performedBy: 'Dr. Sunita Rao (ADM-0001)',
          targetResource: `Student: ${newStudent.name} (${newStudent.identifier})`,
          ipAddress: '192.168.1.10',
          details: `Enrolled new student into ${newStudent.department}.`,
          severity: 'Info'
        },
        ...prev.auditLogs
      ]
    }));
    showToast(`Student ${newStudent.name} (${newStudent.identifier}) enrolled successfully.`);
  };

  const handleConfirmDeactivation = async (user: AdminUserRecord, reason: string) => {
    try {
      const numericId = user.id.replace(/\D/g, '') || user.id;
      await fetch(`/api/v1/admin/users/${numericId}/status`, {
        method: 'PATCH',
        headers: { 'Content-Type': 'application/json' },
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
      await fetch(`/api/v1/admin/users/${numericId}/status`, {
        method: 'PATCH',
        headers: { 'Content-Type': 'application/json' },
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
            Institutional Administration & Oversight Console
          </div>
          <h1 className="text-xl md:text-2xl font-bold text-[#1E1F20] font-heading tracking-tight">
            Office of Academic Affairs Console
          </h1>
          <p className="text-xs text-[#737775] mt-0.5">
            Governing 1,420 Students and 78 Faculty Accounts across 6 Departments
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

      {/* Master User Lifecycle Table */}
      <div>
        <UserManagementTable
          users={data.users}
          onInitiateDeactivation={(user) => setUserToDeactivate(user)}
          onRestoreUser={handleRestoreUser}
          onEditUser={(user) => showToast(`Opening edit modal for ${user.name}`)}
        />
      </div>

      {/* Modals & Drawers */}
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

      <AuditLogDrawer
        isOpen={isAuditDrawerOpen}
        onClose={() => setIsAuditDrawerOpen(false)}
        logs={data.auditLogs}
      />
    </div>
  );
};
