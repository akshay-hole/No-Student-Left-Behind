export type UserRole = 'STUDENT' | 'FACULTY' | 'ADMIN' | 'DEPT_ADMIN';

export type SemesterCode = 
  | 'FE_SEM_1' | 'FE_SEM_2' 
  | 'SE_SEM_3' | 'SE_SEM_4' 
  | 'TE_SEM_5' | 'TE_SEM_6' 
  | 'BE_SEM_7' | 'BE_SEM_8';

export interface SemesterInfo {
  code: SemesterCode;
  name: string;
  year: 'First Year (FE)' | 'Second Year (SE)' | 'Third Year (TE)' | 'Final Year (BE)';
  academicYear: string;
}

export interface StudentProfile {
  id: string;
  name: string;
  studentId: string;
  department: string;
  currentYear: string;
  currentSemester: SemesterCode;
  email: string;
  avatarUrl?: string;
  cgpa: number;
  attendancePercent: number;
}

export interface StatSummary {
  subjectCount: number;
  tasksCompleted: number;
  totalTasks: number;
  advisoryPoints: number;
  maxAdvisoryPoints: number;
  weakTopicCount: number;
  atRiskWarning: boolean;
}

export interface AcademicProgress {
  overallScore: number;
  cgpaTrend: { semester: string; cgpa: number; target: number }[];
  attendanceTrend: { month: string; percentage: number }[];
  longitudinalStatus: string;
}

export interface SkillRadarItem {
  skill: string;
  currentScore: number; // 0 - 100
  benchmark: number;    // expected standard 0 - 100
  fullMark: number;
}

export interface ImprovementArea {
  id: string;
  subjectCode: string;
  subjectName: string;
  topicName: string;
  rootCauseTag?: string; // e.g. "Persistent Low-Level Gap (SE -> TE)"
  severity: 'HIGH' | 'MEDIUM' | 'LOW';
  masteryPercent: number;
  status: 'NEEDS_PRACTICE' | 'IN_PROGRESS' | 'REASSESSMENT_READY' | 'RESOLVED';
  reassessmentScore?: number;
}

export interface MicroTask {
  id: string;
  title: string;
  topic: string;
  subject: string;
  type: 'CODING_DRILL' | 'READING' | 'QUIZ';
  durationMinutes: number;
  advisoryPoints: number;
  dueDate: string;
  completed: boolean;
  syllabusRef: string;
}

export interface LearningOpportunity {
  id: string;
  title: string;
  provider: string;
  type: 'BOOTCAMP' | 'WEBINAR' | 'TRAINING_PROGRAM' | 'CERTIFICATION';
  targetTopic: string;
  duration: string;
  date: string;
  isRegistered?: boolean;
  matchScore: number; // percentage match to student's gap
  url?: string;
}

export interface CareerPathRecommendation {
  roleTitle: string;
  matchPercentage: number | null;
  rationale: string;
  verifiedStrengths: string[];
  skillGaps: string[];
  recommendedElectives: string[];
}
