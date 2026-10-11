import React from 'react';
import { Compass, CheckCircle2, AlertCircle, Sparkles, ChevronRight } from 'lucide-react';
import { MOCK_CAREER_RECOMMENDATION } from '../../services/mockData';

export const CareerGuidanceView: React.FC = () => {
  const rec = MOCK_CAREER_RECOMMENDATION;

  return (
    <div className="space-y-5 animate-in fade-in">
      <div className="bg-white border border-[#E2E2DE] rounded-xl p-5 shadow-2xs">
        <div className="flex items-center gap-3">
          <div className="w-10 h-10 rounded-lg bg-jit-red/10 text-jit-red flex items-center justify-center">
            <Compass className="w-5 h-5" />
          </div>
          <div>
            <h2 className="text-lg font-bold text-[#1E1F20] font-heading">
              AI Career Guidance & Skill-Gap Engine (Step 6: Recommend)
            </h2>
            <p className="text-xs text-[#737775]">
              Formulated from four continuous years of verified performance, micro-task completions, and diagnostic records (FE through BE).
            </p>
          </div>
        </div>
      </div>

      <div className="bg-white border border-[#E2E2DE] rounded-xl p-6 shadow-2xs space-y-4">
        <div className="flex flex-col md:flex-row md:items-center justify-between gap-4 pb-4 border-b border-[#E2E2DE]">
          <div>
            <span className="text-[10px] font-bold uppercase tracking-wider text-jit-red flex items-center gap-1.5">
              <Sparkles className="w-3.5 h-3.5" /> Primary Longitudinal Match (91% Compatibility)
            </span>
            <h3 className="text-xl font-bold text-[#1E1F20] font-heading mt-0.5">
              {rec.roleTitle}
            </h3>
          </div>
          <div className="flex items-center gap-2 self-start md:self-auto">
            <span className="px-3 py-1 rounded-full text-xs font-bold bg-academic-green-light text-academic-green-dark border border-academic-green/30">
              High Placement Demand
            </span>
          </div>
        </div>

        <p className="text-xs text-[#454746] leading-relaxed">
          {rec.rationale}
        </p>

        <div className="grid grid-cols-1 md:grid-cols-2 gap-4 pt-2">
          <div className="p-4 rounded-xl bg-[#F7F7F4] border border-[#EAEAE6] space-y-2.5">
            <h4 className="text-xs font-bold text-[#1E1F20] flex items-center gap-1.5 uppercase tracking-wider">
              <CheckCircle2 className="w-4 h-4 text-academic-green" /> Documented Longitudinal Strengths
            </h4>
            <div className="space-y-1.5">
              {rec.verifiedStrengths.map((str, i) => (
                <div key={i} className="text-xs text-[#454746] flex items-center gap-2">
                  <span className="w-1.5 h-1.5 rounded-full bg-academic-green"></span>
                  <span>{str}</span>
                </div>
              ))}
            </div>
          </div>

          <div className="p-4 rounded-xl bg-[#FDF2F2] border border-[#F8D7DA] space-y-2.5">
            <h4 className="text-xs font-bold text-jit-red flex items-center gap-1.5 uppercase tracking-wider">
              <AlertCircle className="w-4 h-4 text-jit-red" /> Current Skill Gaps to Close
            </h4>
            <div className="space-y-1.5">
              {rec.skillGaps.map((gap, i) => (
                <div key={i} className="text-xs text-[#78350F] flex items-center gap-2">
                  <span className="w-1.5 h-1.5 rounded-full bg-jit-red"></span>
                  <span>{gap}</span>
                </div>
              ))}
            </div>
          </div>
        </div>

        <div className="pt-2">
          <h4 className="text-xs font-bold text-[#1E1F20] uppercase tracking-wider mb-2">
            Suggested Final Year (BE) Course Electives
          </h4>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            {rec.recommendedElectives.map((elec, i) => (
              <div key={i} className="p-3 bg-[#F7F7F4] border border-[#E2E2DE] rounded-xl flex items-center justify-between">
                <span className="text-xs font-semibold text-[#1E1F20]">{elec}</span>
                <ChevronRight className="w-4 h-4 text-[#737775]" />
              </div>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
};
