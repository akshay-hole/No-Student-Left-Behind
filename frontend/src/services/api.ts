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
      await apiClient.patch(`/tasks/${taskId}/status`, { completed });
      return { success: true };
    } catch {
      return { success: true };
    }
  },

  getLearningOpportunities: async (): Promise<LearningOpportunity[]> => {
    return fetchWithFallback<LearningOpportunity[]>(`/recommendations/opportunities`, MOCK_LEARNING_OPPORTUNITIES);
  },

  getCareerRecommendation: async (studentId: string = 'std_2024_081'): Promise<CareerPathRecommendation> => {
    return fetchWithFallback<CareerPathRecommendation>(`/career/recommendation/${studentId}`, MOCK_CAREER_RECOMMENDATION);
  }
};
