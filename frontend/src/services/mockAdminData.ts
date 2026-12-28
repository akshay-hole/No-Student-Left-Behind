// Admin view types. (Formerly also held a mock dataset; all admin data now comes from the API.)
export interface AdminUserRecord {
  id: string;
  name: string;
  firstName?: string;
  lastName?: string;
  email: string;
  phoneNumber?: string;
  roles?: string[];
  role: 'Student' | 'Faculty' | 'Admin' | 'Dept Admin';
  department: string;
  identifier: string; // Roll No or Employee ID
  designation?: string;
  currentSemester?: number;
  currentYearCode?: string;
  status: 'Active' | 'Inactive';
  registeredDate: string;
  deactivatedAt?: string;
  deactivationReason?: string;
}

export interface SystemAuditEvent {
  id: string;
  timestamp: string;
  action: string;
  performedBy: string;
  targetResource: string;
  ipAddress: string;
  details: string;
  severity: 'Info' | 'Warning' | 'Critical';
}

export interface AdminDashboardData {
  institutionalStats: {
    totalStudents: number;
    activeFaculty: number;
    deactivatedAccounts: number;
    totalDepartments: number;
    /** Share of active students with at least one submitted diagnostic; null when unknown. */
    diagnosticCompletionRate: number | null;
    diagnosticTakenCount: number | null;
    /** From /faculty/insights early-warning rules; null when unavailable. */
    goodStandingCount: number | null;
    atRiskCount: number | null;
    criticalCount: number | null;
    warningCount: number | null;
  };
  users: AdminUserRecord[];
  auditLogs: SystemAuditEvent[];
}
