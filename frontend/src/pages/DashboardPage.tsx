import React, { useState, useEffect } from 'react';
import { useAuth } from '../context/AuthContext';
import { type OptionBDashboardData, createEmptyDashboardData } from '../services/mockOptionBData';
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
import { toast } from 'sonner';
import { saveTaskAndRefresh } from '../services/academicUpdates';
import apiClient, { getApiErrorMessage } from '../services/apiClient';

interface DashboardPageProps {
  searchQuery: string;
  onNavigateTab?: (tab: string) => void;
}

export const DashboardPage: React.FC<DashboardPageProps> = ({ searchQuery, onNavigateTab }) => {
  const { user } = useAuth();
  const [data, setData] = useState<OptionBDashboardData>(() => createEmptyDashboardData(user));
  const [isAnalysisModalOpen, setIsAnalysisModalOpen] = useState(false);
  const [selectedOpportunityId, setSelectedOpportunityId] = useState<string | null>(null);
  const [activeRemedialQuiz, setActiveRemedialQuiz] = useState<{
    weakTopicId: number;
    topicTitle: string;
    subjectName: string;
  } | null>(null);
  const [toastMessage, setToastMessage] = useState<string | null>(null);

  const saving = React.useRef(false);
  const revision = React.useRef(0);
  const fetchDashboard = React.useCallback(async () => {
      const request = ++revision.current;
      try {
        const res = await apiClient.get<any>('/dashboard/summary');
        if (request !== revision.current) return;
        const json = res.data;
        setData((prev) => ({
            ...prev,
            student: {
              ...prev.student,
              name: user?.name || json.studentName || prev.student.name,
              branch: user?.department || json.department || prev.student.branch,
              year: json.academicYearLabel || user?.titleOrYear || prev.student.year,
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
                  deptAverage: s.departmentAverage != null ? Math.round(s.departmentAverage) : null,
                  fullMark: s.fullMark || 100,
                }))
              : [],
            improvementAreas: Array.isArray(json.improvementAreas)
              ? json.improvementAreas.map((item: any, idx: number) => ({
                  id: item.id || idx + 1,
                  name: item.title || item.name || `${item.subject || 'Core'} - Concept Gap`,
                  percentage: Math.round(item.score ?? item.percentage ?? 0),
                  rootCause: item.rootCause || undefined,
                  subject: item.subject || undefined,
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
                  description: Array.isArray(op.matchReasons) && op.matchReasons.length > 0
                    ? op.matchReasons[0]
                    : (op.domain || 'Open to all students'),
                }))
              : (user ? [] : prev.recommendations),
            learningOpportunities: Array.isArray(json.opportunities)
              ? json.opportunities.map((op: any) => ({
                  id: String(op.id),
                  provider: op.provider || 'NPTEL',
                  title: op.title,
                  details: [op.subjectCode, op.deadline, op.points ? `${op.points} pts` : null].filter(Boolean).join(' • '),
                  url: op.externalUrl,
                  reasons: Array.isArray(op.matchReasons) ? op.matchReasons : [],
                  description: op.description,
                  deadline: op.deadline,
                  points: op.points,
                  estimatedHours: op.estimatedHours,
                  progressStatus: op.progressStatus,
                }))
              : [],
            upcomingTasks: Array.isArray(json.upcomingTasks)
              ? json.upcomingTasks.map((t: any) => ({
                  id: String(t.id),
                  date: t.dueTime || 'Today',
                  task: t.title,
                  requiresSubmission: t.requiresSubmission,
                  type: (t.subject || 'Diagnostic') as any,
                  status: t.status === 'COMPLETED' ? 'Completed' : 'Pending',
                }))
              : [],
          }));
      } catch (err) {
        if (request === revision.current) toast.error(getApiErrorMessage(err, 'Unable to refresh the dashboard.'));
      }
  }, [user]);

  useEffect(() => { void fetchDashboard(); }, [fetchDashboard]);

  const handleToggleTask = async (taskId: string) => {
    if (data.upcomingTasks.find(t => t.id === taskId)?.requiresSubmission) {
      onNavigateTab?.('assignments');
      return;
    }
    if (saving.current) return;
    saving.current = true;
    try {
      await saveTaskAndRefresh(
        () => apiClient.patch('/tasks/' + taskId + '/status', { status: 'COMPLETED' }),
        fetchDashboard
      );
    } catch (err) {
      toast.error(getApiErrorMessage(err, 'Unable to update this task.'));
    } finally {
      saving.current = false;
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
    void fetchDashboard();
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
              weakTopicId: urgentWeakTopic.id,
              topicTitle: urgentWeakTopic.name,
              subjectName: urgentWeakTopic.subject || 'Core Engineering'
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
              weakTopicId: item.id,
              topicTitle: item.name,
              subjectName: item.subject || 'Core Engineering'
            })}
          />
        </div>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-4">
        <div className="min-h-[220px]">
          <UpcomingTasksCard
            tasks={filteredTasks}
            onToggleTask={handleToggleTask}
            onViewAll={() => onNavigateTab?.('tasks')}
          />
        </div>

        <div className="min-h-[220px]">
          <LearningOpportunitiesCard
            opportunities={filteredOpportunities}
            onExplore={(id) => setSelectedOpportunityId(id)}
            onViewAll={() => onNavigateTab?.('learning-hub')}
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
        onOpenHub={() => {
          setSelectedOpportunityId(null);
          onNavigateTab?.('learning-hub');
        }}
      />

      {/* Remedial Quiz Modal */}
      {activeRemedialQuiz && (
        <RemedialQuizModal
          isOpen={activeRemedialQuiz !== null}
          onClose={() => setActiveRemedialQuiz(null)}
          weakTopicId={activeRemedialQuiz.weakTopicId}
          topicTitle={activeRemedialQuiz.topicTitle}
          subjectName={activeRemedialQuiz.subjectName}
          onMasteryResolved={handleMasteryResolved}
        />
      )}
    </div>
  );
};
