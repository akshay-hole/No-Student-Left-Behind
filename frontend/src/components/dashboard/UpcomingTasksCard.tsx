import React from 'react';
import { CheckCircle2, Circle } from 'lucide-react';
import type { OptionBDashboardData } from '../../services/mockOptionBData';

interface UpcomingTasksCardProps {
  tasks: OptionBDashboardData['upcomingTasks'];
  onToggleTask: (taskId: string) => void;
  onViewAll?: () => void;
}

export const UpcomingTasksCard: React.FC<UpcomingTasksCardProps> = ({
  tasks,
  onToggleTask,
  onViewAll
}) => {
  return (
    <div className="bg-white border border-[#E2E2DE] rounded-xl p-4 shadow-2xs flex flex-col justify-between h-full">
      <div>
        <div className="flex items-center justify-between pb-3 border-b border-[#E2E2DE]">
          <h2 className="text-sm font-bold text-[#1E1F20] tracking-tight font-heading">
            Upcoming Tasks
          </h2>
          <button
            onClick={onViewAll}
            className="text-xs font-semibold text-jit-red hover:text-jit-red-hover transition-colors cursor-pointer"
          >
            View all
          </button>
        </div>

        <div className="overflow-x-auto mt-2">
          <table className="w-full text-left border-collapse text-xs">
            <thead>
              <tr className="text-[11px] font-medium text-[#737775] border-b border-[#F0F0EC]">
                <th className="py-2 pr-3 font-medium">Date</th>
                <th className="py-2 px-3 font-medium">Task</th>
                <th className="py-2 px-3 font-medium">Type</th>
                <th className="py-2 pl-3 font-medium text-right">Status</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[#F4F4F0]">
              {(!tasks || tasks.length === 0) ? (
                <tr>
                  <td colSpan={4} className="py-6 text-center text-xs text-[#737775]">
                    No upcoming tasks pending. Check back later or start a diagnostic assessment.
                  </td>
                </tr>
              ) : (
                tasks.map((t) => {
                  const isCompleted = t.status === 'Completed';

                return (
                  <tr
                    key={t.id}
                    onClick={() => onToggleTask(t.id)}
                    className="group hover:bg-[#F7F7F4]/80 cursor-pointer transition-colors"
                  >
                    <td className="py-2.5 pr-3 text-[#454746] font-medium whitespace-nowrap">
                      {t.date}
                    </td>

                    <td className="py-2.5 px-3 font-semibold text-[#1E1F20] group-hover:text-jit-red transition-colors">
                      <span className={isCompleted ? 'line-through text-[#737775]' : ''}>
                        {t.task}
                      </span>
                    </td>

                    <td className="py-2.5 px-3">
                      <span className="inline-block px-2 py-0.5 rounded text-[10px] font-medium bg-[#E5E5E2]/80 text-[#454746]">
                        {t.type}
                      </span>
                    </td>

                    <td className="py-2.5 pl-3 text-right">
                      <button
                        onClick={(e) => {
                          e.stopPropagation();
                          onToggleTask(t.id);
                        }}
                        className="inline-flex items-center gap-1.5 text-xs text-[#737775] hover:text-[#1E1F20] transition-colors focus:outline-none"
                      >
                        {t.requiresSubmission ? <span className="font-semibold text-jit-red">Open task</span> : isCompleted ? (
                          <>
                            <CheckCircle2 className="w-3.5 h-3.5 text-academic-green" />
                            <span className="text-[11px] font-semibold text-academic-green-dark">Completed</span>
                          </>
                        ) : (
                          <>
                            <Circle className="w-3.5 h-3.5 text-[#A8A8A2] group-hover:text-jit-red" />
                            <span className="text-[11px] font-medium text-[#454746]">Pending</span>
                          </>
                        )}
                      </button>
                    </td>
                  </tr>
                );
              })
            )}
          </tbody>
          </table>
        </div>
      </div>
    </div>
  );
};
