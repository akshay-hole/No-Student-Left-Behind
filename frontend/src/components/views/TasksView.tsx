import { navigateToTab } from '../../services/facultyInsights';
import React, { useState, useEffect } from 'react';
import { ClipboardList, CheckCircle2, Circle, Clock } from 'lucide-react';
import apiClient, { getApiErrorMessage } from '../../services/apiClient';
import type { OptionBDashboardData } from '../../services/mockOptionBData';
import { SkeletonList } from '../ui/Skeleton';

interface TasksViewProps {
  tasks?: OptionBDashboardData['upcomingTasks'];
  onToggleTask?: (taskId: string) => void;
}

/** Live task row: server status and real point value travel with the task. */
type TaskRow = OptionBDashboardData['upcomingTasks'][number] & {
  serverStatus?: string;
  points?: number | null;
};

const LOCKED_STATUSES = new Set(['SUBMITTED_FOR_REVIEW', 'COMPLETED_VERIFIED']);

export const TasksView: React.FC<TasksViewProps> = ({ tasks: propTasks, onToggleTask }) => {
  const [tasks, setTasks] = useState<TaskRow[]>(propTasks || []);
  const [isLoading, setIsLoading] = useState(!propTasks);
  const [notice, setNotice] = useState<string | null>(null);

  useEffect(() => {
    if (propTasks) {
      setTasks(propTasks);
      return;
    }
    const fetchTasks = async () => {
      setIsLoading(true);
      try {
        const res = await apiClient.get<any[]>('/tasks');
        const list = Array.isArray(res.data) ? res.data : [];
        setTasks(
          list.filter(t => !t.requiresSubmission).map((t) => ({
            id: String(t.id),
            date: t.dueTime || 'Today',
            task: t.title || 'Remedial Task',
            type: t.subject || 'Academic',
            status: t.status === 'COMPLETED' || t.status === 'COMPLETED_VERIFIED' ? 'Completed' : 'Pending',
            serverStatus: t.status,
            points: t.points ?? null,
          }))
        );
      } catch (err) {
        console.warn('Could not fetch live tasks:', err);
        setTasks([]);
      } finally {
        setIsLoading(false);
      }
    };
    fetchTasks();
  }, [propTasks]);

  const handleToggle = async (taskId: string) => {
    if (onToggleTask) {
      onToggleTask(taskId);
      return;
    }
    const target = tasks.find((t) => t.id === taskId);
    if (!target) return;
    if (target.serverStatus && LOCKED_STATUSES.has(target.serverStatus)) {
      setNotice('This assignment is handled through faculty verification and cannot be changed here.');
      return;
    }
    setNotice(null);
    const willComplete = target.status !== 'Completed';
    setTasks((prev) =>
      prev.map((t) => (t.id === taskId ? { ...t, status: willComplete ? 'Completed' : 'Pending' } : t))
    );
    try {
      await apiClient.patch(`/tasks/${taskId}/status`, { status: willComplete ? 'COMPLETED' : 'PENDING' });
    } catch (err) {
      console.warn('Failed to update task status:', err);
      setTasks((prev) =>
        prev.map((t) => (t.id === taskId ? { ...t, status: willComplete ? 'Pending' : 'Completed' } : t))
      );
      setNotice(getApiErrorMessage(err, 'Could not update this task. Please try again.'));
    }
  };

  return (
    <div className="space-y-5 animate-in fade-in">
      {!propTasks && <button type="button" className="flex w-full flex-wrap items-center justify-between gap-2 rounded-xl border border-[#E2E2DE] bg-white px-5 py-4 text-left text-sm hover:bg-[#FAFAF8]"
        onClick={() => navigateToTab('assignments', '/student/assignments')}>
        <span>Looking for assigned work, submissions or feedback?</span>
        <strong className="text-jit-red">My Assignments →</strong>
      </button>}
      <div className="bg-white border border-[#E2E2DE] rounded-xl p-5 shadow-2xs flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div className="flex items-center gap-3">
          <div className="w-10 h-10 rounded-lg bg-jit-red/10 text-jit-red flex items-center justify-center">
            <ClipboardList className="w-5 h-5" />
          </div>
          <div>
            <h2 className="text-lg font-bold text-[#1E1F20] font-heading">
              Independent practice
            </h2>
            <p className="text-xs text-[#737775]">
              Short 10-20 minute focused exercises targeted directly at diagnosed syllabus gaps.
            </p>
          </div>
        </div>
      </div>

      {notice && (
        <div className="p-3 rounded-lg bg-amber-50 border border-amber-200 text-xs text-amber-900">
          {notice}
        </div>
      )}

      {isLoading ? (
        <SkeletonList rows={4} label="Loading your tasks" />
      ) : tasks.length === 0 ? (
        <div className="bg-white border border-[#E2E2DE] rounded-xl p-10 text-center">
          <ClipboardList className="w-8 h-8 text-[#737775] mx-auto mb-2 opacity-60" />
          <h3 className="text-sm font-bold text-[#1E1F20]">No independent practice yet</h3>
          <p className="text-xs text-[#737775] mt-1">
            Faculty assignments are in My Assignments.
          </p>
        </div>
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          {tasks.map((t) => {
            const isCompleted = t.status === 'Completed';

            return (
              <div
                key={t.id}
                onClick={() => handleToggle(t.id)}
                className={`p-4 rounded-xl border transition-all cursor-pointer bg-white shadow-2xs hover:border-[#C8C8C4] flex flex-col justify-between ${
                  isCompleted ? 'border-academic-green/40 bg-[#FAFCF7]' : 'border-[#E2E2DE]'
                }`}
              >
                <div>
                  <div className="flex items-center justify-between text-xs mb-1.5">
                    <span className="text-[10px] font-bold uppercase tracking-wider text-[#737775]">
                      Due: {t.date}
                    </span>
                    <span className="text-[10px] px-2 py-0.5 rounded font-medium bg-[#E5E5E2] text-[#454746]">
                      {t.type}
                    </span>
                  </div>
                  <h3 className={`text-sm font-bold text-[#1E1F20] ${isCompleted ? 'line-through text-[#737775]' : ''}`}>
                    {t.task}
                  </h3>
                </div>

                <div className="pt-3 mt-3 border-t border-[#F0F0EC] flex items-center justify-between text-xs">
                  <span className="text-[11px] text-[#737775] flex items-center gap-1">
                    <Clock className="w-3 h-3" />
                    {t.points != null ? `+${t.points} advisory pts` : 'Practice drill'}
                  </span>
                  <button
                    onClick={(e) => {
                      e.stopPropagation();
                      handleToggle(t.id);
                    }}
                    className="flex items-center gap-1.5 font-semibold text-xs focus:outline-none"
                  >
                    {t.serverStatus === 'COMPLETED_VERIFIED' ? (
                      <>
                        <CheckCircle2 className="w-4 h-4 text-academic-green" />
                        <span className="text-academic-green-dark">Verified</span>
                      </>
                    ) : t.serverStatus === 'SUBMITTED_FOR_REVIEW' ? (
                      <>
                        <Clock className="w-4 h-4 text-amber-600" />
                        <span className="text-amber-700">Awaiting verification</span>
                      </>
                    ) : isCompleted ? (
                      <>
                        <CheckCircle2 className="w-4 h-4 text-academic-green" />
                        <span className="text-academic-green-dark">Logged</span>
                      </>
                    ) : (
                      <>
                        <Circle className="w-4 h-4 text-[#A8A8A2] hover:text-jit-red" />
                        <span className="text-[#454746]">Mark Complete</span>
                      </>
                    )}
                  </button>
                </div>
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
};
