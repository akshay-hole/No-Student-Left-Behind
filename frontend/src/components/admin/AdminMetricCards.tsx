import React from 'react';
import { GraduationCap, Users, Activity, Archive } from 'lucide-react';
import { AnimatedNumber } from '../ui/AnimatedNumber';
import { AnimatedBar } from '../ui/AnimatedBar';

interface AdminMetricCardsProps {
  totalStudents: number;
  activeFaculty: number;
  deactivatedAccounts: number;
  diagnosticCompletionRate: number | null;
  diagnosticTakenCount: number | null;
}

export const AdminMetricCards: React.FC<AdminMetricCardsProps> = ({
  totalStudents,
  activeFaculty,
  deactivatedAccounts,
  diagnosticCompletionRate,
  diagnosticTakenCount
}) => {
  return (
    <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
      {/* Total Students Enrolled */}
      <div className="bg-white rounded-xl p-4 border border-[#E2E2DE] shadow-card hover:shadow-card-hover transition-all">
        <div className="flex items-center justify-between text-xs text-[#737775] mb-2">
          <span className="font-medium">Total Student Body</span>
          <span className="p-1.5 rounded-lg bg-jit-red-light text-jit-red">
            <GraduationCap className="w-3.5 h-3.5" />
          </span>
        </div>
        <div className="flex items-baseline gap-2 mb-2">
          <span className="text-2xl font-bold text-[#1E1F20] font-heading">
            <AnimatedNumber value={totalStudents} />
          </span>
          <span className="text-xs text-[#737775]">Enrolled (FE – BE)</span>
        </div>
        <div className="text-[11px] text-academic-green-dark flex items-center gap-1 font-medium">
          <span className="w-1.5 h-1.5 rounded-full bg-academic-green" />
          Active across 6 Engineering Branches
        </div>
      </div>

      {/* Active Faculty Accounts */}
      <div className="bg-white rounded-xl p-4 border border-[#E2E2DE] shadow-card hover:shadow-card-hover transition-all">
        <div className="flex items-center justify-between text-xs text-[#737775] mb-2">
          <span className="font-medium">Faculty & Advisors</span>
          <span className="p-1.5 rounded-lg bg-academic-green-light text-academic-green-dark">
            <Users className="w-3.5 h-3.5" />
          </span>
        </div>
        <div className="flex items-baseline gap-2 mb-2">
          <span className="text-2xl font-bold text-[#1E1F20] font-heading">
            <AnimatedNumber value={activeFaculty} />
          </span>
          <span className="text-xs text-[#737775]">Certified Educators</span>
        </div>
        <div className="text-[11px] text-[#737775]">
          100% Assigned Class & Course Scopes
        </div>
      </div>

      {/* System Engagement / Diagnostic Health */}
      <div className="bg-white rounded-xl p-4 border border-[#E2E2DE] shadow-card hover:shadow-card-hover transition-all">
        <div className="flex items-center justify-between text-xs text-[#737775] mb-2">
          <span className="font-medium">Diagnostic Completion</span>
          <span className="p-1.5 rounded-lg bg-[#E5E5E2]/60 text-[#454746]">
            <Activity className="w-3.5 h-3.5" />
          </span>
        </div>
        <div className="flex items-baseline gap-2 mb-2">
          <span className="text-2xl font-bold text-[#1E1F20] font-heading">
            {diagnosticCompletionRate != null ? <AnimatedNumber value={diagnosticCompletionRate} suffix="%" /> : '—'}
          </span>
          <span className="text-xs text-[#737775]">
            {diagnosticTakenCount != null ? `${diagnosticTakenCount} of ${totalStudents} students` : 'No data yet'}
          </span>
        </div>
        <div className="w-full bg-[#E5E5E2] rounded-full h-1.5 overflow-hidden">
          <AnimatedBar percent={diagnosticCompletionRate} className="bg-academic-green h-full rounded-full" />
        </div>
      </div>

      {/* Archived / Soft-Deactivated Records */}
      <div className="bg-white rounded-xl p-4 border border-[#E2E2DE] shadow-card hover:shadow-card-hover transition-all">
        <div className="flex items-center justify-between text-xs text-[#737775] mb-2">
          <span className="font-medium">Preserved Inactive Accounts</span>
          <span className="p-1.5 rounded-lg bg-[#E5E5E2]/60 text-[#454746]">
            <Archive className="w-3.5 h-3.5" />
          </span>
        </div>
        <div className="flex items-baseline gap-2 mb-2">
          <span className="text-2xl font-bold text-[#454746] font-heading">
            <AnimatedNumber value={deactivatedAccounts} />
          </span>
          <span className="text-xs text-[#737775]">Soft-Deactivated</span>
        </div>
        <div className="text-[11px] text-[#737775]">
          Zero hard deletions · Audit intact
        </div>
      </div>
    </div>
  );
};
