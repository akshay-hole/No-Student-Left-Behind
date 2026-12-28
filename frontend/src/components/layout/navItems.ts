import type { LucideIcon } from 'lucide-react';
import {
  BookOpen,
  Stethoscope,
  ClipboardCheck,
  TrendingUp,
  RotateCw,
  GraduationCap,
  Compass,
  History,
  Users,
  UserRoundCheck,
  ShieldCheck,
  FileSpreadsheet,
  Terminal,
  Settings,
  AlertTriangle,
  Building2,
  Calculator,
  CalendarCheck,
  Library,
  Award,
} from 'lucide-react';
import type { UserRole } from '../../context/AuthContext';

export type NavTab =
  | 'dashboard'
  | 'diagnostics'
  | 'assignments'
  | 'tasks'
  | 'progress'
  | 'reassessment'
  | 'learning-hub'
  | 'career-guidance'
  | 'academic-history'
  | 'exam-assessments'
  | 'attendance'
  // Faculty & Admin tabs
  | 'faculty-overview'
  | 'faculty-students'
  | 'faculty-tasks'
  | 'faculty-interventions'
  | 'faculty-grades'
  | 'faculty-assignments'
  | 'faculty-attendance'
  | 'faculty-question-bank'
  | 'faculty-opportunities'
  | 'admin-overview'
  | 'admin-students'
  | 'admin-faculty'
  | 'admin-allocations'
  | 'admin-marks'
  | 'admin-departments'
  | 'admin-curriculum'
  | 'admin-assessments'
  | 'admin-question-bank'
  | 'admin-opportunities'
  | 'admin-attendance'
  | 'admin-escalations'
  | 'admin-audit'
  | 'admin-settings';

export interface NavItem {
  id: NavTab;
  label: string;
  icon: LucideIcon;
  /** One line shown in the quick-jump palette. */
  hint: string;
  /** Extra words the palette matches on. */
  keywords?: string[];
}

const STUDENT: NavItem[] = [
  { id: 'dashboard', label: 'Dashboard Overview', icon: BookOpen, hint: 'Your subjects, tasks and progress at a glance', keywords: ['home', 'overview'] },
  { id: 'exam-assessments', label: 'Exam Results & Remedial', icon: FileSpreadsheet, hint: 'Marks per exam and the remedial work they unlock', keywords: ['marks', 'results', 'remedial'] },
  { id: 'attendance', label: 'My Attendance', icon: CalendarCheck, hint: 'Attendance per subject, alerts and correction requests', keywords: ['present', 'absent', 'correction'] },
  { id: 'diagnostics', label: 'Diagnostic Tests', icon: Stethoscope, hint: 'Short tests that find weak topics', keywords: ['quiz', 'test'] },
  { id: 'assignments', label: 'My Assignments', icon: ClipboardCheck, hint: 'Class assignments, remedial work and individual tasks', keywords: ['submit', 'homework', 'feedback'] },
  { id: 'tasks', label: 'Daily Micro-Tasks', icon: CalendarCheck, hint: 'Independent practice and daily exercises', keywords: ['todo', 'homework'] },
  { id: 'progress', label: 'Academic & Points', icon: TrendingUp, hint: 'CGPA trend, advisory points and progress report', keywords: ['cgpa', 'points', 'report'] },
  { id: 'reassessment', label: 'Re-assessment Hub', icon: RotateCw, hint: 'Retake eligible assessments', keywords: ['retake', 'reattempt'] },
  { id: 'learning-hub', label: 'Learning Hub', icon: GraduationCap, hint: 'Courses, certifications and learning opportunities', keywords: ['course', 'certificate', 'opportunity'] },
  { id: 'career-guidance', label: 'Career Guidance (BE)', icon: Compass, hint: 'Career paths based on your record', keywords: ['career', 'job', 'placement'] },
  { id: 'academic-history', label: '4-Year Transcript', icon: History, hint: 'Every semester and subject so far', keywords: ['transcript', 'history', 'semester'] },
];

const FACULTY: NavItem[] = [
  { id: 'faculty-overview', label: 'Cohort Overview', icon: BookOpen, hint: 'Your classes at a glance', keywords: ['home', 'overview'] },
  { id: 'faculty-students', label: 'Authorized Students', icon: Users, hint: 'Students you teach or advise', keywords: ['students', 'mentees', 'directory'] },
  { id: 'faculty-attendance', label: 'Attendance & Alerts', icon: CalendarCheck, hint: 'Mark attendance, follow up alerts, review corrections', keywords: ['present', 'absent', 'correction'] },
  { id: 'faculty-assignments', label: 'Exam Results & Remedial Tracker', icon: ClipboardCheck, hint: 'Exam results and remedial assignments to verify', keywords: ['results', 'remedial', 'verify', 'tracker'] },
  { id: 'diagnostics', label: 'Diagnostics & Clusters', icon: Stethoscope, hint: 'Diagnostic results grouped by weak topic', keywords: ['quiz', 'clusters'] },
  { id: 'faculty-question-bank', label: 'Question Bank', icon: Library, hint: 'Questions for diagnostics and re-assessments', keywords: ['questions', 'mcq'] },
  { id: 'faculty-opportunities', label: 'Learning Opportunities', icon: Award, hint: 'Courses and certifications for students', keywords: ['course', 'certificate'] },
  { id: 'faculty-tasks', label: 'Task Review', icon: ClipboardCheck, hint: 'Assign work and review student evidence', keywords: ['tasks', 'assign', 'proof', 'submissions'] },
  { id: 'faculty-interventions', label: 'At-Risk Interventions', icon: AlertTriangle, hint: 'Students who need attention and what was done', keywords: ['risk', 'mentoring'] },
  { id: 'faculty-grades', label: 'Official Grade Sheet', icon: FileSpreadsheet, hint: 'Enter and review marks for your subjects', keywords: ['marks', 'enter marks', 'record marks', 'grades', 'grade sheet'] },
  { id: 'academic-history', label: 'Longitudinal Profiles', icon: History, hint: 'A student\'s record across all years', keywords: ['transcript', 'trajectory'] },
];

const ADMIN: NavItem[] = [
  { id: 'admin-overview', label: 'Institutional Console', icon: ShieldCheck, hint: 'Institution-wide numbers and health', keywords: ['home', 'overview', 'dashboard'] },
  { id: 'admin-students', label: 'Student Management', icon: GraduationCap, hint: 'Add, import, edit and deactivate students', keywords: ['students', 'import', 'csv'] },
  { id: 'admin-faculty', label: 'Faculty Management', icon: Users, hint: 'Manage faculty accounts', keywords: ['faculty', 'teachers', 'staff'] },
  { id: 'admin-marks', label: 'Department Marks', icon: FileSpreadsheet, hint: 'Enter or edit assessment results in your departments', keywords: ['grade sheet', 'marks', 'exam'] },
  { id: 'admin-allocations', label: 'Faculty Subject Allocation', icon: UserRoundCheck, hint: 'Assign classes and review teaching workload', keywords: ['faculty', 'subject', 'division', 'workload', 'reassign'] },
  { id: 'admin-departments', label: 'Departments & HODs', icon: Building2, hint: 'Departments, HODs and department admins', keywords: ['department', 'hod'] },
  { id: 'admin-curriculum', label: 'Curriculum & Syllabus', icon: BookOpen, hint: 'Courses, syllabus units and topics', keywords: ['subjects', 'syllabus', 'course'] },
  { id: 'admin-assessments', label: 'Assessment Schemes', icon: Calculator, hint: 'Exam components, weightage and thresholds', keywords: ['scheme', 'weightage'] },
  { id: 'admin-question-bank', label: 'Question Bank', icon: Library, hint: 'Questions for diagnostics and re-assessments', keywords: ['questions', 'mcq'] },
  { id: 'admin-opportunities', label: 'Learning Opportunities', icon: Award, hint: 'Catalogue and completion claims', keywords: ['course', 'certificate'] },
  { id: 'admin-attendance', label: 'Attendance & Corrections', icon: CalendarCheck, hint: 'Attendance alerts and correction requests', keywords: ['present', 'absent'] },
  { id: 'admin-escalations', label: 'Task Escalations', icon: AlertTriangle, hint: 'Overdue assignments flagged by faculty', keywords: ['tasks', 'follow up'] },
  { id: 'admin-audit', label: 'Security & Audit Logs', icon: Terminal, hint: 'Who did what, and when', keywords: ['logs', 'security', 'history'] },
  { id: 'admin-settings', label: 'System Settings', icon: Settings, hint: 'Institution-wide settings', keywords: ['config', 'preferences'] },
];

/** The navigation a role sees, in sidebar order. */
export function navItemsFor(role: UserRole | undefined): NavItem[] {
  if (role === 'ADMIN') return ADMIN.filter(item => item.id !== 'admin-marks');
  if (role === 'DEPT_ADMIN') return ADMIN.filter((item) => item.id !== 'admin-departments');
  if (role === 'FACULTY') return FACULTY;
  return STUDENT;
}

/** True on macOS/iOS, where the shortcut is ⌘K instead of Ctrl+K. */
export const IS_MAC = typeof navigator !== 'undefined' && /Mac|iPhone|iPad/.test(navigator.platform || navigator.userAgent);
export const PALETTE_SHORTCUT = IS_MAC ? '⌘K' : 'Ctrl K';
