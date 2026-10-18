import React, { useState } from 'react';
import { RotateCw, Award, CheckCircle2, Play } from 'lucide-react';
import { RemedialQuizModal } from '../student/RemedialQuizModal';

export const ReassessmentView: React.FC = () => {
  const [retestTaken, setRetestTaken] = useState(false);
  const [isQuizModalOpen, setIsQuizModalOpen] = useState(false);
  const [pointsTotal, setPointsTotal] = useState(485);

  const handleMasteryResolved = (_newScore: number, pointsAwarded: number) => {
    setRetestTaken(true);
    setPointsTotal(prev => prev + pointsAwarded);
  };

  return (
    <div className="space-y-5 animate-in fade-in">
      <div className="bg-white border border-[#E2E2DE] rounded-xl p-5 shadow-2xs">
        <div className="flex items-center gap-3">
          <div className="w-10 h-10 rounded-lg bg-jit-red/10 text-jit-red flex items-center justify-center">
            <RotateCw className="w-5 h-5" />
          </div>
          <div>
            <h2 className="text-lg font-bold text-[#1E1F20] font-heading">
              Weak-Topic Re-Assessment & Points Update (Step 4 & 5)
            </h2>
            <p className="text-xs text-[#737775]">
              Verify genuine topic recovery after daily tasks. Re-testing unlocks advisory performance points.
            </p>
          </div>
        </div>
      </div>

      <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
        {/* Reassessment Card 1 */}
        <div className="bg-white border border-[#E2E2DE] rounded-xl p-5 shadow-2xs space-y-4">
          <div className="flex items-center justify-between pb-2 border-b border-[#E2E2DE]">
            <div>
              <span className="text-[10px] font-bold uppercase text-jit-red">Computer Networks</span>
              <h3 className="text-base font-bold text-[#1E1F20]">OSI Model & Transport Layer</h3>
            </div>
            <span className="text-[11px] font-semibold px-2 py-0.5 rounded bg-academic-amber-light text-academic-amber">
              Ready for Retest
            </span>
          </div>

          <div className="space-y-2 text-xs text-[#454746]">
            <div className="flex justify-between">
              <span>Initial Diagnostic Score:</span>
              <span className="font-bold text-jit-red">42% (Weak)</span>
            </div>
            <div className="flex justify-between">
              <span>Completed Practice Tasks:</span>
              <span className="font-bold text-academic-green-dark">3 / 3 Drills Logged</span>
            </div>
            <div className="flex justify-between">
              <span>Potential Advisory Points:</span>
              <span className="font-bold text-[#1E1F20]">+50 Points</span>
            </div>
          </div>

          <div className="pt-2 border-t border-[#F0F0EC] flex justify-end">
            {!retestTaken ? (
              <button
                onClick={() => setIsQuizModalOpen(true)}
                className="inline-flex items-center gap-1.5 px-4 py-2 text-xs font-semibold text-white bg-jit-red hover:bg-jit-red-hover rounded-lg transition-colors cursor-pointer"
              >
                <Play className="w-3.5 h-3.5" />
                <span>Take 5-Minute Re-test</span>
              </button>
            ) : (
              <div className="w-full p-3 rounded-lg bg-academic-green-light border border-academic-green/30 text-xs flex items-center justify-between">
                <span className="font-bold text-academic-green-dark flex items-center gap-1.5">
                  <CheckCircle2 className="w-4 h-4 text-academic-green" /> Re-test Passed: 78% (+36%)
                </span>
                <span className="font-bold text-academic-green-dark">+50 Advisory Points Added!</span>
              </div>
            )}
          </div>
        </div>

        {/* Advisory Points Summary Card */}
        <div className="bg-white border border-[#E2E2DE] rounded-xl p-5 shadow-2xs space-y-4">
          <div className="flex items-center gap-2.5 pb-2 border-b border-[#E2E2DE]">
            <Award className="w-5 h-5 text-academic-green" />
            <h3 className="text-base font-bold text-[#1E1F20]">Advisory Performance Points</h3>
          </div>

          <div className="text-center py-3 bg-[#F7F7F4] rounded-xl border border-[#EAEAE6]">
            <div className="text-3xl font-black text-[#1E1F20] font-heading">
              {pointsTotal} <span className="text-sm font-medium text-[#737775]">/ 600</span>
            </div>
            <p className="text-xs text-academic-green-dark font-semibold mt-1">
              Tier: Advanced Academic Progress
            </p>
          </div>

          <p className="text-[11px] text-[#737775] leading-relaxed">
            *Performance points represent continuous engagement and topic mastery. Faculty retain absolute authority over university examinations and final grade submission.
          </p>
        </div>
      </div>

      {isQuizModalOpen && (
        <RemedialQuizModal
          isOpen={isQuizModalOpen}
          onClose={() => setIsQuizModalOpen(false)}
          topicId={1}
          topicTitle="OSI Model & Transport Layer Flow Control"
          subjectName="Computer Networks"
          currentMasteryPercent={42}
          onMasteryResolved={handleMasteryResolved}
        />
      )}
    </div>
  );
};
