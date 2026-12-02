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
  persistentGap: string;
  severity: 'Critical' | 'Warning';
  recommendedIntervention: string;
}

export interface TopicCluster {
  id: number;
  subject: string;
  topic: string;
  failingPercentage: number;
  strugglingStudentsCount: number;
  totalStudentsCount: number;
  unit: string;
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
    averageAttendance: number;
    diagnosticTakenCount: number;
    totalDiagnostics: number;
  };
  atRiskAlerts: AtRiskStudentAlert[];
  weakTopicClusters: TopicCluster[];
  students: FacultyStudentItem[];
}

export const FACULTY_DATA: FacultyDashboardData = {
  cohort: {
    facultyName: 'Prof. Rajiv Mehta',
    employeeId: 'EMP-0812',
    department: 'Department of Computer Engineering',
    assignedBatch: 'TE Comp - Div B',
    academicYear: 'AY 2025 - 2026'
  },
  metrics: {
    totalMentees: 64,
    atRiskCount: 7,
    averageAttendance: 84.2,
    diagnosticTakenCount: 58,
    totalDiagnostics: 64
  },
  atRiskAlerts: [
    {
      id: 'alert_1',
      studentId: 'std_2023_018',
      name: 'Rohan Deshmukh',
      rollNumber: '2023-AIDS-018',
      attendance: 68.0,
      weakTopicsCount: 4,
      primaryRisk: 'Low Attendance (<75%) & Diagnostic Failure',
      persistentGap: 'Pointers mechanics (SE) resurfaced in OS Page Replacement (TE)',
      severity: 'Critical',
      recommendedIntervention: 'Schedule 1-on-1 Memory Clinic & Assign 10-Day C Pointers Micro-Drill'
    },
    {
      id: 'alert_2',
      studentId: 'std_2023_031',
      name: 'Sneha Patil',
      rollNumber: '2023-AIDS-031',
      attendance: 71.5,
      weakTopicsCount: 3,
      primaryRisk: 'Sub-75% Attendance & Relational Normalization Gap',
      persistentGap: '3NF & BCNF functional dependency synthesis struggle',
      severity: 'Warning',
      recommendedIntervention: 'Assign NPTEL DBMS Week 3 video drill & peer-assisted review'
    },
    {
      id: 'alert_3',
      studentId: 'std_2023_052',
      name: 'Amit Verma',
      rollNumber: '2023-AIDS-052',
      attendance: 74.0,
      weakTopicsCount: 3,
      primaryRisk: 'Diagnostic Unit 3 Incomplete & Attendance Warning',
      persistentGap: 'Computer Networks Transport Layer Sliding Window protocols',
      severity: 'Warning',
      recommendedIntervention: 'Send reminder notification for Unit 3 diagnostic test submission'
    },
    {
      id: 'alert_4',
      studentId: 'std_2023_061',
      name: 'Priya Nair',
      rollNumber: '2023-AIDS-061',
      attendance: 72.0,
      weakTopicsCount: 2,
      primaryRisk: 'Attendance dip and Probability deficit',
      persistentGap: 'Bayes Theorem & Joint Conditional Distributions',
      severity: 'Warning',
      recommendedIntervention: 'Assign Math Problem Set 4 on conditional distributions'
    }
  ],
  weakTopicClusters: [
    {
      id: 1,
      subject: 'DBMS',
      topic: 'Normalization & BCNF Decomposition Proofs',
      failingPercentage: 58,
      strugglingStudentsCount: 37,
      totalStudentsCount: 64,
      unit: 'Unit 3'
    },
    {
      id: 2,
      subject: 'Operating Systems',
      topic: 'Pointers & Virtual Memory Page Replacement',
      failingPercentage: 49,
      strugglingStudentsCount: 31,
      totalStudentsCount: 64,
      unit: 'Unit 4'
    },
    {
      id: 3,
      subject: 'Computer Networks',
      topic: 'TCP 3-Way Handshake & Sliding Window Flow Control',
      failingPercentage: 44,
      strugglingStudentsCount: 28,
      totalStudentsCount: 64,
      unit: 'Unit 2'
    },
    {
      id: 4,
      subject: 'Mathematics',
      topic: 'Bayes Theorem & Continuous Random Variables',
      failingPercentage: 38,
      strugglingStudentsCount: 24,
      totalStudentsCount: 64,
      unit: 'Unit 1'
    }
  ],
  students: [
    {
      id: 'std_2023_042',
      rollNumber: '2023-AIDS-042',
      name: 'Ananya Sharma',
      email: 'ananya.sharma@jit.edu.in',
      branch: 'Computer Engineering',
      year: 'TE',
      semester: 5,
      division: 'B',
      attendance: 88.5,
      weakTopicsCount: 2,
      advisoryPoints: 340,
      cgpa: 8.42,
      status: 'Good Standing',
      diagnosticCompleted: true,
      tasksPending: 4,
      longitudinalNotes: 'Consistent high performer. Diagnosed gap in 3NF proofs being actively remediated via daily drills.',
      fourYearGaps: [
        { year: 'FE', semester: 'Sem 2', subject: 'C Programming', gapDetected: 'Array Boundary Arithmetic', status: 'Resolved' },
        { year: 'SE', semester: 'Sem 4', subject: 'Data Structures', gapDetected: 'Recursive Tree Traversal', status: 'Resolved' },
        { year: 'TE', semester: 'Sem 5', subject: 'DBMS', gapDetected: '3NF & BCNF Decomposition', status: 'Partial' }
      ]
    },
    {
      id: 'std_2023_018',
      rollNumber: '2023-AIDS-018',
      name: 'Rohan Deshmukh',
      email: 'rohan.deshmukh@jit.edu.in',
      branch: 'Computer Engineering',
      year: 'TE',
      semester: 5,
      division: 'B',
      attendance: 68.0,
      weakTopicsCount: 4,
      advisoryPoints: 110,
      cgpa: 6.20,
      status: 'Critical At-Risk',
      diagnosticCompleted: true,
      tasksPending: 8,
      longitudinalNotes: 'ATTENTION REQUIRED: History shows 2nd year pointer weakness carried forward into 3rd year virtual memory allocators. High risk of course backlog.',
      fourYearGaps: [
        { year: 'FE', semester: 'Sem 1', subject: 'Basic Electronics', gapDetected: 'Logic Gates Minimization', status: 'Resolved' },
        { year: 'SE', semester: 'Sem 3', subject: 'Data Structures', gapDetected: 'Pointer Dereferencing & Malloc', status: 'Persistent' },
        { year: 'TE', semester: 'Sem 5', subject: 'Operating Systems', gapDetected: 'Paging & Memory Management', status: 'Persistent' }
      ]
    },
    {
      id: 'std_2023_031',
      rollNumber: '2023-AIDS-031',
      name: 'Sneha Patil',
      email: 'sneha.patil@jit.edu.in',
      branch: 'Computer Engineering',
      year: 'TE',
      semester: 5,
      division: 'B',
      attendance: 71.5,
      weakTopicsCount: 3,
      advisoryPoints: 145,
      cgpa: 6.85,
      status: 'Attention Needed',
      diagnosticCompleted: true,
      tasksPending: 6,
      longitudinalNotes: 'Attendance warning sent. Low diagnostic score in DBMS Normalization. Assigned targeted drills.',
      fourYearGaps: [
        { year: 'SE', semester: 'Sem 4', subject: 'Discrete Math', gapDetected: 'Set Relations & Equivalence', status: 'Persistent' },
        { year: 'TE', semester: 'Sem 5', subject: 'DBMS', gapDetected: 'Functional Dependencies 3NF', status: 'Partial' }
      ]
    },
    {
      id: 'std_2023_052',
      rollNumber: '2023-AIDS-052',
      name: 'Amit Verma',
      email: 'amit.verma@jit.edu.in',
      branch: 'Computer Engineering',
      year: 'TE',
      semester: 5,
      division: 'B',
      attendance: 74.0,
      weakTopicsCount: 3,
      advisoryPoints: 130,
      cgpa: 7.10,
      status: 'Attention Needed',
      diagnosticCompleted: false,
      tasksPending: 5,
      longitudinalNotes: 'Diagnostic quiz for Computer Networks pending submission. Good overall analytical capability.'
    },
    {
      id: 'std_2023_061',
      rollNumber: '2023-AIDS-061',
      name: 'Priya Nair',
      email: 'priya.nair@jit.edu.in',
      branch: 'Computer Engineering',
      year: 'TE',
      semester: 5,
      division: 'B',
      attendance: 72.0,
      weakTopicsCount: 2,
      advisoryPoints: 180,
      cgpa: 7.25,
      status: 'Attention Needed',
      diagnosticCompleted: true,
      tasksPending: 3,
      longitudinalNotes: 'Mathematics probability gap detected. Regularly submitting practice sets.'
    },
    {
      id: 'std_2023_004',
      rollNumber: '2023-AIDS-004',
      name: 'Vikram Joshi',
      email: 'vikram.joshi@jit.edu.in',
      branch: 'Computer Engineering',
      year: 'TE',
      semester: 5,
      division: 'B',
      attendance: 91.0,
      weakTopicsCount: 1,
      advisoryPoints: 410,
      cgpa: 8.90,
      status: 'Good Standing',
      diagnosticCompleted: true,
      tasksPending: 1,
      longitudinalNotes: 'Top 5% in department. Strong systems programming foundation. Recommended for systems internship.'
    },
    {
      id: 'std_2023_025',
      rollNumber: '2023-AIDS-025',
      name: 'Neha Kulkarni',
      email: 'neha.kulkarni@jit.edu.in',
      branch: 'Computer Engineering',
      year: 'TE',
      semester: 5,
      division: 'B',
      attendance: 86.5,
      weakTopicsCount: 1,
      advisoryPoints: 360,
      cgpa: 8.35,
      status: 'Good Standing',
      diagnosticCompleted: true,
      tasksPending: 2,
      longitudinalNotes: 'Consistent problem solver. High attendance in lab sessions.'
    },
    {
      id: 'std_2023_037',
      rollNumber: '2023-AIDS-037',
      name: 'Aditi Rao',
      email: 'aditi.rao@jit.edu.in',
      branch: 'Computer Engineering',
      year: 'TE',
      semester: 5,
      division: 'B',
      attendance: 89.2,
      weakTopicsCount: 0,
      advisoryPoints: 450,
      cgpa: 9.15,
      status: 'Good Standing',
      diagnosticCompleted: true,
      tasksPending: 0,
      longitudinalNotes: 'Zero weak topics currently identified. All diagnostic assessments passed with distinction (>90%).'
    },
    {
      id: 'std_2023_049',
      rollNumber: '2023-AIDS-049',
      name: 'Karan Malhotra',
      email: 'karan.malhotra@jit.edu.in',
      branch: 'Computer Engineering',
      year: 'TE',
      semester: 5,
      division: 'B',
      attendance: 79.5,
      weakTopicsCount: 2,
      advisoryPoints: 260,
      cgpa: 7.60,
      status: 'Good Standing',
      diagnosticCompleted: true,
      tasksPending: 3,
      longitudinalNotes: 'Recovered from mid-sem OS deficit after completing round-robin CPU scheduling micro-tasks.'
    }
  ]
};
