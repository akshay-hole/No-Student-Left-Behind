import React from 'react';
import { X, Network, AlertTriangle, CheckCircle } from 'lucide-react';
import type { OptionBDashboardData } from '../../services/mockOptionBData';

interface DetailedAnalysisModalProps {
  isOpen: boolean;
  onClose: () => void;
  data: OptionBDashboardData;
}

export const DetailedAnalysisModal: React.FC<DetailedAnalysisModalProps> = ({
  isOpen,
  onClose,
  data
}) => {
  if (!isOpen) return null;

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/40 backdrop-blur-xs animate-in fade-in nslb-overlay">
      <div className="bg-white rounded-2xl max-w-2xl w-full border border-[#E2E2DE] shadow-xl overflow-hidden flex flex-col max-h-[90vh]">
        {/* Modal Header */}
        <div className="p-4 sm:p-5 border-b border-[#E2E2DE] flex items-center justify-between bg-[#F7F7F4]">
          <div className="flex items-center gap-2.5">
            <div className="w-8 h-8 rounded-lg bg-jit-red/10 text-jit-red flex items-center justify-center">
              <Network className="w-4 h-4" />
            </div>
            <div>
              <h3 className="text-base font-bold text-[#1E1F20] font-heading">
                Longitudinal Root Cause & Weak-Topic Analysis
              </h3>
              <p className="text-xs text-[#737775]">
                Cross-semester learning gap synthesis across FE, SE, and TE
              </p>
            </div>
          </div>
          <button
            aria-label="Close"
            onClick={onClose}
            className="p-1.5 rounded-lg hover:bg-[#E5E5E2] text-[#737775] hover:text-[#1E1F20] transition-colors"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        {/* Modal Body */}
        <div className="p-5 overflow-y-auto space-y-5 text-xs text-[#454746]">
          {/* Key Insight Banner */}
          <div className="p-3.5 rounded-xl bg-academic-amber-light/60 border border-[#FDE68A] flex items-start gap-3">
            <AlertTriangle className="w-4 h-4 text-academic-amber shrink-0 mt-0.5" />
            <div>
              <p className="font-bold text-[#92400E]">Hidden Pattern Detected</p>
              <p className="text-[11px] text-[#737775] mt-0.5 leading-relaxed">
                The weakness in <strong>Operating Systems (Virtual Memory & Scheduling)</strong> correlates with Second Year (SE) diagnostic gaps in <strong>C/C++ Pointers & Heap Management</strong>. This represents a persistent low-level conceptual gap that isolated semester grading failed to bridge.
              </p>
            </div>
          </div>

          {/* Breakdown of Current Improvement Areas */}
          <div>
            <h4 className="font-bold text-[#1E1F20] uppercase text-[11px] tracking-wider mb-2.5">
              Identified Syllabus Areas & Diagnostic Gaps
            </h4>
            <div className="space-y-2.5">
              {data.improvementAreas.map((item) => (
                <div key={item.id} className="p-3 rounded-xl bg-[#F7F7F4] border border-[#EAEAE6]">
                  <div className="flex items-center justify-between mb-1">
                    <span className="font-bold text-[#1E1F20] text-xs">{item.name}</span>
                    <span className="font-bold text-jit-red text-xs">{item.percentage}% Mastery</span>
                  </div>
                  <p className="text-[11px] text-[#737775] leading-relaxed">
                    Root Cause: {item.rootCause || 'Conceptual foundations in theoretical proofs.'}
                  </p>
                  <div className="mt-2 flex items-center gap-2">
                    <span className="px-2 py-0.5 rounded bg-white border border-[#E2E2DE] text-[10px] font-medium text-[#454746]">
                      Target: Re-assessment passing mark 75%
                    </span>
                    <span className="text-[10px] text-academic-green-dark font-medium flex items-center gap-1">
                      <CheckCircle className="w-3 h-3 text-academic-green" /> Micro-tasks active
                    </span>
                  </div>
                </div>
              ))}
            </div>
          </div>

          {/* 4-Year Academic Memory Principle */}
          <div className="p-3.5 rounded-xl bg-[#F7F7F4] border border-[#E2E2DE]">
            <h5 className="font-bold text-[#1E1F20] text-[11px] uppercase tracking-wider mb-1">
              Academic Memory Principle
            </h5>
            <p className="text-[11px] text-[#737775] leading-relaxed">
              In traditional workflows, semester transition purges learning diagnosis. No Student Left Behind maintains this continuous memory through Final Year (BE) to recommend specialized career tracks and high-impact industry electives.
            </p>
          </div>
        </div>

        {/* Modal Footer */}
        <div className="p-4 border-t border-[#E2E2DE] bg-[#F7F7F4] flex justify-end gap-2.5">
          <button
            onClick={onClose}
            className="px-4 py-1.5 text-xs font-semibold text-white bg-jit-red hover:bg-jit-red-hover rounded-lg transition-colors cursor-pointer"
          >
            Close Analysis
          </button>
        </div>
      </div>
    </div>
  );
};
