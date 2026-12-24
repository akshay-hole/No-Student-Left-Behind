import React from 'react';
import { BookOpen, Layers, ClipboardList } from 'lucide-react';
import { motion } from 'motion/react';
import { AnimatedNumber } from '../ui/AnimatedNumber';
import { AnimatedBar } from '../ui/AnimatedBar';

interface MetricCardsProps {
  subjectsCount: number;
  topicsMastered: number;
  totalTopics: number;
  pendingTasksCount: number;
  overallProgressPercent: number;
}

export const MetricCards: React.FC<MetricCardsProps> = ({
  subjectsCount,
  topicsMastered,
  totalTopics,
  pendingTasksCount,
  overallProgressPercent
}) => {
  const masteryPercentage = totalTopics > 0 ? Math.round((topicsMastered / totalTopics) * 100) : 0;

  // Circular gauge calculations for 68%
  const radius = 22;
  const circumference = 2 * Math.PI * radius;
  const strokeDashoffset = circumference - (overallProgressPercent / 100) * circumference;

  return (
    <div className="grid grid-cols-2 lg:grid-cols-4 gap-3.5">
      {/* 1. Subjects */}
      <div className="bg-white border border-[#E2E2DE] rounded-xl p-4 flex items-center gap-3.5 shadow-2xs hover:border-[#D1D1CD] transition-colors">
        <div className="w-10 h-10 rounded-lg bg-[#F7F7F4] flex items-center justify-center text-[#454746] shrink-0 border border-[#EAEAE6]">
          <BookOpen className="w-5 h-5 stroke-[1.8]" />
        </div>
        <div>
          <div className="text-xl font-bold text-[#1E1F20] font-heading leading-tight">
            <AnimatedNumber value={subjectsCount} />
          </div>
          <div className="text-[11px] font-medium text-[#737775] leading-tight">
            Subjects
          </div>
        </div>
      </div>

      {/* 2. Topics Mastered */}
      <div className="bg-white border border-[#E2E2DE] rounded-xl p-4 shadow-2xs hover:border-[#D1D1CD] transition-colors flex flex-col justify-between">
        <div className="flex items-center gap-3.5">
          <div className="w-10 h-10 rounded-lg bg-[#F7F7F4] flex items-center justify-center text-[#454746] shrink-0 border border-[#EAEAE6]">
            <Layers className="w-5 h-5 stroke-[1.8]" />
          </div>
          <div>
            <div className="text-xl font-bold text-[#1E1F20] font-heading leading-tight">
              <AnimatedNumber value={topicsMastered} /> / {totalTopics}
            </div>
            <div className="text-[11px] font-medium text-[#737775] leading-tight">
              Topics Mastered
            </div>
          </div>
        </div>
        {/* Subtle green progress bar */}
        <div className="w-full bg-[#E5E5E2] h-1.5 rounded-full mt-3 overflow-hidden">
          <AnimatedBar percent={masteryPercentage} className="bg-academic-green h-full rounded-full" />
        </div>
      </div>

      {/* 3. Pending Tasks */}
      <div className="bg-white border border-[#E2E2DE] rounded-xl p-4 flex items-center gap-3.5 shadow-2xs hover:border-[#D1D1CD] transition-colors">
        <div className="w-10 h-10 rounded-lg bg-[#F7F7F4] flex items-center justify-center text-[#454746] shrink-0 border border-[#EAEAE6]">
          <ClipboardList className="w-5 h-5 stroke-[1.8]" />
        </div>
        <div>
          <div className="text-xl font-bold text-[#1E1F20] font-heading leading-tight">
            <AnimatedNumber value={pendingTasksCount} />
          </div>
          <div className="text-[11px] font-medium text-[#737775] leading-tight">
            Pending Tasks
          </div>
        </div>
      </div>

      {/* 4. Overall Progress with circular ring */}
      <div className="bg-white border border-[#E2E2DE] rounded-xl p-4 flex items-center gap-3.5 shadow-2xs hover:border-[#D1D1CD] transition-colors">
        <div className="relative w-12 h-12 flex items-center justify-center shrink-0">
          <svg className="w-12 h-12 -rotate-90" viewBox="0 0 52 52">
            <circle
              cx="26"
              cy="26"
              r={radius}
              stroke="#E5E5E2"
              strokeWidth="4"
              fill="none"
            />
            <motion.circle
              cx="26"
              cy="26"
              r={radius}
              stroke="#88BD2F"
              strokeWidth="4"
              strokeDasharray={circumference}
              initial={{ strokeDashoffset: circumference }}
              animate={{ strokeDashoffset }}
              transition={{ duration: 1.1, delay: 0.15, ease: [0.16, 1, 0.3, 1] }}
              strokeLinecap="round"
              fill="none"
            />
          </svg>
        </div>
        <div>
          <div className="text-xl font-bold text-[#1E1F20] font-heading leading-tight">
            <AnimatedNumber value={overallProgressPercent} suffix="%" />
          </div>
          <div className="text-[11px] font-medium text-[#737775] leading-tight">
            Overall Progress
          </div>
        </div>
      </div>
    </div>
  );
};
