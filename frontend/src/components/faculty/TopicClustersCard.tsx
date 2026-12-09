import React from 'react';
import { Layers, Calendar } from 'lucide-react';
import type { TopicCluster } from '../../services/mockFacultyData';

interface TopicClustersCardProps {
  clusters: TopicCluster[];
  onScheduleRemedial: (cluster: TopicCluster) => void;
}

export const TopicClustersCard: React.FC<TopicClustersCardProps> = ({
  clusters,
  onScheduleRemedial
}) => {
  return (
    <div className="bg-white rounded-xl p-5 border border-[#E2E2DE] shadow-card flex flex-col justify-between h-full">
      <div>
        <div className="flex items-center justify-between pb-3 mb-3 border-b border-[#E2E2DE]">
          <div className="flex items-center gap-2">
            <span className="p-1.5 rounded-lg bg-[#E5E5E2]/80 text-[#454746]">
              <Layers className="w-4 h-4" />
            </span>
            <div>
              <h3 className="text-sm font-bold text-[#1E1F20] font-heading">
                Class-Wide Weak Topic Clusters
              </h3>
              <p className="text-[11px] text-[#737775]">
                Aggregated diagnostic gaps informing lecture remediation
              </p>
            </div>
          </div>
          <span className="text-[11px] bg-[#E5E5E2] text-[#454746] font-medium px-2 py-0.5 rounded-full">
            Cohort Analysis
          </span>
        </div>

        <div className="space-y-3.5">
          {clusters.length === 0 ? (
            <div className="py-8 text-center text-xs text-[#737775] bg-[#F7F7F4]/60 rounded-xl border border-[#E2E2DE]">
              No failing subject clusters detected yet.
            </div>
          ) : clusters.map((cluster) => (
            <div key={cluster.id} className="space-y-1.5">
              <div className="flex items-center justify-between text-xs">
                <div className="flex items-center gap-2">
                  <span className="font-semibold text-jit-red bg-jit-red-light px-1.5 py-0.5 rounded text-[10px]">
                    {cluster.subject}
                  </span>
                  <span className="font-medium text-[#1E1F20]">
                    {cluster.topic}
                  </span>
                </div>
                <div className="flex items-center gap-2">
                  <span className="text-xs font-bold text-jit-red">
                    {cluster.failingPercentage != null ? `${cluster.failingPercentage}% of class` : `${cluster.strugglingStudentsCount} student${cluster.strugglingStudentsCount === 1 ? '' : 's'}`}
                  </span>
                  <button
                    type="button"
                    onClick={() => onScheduleRemedial(cluster)}
                    className="text-[11px] text-[#737775] hover:text-jit-red flex items-center gap-1 hover:underline cursor-pointer"
                    title="Create a remedial assignment in the Remedial Tracker"
                  >
                    <Calendar className="w-3 h-3" />
                    <span>Assign remedial</span>
                  </button>
                </div>
              </div>

              {/* Progress Track */}
              <div className="w-full bg-[#E5E5E2] rounded-full h-2 overflow-hidden flex">
                <div
                  className="bg-jit-red h-full rounded-full transition-all duration-500"
                  style={{ width: `${cluster.failingPercentage ?? 0}%` }}
                />
              </div>

              <div className="flex items-center justify-between text-[11px] text-[#737775]">
                <span>
                  {cluster.totalStudentsCount != null
                    ? `${cluster.strugglingStudentsCount} of ${cluster.totalStudentsCount} enrolled students below the remediation threshold`
                    : `${cluster.strugglingStudentsCount} student${cluster.strugglingStudentsCount === 1 ? '' : 's'} below the remediation threshold`}
                  {cluster.averageMastery != null ? ` · avg mastery ${cluster.averageMastery}%` : ''}
                </span>
                {cluster.unit && <span className="font-medium text-[#454746]">{cluster.unit}</span>}
              </div>
            </div>
          ))}
        </div>
      </div>

      <div className="pt-3 mt-3 border-t border-[#E2E2DE] flex items-center justify-between text-[11px] text-[#737775]">
        <span>Unresolved weak topics shared by your students</span>
        <span className="text-academic-green-dark font-medium">Live</span>
      </div>
    </div>
  );
};
