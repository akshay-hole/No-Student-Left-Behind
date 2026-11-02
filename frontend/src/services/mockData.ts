import type { 
  SemesterInfo, 
  StudentProfile, 
  StatSummary, 
  AcademicProgress, 
  SkillRadarItem, 
  ImprovementArea, 
  MicroTask, 
  LearningOpportunity,
  CareerPathRecommendation
} from '../types/dashboard';

export const SEMESTERS: SemesterInfo[] = [
  { code: 'FE_SEM_1', name: 'Semester 1', year: 'First Year (FE)', academicYear: '2023-2024' },
  { code: 'FE_SEM_2', name: 'Semester 2', year: 'First Year (FE)', academicYear: '2023-2024' },
  { code: 'SE_SEM_3', name: 'Semester 3', year: 'Second Year (SE)', academicYear: '2024-2025' },
  { code: 'SE_SEM_4', name: 'Semester 4', year: 'Second Year (SE)', academicYear: '2024-2025' },
  { code: 'TE_SEM_5', name: 'Semester 5', year: 'Third Year (TE)', academicYear: '2025-2026' },
  { code: 'TE_SEM_6', name: 'Semester 6', year: 'Third Year (TE)', academicYear: '2025-2026' },
  { code: 'BE_SEM_7', name: 'Semester 7', year: 'Final Year (BE)', academicYear: '2026-2027' },
  { code: 'BE_SEM_8', name: 'Semester 8', year: 'Final Year (BE)', academicYear: '2026-2027' },
];

export const CURRENT_STUDENT: StudentProfile = {
  id: 'std_2024_081',
  name: 'Akshay V. Hole',
  studentId: 'JES-AIDS-2023-042',
  department: 'Artificial Intelligence & Data Science',
  currentYear: 'Third Year (TE)',
  currentSemester: 'TE_SEM_5',
  email: 'akshay.hole@jesit.edu.in',
  cgpa: 8.42,
  attendancePercent: 88.5
};

export const MOCK_STATS_BY_SEMESTER: Record<string, StatSummary> = {
  'TE_SEM_5': {
    subjectCount: 6,
    tasksCompleted: 34,
    totalTasks: 42,
    advisoryPoints: 485,
    maxAdvisoryPoints: 600,
    weakTopicCount: 3,
    atRiskWarning: false
  },
  'SE_SEM_4': {
    subjectCount: 6,
    tasksCompleted: 38,
    totalTasks: 45,
    advisoryPoints: 510,
    maxAdvisoryPoints: 600,
    weakTopicCount: 2,
    atRiskWarning: false
  },
  'SE_SEM_3': {
    subjectCount: 6,
    tasksCompleted: 32,
    totalTasks: 40,
    advisoryPoints: 440,
    maxAdvisoryPoints: 600,
    weakTopicCount: 4,
    atRiskWarning: true
  }
};

export const MOCK_ACADEMIC_PROGRESS: AcademicProgress = {
  overallScore: 84,
  cgpaTrend: [
    { semester: 'FE Sem 1', cgpa: 7.9, target: 8.0 },
    { semester: 'FE Sem 2', cgpa: 8.1, target: 8.0 },
    { semester: 'SE Sem 3', cgpa: 8.05, target: 8.2 },
    { semester: 'SE Sem 4', cgpa: 8.35, target: 8.4 },
    { semester: 'TE Sem 5', cgpa: 8.42, target: 8.5 },
  ],
  attendanceTrend: [
    { month: 'Jul', percentage: 92 },
    { month: 'Aug', percentage: 89 },
    { month: 'Sep', percentage: 86 },
    { month: 'Oct', percentage: 88.5 },
  ],
  longitudinalStatus: 'Progressing steadily. Advisory points reflect high micro-task consistency.'
};

export const MOCK_SKILL_RADAR: SkillRadarItem[] = [
  { skill: 'Data Structures', currentScore: 85, benchmark: 75, fullMark: 100 },
  { skill: 'Algorithms', currentScore: 80, benchmark: 70, fullMark: 100 },
  { skill: 'Low-Level Concepts', currentScore: 54, benchmark: 75, fullMark: 100 },
  { skill: 'Database Systems', currentScore: 90, benchmark: 80, fullMark: 100 },
  { skill: 'Machine Learning', currentScore: 88, benchmark: 70, fullMark: 100 },
  { skill: 'Web Technologies', currentScore: 82, benchmark: 75, fullMark: 100 },
];

export const MOCK_IMPROVEMENT_AREAS: ImprovementArea[] = [
  {
    id: 'imp_01',
    subjectCode: 'AIDS301',
    subjectName: 'Operating Systems & System Architecture',
    topicName: 'Virtual Memory & Page Replacement',
    rootCauseTag: 'Persistent Low-Level Gap (Linked to SE Pointers)',
    severity: 'HIGH',
    masteryPercent: 48,
    status: 'NEEDS_PRACTICE',
    reassessmentScore: undefined
  },
  {
    id: 'imp_02',
    subjectCode: 'AIDS302',
    subjectName: 'Design & Analysis of Algorithms',
    topicName: 'Dynamic Programming (Knapsack & MCM)',
    severity: 'MEDIUM',
    masteryPercent: 62,
    status: 'IN_PROGRESS',
    reassessmentScore: 68
  },
  {
    id: 'imp_03',
    subjectCode: 'AIDS303',
    subjectName: 'Database Management Systems',
    topicName: 'B+ Tree Indexing & Query Cost Estimation',
    severity: 'LOW',
    masteryPercent: 74,
    status: 'REASSESSMENT_READY',
    reassessmentScore: 78
  }
];

export const MOCK_UPCOMING_TASKS: MicroTask[] = [
  {
    id: 'tsk_01',
    title: 'Trace FIFO vs LRU Page Faults with Memory Frames',
    topic: 'Virtual Memory & Page Replacement',
    subject: 'Operating Systems',
    type: 'CODING_DRILL',
    durationMinutes: 15,
    advisoryPoints: 15,
    dueDate: 'Today, 6:00 PM',
    completed: false,
    syllabusRef: 'Unit 3: Memory Management (Syllabus 3.4)'
  },
  {
    id: 'tsk_02',
    title: 'Solve 0/1 Knapsack Bottom-Up Table Memoization',
    topic: 'Dynamic Programming',
    subject: 'Algorithms',
    type: 'CODING_DRILL',
    durationMinutes: 20,
    advisoryPoints: 20,
    dueDate: 'Tomorrow, 5:00 PM',
    completed: true,
    syllabusRef: 'Unit 4: Dynamic Programming (Syllabus 4.2)'
  },
  {
    id: 'tsk_03',
    title: 'Diagnostic Concept Drill: Pointers to Structures in C/C++',
    topic: 'Low-Level Programming Fundamentals',
    subject: 'System Architecture',
    type: 'QUIZ',
    durationMinutes: 10,
    advisoryPoints: 10,
    dueDate: 'Tomorrow, 9:00 PM',
    completed: false,
    syllabusRef: 'Prerequisite Revision: SE Pointers & Heap'
  },
  {
    id: 'tsk_04',
    title: 'Read: Query Optimizer Execution Plans in PostgreSQL',
    topic: 'Query Optimization',
    subject: 'DBMS',
    type: 'READING',
    durationMinutes: 12,
    advisoryPoints: 10,
    dueDate: 'In 2 days',
    completed: false,
    syllabusRef: 'Unit 5: Query Processing (Syllabus 5.1)'
  }
];

export const MOCK_LEARNING_OPPORTUNITIES: LearningOpportunity[] = [
  {
    id: 'opp_01',
    title: 'Deep Dive: Memory Allocators, Heap Internals & C Pointers',
    provider: 'JES Faculty Innovation Cell & ACM Student Chapter',
    type: 'BOOTCAMP',
    targetTopic: 'Virtual Memory & Low-Level Concepts',
    duration: '2 Days (Sat - Sun)',
    date: 'Oct 18-19, 2026',
    isRegistered: false,
    matchScore: 96,
  },
  {
    id: 'opp_02',
    title: 'Mastering Dynamic Programming for Technical Interviews',
    provider: 'Coding Ninjas & SPPU Tech Guild',
    type: 'WEBINAR',
    targetTopic: 'Dynamic Programming',
    duration: '90 Minutes',
    date: 'Oct 15, 2026 • 5:00 PM',
    isRegistered: true,
    matchScore: 88,
  },
  {
    id: 'opp_03',
    title: 'Hands-on PostgreSQL Performance Tuning & EXPLAIN ANALYZE',
    provider: 'Industry Mentorship Network',
    type: 'TRAINING_PROGRAM',
    targetTopic: 'B+ Tree & Query Cost Estimation',
    duration: '1 Week Weekend Track',
    date: 'Nov 02, 2026',
    isRegistered: false,
    matchScore: 82,
  }
];

export const MOCK_CAREER_RECOMMENDATION: CareerPathRecommendation = {
  roleTitle: 'Cloud Infrastructure & Distributed Systems Engineer',
  matchPercentage: 92,
  rationale: 'Demonstrated high aptitude across Database Systems (88%), Cloud Infrastructure (85%), and Algorithms (82%). Evaluated strictly by subject marks against the 70% mastery benchmark.',
  verifiedStrengths: [
    'Database Management Systems (CS301) - 88.0% (O Grade)',
    'Data Structures & Algorithms (CS201) - 82.0% (A+ Grade)',
    'DevOps & Cloud Infrastructure (CS502) - 85.0% (A+ Grade)'
  ],
  skillGaps: [
    'No Subject-Level Skill Gaps Detected (All enrolled subjects currently meet or exceed the 70.0% benchmark)'
  ],
  recommendedElectives: [
    'High-Performance Computing & GPU Architecture (BE Elective I)',
    'Cloud Systems & MLOps Architecture (BE Elective II)',
    'Distributed Systems & Cloud Computing (BE Elective III)'
  ]
};
