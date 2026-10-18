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
import { RemedialQuizModal } from '../components/student/RemedialQuizModal';
import { AlertTriangle, Sparkles, CheckCircle2 } from 'lucide-react';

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
  const [activeRemedialQuiz, setActiveRemedialQuiz] = useState<{
    topicId?: number;
    topicTitle: string;
    subjectName: string;
    currentMasteryPercent: number;
  } | null>(null);
  const [toastMessage, setToastMessage] = useState<string | null>(null);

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

  const urgentWeakTopic = data.improvementAreas.find((item) => item.percentage < 65);

  const handleMasteryResolved = (newScore: number, pointsAwarded: number) => {
    setToastMessage(`🎉 Concept Gap Resolved! Evaluated at ${newScore}% (+${pointsAwarded} Advisory Points credited).`);
    setData((prev) => ({
      ...prev,
      metrics: {
        ...prev.metrics,
        topicsMastered: prev.metrics.topicsMastered + 1,
        pendingTasksCount: Math.max(0, prev.metrics.pendingTasksCount - 1),
        overallProgressPercent: Math.min(100, prev.metrics.overallProgressPercent + 10),
      },
      improvementAreas: prev.improvementAreas.map((item) =>
        activeRemedialQuiz && item.name.toLowerCase().includes(activeRemedialQuiz.topicTitle.toLowerCase())
          ? { ...item, percentage: newScore, rootCause: 'Concept gap resolved via diagnostic re-assessment drill.' }
          : item
      ),
      upcomingTasks: prev.upcomingTasks.map((t) =>
        activeRemedialQuiz && t.task.toLowerCase().includes(activeRemedialQuiz.topicTitle.toLowerCase())
          ? { ...t, status: 'Completed' }
          : t
      )
    }));
    setTimeout(() => setToastMessage(null), 4500);
  };

  return (
    <div className="space-y-4 max-w-7xl mx-auto pb-8 font-sans">
      {/* Toast Notification */}
      {toastMessage && (
        <div className="fixed bottom-6 right-6 z-50 bg-[#1E1F20] text-white px-4 py-3 rounded-xl shadow-lg text-xs flex items-center gap-2 border border-[#454746] animate-in fade-in slide-in-from-bottom-2">
          <CheckCircle2 className="w-4 h-4 text-academic-green" />
          <span>{toastMessage}</span>
        </div>
      )}

      <WelcomeHeader
        name={data.student.name.split(' ')[0]}
        dateStr={data.student.dateStr}
      />

      {/* Prominent Remedial Action Alert Banner */}
      {urgentWeakTopic && (
        <div className="bg-gradient-to-r from-jit-red/10 via-amber-50/50 to-white border-2 border-jit-red/30 rounded-2xl p-4 md:p-5 flex flex-col md:flex-row md:items-center justify-between gap-4 shadow-2xs animate-in fade-in">
          <div className="flex items-start gap-3.5">
            <div className="w-10 h-10 rounded-xl bg-jit-red text-white flex items-center justify-center shrink-0 mt-0.5 shadow-xs">
              <AlertTriangle className="w-5 h-5" />
            </div>
            <div>
              <div className="inline-flex items-center gap-1.5 px-2 py-0.5 rounded-full bg-jit-red text-white text-[10px] font-bold uppercase tracking-wider mb-1">
                Faculty Evaluation Alert · Action Required
              </div>
              <h3 className="text-sm md:text-base font-bold text-[#1E1F20]">
                Prerequisite Weakness Detected in {urgentWeakTopic.name} ({urgentWeakTopic.percentage}% Mastery)
              </h3>
              <p className="text-xs text-[#454746] mt-0.5 max-w-2xl leading-relaxed">
                Your faculty instructor entered continuous evaluation marks. An automated 3-question remedial drill is assigned to help you resolve this conceptual bottleneck and earn +50 advisory points.
              </p>
            </div>
          </div>

          <button
            type="button"
            onClick={() => setActiveRemedialQuiz({
              topicId: typeof urgentWeakTopic.id === 'number' ? urgentWeakTopic.id : 1,
              topicTitle: urgentWeakTopic.name,
              subjectName: urgentWeakTopic.name.includes('-') ? urgentWeakTopic.name.split('-')[0].trim() : 'Core Engineering',
              currentMasteryPercent: urgentWeakTopic.percentage
            })}
            className="px-5 py-2.5 rounded-xl bg-jit-red hover:bg-jit-red-hover text-white text-xs font-bold transition-all shadow-md hover:shadow-lg flex items-center justify-center gap-2 cursor-pointer shrink-0"
          >
            <Sparkles className="w-4 h-4 text-jit-gold" />
            <span>Take Remedial Drill Now</span>
          </button>
        </div>
      )}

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
            onLaunchDrill={(item) => setActiveRemedialQuiz({
              topicId: typeof item.id === 'number' ? item.id : 1,
              topicTitle: item.name,
              subjectName: item.name.includes('-') ? item.name.split('-')[0].trim() : 'Core Engineering',
              currentMasteryPercent: item.percentage
            })}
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

      {/* Remedial Quiz Modal */}
      {activeRemedialQuiz && (
        <RemedialQuizModal
          isOpen={activeRemedialQuiz !== null}
          onClose={() => setActiveRemedialQuiz(null)}
          topicId={activeRemedialQuiz.topicId}
          topicTitle={activeRemedialQuiz.topicTitle}
          subjectName={activeRemedialQuiz.subjectName}
          currentMasteryPercent={activeRemedialQuiz.currentMasteryPercent}
          onMasteryResolved={handleMasteryResolved}
        />
      )}
    </div>
  );
};
