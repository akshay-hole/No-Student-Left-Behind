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
  MOCK_LEARNING_OPPORTUNITIES,
  MOCK_CAREER_RECOMMENDATION
} from './mockData';

const BASE_URL = '/api/v1';

async function fetchWithFallback<T>(url: string, fallbackData: T): Promise<T> {
  try {
    const token = localStorage.getItem('token');
    const headers: Record<string, string> = {
      'Content-Type': 'application/json',
    };
    if (token) {
      headers['Authorization'] = `Bearer ${token}`;
    }

    const res = await fetch(`${BASE_URL}${url}`, { headers });
    if (!res.ok) {
      throw new Error(`HTTP ${res.status}: ${res.statusText}`);
    }
    const data = await res.json();
    return data;
  } catch {
    return fallbackData;
  }
}

export const apiService = {
  getStudentProfile: async (studentId: string = 'std_2024_081'): Promise<StudentProfile> => {
    return fetchWithFallback<StudentProfile>(`/students/${studentId}`, CURRENT_STUDENT);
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

  getMicroTasks: async (studentId: string = 'std_2024_081'): Promise<MicroTask[]> => {
    return fetchWithFallback<MicroTask[]>(`/tasks/student/${studentId}`, MOCK_UPCOMING_TASKS);
  },

  toggleTaskCompletion: async (taskId: string, completed: boolean): Promise<{ success: boolean }> => {
    try {
      const res = await fetch(`${BASE_URL}/tasks/${taskId}/status`, {
        method: 'PATCH',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ completed })
      });
      if (res.ok) return { success: true };
    } catch {
      // fallback
    }
    return { success: true };
  },

  getLearningOpportunities: async (): Promise<LearningOpportunity[]> => {
    return fetchWithFallback<LearningOpportunity[]>(`/recommendations/opportunities`, MOCK_LEARNING_OPPORTUNITIES);
  },

  getCareerRecommendation: async (studentId: string = 'std_2024_081'): Promise<CareerPathRecommendation> => {
    return fetchWithFallback<CareerPathRecommendation>(`/career/recommendation/${studentId}`, MOCK_CAREER_RECOMMENDATION);
  }
};
