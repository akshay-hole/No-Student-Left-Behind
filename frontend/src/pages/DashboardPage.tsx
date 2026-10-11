import React, { useState } from 'react';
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
  const [data, setData] = useState<OptionBDashboardData>(OPTION_B_DATA);
  const [isAnalysisModalOpen, setIsAnalysisModalOpen] = useState(false);
  const [selectedOpportunityId, setSelectedOpportunityId] = useState<string | null>(null);

  const handleToggleTask = (taskId: string) => {
    setData((prev) => {
      const updatedTasks = prev.upcomingTasks.map((t) => {
        if (t.id === taskId) {
          const nextStatus = t.status === 'Completed' ? 'Pending' : 'Completed';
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
