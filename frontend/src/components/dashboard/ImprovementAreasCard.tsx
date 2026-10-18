import React, { useState } from 'react';
import { ArrowRight, Clock, Lightbulb, CheckCircle2 } from 'lucide-react';
import type { OptionBDashboardData } from '../../services/mockOptionBData';

interface ImprovementAreasCardProps {
  data: OptionBDashboardData;
  onOpenAnalysisModal?: () => void;
  onLaunchDrill?: (item: any) => void;
}

export const ImprovementAreasCard: React.FC<ImprovementAreasCardProps> = ({
  data,
  onOpenAnalysisModal,
  onLaunchDrill
}) => {
  const [activeTab, setActiveTab] = useState<'improvement' | 'recent' | 'recommendations'>('improvement');

  return (
    <div className="bg-white border border-[#E2E2DE] rounded-xl p-4 shadow-2xs flex flex-col justify-between h-full">
      {/* Top Tab Bar */}
      <div>
        <div className="flex items-center gap-6 border-b border-[#E2E2DE] pb-2 text-xs">
          <button
            onClick={() => setActiveTab('improvement')}
            className={`pb-1 font-semibold transition-all relative ${
              activeTab === 'improvement'
                ? 'text-[#1E1F20]'
                : 'text-[#737775] hover:text-[#454746]'
            }`}
          >
            Improvement Areas
            {activeTab === 'improvement' && (
              <span className="absolute bottom-[-9px] left-0 right-0 h-0.5 bg-jit-red rounded-full" />
            )}
          </button>

          <button
            onClick={() => setActiveTab('recent')}
            className={`pb-1 font-semibold transition-all relative ${
              activeTab === 'recent'
                ? 'text-[#1E1F20]'
                : 'text-[#737775] hover:text-[#454746]'
            }`}
          >
            Recent Activity
            {activeTab === 'recent' && (
              <span className="absolute bottom-[-9px] left-0 right-0 h-0.5 bg-jit-red rounded-full" />
            )}
          </button>

          <button
            onClick={() => setActiveTab('recommendations')}
            className={`pb-1 font-semibold transition-all relative ${
              activeTab === 'recommendations'
                ? 'text-[#1E1F20]'
                : 'text-[#737775] hover:text-[#454746]'
            }`}
          >
            Recommendations
            {activeTab === 'recommendations' && (
              <span className="absolute bottom-[-9px] left-0 right-0 h-0.5 bg-jit-red rounded-full" />
            )}
          </button>
        </div>

        {/* Tab 1: Improvement Areas (Default) */}
        {activeTab === 'improvement' && (
          <div className="mt-4 space-y-4">
            {(!data.improvementAreas || data.improvementAreas.length === 0) ? (
              <div className="py-8 px-4 text-center rounded-xl bg-[#F7F7F4] border border-dashed border-[#D2D2CC] my-auto">
                <div className="w-10 h-10 mx-auto mb-2 rounded-full bg-academic-green-light flex items-center justify-center text-academic-green-dark">
                  <CheckCircle2 className="w-5 h-5" />
                </div>
                <h4 className="text-xs font-bold text-[#1E1F20]">No Critical Concept Gaps</h4>
                <p className="text-[11px] text-[#737775] mt-1 max-w-xs mx-auto leading-relaxed">
                  Academic standing is on track. Complete your upcoming diagnostic assessments to establish your longitudinal mastery profile.
                </p>
              </div>
            ) : (
              data.improvementAreas.map((item) => (
                <div key={item.id} className="group">
                  <div className="flex items-center justify-between text-xs mb-1.5">
                    <div className="flex items-center gap-2.5">
                      <div className="w-5 h-5 rounded-full bg-[#F7F7F4] border border-[#E2E2DE] text-[#454746] flex items-center justify-center font-bold text-[10px] group-hover:border-jit-red/40 transition-colors">
                        {item.id}
                      </div>
                      <span className="font-semibold text-[#1E1F20] group-hover:text-jit-red transition-colors">
                        {item.name}
                      </span>
                    </div>
                    <span className="font-bold text-[#1E1F20] text-xs">
                      {item.percentage}%
                    </span>
                  </div>

                  <div className="w-full bg-[#E5E5E2] h-2 rounded-full overflow-hidden ml-7.5 max-w-[calc(100%-30px)]">
                    <div
                      className="bg-jit-red h-full rounded-full transition-all duration-700 ease-out"
                      style={{ width: `${item.percentage}%` }}
                    />
                  </div>

                  <div className="ml-7.5 flex items-center justify-between text-[11px] text-[#737775] mt-1 max-w-[calc(100%-30px)]">
                    <span className="truncate max-w-[65%]">
                      {item.rootCause || 'Diagnostic weakness flagged from evaluation'}
                    </span>
                    <button
                      type="button"
                      onClick={() => onLaunchDrill && onLaunchDrill(item)}
                      className="text-jit-red font-bold hover:underline shrink-0 cursor-pointer"
                    >
                      Take Remedial Drill →
                    </button>
                  </div>
                </div>
              ))
            )}
          </div>
        )}

        {/* Tab 2: Recent Activity */}
        {activeTab === 'recent' && (
          <div className="mt-4 space-y-3">
            {(!data.recentActivity || data.recentActivity.length === 0) ? (
              <div className="py-8 px-4 text-center rounded-xl bg-[#F7F7F4] border border-dashed border-[#D2D2CC]">
                <p className="text-xs text-[#737775]">No recent activities logged yet.</p>
              </div>
            ) : (
              data.recentActivity.map((activity) => (
                <div key={activity.id} className="p-2.5 rounded-lg bg-[#F7F7F4] border border-[#EAEAE6] text-xs flex items-center justify-between">
                  <div className="flex items-start gap-2">
                    <Clock className="w-3.5 h-3.5 text-[#737775] mt-0.5 shrink-0" />
                    <div>
                      <p className="font-semibold text-[#1E1F20]">{activity.title}</p>
                      <p className="text-[10px] text-[#737775]">{activity.timestamp} • <span className="text-[#454746] font-medium">{activity.category}</span></p>
                    </div>
                  </div>
                  {activity.score && (
                    <span className="text-[10px] font-bold px-2 py-0.5 rounded-full bg-academic-green-light text-academic-green-dark border border-academic-green/20">
                      {activity.score}
                    </span>
                  )}
                </div>
              ))
            )}
          </div>
        )}

        {/* Tab 3: Recommendations */}
        {activeTab === 'recommendations' && (
          <div className="mt-4 space-y-2.5">
            {(!data.recommendations || data.recommendations.length === 0) ? (
              <div className="py-8 px-4 text-center rounded-xl bg-[#F7F7F4] border border-dashed border-[#D2D2CC]">
                <p className="text-xs text-[#737775]">No specialized recommendations available at this time.</p>
              </div>
            ) : (
              data.recommendations.map((rec) => (
                <div key={rec.id} className="p-2.5 rounded-lg bg-[#F7F7F4] border border-[#EAEAE6] text-xs">
                  <div className="flex items-center gap-1.5 text-jit-red font-semibold mb-0.5">
                    <Lightbulb className="w-3.5 h-3.5" />
                    <span>{rec.title}</span>
                  </div>
                  <p className="text-[11px] text-[#454746]">{rec.description}</p>
                  <div className="mt-1 flex items-center justify-between text-[10px] text-[#737775]">
                    <span className="bg-[#E5E5E2] px-1.5 py-0.5 rounded">{rec.type}</span>
                    <button 
                      type="button" 
                      onClick={() => onLaunchDrill && onLaunchDrill({ name: rec.title, percentage: 40 })} 
                      className="text-jit-red font-medium hover:underline cursor-pointer"
                    >
                      Launch drill
                    </button>
                  </div>
                </div>
              ))
            )}
          </div>
        )}
      </div>

      {/* Footer Link */}
      <div className="pt-4 mt-2 flex justify-end border-t border-[#F0F0EC]">
        <button
          onClick={onOpenAnalysisModal}
          className="inline-flex items-center gap-1 text-xs font-semibold text-jit-red hover:text-jit-red-hover transition-colors group cursor-pointer focus:outline-none"
        >
          <span>View detailed analysis</span>
          <ArrowRight className="w-3.5 h-3.5 group-hover:translate-x-0.5 transition-transform" />
        </button>
      </div>
    </div>
  );
};
