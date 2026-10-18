import React, { useState, useEffect } from 'react';
import { useAuth } from '../context/AuthContext';
import { type OptionBDashboardData, OPTION_B_DATA } from '../services/mockOptionBData';
import { WelcomeHeader } from '../components/dashboard/WelcomeHeader';
import { MetricCards } from '../components/dashboard/MetricCards';
import { AcademicSkillProfile } from '../components/dashboard/AcademicSkillProfile';
import { ImprovementAreasCard } from '../components/dashboard/ImprovementAreasCard';
import { UpcomingTasksCard } from '../components/dashboard/UpcomingTasksCard';
import { LearningOpportunitiesCard } from '../components/dashboard/LearningOpportunitiesCard';
import { DetailedAnalysisModal } from '../components/dashboard/DetailedAnalysisModal';
import { OpportunityModal } from '../components/dashboard/OpportunityModal';

interface DashboardPageProps {
  searchQuery: string;
}

export const DashboardPage: React.FC<DashboardPageProps> = ({ searchQuery }) => {
  const { user } = useAuth();
  const [data, setData] = useState<OptionBDashboardData>(() => ({
    ...OPTION_B_DATA,
    student: {
      name: user?.name || OPTION_B_DATA.student.name,
      initials: user?.initials || OPTION_B_DATA.student.initials,
      branch: user?.department || OPTION_B_DATA.student.branch,
      year: user?.titleOrYear || OPTION_B_DATA.student.year,
      dateStr: 'TODAY, ACTIVE SESSION',
    },
    metrics: user ? {
      subjectsCount: 6,
      topicsMastered: 0,
      totalTopics: 24,
      pendingTasksCount: 3,
      overallProgressPercent: 10,
    } : OPTION_B_DATA.metrics,
    improvementAreas: user ? [] : OPTION_B_DATA.improvementAreas,
    recentActivity: user ? [] : OPTION_B_DATA.recentActivity,
  }));
  const [isAnalysisModalOpen, setIsAnalysisModalOpen] = useState(false);
  const [selectedOpportunityId, setSelectedOpportunityId] = useState<string | null>(null);

  useEffect(() => {
    // Fetch live dashboard metrics from Spring Boot backend if available
    const fetchDashboard = async () => {
      try {
        const token = localStorage.getItem('nslb_token') || localStorage.getItem('token');
        const headers: Record<string, string> = {};
        if (token) headers['Authorization'] = `Bearer ${token}`;

        const res = await fetch('/api/v1/dashboard/summary', { headers });
        if (res.ok) {
          const json = await res.json();
          setData((prev) => ({
            ...prev,
            student: {
              ...prev.student,
              name: user?.name || json.studentName || prev.student.name,
              branch: user?.department || json.department || prev.student.branch,
              year: user?.titleOrYear || json.academicYearLabel || (json.yearCode ? `${json.yearCode} (2025 - 26)` : prev.student.year),
              dateStr: json.currentDateBadge || prev.student.dateStr,
            },
            metrics: {
              subjectsCount: json.totalSubjects ?? prev.metrics.subjectsCount,
              topicsMastered: json.masteredTopics ?? prev.metrics.topicsMastered,
              totalTopics: json.totalTopics ?? prev.metrics.totalTopics,
              pendingTasksCount: json.pendingTasksCount ?? prev.metrics.pendingTasksCount,
              overallProgressPercent: json.pointsProgressPercentage !== undefined
                ? Math.round(json.pointsProgressPercentage)
                : prev.metrics.overallProgressPercent,
            },
            skillProfile: json.radarSkills && json.radarSkills.length > 0
              ? json.radarSkills.map((s: any) => ({
                  skill: s.subject || s.skill || 'Skill',
                  studentScore: Math.round(s.studentScore ?? 0),
                  deptAverage: Math.round(s.departmentAverage ?? s.deptAverage ?? 60),
                  fullMark: s.fullMark || 100,
                }))
              : prev.skillProfile,
            improvementAreas: Array.isArray(json.improvementAreas)
              ? json.improvementAreas.map((item: any, idx: number) => ({
                  id: item.id || idx + 1,
                  name: item.title || item.name || `${item.subject || 'Core'} - Concept Gap`,
                  percentage: Math.round(item.score ?? item.percentage ?? 0),
                  rootCause: item.rootCause || undefined,
                }))
              : (user ? [] : prev.improvementAreas),
            recentActivity: Array.isArray(json.recentActivities) && json.recentActivities.length > 0
              ? json.recentActivities.map((act: any, idx: number) => ({
                  id: act.id || idx + 1,
                  title: act.title || act.description,
                  timestamp: act.timeAgo || 'Recently',
                  category: act.type ? act.type.replace(/_/g, ' ') : 'Academic Event',
                  score: act.points ? `+${act.points} pts` : undefined,
                }))
              : (user ? [] : prev.recentActivity),
            recommendations: Array.isArray(json.opportunities) && json.opportunities.length > 0
              ? json.opportunities.slice(0, 3).map((op: any, idx: number) => ({
                  id: op.id || idx + 1,
                  title: op.title,
                  type: op.provider || 'Certification',
                  description: `Recommended for ${op.domain || 'academic growth'} based on your department curriculum.`,
                }))
              : (user ? [] : prev.recommendations),
            learningOpportunities: Array.isArray(json.opportunities) && json.opportunities.length > 0
              ? json.opportunities.map((op: any) => ({
                  id: String(op.id),
                  provider: op.provider || 'NPTEL',
                  title: op.title,
                  details: `${op.domain || 'Engineering'} • Match: ${Math.round(op.matchScore || 90)}% • ${op.badge || 'Verified'}`,
                  url: op.externalUrl,
                }))
              : prev.learningOpportunities,
            upcomingTasks: json.upcomingTasks && json.upcomingTasks.length > 0
              ? json.upcomingTasks.map((t: any) => ({
                  id: String(t.id),
                  date: 'Today',
                  task: t.title,
                  type: (t.subject || 'Diagnostic') as any,
                  status: t.status === 'COMPLETED' ? 'Completed' : 'Pending',
                }))
              : prev.upcomingTasks,
          }));
        }
      } catch (err) {
        // Backend not yet running or network error
      }
    };

    fetchDashboard();
  }, [user]);

  const handleToggleTask = async (taskId: string) => {
    let nextStatusForApi = 'COMPLETED';

    setData((prev) => {
      const updatedTasks = prev.upcomingTasks.map((t) => {
        if (t.id === taskId) {
          const nextStatus = t.status === 'Completed' ? 'Pending' : 'Completed';
          nextStatusForApi = nextStatus === 'Completed' ? 'COMPLETED' : 'PENDING';
          return { ...t, status: nextStatus as 'Pending' | 'Completed' };
        }
        return t;
      });

      const pendingCount = updatedTasks.filter((t) => t.status === 'Pending').length;
      const completedCount = updatedTasks.filter((t) => t.status === 'Completed').length;
      
      const baseMastered = 24;
      const newTopicsMastered = Math.min(prev.metrics.totalTopics, baseMastered + completedCount);

      return {
        ...prev,
        upcomingTasks: updatedTasks,
        metrics: {
          ...prev.metrics,
          pendingTasksCount: pendingCount,
          topicsMastered: newTopicsMastered,
          overallProgressPercent: Math.round((newTopicsMastered / prev.metrics.totalTopics) * 100)
        }
      };
    });

    try {
      await fetch(`/api/v1/tasks/${taskId}/status`, {
        method: 'PATCH',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ status: nextStatusForApi }),
      });
    } catch {
      // Offline fallback
    }
  };

  const filteredTasks = searchQuery
    ? data.upcomingTasks.filter(
        (t) =>
          t.task.toLowerCase().includes(searchQuery.toLowerCase()) ||
          t.type.toLowerCase().includes(searchQuery.toLowerCase())
      )
    : data.upcomingTasks;

  const filteredOpportunities = searchQuery
    ? data.learningOpportunities.filter(
        (o) =>
          o.title.toLowerCase().includes(searchQuery.toLowerCase()) ||
          o.provider.toLowerCase().includes(searchQuery.toLowerCase())
      )
    : data.learningOpportunities;

  return (
    <div className="space-y-4 max-w-7xl mx-auto pb-8">
      <WelcomeHeader
        name={data.student.name.split(' ')[0]}
        dateStr={data.student.dateStr}
      />

      <MetricCards
        subjectsCount={data.metrics.subjectsCount}
        topicsMastered={data.metrics.topicsMastered}
        totalTopics={data.metrics.totalTopics}
        pendingTasksCount={data.metrics.pendingTasksCount}
        overallProgressPercent={data.metrics.overallProgressPercent}
      />

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-4">
        <div className="min-h-[380px]">
          <AcademicSkillProfile skills={data.skillProfile} />
        </div>

        <div className="min-h-[380px]">
          <ImprovementAreasCard
            data={data}
            onOpenAnalysisModal={() => setIsAnalysisModalOpen(true)}
          />
        </div>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-4">
        <div className="min-h-[220px]">
          <UpcomingTasksCard
            tasks={filteredTasks}
            onToggleTask={handleToggleTask}
            onViewAll={() => {}}
          />
        </div>

        <div className="min-h-[220px]">
          <LearningOpportunitiesCard
            opportunities={filteredOpportunities}
            onExplore={(id) => setSelectedOpportunityId(id)}
            onViewAll={() => {}}
          />
        </div>
      </div>

      <DetailedAnalysisModal
        isOpen={isAnalysisModalOpen}
        onClose={() => setIsAnalysisModalOpen(false)}
        data={data}
      />

      <OpportunityModal
        opportunityId={selectedOpportunityId}
        onClose={() => setSelectedOpportunityId(null)}
        opportunities={data.learningOpportunities}
      />
    </div>
  );
};
