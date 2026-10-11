import React from 'react';
import { GraduationCap, ExternalLink } from 'lucide-react';
import type { OptionBDashboardData } from '../../services/mockOptionBData';

interface LearningHubViewProps {
  opportunities: OptionBDashboardData['learningOpportunities'];
  onExplore: (id: string) => void;
}

export const LearningHubView: React.FC<LearningHubViewProps> = ({ opportunities, onExplore }) => {
  return (
    <div className="space-y-5 animate-in fade-in">
      <div className="bg-white border border-[#E2E2DE] rounded-xl p-5 shadow-2xs">
        <div className="flex items-center gap-3">
          <div className="w-10 h-10 rounded-lg bg-jit-red/10 text-jit-red flex items-center justify-center">
            <GraduationCap className="w-5 h-5" />
          </div>
          <div>
            <h2 className="text-lg font-bold text-[#1E1F20] font-heading">
              Learning Hub & External Opportunities
            </h2>
            <p className="text-xs text-[#737775]">
              Curated bootcamps, webinars, and training programs directly bridging your current semester diagnosed gaps.
            </p>
          </div>
        </div>
      </div>

      <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
        {opportunities.map((opp) => (
          <div key={opp.id} className="bg-white border border-[#E2E2DE] rounded-xl p-5 shadow-2xs flex flex-col justify-between hover:border-[#C8C8C4] transition-all">
            <div>
              <span className="text-[10px] font-bold uppercase tracking-wider text-jit-red">
                {opp.provider}
              </span>
              <h3 className="text-sm font-bold text-[#1E1F20] mt-1 leading-snug">
                {opp.title}
              </h3>
              <p className="text-xs text-[#737775] mt-2">
                {opp.details}
              </p>
            </div>

            <div className="pt-4 mt-4 border-t border-[#F0F0EC] flex items-center justify-between">
              <span className="text-[10px] font-medium px-2 py-0.5 rounded bg-academic-green-light text-academic-green-dark">
                Recommended Match
              </span>
              <button
                onClick={() => onExplore(opp.id)}
                className="inline-flex items-center gap-1.5 px-3 py-1.5 text-xs font-semibold text-white bg-jit-red hover:bg-jit-red-hover rounded-lg transition-colors cursor-pointer"
              >
                <span>Details</span>
                <ExternalLink className="w-3.5 h-3.5" />
              </button>
            </div>
          </div>
        ))}
      </div>
    </div>
  );
};
