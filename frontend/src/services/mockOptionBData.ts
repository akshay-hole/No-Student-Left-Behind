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
    deptAverage: number;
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
export const OPTION_B_DATA: OptionBDashboardData = {
  student: {
    name: 'Ananya Sharma',
    initials: 'AS',
    branch: 'BE Computer Engineering',
    year: 'TE (2025 - 26)',
    dateStr: 'TUE, 12 NOV 2025'
  },
  metrics: {
    subjectsCount: 6,
    topicsMastered: 24,
    totalTopics: 36,
    pendingTasksCount: 4,
    overallProgressPercent: 68
  },
  skillProfile: [
    { skill: 'DSA', studentScore: 78, deptAverage: 65, fullMark: 100 },
    { skill: 'DBMS', studentScore: 62, deptAverage: 70, fullMark: 100 },
    { skill: 'Operating Systems', studentScore: 71, deptAverage: 68, fullMark: 100 },
    { skill: 'Computer Networks', studentScore: 55, deptAverage: 62, fullMark: 100 },
    { skill: 'Mathematics', studentScore: 66, deptAverage: 60, fullMark: 100 },
    { skill: 'Problem Solving', studentScore: 82, deptAverage: 74, fullMark: 100 },
  ],
  improvementAreas: [
    { id: 1, name: 'DBMS – Normalization', percentage: 35, rootCause: '3NF & BCNF Decomposition proofs' },
    { id: 2, name: 'Computer Networks – OSI Model', percentage: 42, rootCause: 'Data Link & Transport layer protocols' },
    { id: 3, name: 'Operating Systems – Scheduling', percentage: 48, rootCause: 'Multi-level feedback queues & preemption' },
    { id: 4, name: 'Mathematics – Probability', percentage: 52, rootCause: 'Bayes Theorem & Joint Distributions' }
  ],
  recentActivity: [
    { id: 1, title: 'Completed OS Memory Allocation Drill', timestamp: 'Yesterday, 4:30 PM', category: 'Micro-Task', score: '+15 pts' },
    { id: 2, title: 'Diagnostic Quiz: Computer Networks Unit 2', timestamp: '10 Nov 2025', category: 'Diagnostic', score: '58%' },
    { id: 3, title: 'Re-assessment: Dynamic Programming', timestamp: '08 Nov 2025', category: 'Re-assessment', score: '82% (+24%)' },
    { id: 4, title: 'Attended Webinar: Systems Architecture Essentials', timestamp: '05 Nov 2025', category: 'Learning Hub', score: 'Verified' }
  ],
  recommendations: [
    { id: 1, title: 'Practice 3NF Synthesis Algorithm', type: 'Micro-Drill', description: 'Recommended based on 35% mastery in DBMS Normalization' },
    { id: 2, title: 'Review TCP Three-Way Handshake Simulation', type: 'Interactive Lab', description: 'Address low Transport Layer proficiency in Computer Networks' },
    { id: 3, title: 'Attempt Gantt Chart Round-Robin Practice', type: 'Self Study', description: 'Boost CPU scheduling calculation speed for mid-sem prep' }
  ],
  upcomingTasks: [
    { id: 't1', date: '12 Nov', task: 'DBMS Quiz - Unit 3', type: 'Diagnostic', status: 'Pending' },
    { id: 't2', date: '13 Nov', task: 'OS Practice Set', type: 'Assigned', status: 'Pending' },
    { id: 't3', date: '15 Nov', task: 'Read CN Notes', type: 'Self Study', status: 'Pending' },
    { id: 't4', date: '16 Nov', task: 'DSA Trees', type: 'Re-assessment', status: 'Pending' }
  ],
  learningOpportunities: [
    {
      id: 'opp1',
      provider: 'NPTEL',
      title: 'Database Management Systems',
      details: '8 week course · IIT Kharagpur',
      url: 'https://nptel.ac.in'
    },
    {
      id: 'opp2',
      provider: 'Microsoft',
      title: 'Cloud & AI Fundamentals',
      details: 'Self paced · 4 weeks',
      url: 'https://learn.microsoft.com'
    },
    {
      id: 'opp3',
      provider: 'Google',
      title: 'Prompt Engineering Bootcamp',
      details: 'Live Online · 2 weeks',
      url: 'https://grow.google'
    }
  ]
};
