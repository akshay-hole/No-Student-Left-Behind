/** Shared types and labels for learning opportunities (student Learning Hub + staff catalogue). */

export type ProgressStatus = 'SAVED' | 'ENROLLED' | 'COMPLETION_SUBMITTED' | 'VERIFIED' | 'REJECTED';
export type Relevance = 'WEAK_TOPIC' | 'SUBJECT_GAP' | 'CURRENT_SUBJECT' | 'GENERAL' | 'OTHER';
export type StudentAction = 'SAVE' | 'ENROLL' | 'SUBMIT_COMPLETION' | 'WITHDRAW_SUBMISSION' | 'REMOVE';

/** As returned by GET /recommendations/opportunities. */
export interface StudentOpportunity {
  id: number;
  title: string;
  provider: string;
  category: string | null;
  badge: string | null;
  domain: string | null;
  description: string | null;
  externalUrl: string | null;
  deadline: string | null;
  deadlineDate: string | null;
  expired: boolean;
  points: number | null;
  estimatedHours: number | null;
  subjectId: number | null;
  subjectCode: string | null;
  subjectName: string | null;
  topicTitles: string[] | null;
  department: string | null;
  relevance: Relevance;
  matchReasons: string[] | null;
  progressStatus: ProgressStatus | null;
  evidenceUrl: string | null;
  studentNote: string | null;
  reviewerNote: string | null;
  pointsAwarded: number | null;
}

/** As returned by GET /opportunities/manage. */
export interface AdminOpportunity {
  id: number;
  title: string;
  provider: string;
  category: string;
  domain: string | null;
  description: string | null;
  badgeText: string | null;
  externalUrl: string | null;
  deadlineDate: string | null;
  expired: boolean;
  advisoryPointsReward: number;
  estimatedHours: number | null;
  subjectId: number | null;
  subjectCode: string | null;
  subjectName: string | null;
  topicIds: number[];
  topicTitles: string[];
  department: string | null;
  active: boolean;
  createdBy: string | null;
  updatedBy: string | null;
  updatedAt: string | null;
  progressCounts: Partial<Record<ProgressStatus, number>>;
}

export interface OpportunityClaim {
  id: number;
  status: ProgressStatus;
  studentProfileId: number;
  studentName: string;
  rollNumber: string | null;
  branch: string | null;
  opportunityId: number;
  opportunityTitle: string;
  provider: string;
  category: string | null;
  subjectName: string | null;
  points: number | null;
  evidenceUrl: string | null;
  studentNote: string | null;
  submittedAt: string | null;
}

export const CATEGORY_LABEL: Record<string, string> = {
  COURSE: 'Course',
  CERTIFICATION: 'Certification',
  WEBINAR: 'Webinar',
  WORKSHOP: 'Workshop',
  BOOTCAMP: 'Bootcamp',
  INTERNSHIP: 'Internship',
  HACKATHON: 'Hackathon',
  RESEARCH: 'Research',
};

export const categoryLabel = (c: string | null | undefined) => (c ? CATEGORY_LABEL[c] ?? c : 'Opportunity');

export const PROGRESS_STYLE: Record<ProgressStatus, { label: string; className: string }> = {
  SAVED: { label: 'Saved', className: 'bg-[#F7F7F4] text-[#454746] border-[#E2E2DE]' },
  ENROLLED: { label: 'Enrolled', className: 'bg-blue-50 text-blue-800 border-blue-200' },
  COMPLETION_SUBMITTED: { label: 'Awaiting faculty review', className: 'bg-amber-50 text-amber-800 border-amber-200' },
  VERIFIED: { label: 'Completed & verified', className: 'bg-academic-green-light text-academic-green-dark border-academic-green/30' },
  REJECTED: { label: 'Returned by faculty', className: 'bg-red-50 text-red-800 border-red-200' },
};

/** Relevance groups shown as "Suggested for you" (backed by recorded weak topics / marks / enrolment). */
export const SUGGESTED: Relevance[] = ['WEAK_TOPIC', 'SUBJECT_GAP', 'CURRENT_SUBJECT'];

export const isHttpUrl = (s: string) => {
  try {
    const u = new URL(s.trim());
    return (u.protocol === 'http:' || u.protocol === 'https:') && !!u.hostname;
  } catch {
    return false;
  }
};
