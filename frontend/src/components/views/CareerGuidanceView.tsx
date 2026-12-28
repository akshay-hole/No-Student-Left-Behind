import React, { useState, useEffect } from 'react';
import { isAxiosError } from 'axios';
import { Compass, CheckCircle2, AlertCircle, Sparkles, ChevronRight, RotateCw, BookOpen, AlertTriangle, ArrowRight, Info } from 'lucide-react';
import { apiService } from '../../services/api';
import { useAuth } from '../../context/AuthContext';
import { navigateToTab } from '../../services/facultyInsights';
import type { CareerPathRecommendation } from '../../types/dashboard';
import { AI_ADVISORY_NOTE, isAiFallback } from '../../services/aiLabels';

// Module-level deduplication cache so multiple rapid renders or React StrictMode don't duplicate network calls
let inFlightCareerPromise: Promise<CareerPathRecommendation> | null = null;
let lastFetchedStudentId: number | undefined = undefined;

export const CareerGuidanceView: React.FC = () => {
  const { user } = useAuth();
  const profileId = user?.studentProfileId ? Number(user.studentProfileId) : undefined;
  return <StudentGuidance key={profileId} profileId={profileId} />;
};

function StudentGuidance({ profileId }: { profileId?: number }) {
  const [rec, setRec] = useState<CareerPathRecommendation | null>(null);
  const [isLoading, setIsLoading] = useState<boolean>(true);
  const [isRefreshing, setIsRefreshing] = useState<boolean>(false);
  const [error, setError] = useState<string | null>(null);

  const fetchGuidance = React.useCallback(async (showRefresh = false) => {
    if (showRefresh) {
      setIsRefreshing(true);
      setError(null);
      inFlightCareerPromise = null;
    }
    try {
      if (!showRefresh && inFlightCareerPromise && lastFetchedStudentId === profileId) {
        const cachedResult = await inFlightCareerPromise;
        setRec(cachedResult);
        return;
      }

      lastFetchedStudentId = profileId;
      const promise = apiService.getCareerRecommendation(profileId, showRefresh);
      inFlightCareerPromise = promise;

      const data = await promise;
      setRec(data);
    } catch (err: unknown) {
      const status = isAxiosError(err) ? err.response?.status : undefined;
      setError(status === 403
        ? 'You can only view guidance for your own student profile.'
        : status === 401
          ? 'Please sign in again to view career guidance.'
          : status
            ? 'The server could not load your guidance (HTTP ' + status + '). Please try again later.'
            : 'Could not reach the guidance service. Check your connection and try again.');
    } finally {
      setIsLoading(false);
      setIsRefreshing(false);
      inFlightCareerPromise = null;
    }
  }, [profileId]);

  useEffect(() => {
    void fetchGuidance(false);
  }, [fetchGuidance]);

  return (
    <div className="space-y-5 animate-in fade-in">
      {/* Header Banner */}
      <div className="bg-white border border-[#E2E2DE] rounded-xl p-5 shadow-2xs">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
          <div className="flex items-center gap-3">
            <div className="w-10 h-10 rounded-lg bg-jit-red/10 text-jit-red flex items-center justify-center shrink-0">
              <Compass className="w-5 h-5" />
            </div>
            <div>
              <div className="flex items-center gap-2">
                <h2 className="text-lg font-bold text-[#1E1F20] font-heading">
                  AI Career Guidance & Skill-Gap Engine
                </h2>
                {rec?.aiModelUsed && <span className="px-2 py-0.5 rounded-full text-[10px] font-bold bg-purple-100 text-purple-700 border border-purple-200 flex items-center gap-1">
                  <Sparkles className="w-3 h-3 text-purple-600" />
                  {rec.aiModelUsed}
                </span>}
              </div>
              <p className="text-xs text-[#737775]">
                Explore career paths and skill gaps based on your recorded course results.
              </p>
            </div>
          </div>

          <button
            type="button"
            onClick={() => fetchGuidance(true)}
            disabled={isLoading || isRefreshing}
            className="px-3.5 py-2 text-xs font-semibold rounded-lg bg-jit-red hover:bg-jit-red-hover text-white flex items-center gap-1.5 transition-colors self-start sm:self-auto cursor-pointer shadow-xs disabled:opacity-50"
            title="Re-analyze your recorded marks with the AI model"
          >
            <RotateCw className={`w-3.5 h-3.5 ${isRefreshing ? 'animate-spin' : ''}`} />
            <span>{isRefreshing ? 'Checking results…' : rec?.insufficientData ? 'Check for results' : 'Re-analyze with AI'}</span>
          </button>
        </div>
      </div>

      {isLoading || (isRefreshing && !rec) ? (
        <div className="bg-white border border-[#E2E2DE] rounded-xl p-12 text-center space-y-3 shadow-2xs">
          <div className="w-12 h-12 mx-auto rounded-full bg-purple-50 flex items-center justify-center">
            <Sparkles className="w-6 h-6 text-purple-600 animate-spin" />
          </div>
          <h3 className="text-sm font-bold text-[#1E1F20]">Analyzing your marks & transcript...</h3>
          <p className="text-xs text-[#737775] max-w-md mx-auto">
            Checking your transcript for recorded course results.
          </p>
        </div>
      ) : error ? (
        <div className="bg-white border border-red-200 rounded-xl p-8 text-center space-y-3 shadow-2xs">
          <AlertTriangle className="w-10 h-10 text-red-500 mx-auto" />
          <h3 className="text-sm font-bold text-[#1E1F20]">Could not load career guidance</h3>
          <p className="text-xs text-[#737775] max-w-md mx-auto">{error}</p>
          <button
            type="button"
            onClick={() => fetchGuidance(true)}
            disabled={isRefreshing}
            className="px-4 py-2 bg-jit-red text-white text-xs font-semibold rounded-lg hover:bg-jit-red-hover transition-colors cursor-pointer"
          >
            Retry Analysis
          </button>
        </div>
      ) : rec?.insufficientData ? (
        <div role="status" className="rounded-xl border border-[#E2E2DE] bg-white p-8 text-center space-y-3">
          <BookOpen className="w-8 h-8 text-jit-red mx-auto" />
          <h3 className="font-semibold text-[#1E1F20]">Waiting for your first course result</h3>
          <p className="mx-auto max-w-md text-sm text-[#656965]">{rec.rationale}</p>
          <button type="button" className="inline-flex items-center gap-1 text-sm font-semibold text-jit-red hover:underline"
            onClick={() => navigateToTab('academic-history', '/student/academic-history')}>
            View transcript <ArrowRight size={15} />
          </button>
        </div>
      ) : rec ? (
        /* Recommendation content (AI, or rule-based when AI is unavailable) */
        <div className="bg-white border border-[#E2E2DE] rounded-xl p-6 shadow-2xs space-y-5">
          <div className="flex flex-col md:flex-row md:items-center justify-between gap-4 pb-4 border-b border-[#E2E2DE]">
            <div>
              <span className="text-[10px] font-bold uppercase tracking-wider text-jit-red flex items-center gap-1.5">
                <Sparkles className="w-3.5 h-3.5" /> {rec.matchPercentage != null
                  ? `Primary Longitudinal Match (${rec.matchPercentage}% Compatibility)`
                  : 'Marks-based summary (AI match score unavailable)'}
              </span>
              <h3 className="text-xl font-bold text-[#1E1F20] font-heading mt-0.5">
                {rec.roleTitle}
              </h3>
            </div>
            <div className="flex items-center gap-2 self-start md:self-auto">
              {isAiFallback(rec.aiModelUsed) ? (
                <span className="px-3 py-1 rounded-full text-xs font-bold bg-amber-50 text-amber-800 border border-amber-200 flex items-center gap-1.5">
                  <AlertTriangle className="w-3.5 h-3.5" />
                  AI unavailable · marks-based summary
                </span>
              ) : (
                <span className="px-3 py-1 rounded-full text-xs font-bold bg-purple-50 text-purple-800 border border-purple-200 flex items-center gap-1.5">
                  <Sparkles className="w-3.5 h-3.5" />
                  AI advisory
                </span>
              )}
            </div>
          </div>

          {/* Rationale based on student marks */}
          <div className="p-4 rounded-xl bg-purple-50/70 border border-purple-200 space-y-1.5">
            <span className="text-[11px] font-bold text-purple-900 uppercase tracking-wider flex items-center gap-1.5">
              <BookOpen className="w-3.5 h-3.5 text-purple-600" /> Evidence-Based Academic Rationale (Grounded in Your Subject Marks)
            </span>
            <p className="text-xs text-purple-950 leading-relaxed font-sans">
              {rec.rationale}
            </p>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-2 gap-4 pt-1">
            {/* Strengths */}
            <div className="p-4 rounded-xl bg-[#F7F7F4] border border-[#EAEAE6] space-y-2.5">
              <h4 className="text-xs font-bold text-[#1E1F20] flex items-center gap-1.5 uppercase tracking-wider">
                <CheckCircle2 className="w-4 h-4 text-academic-green" /> Documented Longitudinal Strengths
              </h4>
              <div className="space-y-2">
                {rec.verifiedStrengths && rec.verifiedStrengths.map((str, i) => (
                  <div key={i} className="text-xs text-[#454746] flex items-start gap-2">
                    <span className="w-1.5 h-1.5 rounded-full bg-academic-green mt-1.5 shrink-0" />
                    <span className="leading-snug">{str}</span>
                  </div>
                ))}
              </div>
            </div>

            {/* Subject-Level Skill Gaps */}
            {(() => {
              const hasNoGaps = !rec.skillGaps || rec.skillGaps.length === 0 || rec.skillGaps.every(g => g.toLowerCase().includes('no subject-level') || g.toLowerCase().includes('no active'));
              if (hasNoGaps) {
                return (
                  <div className="p-4 rounded-xl bg-emerald-50/70 border border-emerald-200 space-y-2.5">
                    <h4 className="text-xs font-bold text-emerald-800 flex items-center gap-1.5 uppercase tracking-wider">
                      <CheckCircle2 className="w-4 h-4 text-emerald-600" /> Subject Mastery Status
                    </h4>
                    <div className="space-y-2">
                      <div className="text-xs text-emerald-900 flex items-start gap-2">
                        <span className="w-1.5 h-1.5 rounded-full bg-emerald-600 mt-1.5 shrink-0" />
                        <span className="leading-snug font-medium">
                          All assessed courses meet their published remediation thresholds.
                        </span>
                      </div>
                    </div>
                  </div>
                );
              }
              return (
                <div className="p-4 rounded-xl bg-[#FDF2F2] border border-[#F8D7DA] space-y-2.5">
                  <div className="flex items-center justify-between">
                    <h4 className="text-xs font-bold text-jit-red flex items-center gap-1.5 uppercase tracking-wider">
                      <AlertCircle className="w-4 h-4 text-jit-red" /> Current Subject Skill Gaps
                    </h4>
                    <button
                      type="button"
                      onClick={() => navigateToTab('exam-assessments', '/student/exam-assessments')}
                      className="group text-[11px] font-semibold text-jit-red hover:underline flex items-center gap-1 cursor-pointer"
                    >
                      Remedial Assignments <ArrowRight className="w-3 h-3 transition-transform group-hover:translate-x-0.5" />
                    </button>
                  </div>
                  <div className="space-y-2">
                    {rec.skillGaps.map((gap, i) => (
                      <div key={i} className="text-xs text-[#78350F] flex items-start gap-2 p-2 bg-white/70 rounded-lg border border-red-100">
                        <span className="w-1.5 h-1.5 rounded-full bg-jit-red mt-1.5 shrink-0" />
                        <span className="leading-snug font-medium">{gap}</span>
                      </div>
                    ))}
                  </div>
                </div>
              );
            })()}
          </div>

          {/* Electives */}
          <div className="pt-2">
            <h4 className="text-xs font-bold text-[#1E1F20] uppercase tracking-wider mb-2">
              Suggested Final Year (BE) Course Electives
            </h4>
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
              {(!rec.recommendedElectives || rec.recommendedElectives.length === 0) && (
                <p className="text-xs text-[#737775] sm:col-span-2">
                  No electives suggested yet{isAiFallback(rec.aiModelUsed) ? ' — they appear once the AI analysis succeeds.' : '.'}
                </p>
              )}
              {rec.recommendedElectives && rec.recommendedElectives.map((elec, i) => (
                <div key={i} className="p-3 bg-[#F7F7F4] border border-[#E2E2DE] rounded-xl flex items-center justify-between hover:border-jit-red/40 transition-colors">
                  <span className="text-xs font-semibold text-[#1E1F20]">{elec}</span>
                  <ChevronRight className="w-4 h-4 text-[#737775]" />
                </div>
              ))}
            </div>
          </div>

          <p className="pt-3 border-t border-[#E2E2DE] text-[11px] text-[#737775] flex items-start gap-1.5">
            <Info className="w-3.5 h-3.5 shrink-0 mt-px" />
            <span>{AI_ADVISORY_NOTE} Strengths and gaps are computed directly from your recorded marks.</span>
          </p>
        </div>
      ) : null}
    </div>
  );
};
