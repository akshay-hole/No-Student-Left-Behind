import React from 'react';
import { Users, AlertTriangle, Clock, CheckCircle2 } from 'lucide-react';
import { AnimatedNumber } from '../ui/AnimatedNumber';
import { AnimatedBar } from '../ui/AnimatedBar';

interface FacultyMetricCardsProps {
  totalMentees: number;
  atRiskCount: number;
  averageAttendance: number | null;
  diagnosticTakenCount: number;
  totalDiagnostics: number;
}

export const FacultyMetricCards: React.FC<FacultyMetricCardsProps> = ({
  totalMentees,
  atRiskCount,
  averageAttendance,
  diagnosticTakenCount,
  totalDiagnostics
}) => {
  const diagnosticPercentage = totalDiagnostics > 0 ? Math.round((diagnosticTakenCount / totalDiagnostics) * 100) : 0;

  return (
    <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
      {/* Total Mentees Card */}
      <div className="bg-white rounded-xl p-4 border border-[#E2E2DE] shadow-card hover:shadow-card-hover transition-all">
        <div className="flex items-center justify-between text-xs text-[#737775] mb-2">
          <span className="font-medium">Assigned Mentees</span>
          <span className="p-1.5 rounded-lg bg-[#E5E5E2]/60 text-[#454746]">
            <Users className="w-3.5 h-3.5" />
          </span>
        </div>
        <div className="flex items-baseline gap-2 mb-2">
          <span className="text-2xl font-bold text-[#1E1F20] font-heading">
            <AnimatedNumber value={totalMentees} />
          </span>
          <span className="text-xs text-[#737775]">Students Enrolled</span>
        </div>
        <div className="text-[11px] text-academic-green-dark flex items-center gap-1 font-medium">
          <span className="w-1.5 h-1.5 rounded-full bg-academic-green" />
          Your authorized cohort
        </div>
      </div>

      {/* At-Risk Students Alert Card */}
      <div className="bg-white rounded-xl p-4 border border-jit-red/20 shadow-card hover:shadow-card-hover transition-all relative overflow-hidden">
        <div className="absolute top-0 left-0 right-0 h-1 bg-jit-red" />
        <div className="flex items-center justify-between text-xs text-[#737775] mb-2">
          <span className="font-semibold text-jit-red">Students Requiring Attention</span>
          <span className="p-1.5 rounded-lg bg-jit-red-light text-jit-red">
            <AlertTriangle className="w-3.5 h-3.5" />
          </span>
        </div>
        <div className="flex items-baseline gap-2 mb-2">
          <span className="text-2xl font-bold text-jit-red font-heading">
            <AnimatedNumber value={atRiskCount} />
          </span>
          <span className="text-xs text-[#737775]">Early Warning Flags</span>
        </div>
        <div className="text-[11px] text-jit-red font-medium">
          Attendance &lt; 75% or 2+ unresolved gaps
        </div>
      </div>

      {/* Average Attendance Card */}
      <div className="bg-white rounded-xl p-4 border border-[#E2E2DE] shadow-card hover:shadow-card-hover transition-all">
        <div className="flex items-center justify-between text-xs text-[#737775] mb-2">
          <span className="font-medium">Class Attendance</span>
          <span className="p-1.5 rounded-lg bg-[#E5E5E2]/60 text-[#454746]">
            <Clock className="w-3.5 h-3.5" />
          </span>
        </div>
        <div className="flex items-baseline gap-2 mb-2">
          <span className="text-2xl font-bold text-[#1E1F20] font-heading">
            {averageAttendance != null ? <AnimatedNumber value={averageAttendance} suffix="%" /> : '—'}
          </span>
          <span className="text-xs text-[#737775]">Cohort Average</span>
        </div>
        <div className="w-full bg-[#E5E5E2] rounded-full h-1.5 overflow-hidden">
          <AnimatedBar percent={averageAttendance} className="bg-academic-green h-full rounded-full" />
        </div>
      </div>

      {/* Diagnostic Completion Rate */}
      <div className="bg-white rounded-xl p-4 border border-[#E2E2DE] shadow-card hover:shadow-card-hover transition-all">
        <div className="flex items-center justify-between text-xs text-[#737775] mb-2">
          <span className="font-medium">Diagnostic Quizzes</span>
          <span className="p-1.5 rounded-lg bg-academic-green-light text-academic-green-dark">
            <CheckCircle2 className="w-3.5 h-3.5" />
          </span>
        </div>
        <div className="flex items-baseline gap-2 mb-2">
          <span className="text-2xl font-bold text-[#1E1F20] font-heading">
            <AnimatedNumber value={diagnosticTakenCount} /> <span className="text-sm font-normal text-[#737775]">/ {totalDiagnostics}</span>
          </span>
          <span className="text-xs font-semibold text-academic-green-dark">{diagnosticPercentage}%</span>
        </div>
        <div className="w-full bg-[#E5E5E2] rounded-full h-1.5 overflow-hidden">
          <AnimatedBar percent={diagnosticPercentage} delay={0.2} className="bg-academic-green h-full rounded-full" />
        </div>
      </div>
    </div>
  );
};
