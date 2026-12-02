import type {
  StudentProfile,
  StatSummary,
  AcademicProgress,
  SkillRadarItem,
  ImprovementArea,
  MicroTask,
  LearningOpportunity,
  CareerPathRecommendation,
  SemesterCode
} from '../types/dashboard';

import {
  CURRENT_STUDENT,
  MOCK_STATS_BY_SEMESTER,
  MOCK_ACADEMIC_PROGRESS,
  MOCK_SKILL_RADAR,
  MOCK_IMPROVEMENT_AREAS,
  MOCK_UPCOMING_TASKS,
  MOCK_LEARNING_OPPORTUNITIES
} from './mockData';

import apiClient from './apiClient';

async function fetchWithFallback<T>(url: string, fallbackData: T): Promise<T> {
  try {
    const res = await apiClient.get<T>(url);
    return res.data;
  } catch {
    return fallbackData;
  }
}

export const apiService = {
  getStudentProfile: async (studentId?: string): Promise<StudentProfile> => {
    const endpoint = studentId ? `/students/${studentId}` : '/students/profile';
    return fetchWithFallback<StudentProfile>(endpoint, CURRENT_STUDENT);
  },

  getSemesterStats: async (semester: SemesterCode): Promise<StatSummary> => {
    const fallback = MOCK_STATS_BY_SEMESTER[semester] || MOCK_STATS_BY_SEMESTER['TE_SEM_5'];
    return fetchWithFallback<StatSummary>(`/dashboard/stats?semester=${semester}`, fallback);
  },

  getAcademicProgress: async (studentId: string = 'std_2024_081'): Promise<AcademicProgress> => {
    return fetchWithFallback<AcademicProgress>(`/analytics/progress/${studentId}`, MOCK_ACADEMIC_PROGRESS);
  },

  getSkillRadar: async (studentId: string = 'std_2024_081'): Promise<SkillRadarItem[]> => {
    return fetchWithFallback<SkillRadarItem[]>(`/analytics/skills/${studentId}`, MOCK_SKILL_RADAR);
  },

  getImprovementAreas: async (studentId: string = 'std_2024_081'): Promise<ImprovementArea[]> => {
    return fetchWithFallback<ImprovementArea[]>(`/assessments/improvement-areas/${studentId}`, MOCK_IMPROVEMENT_AREAS);
  },

  getMicroTasks: async (studentId?: number | string): Promise<MicroTask[]> => {
    const query = studentId ? `?studentProfileId=${studentId}` : '';
    return fetchWithFallback<MicroTask[]>(`/tasks${query}`, MOCK_UPCOMING_TASKS);
  },

  toggleTaskCompletion: async (taskId: string, completed: boolean): Promise<{ success: boolean; data?: any }> => {
    const status = completed ? 'COMPLETED' : 'PENDING';
    const res = await apiClient.patch(`/tasks/${taskId}/status`, { status, completed });
    return { success: true, data: res.data };
  },

  getLearningOpportunities: async (): Promise<LearningOpportunity[]> => {
    return fetchWithFallback<LearningOpportunity[]>(`/recommendations/opportunities`, MOCK_LEARNING_OPPORTUNITIES);
  },

  getCareerRecommendation: async (studentProfileId?: number, refresh: boolean = false): Promise<CareerPathRecommendation & { aiModelUsed?: string }> => {
    const params = new URLSearchParams();
    if (studentProfileId) params.append('studentProfileId', studentProfileId.toString());
    if (refresh) params.append('refresh', 'true');
    const queryString = params.toString() ? `?${params.toString()}` : '';
    const res = await apiClient.get<CareerPathRecommendation & { aiModelUsed?: string }>(`/ai/career-guidance${queryString}`, {
      timeout: 60000,
    });
    return res.data;
  },

  getDiagnosticQuizzes: async (): Promise<any[]> => {
    try {
      const res = await apiClient.get('/assessments/quizzes');
      return res.data;
    } catch {
      return [];
    }
  },

  getDiagnosticQuizQuestions: async (quizId: number | string): Promise<any[]> => {
    try {
      const res = await apiClient.get(`/assessments/quizzes/${quizId}/questions`);
      return res.data;
    } catch {
      return [];
    }
  },

  submitDiagnosticQuiz: async (quizId: number | string, studentProfileId: number | string, answers: Record<string, string>): Promise<any> => {
    const res = await apiClient.post(`/assessments/quizzes/${quizId}/submit?studentProfileId=${studentProfileId}`, answers);
    return res.data;
  },

  // --- FACULTY ASSIGNMENTS & EXAM TRACKER ---
  uploadFacultyAssignment: async (payload: {
    subjectId: number;
    assignmentType: 'TEST_LINKED' | 'GENERAL';
    examType?: string;
    title: string;
    description?: string;
    questions: string[];
    dueDate?: string;
    pointsReward?: number;
  }): Promise<any> => {
    const res = await apiClient.post('/faculty/assignments', payload);
    return res.data;
  },

  getFacultyAssignments: async (subjectId?: number, assignmentType?: string): Promise<any[]> => {
    const params = new URLSearchParams();
    if (subjectId) params.append('subjectId', subjectId.toString());
    if (assignmentType) params.append('assignmentType', assignmentType);
    const res = await apiClient.get(`/faculty/assignments?${params.toString()}`);
    return res.data;
  },

  getFacultyExamTracker: async (subjectId: number, examType: string = 'UNIT_TEST_1', statusFilter: string = 'ALL'): Promise<any[]> => {
    const res = await apiClient.get(`/faculty/exam-tracker?subjectId=${subjectId}&examType=${examType}&statusFilter=${statusFilter}`);
    return res.data;
  },

  verifyPhysicalAssignment: async (
    taskId?: number | null, 
    remarks: string = 'Checked physically',
    meta?: { studentProfileId?: number; subjectId?: number; examType?: string }
  ): Promise<any> => {
    if (taskId) {
      const res = await apiClient.post(`/faculty/assignments/${taskId}/verify-physical`, { taskId, remarks });
      return res.data;
    }
    const res = await apiClient.post(`/faculty/assignments/verify-physical`, {
      taskId,
      remarks,
      studentProfileId: meta?.studentProfileId,
      subjectId: meta?.subjectId,
      examType: meta?.examType || 'UNIT_TEST_1'
    });
    return res.data;
  },

  // --- STUDENT EXAM ASSESSMENTS ---
  getStudentExamAssessments: async (studentProfileId?: number): Promise<any[]> => {
    const query = studentProfileId ? `?studentProfileId=${studentProfileId}` : '';
    const res = await apiClient.get(`/students/exam-assessments${query}`);
    return res.data;
  },

  submitPhysicalAssignmentByStudent: async (taskId: number, notes?: string): Promise<any> => {
    const res = await apiClient.post(`/students/assignments/${taskId}/submit-physical`, { notes });
    return res.data;
  },

  // --- LONGITUDINAL ACADEMIC HISTORY & TRANSCRIPT ---
  getAcademicHistory: async (studentProfileId?: number): Promise<any> => {
    const query = studentProfileId ? `?studentProfileId=${studentProfileId}` : '';
    const res = await apiClient.get(`/students/academic-history${query}`);
    return res.data;
  },

  getTranscript: async (studentProfileId?: number, semesterNumber?: number): Promise<any> => {
    const params = new URLSearchParams();
    if (studentProfileId) params.append('studentProfileId', studentProfileId.toString());
    if (semesterNumber) params.append('semesterNumber', semesterNumber.toString());
    const query = params.toString() ? `?${params.toString()}` : '';
    const res = await apiClient.get(`/students/transcript${query}`);
    return res.data;
  }
};
