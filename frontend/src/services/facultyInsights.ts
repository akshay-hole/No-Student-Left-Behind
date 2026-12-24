// Client for GET /faculty/insights: early-warning data computed by the backend from recorded
// attendance, weak topics, CGPA, diagnostics and remedial tasks. Nothing here is estimated.
import apiClient from './apiClient';
import type { AtRiskStudentAlert, FacultyStudentItem, TopicCluster } from './mockFacultyData';

export type RiskLevel = 'CRITICAL' | 'WARNING' | 'OK';

export interface InsightStudent {
  id: number;
  name: string;
  rollNumber: string | null;
  email: string | null;
  department: string | null;
  currentYearCode: string | null;
  currentSemester: number | null;
  division: string | null;
  cgpa: number | null;
  advisoryPoints: number | null;
  attendance: number | null;
  openWeakTopics: number;
  resolvedWeakTopics: number;
  weakestTopic: string | null;
  diagnosticAttempts: number;
  pendingTasks: number;
  overdueTasks: number;
  awaitingVerification: number;
  riskLevel: RiskLevel;
  riskReasons: string[];
}

export interface InsightAlert {
  studentId: number;
  name: string;
  rollNumber: string | null;
  attendance: number | null;
  weakTopicsCount: number;
  severity: 'Critical' | 'Warning';
  reasons: string[];
  primaryRisk: string;
  persistentGap: string | null;
  recommendedIntervention: string;
}

export interface InsightCluster {
  id: number;
  subjectId: number;
  subject: string;
  topicId: number | null;
  topic: string;
  unit: string | null;
  strugglingStudentsCount: number;
  totalStudentsCount: number | null;
  failingPercentage: number | null;
  averageMastery: number;
}

export interface FacultyInsights {
  generatedAt: string;
  thresholds: {
    attendance: number;
    criticalAttendance: number;
    remediation: number;
    warningCgpa: number;
    criticalCgpa: number;
    criticalOpenWeakTopics: number;
  };
  metrics: {
    totalStudents: number;
    criticalCount: number;
    warningCount: number;
    atRiskCount: number;
    goodStandingCount: number;
    averageAttendance: number | null;
    studentsWithAttendanceData: number;
    averageCgpa: number | null;
    diagnosticTakenCount: number;
    awaitingVerificationCount: number;
  };
  students: InsightStudent[];
  alerts: InsightAlert[];
  topicClusters: InsightCluster[];
}

export async function fetchFacultyInsights(): Promise<FacultyInsights> {
  const res = await apiClient.get<FacultyInsights>('/faculty/insights');
  return res.data;
}

const STATUS: Record<RiskLevel, FacultyStudentItem['status']> = {
  CRITICAL: 'Critical At-Risk',
  WARNING: 'Attention Needed',
  OK: 'Good Standing',
};

export function toStudentItem(s: InsightStudent): FacultyStudentItem {
  return {
    id: String(s.id),
    rollNumber: s.rollNumber || `ID-${s.id}`,
    name: s.name,
    email: s.email || '',
    branch: s.department || '—',
    year: s.currentYearCode || '—',
    semester: s.currentSemester || 0,
    division: s.division || '—',
    attendance: s.attendance,
    weakTopicsCount: s.openWeakTopics,
    advisoryPoints: s.advisoryPoints ?? 0,
    cgpa: s.cgpa,
    status: STATUS[s.riskLevel],
    diagnosticCompleted: s.diagnosticAttempts > 0,
    tasksPending: s.pendingTasks,
    longitudinalNotes: s.riskReasons.length > 0 ? s.riskReasons.join(' · ') : undefined,
    fourYearGaps: [],
  };
}

export function toAlert(a: InsightAlert): AtRiskStudentAlert {
  return {
    id: `alert_${a.studentId}`,
    studentId: String(a.studentId),
    name: a.name,
    rollNumber: a.rollNumber || `ID-${a.studentId}`,
    attendance: a.attendance,
    weakTopicsCount: a.weakTopicsCount,
    primaryRisk: a.primaryRisk,
    persistentGap: a.persistentGap,
    severity: a.severity,
    recommendedIntervention: a.recommendedIntervention,
    reasons: a.reasons,
  };
}

export function toCluster(c: InsightCluster): TopicCluster {
  return {
    id: c.id,
    subject: c.subject,
    topic: c.topic,
    failingPercentage: c.failingPercentage,
    strugglingStudentsCount: c.strugglingStudentsCount,
    totalStudentsCount: c.totalStudentsCount,
    unit: c.unit,
    averageMastery: c.averageMastery,
  };
}

/** Switch the dashboard tab the same way the sidebar does (history + popstate). */
export function navigateToTab(tab: string, path: string) {
  window.history.pushState({ tab }, '', path);
  window.dispatchEvent(new PopStateEvent('popstate', { state: { tab } }));
}

export const FOCUS_STUDENT_KEY = 'nslb.faculty.focusStudentId';

/** Open the longitudinal profile of one student. */
export function openStudentTrajectory(studentId: string | number) {
  try { sessionStorage.setItem(FOCUS_STUDENT_KEY, String(studentId)); } catch { /* ignore */ }
  navigateToTab('academic-history', '/student/academic-history');
}

export function openRemedialTracker() {
  navigateToTab('faculty-assignments', '/faculty/assignments');
}

export function assignStudentWork(studentId: string) {
  navigateToTab('faculty-tasks', '/faculty/tasks?student=' + encodeURIComponent(studentId));
}
