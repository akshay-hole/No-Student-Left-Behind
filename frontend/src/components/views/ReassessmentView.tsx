import React, { useCallback, useEffect, useState } from 'react';
import { RotateCw, Award, CheckCircle2, Play, AlertTriangle, History } from 'lucide-react';
import { RemedialQuizModal } from '../student/RemedialQuizModal';
import apiClient from '../../services/apiClient';

interface WeakTopicItem {
  weakTopicId: number;
  topicName: string | null;
  subjectId: number | null;
  subjectName: string | null;
  masteryScore: number | null;
  severity: string | null;
  rootCause: string | null;
}

interface AttemptItem {
  attemptId: number;
  attemptType: 'REASSESSMENT' | 'DIAGNOSTIC_QUIZ';
  label: string;
  preScore: number | null;
  scorePercentage: number | null;
  pointsAwarded: number | null;
  submittedAt: string | null;
}

interface ReassessmentOverview {
  totalAdvisoryPoints: number;
  thresholdPercentage: number;
  reassessmentPassPoints: number;
  weakTopics: WeakTopicItem[];
  recentAttempts: AttemptItem[];
}

export const ReassessmentView: React.FC = () => {
  const [overview, setOverview] = useState<ReassessmentOverview | null>(null);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [activeTopic, setActiveTopic] = useState<WeakTopicItem | null>(null);
  const [toast, setToast] = useState<string | null>(null);

  const loadOverview = useCallback(async () => {
    setError(null);
    try {
      const res = await apiClient.get<ReassessmentOverview>('/assessments/reassessments/overview');
      setOverview(res.data);
    } catch (err) {
      console.warn('Failed to load re-assessment overview:', err);
      setError('Could not load your re-assessment data. Please try again.');
    } finally {
      setIsLoading(false);
    }
  }, []);

  useEffect(() => {
    loadOverview();
  }, [loadOverview]);

  const handleMasteryResolved = (newScore: number, pointsAwarded: number) => {
    setToast(`Re-test passed at ${newScore}%${pointsAwarded > 0 ? ` (+${pointsAwarded} advisory points)` : ''}.`);
  };

  const closeModal = () => {
    setActiveTopic(null);
    // Server is the source of truth for mastery and points — refresh after every attempt.
    loadOverview();
  };

  const threshold = overview?.thresholdPercentage ?? 70;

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
              Re-test your weak topics. Answers are scored on the server, and points are awarded only for genuine improvement.
            </p>
          </div>
        </div>
      </div>

      {toast && (
        <div className="p-3 rounded-lg bg-academic-green-light border border-academic-green/30 text-xs font-semibold text-academic-green-dark flex items-center gap-2">
          <CheckCircle2 className="w-4 h-4 text-academic-green" /> {toast}
        </div>
      )}

      {error && (
        <div className="p-3 rounded-lg bg-jit-red-light border border-jit-red/30 text-xs text-jit-red flex items-center gap-2">
          <AlertTriangle className="w-4 h-4" /> {error}
        </div>
      )}

      <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
        {/* Weak topics ready for re-test */}
        <div className="md:col-span-2 bg-white border border-[#E2E2DE] rounded-xl p-5 shadow-2xs space-y-3">
          <h3 className="text-base font-bold text-[#1E1F20] pb-2 border-b border-[#E2E2DE]">
            Unresolved Weak Topics
          </h3>

          {isLoading ? (
            <p className="text-xs text-[#737775] py-6 text-center">Loading your weak topics...</p>
          ) : !overview || overview.weakTopics.length === 0 ? (
            <div className="py-8 text-center space-y-1">
              <CheckCircle2 className="w-8 h-8 text-academic-green mx-auto" />
              <p className="text-xs font-semibold text-[#1E1F20]">No unresolved weak topics.</p>
              <p className="text-[11px] text-[#737775]">New gaps appear here after diagnostics or exam marks below {threshold}%.</p>
            </div>
          ) : (
            <div className="space-y-2.5">
              {overview.weakTopics.map((wt) => (
                <div
                  key={wt.weakTopicId}
                  className="p-3.5 rounded-lg border border-[#EAEAE6] bg-[#FBFBFA] flex flex-col sm:flex-row sm:items-center justify-between gap-3"
                >
                  <div className="min-w-0">
                    <span className="text-[10px] font-bold uppercase text-jit-red">{wt.subjectName || 'Subject'}</span>
                    <h4 className="text-sm font-bold text-[#1E1F20] truncate">{wt.topicName || 'Subject-level gap'}</h4>
                    <p className="text-[11px] text-[#737775]">
                      Current mastery:{' '}
                      <strong className="text-jit-red">{wt.masteryScore != null ? `${wt.masteryScore}%` : 'Not yet measured'}</strong>
                      {' '}· Target ≥ {threshold}%
                    </p>
                  </div>
                  <button
                    onClick={() => setActiveTopic(wt)}
                    className="inline-flex items-center justify-center gap-1.5 px-4 py-2 text-xs font-semibold text-white bg-jit-red hover:bg-jit-red-hover rounded-lg transition-colors cursor-pointer shrink-0"
                  >
                    <Play className="w-3.5 h-3.5" />
                    <span>Take Re-test</span>
                  </button>
                </div>
              ))}
            </div>
          )}
        </div>

        {/* Advisory Points Summary */}
        <div className="bg-white border border-[#E2E2DE] rounded-xl p-5 shadow-2xs space-y-4">
          <div className="flex items-center gap-2.5 pb-2 border-b border-[#E2E2DE]">
            <Award className="w-5 h-5 text-academic-green" />
            <h3 className="text-base font-bold text-[#1E1F20]">Advisory Points</h3>
          </div>

          <div className="text-center py-3 bg-[#F7F7F4] rounded-xl border border-[#EAEAE6]">
            <div className="text-3xl font-black text-[#1E1F20] font-heading">
              {overview ? overview.totalAdvisoryPoints : '—'}
            </div>
            <p className="text-xs text-[#737775] mt-1">
              Passing a re-test earns +{overview?.reassessmentPassPoints ?? 50} points
            </p>
          </div>

          <p className="text-[11px] text-[#737775] leading-relaxed">
            *Performance points represent continuous engagement and topic mastery. Faculty retain absolute authority over university examinations and final grade submission.
          </p>
        </div>
      </div>

      {/* Recent attempts */}
      {overview && overview.recentAttempts.length > 0 && (
        <div className="bg-white border border-[#E2E2DE] rounded-xl p-5 shadow-2xs space-y-3">
          <h3 className="text-base font-bold text-[#1E1F20] flex items-center gap-2">
            <History className="w-4 h-4 text-[#737775]" /> Recent Attempts
          </h3>
          <div className="overflow-x-auto">
            <table className="w-full text-xs">
              <thead>
                <tr className="text-left text-[11px] text-[#737775] border-b border-[#E2E2DE]">
                  <th className="py-2 pr-3 font-semibold">Assessment</th>
                  <th className="py-2 pr-3 font-semibold">Type</th>
                  <th className="py-2 pr-3 font-semibold text-right">Before</th>
                  <th className="py-2 pr-3 font-semibold text-right">Score</th>
                  <th className="py-2 pr-3 font-semibold text-right">Points</th>
                  <th className="py-2 font-semibold">Date</th>
                </tr>
              </thead>
              <tbody>
                {overview.recentAttempts.map((a) => (
                  <tr key={a.attemptId} className="border-b border-[#F0F0EC] text-[#454746]">
                    <td className="py-2 pr-3 font-semibold text-[#1E1F20]">{a.label}</td>
                    <td className="py-2 pr-3">{a.attemptType === 'REASSESSMENT' ? 'Re-test' : 'Diagnostic'}</td>
                    <td className="py-2 pr-3 text-right">{a.preScore != null ? `${a.preScore}%` : '—'}</td>
                    <td className="py-2 pr-3 text-right font-bold">{a.scorePercentage != null ? `${a.scorePercentage}%` : '—'}</td>
                    <td className="py-2 pr-3 text-right">{a.pointsAwarded ? `+${a.pointsAwarded}` : '0'}</td>
                    <td className="py-2">{a.submittedAt ? new Date(a.submittedAt).toLocaleDateString() : '—'}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {activeTopic && (
        <RemedialQuizModal
          isOpen={activeTopic !== null}
          onClose={closeModal}
          weakTopicId={activeTopic.weakTopicId}
          topicTitle={activeTopic.topicName || activeTopic.subjectName || 'Weak topic'}
          subjectName={activeTopic.subjectName || ''}
          onMasteryResolved={handleMasteryResolved}
        />
      )}
    </div>
  );
};
