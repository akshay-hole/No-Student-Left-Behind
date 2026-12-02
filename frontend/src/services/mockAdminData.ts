export interface AdminUserRecord {
  id: string;
  name: string;
  firstName?: string;
  lastName?: string;
  email: string;
  phoneNumber?: string;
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
  action: 'USER_CREATED' | 'ACCOUNT_DEACTIVATED' | 'ACCOUNT_RESTORED' | 'DIAGNOSTIC_COMPLETED' | 'GRADE_PUBLISHED' | 'ROLE_UPDATED';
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
    systemHealthPercent: number;
    deactivatedAccounts: number;
    totalDepartments: number;
    totalCourses: number;
    diagnosticCompletionRate: number;
  };
  users: AdminUserRecord[];
  auditLogs: SystemAuditEvent[];
}

export const ADMIN_DATA: AdminDashboardData = {
  institutionalStats: {
    totalStudents: 1420,
    activeFaculty: 78,
    systemHealthPercent: 99.8,
    deactivatedAccounts: 12,
    totalDepartments: 6,
    totalCourses: 48,
    diagnosticCompletionRate: 94.6
  },
  users: [
    {
      id: 'usr_1042',
      name: 'Ananya Sharma',
      email: 'ananya.sharma@jit.edu.in',
      role: 'Student',
      department: 'Computer Engineering',
      identifier: '2023-AIDS-042',
      status: 'Active',
      registeredDate: '12 Aug 2023'
    },
    {
      id: 'usr_1018',
      name: 'Rohan Deshmukh',
      email: 'rohan.deshmukh@jit.edu.in',
      role: 'Student',
      department: 'Computer Engineering',
      identifier: '2023-AIDS-018',
      status: 'Active',
      registeredDate: '12 Aug 2023'
    },
    {
      id: 'usr_0812',
      name: 'Prof. Rajiv Mehta',
      email: 'rajiv.mehta@jit.edu.in',
      role: 'Faculty',
      department: 'Computer Engineering',
      identifier: 'EMP-0812',
      status: 'Active',
      registeredDate: '15 Jun 2021'
    },
    {
      id: 'usr_0001',
      name: 'Dr. Sunita Rao',
      email: 'admin.affairs@jit.edu.in',
      role: 'Admin',
      department: 'Office of Academic Affairs',
      identifier: 'ADM-0001',
      status: 'Active',
      registeredDate: '01 Jan 2020'
    },
    {
      id: 'usr_0744',
      name: 'Dr. Arvind Joshi',
      email: 'arvind.joshi@jit.edu.in',
      role: 'Faculty',
      department: 'Mechanical Engineering',
      identifier: 'EMP-0744',
      status: 'Active',
      registeredDate: '10 Jul 2022'
    },
    {
      id: 'usr_1031',
      name: 'Sneha Patil',
      email: 'sneha.patil@jit.edu.in',
      role: 'Student',
      department: 'Computer Engineering',
      identifier: '2023-AIDS-031',
      status: 'Active',
      registeredDate: '12 Aug 2023'
    },
    {
      id: 'usr_0911',
      name: 'Prof. Kavita Rao (Archived)',
      email: 'kavita.rao.arch@jit.edu.in',
      role: 'Faculty',
      department: 'Electronics & Telecommunication',
      identifier: 'EMP-0611',
      status: 'Inactive',
      registeredDate: '05 Aug 2021',
      deactivatedAt: '15 Sep 2025',
      deactivationReason: 'Sabbatical / Academic Leave'
    },
    {
      id: 'usr_0989',
      name: 'Mayur Thorat (Transferred)',
      email: 'mayur.thorat@jit.edu.in',
      role: 'Student',
      department: 'Information Technology',
      identifier: '2022-IT-089',
      status: 'Inactive',
      registeredDate: '14 Aug 2022',
      deactivatedAt: '10 Aug 2025',
      deactivationReason: 'Transferred to Mumbai University (Records Preserved)'
    },
    {
      id: 'usr_1052',
      name: 'Amit Verma',
      email: 'amit.verma@jit.edu.in',
      role: 'Student',
      department: 'Computer Engineering',
      identifier: '2023-AIDS-052',
      status: 'Active',
      registeredDate: '12 Aug 2023'
    },
    {
      id: 'usr_0823',
      name: 'Prof. Dinesh Sawant',
      email: 'dinesh.sawant@jit.edu.in',
      role: 'Faculty',
      department: 'Civil Engineering',
      identifier: 'EMP-0823',
      status: 'Active',
      registeredDate: '20 Sep 2023'
    }
  ],
  auditLogs: [
    {
      id: 'aud_801',
      timestamp: 'Today, 10:45 AM',
      action: 'USER_CREATED',
      performedBy: 'Prof. Rajiv Mehta (EMP-0812)',
      targetResource: 'Student: Pooja Kulkarni (2023-AIDS-065)',
      ipAddress: '192.168.1.45',
      details: 'Registered new student into TE Comp Div B cohort.',
      severity: 'Info'
    },
    {
      id: 'aud_800',
      timestamp: 'Yesterday, 04:12 PM',
      action: 'ACCOUNT_DEACTIVATED',
      performedBy: 'Dr. Sunita Rao (ADM-0001)',
      targetResource: 'Student: Mayur Thorat (2022-IT-089)',
      ipAddress: '192.168.1.10',
      details: 'Soft deactivation executed. Reason: University Transfer. 4-year transcript preserved.',
      severity: 'Warning'
    },
    {
      id: 'aud_799',
      timestamp: '10 Nov 2025, 02:30 PM',
      action: 'DIAGNOSTIC_COMPLETED',
      performedBy: 'Student: Ananya Sharma (2023-AIDS-042)',
      targetResource: 'Quiz: DBMS Unit 3 Normalization',
      ipAddress: '10.20.4.112',
      details: 'Diagnostic submission evaluated. Identified weak topic: 3NF Decomposition (35%).',
      severity: 'Info'
    },
    {
      id: 'aud_798',
      timestamp: '08 Nov 2025, 11:20 AM',
      action: 'GRADE_PUBLISHED',
      performedBy: 'Prof. Rajiv Mehta (EMP-0812)',
      targetResource: 'Subject: CS301 Operating Systems (Sem 5)',
      ipAddress: '192.168.1.45',
      details: 'Mid-term internal continuous evaluation marks published. Grading locked.',
      severity: 'Info'
    },
    {
      id: 'aud_797',
      timestamp: '05 Nov 2025, 09:15 AM',
      action: 'ROLE_UPDATED',
      performedBy: 'Dr. Sunita Rao (ADM-0001)',
      targetResource: 'Faculty: Prof. Dinesh Sawant',
      ipAddress: '192.168.1.10',
      details: 'Assigned Department Advisory committee privileges.',
      severity: 'Info'
    }
  ]
};
