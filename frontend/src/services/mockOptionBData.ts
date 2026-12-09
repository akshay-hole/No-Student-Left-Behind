export interface OptionBDashboardData {
  student: {
    name: string;
    initials: string;
    branch: string;
    year: string;
    dateStr: string;
  };
  metrics: {
    subjectsCount: number;
    topicsMastered: number;
    totalTopics: number;
    pendingTasksCount: number;
    overallProgressPercent: number;
  };
  skillProfile: {
    skill: string;
    studentScore: number;
    /** Department average for the subject; null when not available (never estimated). */
    deptAverage: number | null;
    fullMark: number;
  }[];
  improvementAreas: {
    id: number;
    name: string;
    percentage: number;
    rootCause?: string;
    subject?: string;
  }[];
  recentActivity: {
    id: number;
    title: string;
    timestamp: string;
    category: string;
    score?: string;
  }[];
  recommendations: {
    id: number;
    title: string;
    type: string;
    description: string;
  }[];
  upcomingTasks: {
    id: string;
    date: string;
    task: string;
    type: 'Diagnostic' | 'Assigned' | 'Self Study' | 'Re-assessment';
    status: 'Pending' | 'Completed';
  }[];
  learningOpportunities: {
    id: string;
    provider: 'NPTEL' | 'Microsoft' | 'Google' | 'Coursera';
    title: string;
    details: string;
    url?: string;
  }[];
}

/** Empty dashboard state for a signed-in user; real values are filled in from the API. */
export const createEmptyDashboardData = (student: {
  name?: string; initials?: string; department?: string; titleOrYear?: string;
} | null | undefined): OptionBDashboardData => ({
  student: {
    name: student?.name || '',
    initials: student?.initials || '',
    branch: student?.department || '',
    year: student?.titleOrYear || '',
    dateStr: new Date().toLocaleDateString('en-GB', { weekday: 'short', day: '2-digit', month: 'short', year: 'numeric' }).toUpperCase(),
  },
  metrics: { subjectsCount: 0, topicsMastered: 0, totalTopics: 0, pendingTasksCount: 0, overallProgressPercent: 0 },
  skillProfile: [],
  improvementAreas: [],
  recentActivity: [],
  recommendations: [],
  upcomingTasks: [],
  learningOpportunities: [],
});

/** Static design-preview data. Not used by any signed-in view. */
