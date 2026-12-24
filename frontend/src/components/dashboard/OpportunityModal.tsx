import React from 'react';
import { X, ExternalLink, GraduationCap, Target, CalendarDays, Clock, Award } from 'lucide-react';
import type { OptionBDashboardData } from '../../services/mockOptionBData';
import { PROGRESS_STYLE, type ProgressStatus } from '../../services/opportunities';

interface OpportunityModalProps {
  opportunityId: string | null;
  onClose: () => void;
  opportunities: OptionBDashboardData['learningOpportunities'];
  /** Opens the Learning Hub, where the student can save, enroll and submit completion. */
  onOpenHub?: () => void;
}

/** Quick look at one opportunity. Shows only what is recorded; no generic claims. */
export const OpportunityModal: React.FC<OpportunityModalProps> = ({
  opportunityId,
  onClose,
  opportunities,
  onOpenHub,
}) => {
  if (!opportunityId) return null;
  const opp = opportunities.find((o) => o.id === opportunityId);
  if (!opp) return null;
  const status = opp.progressStatus ? PROGRESS_STYLE[opp.progressStatus as ProgressStatus] : null;

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/40 backdrop-blur-xs animate-in fade-in nslb-overlay">
      <div className="bg-white rounded-2xl max-w-lg w-full border border-[#E2E2DE] shadow-xl overflow-hidden flex flex-col">
        <div className="p-4 sm:p-5 border-b border-[#E2E2DE] flex items-center justify-between bg-[#F7F7F4]">
          <div className="flex items-center gap-2.5">
            <div className="w-8 h-8 rounded-lg bg-academic-green/20 text-academic-green-dark flex items-center justify-center">
              <GraduationCap className="w-4 h-4" />
            </div>
            <div>
              <span className="text-[10px] font-bold uppercase tracking-wider text-[#737775]">{opp.provider}</span>
              <h3 className="text-base font-bold text-[#1E1F20] font-heading">{opp.title}</h3>
            </div>
          </div>
          <button
            onClick={onClose}
            className="p-1.5 rounded-lg hover:bg-[#E5E5E2] text-[#737775] hover:text-[#1E1F20] transition-colors"
            aria-label="Close"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        <div className="p-5 space-y-4 text-xs text-[#454746]">
          {status && (
            <span className={`inline-block text-[10px] font-semibold px-2 py-0.5 rounded-full border ${status.className}`}>{status.label}</span>
          )}

          {opp.reasons && opp.reasons.length > 0 && (
            <div>
              <h4 className="font-bold text-[#1E1F20] text-xs mb-1.5">Why it was suggested</h4>
              <ul className="space-y-1">
                {opp.reasons.map((r) => (
                  <li key={r} className="flex items-start gap-1.5 text-[11px]">
                    <Target className="w-3.5 h-3.5 text-jit-red shrink-0 mt-px" />
                    <span>{r}</span>
                  </li>
                ))}
              </ul>
            </div>
          )}

          {opp.description && <p className="text-[11px] text-[#737775] leading-relaxed whitespace-pre-line">{opp.description}</p>}

          <div className="flex flex-wrap gap-x-4 gap-y-1 text-[11px] text-[#737775]">
            {opp.deadline && <span className="flex items-center gap-1"><CalendarDays className="w-3.5 h-3.5" /> {opp.deadline}</span>}
            {opp.estimatedHours != null && <span className="flex items-center gap-1"><Clock className="w-3.5 h-3.5" /> ~{opp.estimatedHours} h</span>}
            {opp.points != null && opp.points > 0 && (
              <span className="flex items-center gap-1"><Award className="w-3.5 h-3.5" /> {opp.points} advisory points once faculty verify your completion</span>
            )}
          </div>
        </div>

        <div className="p-4 border-t border-[#E2E2DE] bg-[#F7F7F4] flex items-center justify-between gap-2">
          <button onClick={onOpenHub ?? onClose} className="px-3 py-1.5 text-xs font-semibold text-[#454746] border border-[#E2E2DE] bg-white rounded-lg hover:bg-[#F0F0EC]">
            Track in Learning Hub
          </button>
          {opp.url && (
            <a
              href={opp.url}
              target="_blank"
              rel="noopener noreferrer"
              className="inline-flex items-center gap-1.5 px-4 py-1.5 text-xs font-semibold text-white bg-jit-red hover:bg-jit-red-hover rounded-lg transition-colors"
            >
              <span>Open</span>
              <ExternalLink className="w-3.5 h-3.5" />
            </a>
          )}
        </div>
      </div>
    </div>
  );
};
