// Faculty view types. (Formerly also held a mock dataset; all faculty data now comes from the API.)
export interface FacultyStudentItem {
  id: string;
  rollNumber: string;
  name: string;
  email: string;
  branch: string;
  year: string;
  semester: number;
  division: string;
  attendance: number | null;
  weakTopicsCount: number;
  advisoryPoints: number;
  cgpa: number | null;
  status: 'Good Standing' | 'Attention Needed' | 'Critical At-Risk';
  diagnosticCompleted: boolean;
  tasksPending: number;
  longitudinalNotes?: string;
  fourYearGaps?: {
    year: string;
    semester: string;
    subject: string;
    gapDetected: string;
    status: 'Persistent' | 'Resolved' | 'Partial';
  }[];
}

export interface AtRiskStudentAlert {
  id: string;
  studentId: string;
  name: string;
  rollNumber: string;
  attendance: number | null;
  weakTopicsCount: number;
  primaryRisk: string;
  persistentGap: string | null;
  severity: 'Critical' | 'Warning';
  recommendedIntervention: string;
  reasons?: string[];
}

export interface TopicCluster {
  id: number;
  subject: string;
  topic: string;
  failingPercentage: number | null;
  strugglingStudentsCount: number;
  totalStudentsCount: number | null;
  unit: string | null;
  averageMastery?: number;
}

export interface FacultyDashboardData {
  cohort: {
    facultyName: string;
    employeeId: string;
    department: string;
    assignedBatch: string;
    academicYear: string;
  };
  metrics: {
    totalMentees: number;
    atRiskCount: number;
    averageAttendance: number | null;
    diagnosticTakenCount: number;
    totalDiagnostics: number;
  };
  atRiskAlerts: AtRiskStudentAlert[];
  weakTopicClusters: TopicCluster[];
  students: FacultyStudentItem[];
}
