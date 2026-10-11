import React from 'react';
import { History, ShieldCheck, CheckCircle2 } from 'lucide-react';

export const AcademicHistoryView: React.FC = () => {
  const years = [
    {
      year: 'First Year (FE)',
      period: '2023 - 2024',
      sgpa: '8.00',
      status: 'Completed',
      notes: 'Fundamental programming logic diagnosed. Basic algorithms verified.',
      events: ['Sem 1: 7.90 SGPA', 'Sem 2: 8.10 SGPA', 'Diagnostic Baseline Established']
    },
    {
      year: 'Second Year (SE)',
      period: '2024 - 2025',
      sgpa: '8.20',
      status: 'Completed',
      notes: 'Pointers & dynamic memory diagnostic gap flagged in Data Structures. 38 micro-tasks logged.',
      events: ['Sem 3: 8.05 SGPA (Flagged: Pointers)', 'Sem 4: 8.35 SGPA', 'ACM Pointer Workshop Attended']
    },
    {
      year: 'Third Year (TE)',
      period: '2025 - 2026',
      sgpa: '8.42',
      status: 'In Progress (Active Term)',
      notes: 'System linked SE Pointers gap with TE Virtual Memory Management. Persistent low-level gap addressed.',
      events: ['Sem 5: Active Term (68% Progress)', 'Advisory Points: 485 / 600', 'Normalization & Scheduling Micro-drills Active']
    },
    {
      year: 'Final Year (BE)',
      period: '2026 - 2027',
      sgpa: 'Upcoming',
      status: 'Scheduled',
      notes: 'Longitudinal record will formulate placement readiness score and specialized domain electives.',
      events: ['AI Systems Career Path Mapped', 'Skill-gap recommendations active']
    }
  ];

  return (
    <div className="space-y-5 animate-in fade-in">
      <div className="bg-white border border-[#E2E2DE] rounded-xl p-5 shadow-2xs">
        <div className="flex items-center gap-3">
          <div className="w-10 h-10 rounded-lg bg-jit-red/10 text-jit-red flex items-center justify-center">
            <History className="w-5 h-5" />
          </div>
          <div>
            <h2 className="text-lg font-bold text-[#1E1F20] font-heading">
              Four-Year Academic Memory (FE → SE → TE → BE)
            </h2>
            <p className="text-xs text-[#737775]">
              One continuous unbroken record. Diagnostic gaps and micro-task trends are never purged when semesters conclude.
            </p>
          </div>
        </div>
      </div>

      <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
        {years.map((y, idx) => (
          <div key={idx} className="bg-white border border-[#E2E2DE] rounded-xl p-5 shadow-2xs space-y-3 relative overflow-hidden">
            <div className="flex items-center justify-between pb-2 border-b border-[#E2E2DE]">
              <div>
                <span className="text-[10px] font-bold uppercase tracking-wider text-jit-red">
                  {y.period}
                </span>
                <h3 className="text-base font-bold text-[#1E1F20]">
                  {y.year}
                </h3>
              </div>
              <span className={`text-[11px] font-semibold px-2.5 py-1 rounded-full ${
                y.status === 'Completed'
                  ? 'bg-academic-green-light text-academic-green-dark border border-academic-green/20'
                  : y.status.includes('Active')
                  ? 'bg-jit-red/10 text-jit-red border border-jit-red/20'
                  : 'bg-[#E5E5E2] text-[#454746]'
              }`}>
                {y.status}
              </span>
            </div>

            <p className="text-xs text-[#454746] leading-relaxed">
              {y.notes}
            </p>

            <div className="pt-2 border-t border-[#F0F0EC] space-y-1.5">
              <span className="text-[11px] font-semibold text-[#1E1F20]">Milestones:</span>
              {y.events.map((ev, eIdx) => (
                <div key={eIdx} className="text-xs text-[#737775] flex items-center gap-2">
                  <CheckCircle2 className="w-3.5 h-3.5 text-academic-green shrink-0" />
                  <span>{ev}</span>
                </div>
              ))}
            </div>
          </div>
        ))}
      </div>

      <div className="p-4 rounded-xl bg-[#F7F7F4] border border-[#E2E2DE] flex items-center gap-3">
        <ShieldCheck className="w-5 h-5 text-jit-red shrink-0" />
        <p className="text-xs text-[#454746] leading-relaxed">
          <strong>Non-Negotiable Principle:</strong> Official faculty-assigned grades remain sovereign and permanent. Advisory performance points run parallel to support learning without modifying university grading authorities.
        </p>
      </div>
    </div>
  );
};
