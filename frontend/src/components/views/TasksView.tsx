import React from 'react';
import { ClipboardList, CheckCircle2, Circle, Clock, Sparkles } from 'lucide-react';
import type { OptionBDashboardData } from '../../services/mockOptionBData';

interface TasksViewProps {
  tasks: OptionBDashboardData['upcomingTasks'];
  onToggleTask: (taskId: string) => void;
}

export const TasksView: React.FC<TasksViewProps> = ({ tasks, onToggleTask }) => {
  return (
    <div className="space-y-5 animate-in fade-in">
      <div className="bg-white border border-[#E2E2DE] rounded-xl p-5 shadow-2xs flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div className="flex items-center gap-3">
          <div className="w-10 h-10 rounded-lg bg-jit-red/10 text-jit-red flex items-center justify-center">
            <ClipboardList className="w-5 h-5" />
          </div>
          <div>
            <h2 className="text-lg font-bold text-[#1E1F20] font-heading">
              Daily Micro-Tasks & Practice Drills (Step 2 & 3: Assign & Track)
            </h2>
            <p className="text-xs text-[#737775]">
              Short 10-20 minute focused exercises targeted directly at diagnosed syllabus gaps.
            </p>
          </div>
        </div>

        <button className="self-start sm:self-auto inline-flex items-center gap-1.5 px-3.5 py-1.5 text-xs font-semibold text-white bg-jit-red hover:bg-jit-red-hover rounded-lg transition-colors cursor-pointer shadow-2xs">
          <Sparkles className="w-3.5 h-3.5" />
          <span>Generate New Task</span>
        </button>
      </div>

      <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
        {tasks.map((t) => {
          const isCompleted = t.status === 'Completed';

          return (
            <div
              key={t.id}
              onClick={() => onToggleTask(t.id)}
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
                  <Clock className="w-3 h-3" /> 15 min drill • +15 advisory pts
                </span>
                <button
                  onClick={(e) => {
                    e.stopPropagation();
                    onToggleTask(t.id);
                  }}
                  className="flex items-center gap-1.5 font-semibold text-xs focus:outline-none"
                >
                  {isCompleted ? (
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
    </div>
  );
};
