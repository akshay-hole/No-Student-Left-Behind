import React from 'react';
import { X, ExternalLink, GraduationCap, CheckCircle2 } from 'lucide-react';
import type { OptionBDashboardData } from '../../services/mockOptionBData';

interface OpportunityModalProps {
  opportunityId: string | null;
  onClose: () => void;
  opportunities: OptionBDashboardData['learningOpportunities'];
}

export const OpportunityModal: React.FC<OpportunityModalProps> = ({
  opportunityId,
  onClose,
  opportunities
}) => {
  if (!opportunityId) return null;
  const opp = opportunities.find((o) => o.id === opportunityId);
  if (!opp) return null;

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/40 backdrop-blur-xs animate-in fade-in">
      <div className="bg-white rounded-2xl max-w-lg w-full border border-[#E2E2DE] shadow-xl overflow-hidden flex flex-col">
        {/* Header */}
        <div className="p-4 sm:p-5 border-b border-[#E2E2DE] flex items-center justify-between bg-[#F7F7F4]">
          <div className="flex items-center gap-2.5">
            <div className="w-8 h-8 rounded-lg bg-academic-green/20 text-academic-green-dark flex items-center justify-center">
              <GraduationCap className="w-4 h-4" />
            </div>
            <div>
              <span className="text-[10px] font-bold uppercase tracking-wider text-[#737775]">
                {opp.provider} Certified Learning
              </span>
              <h3 className="text-base font-bold text-[#1E1F20] font-heading">
                {opp.title}
              </h3>
            </div>
          </div>
          <button
            onClick={onClose}
            className="p-1.5 rounded-lg hover:bg-[#E5E5E2] text-[#737775] hover:text-[#1E1F20] transition-colors"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        {/* Content */}
        <div className="p-5 space-y-4 text-xs text-[#454746]">
          <div className="p-3 bg-[#F7F7F4] rounded-xl border border-[#EAEAE6]">
            <p className="font-semibold text-[#1E1F20]">Format & Duration</p>
            <p className="text-[11px] text-[#737775] mt-0.5">{opp.details}</p>
          </div>

          <div>
            <h4 className="font-bold text-[#1E1F20] text-xs mb-1.5">Curriculum Alignment</h4>
            <p className="text-[11px] text-[#737775] leading-relaxed">
              This learning opportunity directly bridges the diagnostic gap identified in your current semester records. Completing this program or submitting course certificates qualifies for advisory performance points.
            </p>
          </div>

          <div className="space-y-1.5">
            <div className="flex items-center gap-2 text-[11px] text-[#454746]">
              <CheckCircle2 className="w-3.5 h-3.5 text-academic-green" />
              <span>Self-paced / Flexible schedule with verified completion certificate</span>
            </div>
            <div className="flex items-center gap-2 text-[11px] text-[#454746]">
              <CheckCircle2 className="w-3.5 h-3.5 text-academic-green" />
              <span>Recognized by university training & placement cell</span>
            </div>
          </div>
        </div>

        {/* Actions */}
        <div className="p-4 border-t border-[#E2E2DE] bg-[#F7F7F4] flex items-center justify-between">
          <button
            onClick={onClose}
            className="px-3 py-1.5 text-xs text-[#737775] hover:text-[#1E1F20]"
          >
            Cancel
          </button>
          <a
            href={opp.url || '#'}
            target="_blank"
            rel="noopener noreferrer"
            className="inline-flex items-center gap-1.5 px-4 py-1.5 text-xs font-semibold text-white bg-jit-red hover:bg-jit-red-hover rounded-lg transition-colors"
          >
            <span>Proceed to Course</span>
            <ExternalLink className="w-3.5 h-3.5" />
          </a>
        </div>
      </div>
    </div>
  );
};
