import React from 'react';
import type { OptionBDashboardData } from '../../services/mockOptionBData';

interface LearningOpportunitiesCardProps {
  opportunities: OptionBDashboardData['learningOpportunities'];
  onExplore: (opportunityId: string) => void;
  onViewAll?: () => void;
}

export const LearningOpportunitiesCard: React.FC<LearningOpportunitiesCardProps> = ({
  opportunities,
  onExplore,
  onViewAll
}) => {
  const renderLogo = (provider: string) => {
    switch (provider) {
      case 'NPTEL':
        return (
          <div className="w-8 h-8 rounded-full bg-[#800020] text-white flex items-center justify-center font-serif text-[11px] font-bold shadow-2xs border border-[#9A2A2A]">
            <span className="scale-90">★</span>
          </div>
        );
      case 'Microsoft':
        return (
          <div className="w-8 h-8 rounded-lg bg-white border border-[#E2E2DE] p-1.5 flex items-center justify-center shadow-2xs">
            <div className="grid grid-cols-2 gap-0.5 w-4 h-4">
              <span className="bg-[#F25022] rounded-[1px]"></span>
              <span className="bg-[#7FBA00] rounded-[1px]"></span>
              <span className="bg-[#00A4EF] rounded-[1px]"></span>
              <span className="bg-[#FFB900] rounded-[1px]"></span>
            </div>
          </div>
        );
      case 'Google':
        return (
          <div className="w-8 h-8 rounded-lg bg-white border border-[#E2E2DE] flex items-center justify-center shadow-2xs">
            <span className="font-bold text-sm bg-gradient-to-r from-[#4285F4] via-[#EA4335] via-[#FBBC05] to-[#34A853] bg-clip-text text-transparent">
              G
            </span>
          </div>
        );
      default:
        return (
          <div className="w-8 h-8 rounded-lg bg-[#E5E5E2] flex items-center justify-center text-xs font-bold text-[#454746]">
            {provider[0]}
          </div>
        );
    }
  };

  return (
    <div className="bg-white border border-[#E2E2DE] rounded-xl p-4 shadow-2xs flex flex-col justify-between h-full">
      <div>
        <div className="flex items-center justify-between pb-3 border-b border-[#E2E2DE]">
          <h2 className="text-sm font-bold text-[#1E1F20] tracking-tight font-heading">
            Learning Opportunities
          </h2>
          <button
            onClick={onViewAll}
            className="text-xs font-semibold text-jit-red hover:text-jit-red-hover transition-colors cursor-pointer"
          >
            View all
          </button>
        </div>

        <div className="mt-3 space-y-3.5">
          {(!opportunities || opportunities.length === 0) ? (
            <div className="py-6 text-center text-xs text-[#737775]">
              No learning opportunities recommended yet.
            </div>
          ) : opportunities.map((opp) => (
            <div
              key={opp.id}
              className="flex items-center justify-between gap-3 group"
            >
              <div className="flex items-center gap-3 min-w-0">
                <div className="shrink-0">
                  {renderLogo(opp.provider)}
                </div>

                <div className="min-w-0">
                  <div className="text-[10px] uppercase font-bold text-[#737775] tracking-wider leading-none">
                    {opp.provider}
                  </div>
                  <div className="text-xs font-semibold text-[#1E1F20] truncate group-hover:text-jit-red transition-colors leading-tight mt-0.5">
                    {opp.title}
                  </div>
                  <div className="text-[11px] text-[#737775] leading-none mt-0.5">
                    {opp.details}
                  </div>
                </div>
              </div>

              <button
                onClick={() => onExplore(opp.id)}
                className="shrink-0 px-3.5 py-1 text-xs font-medium text-[#454746] bg-[#F7F7F4] hover:bg-[#E5E5E2] hover:text-[#1E1F20] border border-[#E2E2DE] hover:border-[#C8C8C4] rounded-md transition-colors cursor-pointer focus:outline-none"
              >
                Explore
              </button>
            </div>
          ))}
        </div>
      </div>
    </div>
  );
};
