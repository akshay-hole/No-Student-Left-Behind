import React, { useState, useEffect } from 'react';
import { 
  X, 
  Sparkles, 
  HelpCircle, 
  Award, 
  ArrowRight, 
  RotateCw,
  BookOpen,
  CheckCircle2,
  AlertTriangle,
  Lightbulb,
  Code
} from 'lucide-react';
import apiClient from '../../services/apiClient';
import { AI_ADVISORY_NOTE, isAiFallback } from '../../services/aiLabels';

/** A question as issued by the server — answers are never sent before submission. */
interface QuestionItem {
  id: number;
  question: string;
  options: string[];
  difficulty?: string;
}

interface StartAttemptResponse {
  attemptId: number;
  preScore: number;
  thresholdPercentage: number;
  questions: QuestionItem[];
}

interface SubmitAttemptResponse {
  scorePercentage: number;
  preScore: number;
  deltaImprovement: number;
  thresholdPercentage: number;
  mastered: boolean;
  pointsEarned: number;
  newTotalPoints: number;
  feedback: { questionId: number; correct: boolean; correctIndex: number; selectedIndex: number | null; explanation?: string }[];
}

const getErrorMessage = (err: unknown, fallback: string): string => {
  const data = (err as { response?: { data?: { message?: string } } })?.response?.data;
  return data?.message || fallback;
};

interface StudyGuide {
  topicName: string;
  subjectName: string;
  estimatedMinutes: number;
  intuition: string;
  keyConcepts: string[];
  codeOrVisualExample: string | null;
  commonPitfalls: string[];
  summary: string;
  aiModelUsed: string;
}

interface RemedialQuizModalProps {
  isOpen: boolean;
  onClose: () => void;
  /** The student's weak-topic record id (topic-level re-assessment). */
  weakTopicId?: number;
  /** Subject id for a subject-level remedial re-assessment (used when weakTopicId is absent). */
  subjectId?: number;
  topicTitle: string;
  subjectName: string;
  onMasteryResolved: (newScore: number, pointsAwarded: number) => void;
}

export const RemedialQuizModal: React.FC<RemedialQuizModalProps> = ({
  isOpen,
  onClose,
  weakTopicId,
  subjectId,
  topicTitle,
  subjectName,
  onMasteryResolved
}) => {
  const [activeTab, setActiveTab] = useState<'quiz' | 'guide'>('quiz');
  const [questions, setQuestions] = useState<QuestionItem[]>([]);
  const [attemptId, setAttemptId] = useState<number | null>(null);
  const [preScore, setPreScore] = useState<number | null>(null);
  const [threshold, setThreshold] = useState<number>(70);
  const [loadError, setLoadError] = useState<string | null>(null);
  const [submitError, setSubmitError] = useState<string | null>(null);
  const [selectedAnswers, setSelectedAnswers] = useState<Record<number, number>>({});
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [isLoadingQuestions, setIsLoadingQuestions] = useState(false);
  const [studyGuide, setStudyGuide] = useState<StudyGuide | null>(null);
  const [isLoadingGuide, setIsLoadingGuide] = useState(false);
  const [guideError, setGuideError] = useState<string | null>(null);

  const [submittedResult, setSubmittedResult] = useState<{
    scorePercent: number;
    preScore: number;
    pointsEarned: number;
    passed: boolean;
    explanationList: { qIndex: number; correct: boolean; explanation: string }[];
  } | null>(null);

  useEffect(() => {
    if (!isOpen) {
      setSelectedAnswers({});
      setSubmittedResult(null);
      setActiveTab('quiz');
      setStudyGuide(null);
      setGuideError(null);
      setQuestions([]);
      setAttemptId(null);
      setLoadError(null);
      setSubmitError(null);
      return;
    }

    let cancelled = false;
    const startAttempt = async () => {
      setIsLoadingQuestions(true);
      setLoadError(null);
      try {
        const params = new URLSearchParams();
        if (weakTopicId != null) params.set('weakTopicId', String(weakTopicId));
        else if (subjectId != null) params.set('subjectId', String(subjectId));
        else params.set('subjectName', subjectName);
        const res = await apiClient.post<StartAttemptResponse>(`/assessments/reassessments/start?${params.toString()}`);
        if (cancelled) return;
        setAttemptId(res.data.attemptId);
        setPreScore(res.data.preScore);
        setThreshold(res.data.thresholdPercentage);
        setQuestions(res.data.questions || []);
      } catch (err) {
        if (!cancelled) setLoadError(getErrorMessage(err, 'Could not start the re-assessment. Please try again.'));
      } finally {
        if (!cancelled) setIsLoadingQuestions(false);
      }
    };

    startAttempt();
    return () => { cancelled = true; };
  }, [isOpen, weakTopicId, subjectId, subjectName]);

  const fetchStudyGuide = async () => {
    if (studyGuide || isLoadingGuide) return;
    setIsLoadingGuide(true);
    setGuideError(null);
    try {
      const res = await apiClient.get<StudyGuide>(
        `/ai/study-guide?subjectName=${encodeURIComponent(subjectName)}&topicName=${encodeURIComponent(topicTitle)}`
      );
      if (res.data) {
        setStudyGuide(res.data);
      }
    } catch (err) {
      // Never invent a guide client-side: show the failure and let the student retry.
      setGuideError(getErrorMessage(err, 'The study guide could not be loaded. Please try again.'));
    } finally {
      setIsLoadingGuide(false);
    }
  };

  const handleTabChange = (tab: 'quiz' | 'guide') => {
    setActiveTab(tab);
    if (tab === 'guide') {
      fetchStudyGuide();
    }
  };

  if (!isOpen) return null;

  const handleSelectOption = (qId: number, optIdx: number) => {
    setSelectedAnswers(prev => ({ ...prev, [qId]: optIdx }));
  };

  const handleSubmit = async () => {
    if (questions.length === 0 || attemptId == null) return;
    setIsSubmitting(true);
    setSubmitError(null);

    try {
      // Scoring happens on the server; we only send the selected option indexes.
      const res = await apiClient.post<SubmitAttemptResponse>(
        `/assessments/reassessments/${attemptId}/submit`,
        selectedAnswers
      );
      const r = res.data;
      setSubmittedResult({
        scorePercent: r.scorePercentage,
        preScore: r.preScore,
        pointsEarned: r.pointsEarned,
        passed: r.mastered,
        explanationList: r.feedback.map((f, idx) => ({
          qIndex: idx + 1,
          correct: f.correct,
          explanation: f.explanation || ''
        }))
      });
      if (r.mastered) {
        onMasteryResolved(r.scorePercentage, r.pointsEarned);
      }
    } catch (err) {
      setSubmitError(getErrorMessage(err, 'Submission failed. Please try again.'));
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <div className="fixed inset-0 z-50 bg-black/50 backdrop-blur-xs flex items-center justify-center p-4 animate-in fade-in nslb-overlay">
      <div className="bg-white rounded-2xl max-w-2xl w-full max-h-[92vh] flex flex-col border border-[#E2E2DE] shadow-2xl overflow-hidden">
        {/* Header */}
        <div className="p-5 border-b border-[#E2E2DE] bg-[#FBFBFA] flex items-center justify-between">
          <div className="flex items-center gap-3">
            <div className="w-10 h-10 rounded-xl bg-jit-red/10 text-jit-red flex items-center justify-center font-bold">
              <Sparkles className="w-5 h-5 text-jit-red animate-pulse" />
            </div>
            <div>
              <div className="flex items-center gap-2">
                <span className="text-[11px] font-bold text-jit-red bg-jit-red-light px-2 py-0.5 rounded font-mono">
                  {subjectName}
                </span>
                <span className="text-[10px] font-semibold text-purple-700 bg-purple-50 border border-purple-200 px-2 py-0.5 rounded flex items-center gap-1">
                  <Sparkles className="w-3 h-3 text-purple-600" /> Powered by Gemini AI
                </span>
                {preScore != null && (
                  <span className="text-[11px] text-[#737775]">
                    Current Mastery: <strong className="text-jit-red">{preScore}%</strong>
                  </span>
                )}
              </div>
              <h2 className="text-base font-bold text-[#1E1F20] font-heading mt-0.5">
                AI Mastery Remediation: {topicTitle}
              </h2>
            </div>
          </div>

          <button
            aria-label="Close"
            onClick={onClose}
            className="p-1.5 rounded-lg text-[#737775] hover:text-[#1E1F20] hover:bg-[#EAEAE6] transition-colors cursor-pointer"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        {/* Tab Switcher */}
        {!submittedResult && (
          <div className="flex border-b border-[#E2E2DE] bg-[#F7F7F4] px-5 pt-2">
            <button
              type="button"
              onClick={() => handleTabChange('quiz')}
              className={`pb-2.5 px-4 text-xs font-semibold flex items-center gap-2 border-b-2 transition-all cursor-pointer ${
                activeTab === 'quiz'
                  ? 'border-jit-red text-jit-red font-bold'
                  : 'border-transparent text-[#737775] hover:text-[#1E1F20]'
              }`}
            >
              <Sparkles className="w-3.5 h-3.5" />
              <span>Adaptive Quiz ({questions.length} Questions)</span>
            </button>
            <button
              type="button"
              onClick={() => handleTabChange('guide')}
              className={`pb-2.5 px-4 text-xs font-semibold flex items-center gap-2 border-b-2 transition-all cursor-pointer ${
                activeTab === 'guide'
                  ? 'border-jit-red text-jit-red font-bold'
                  : 'border-transparent text-[#737775] hover:text-[#1E1F20]'
              }`}
            >
              <BookOpen className="w-3.5 h-3.5" />
              <span>5-Minute AI Study Guide</span>
              <span className="text-[9px] bg-jit-gold/20 text-jit-gold font-bold px-1.5 py-0.2 rounded">Fast</span>
            </button>
          </div>
        )}

        {/* Modal Body */}
        <div className="p-5 overflow-y-auto space-y-5 flex-1 text-xs">
          {!submittedResult ? (
            activeTab === 'quiz' ? (
              /* Quiz View */
              <>
                <div className="p-3.5 rounded-xl bg-[#FAF8F5] border border-[#E8DEC8] flex items-start gap-3">
                  <HelpCircle className="w-4 h-4 text-jit-gold shrink-0 mt-0.5" />
                  <div className="text-[11px] text-[#6B5838] leading-relaxed">
                    <strong>Mastery Target:</strong> Score <strong>≥ {threshold}%</strong> to clear this gap. Answers are evaluated on the server, and advisory points are awarded only for improvement over your previous best. Points never change official grades.
                  </div>
                </div>

                {submitError && (
                  <div className="p-3 rounded-xl bg-jit-red-light border border-jit-red/30 text-[11px] text-jit-red">
                    {submitError}
                  </div>
                )}

                {isLoadingQuestions ? (
                  <div className="py-12 text-center space-y-2">
                    <Sparkles className="w-8 h-8 text-jit-red animate-spin mx-auto" />
                    <p className="text-xs text-[#737775]">Preparing your re-assessment questions...</p>
                  </div>
                ) : loadError ? (
                  <div className="py-10 text-center space-y-2">
                    <AlertTriangle className="w-8 h-8 text-amber-600 mx-auto" />
                    <p className="text-xs text-[#454746]">{loadError}</p>
                  </div>
                ) : (
                  <div className="space-y-4">
                    {questions.map((q, idx) => (
                      <div key={q.id} className="p-4 rounded-xl bg-[#F7F7F4] border border-[#EAEAE6] space-y-3">
                        <div className="flex items-center justify-between text-[11px]">
                          <span className="font-bold text-[#1E1F20]">Question {idx + 1} of {questions.length}</span>
                          <span className="text-[10px] text-[#737775] bg-white px-2 py-0.5 rounded border border-[#E2E2DE]">
                            Conceptual Problem Solving
                          </span>
                        </div>

                        <p className="text-xs font-semibold text-[#1E1F20] leading-snug">
                          {q.question}
                        </p>

                        <div className="space-y-1.5 pt-1">
                          {q.options.map((opt, oIdx) => {
                            const isSelected = selectedAnswers[q.id] === oIdx;
                            return (
                              <button
                                key={oIdx}
                                type="button"
                                onClick={() => handleSelectOption(q.id, oIdx)}
                                className={`w-full text-left p-2.5 rounded-lg border transition-all text-xs cursor-pointer flex items-center justify-between ${
                                  isSelected
                                    ? 'bg-jit-red/10 border-jit-red text-jit-red font-semibold'
                                    : 'bg-white border-[#E2E2DE] text-[#454746] hover:border-[#C8C8C4]'
                                }`}
                              >
                                <span>{String.fromCharCode(65 + oIdx)}. {opt}</span>
                                {isSelected && (
                                  <span className="w-2 h-2 rounded-full bg-jit-red" />
                                )}
                              </button>
                            );
                          })}
                        </div>
                      </div>
                    ))}
                  </div>
                )}
              </>
            ) : (
              /* AI Study Guide View */
              <div className="space-y-4">
                {isLoadingGuide ? (
                  <div className="py-12 text-center space-y-2">
                    <Sparkles className="w-8 h-8 text-jit-red animate-spin mx-auto" />
                    <p className="text-xs text-[#737775]">Preparing your study guide...</p>
                  </div>
                ) : guideError ? (
                  <div className="py-8 text-center space-y-3">
                    <AlertTriangle className="w-8 h-8 text-amber-500 mx-auto" />
                    <p className="text-xs text-[#454746]">{guideError}</p>
                    <button
                      type="button"
                      onClick={fetchStudyGuide}
                      className="px-3 py-1.5 text-xs font-semibold rounded-lg bg-jit-red hover:bg-jit-red-hover text-white cursor-pointer"
                    >
                      Retry
                    </button>
                  </div>
                ) : studyGuide ? (
                  <div className="space-y-4 animate-in fade-in">
                    <div className={`px-3 py-2 rounded-lg border text-[11px] leading-snug ${isAiFallback(studyGuide.aiModelUsed)
                      ? 'bg-amber-50 border-amber-200 text-amber-900'
                      : 'bg-[#F7F7F4] border-[#E2E2DE] text-[#454746]'}`}>
                      <strong>Source:</strong> {studyGuide.aiModelUsed || 'Unknown'}
                      {isAiFallback(studyGuide.aiModelUsed)
                        ? ' — generic revision checklist, not a topic-specific explanation.'
                        : <> · {AI_ADVISORY_NOTE}</>}
                    </div>
                    {/* Intuition Card */}
                    <div className="p-4 rounded-xl bg-purple-50/70 border border-purple-200 space-y-2">
                      <div className="flex items-center gap-2 text-purple-900 font-bold text-xs">
                        <Lightbulb className="w-4 h-4 text-purple-600" />
                        <span>Core Intuition & Mental Model</span>
                      </div>
                      <p className="text-xs text-purple-950 leading-relaxed">
                        {studyGuide.intuition}
                      </p>
                    </div>

                    {/* Key Concepts */}
                    <div className="p-4 rounded-xl bg-white border border-[#E2E2DE] space-y-2.5">
                      <h4 className="text-xs font-bold text-[#1E1F20] flex items-center gap-2">
                        <CheckCircle2 className="w-4 h-4 text-academic-green" />
                        <span>Key Theoretical Concepts</span>
                      </h4>
                      <ul className="space-y-1.5 pl-1">
                        {studyGuide.keyConcepts.map((item, idx) => (
                          <li key={idx} className="text-xs text-[#454746] flex items-start gap-2">
                            <span className="w-1.5 h-1.5 rounded-full bg-academic-green mt-1.5 shrink-0" />
                            <span>{item}</span>
                          </li>
                        ))}
                      </ul>
                    </div>

                    {/* Code or Visual Example */}
                    {studyGuide.codeOrVisualExample && (
                      <div className="rounded-xl overflow-hidden border border-[#2D3039]">
                        <div className="bg-[#1E1F20] px-4 py-2 flex items-center justify-between text-[11px] text-[#A8ABB4]">
                          <span className="flex items-center gap-1.5 font-mono">
                            <Code className="w-3.5 h-3.5" /> Conceptual Implementation Pattern
                          </span>
                        </div>
                        <pre className="p-4 bg-[#141517] text-academic-green-light font-mono text-[11px] overflow-x-auto leading-relaxed">
                          {studyGuide.codeOrVisualExample}
                        </pre>
                      </div>
                    )}

                    {/* Common Pitfalls */}
                    {studyGuide.commonPitfalls && studyGuide.commonPitfalls.length > 0 && (
                      <div className="p-4 rounded-xl bg-amber-50 border border-amber-200 space-y-2">
                        <div className="flex items-center gap-2 text-amber-900 font-bold text-xs">
                          <AlertTriangle className="w-4 h-4 text-amber-600" />
                          <span>Common Pitfalls to Avoid in Exams</span>
                        </div>
                        <ul className="space-y-1 pl-1">
                          {studyGuide.commonPitfalls.map((pitfall, pIdx) => (
                            <li key={pIdx} className="text-xs text-amber-950 flex items-start gap-2">
                              <span className="w-1.5 h-1.5 rounded-full bg-amber-500 mt-1.5 shrink-0" />
                              <span>{pitfall}</span>
                            </li>
                          ))}
                        </ul>
                      </div>
                    )}

                    {/* Action to Quiz */}
                    <div className="pt-2 flex justify-end">
                      <button
                        type="button"
                        onClick={() => handleTabChange('quiz')}
                        className="px-4 py-2 bg-jit-red hover:bg-jit-red-hover text-white rounded-xl text-xs font-semibold flex items-center gap-2 cursor-pointer shadow-xs"
                      >
                        <span>I understand, start AI Practice Quiz</span>
                        <ArrowRight className="w-3.5 h-3.5" />
                      </button>
                    </div>
                  </div>
                ) : null}
              </div>
            )
          ) : (
            /* Results Screen */
            <div className="space-y-5 animate-in fade-in">
              <div className={`p-5 rounded-2xl border text-center space-y-2 ${
                submittedResult.passed
                  ? 'bg-academic-green-light border-academic-green/30'
                  : 'bg-amber-50 border-amber-200'
              }`}>
                <div className="w-12 h-12 mx-auto rounded-full bg-white flex items-center justify-center shadow-xs">
                  {submittedResult.passed ? (
                    <Award className="w-6 h-6 text-academic-green" />
                  ) : (
                    <RotateCw className="w-6 h-6 text-amber-600" />
                  )}
                </div>

                <h3 className="text-base font-bold text-[#1E1F20]">
                  {submittedResult.passed ? 'Prerequisite Gap Resolved!' : 'Partial Progress Achieved'}
                </h3>

                <p className="text-xs text-[#454746] max-w-md mx-auto">
                  {submittedResult.passed ? (
                    <span>
                      You achieved <strong className="text-academic-green-dark">{submittedResult.scorePercent}% mastery</strong> (previous best {submittedResult.preScore}%). Your weak-topic alert has been cleared
                      {submittedResult.pointsEarned > 0
                        ? <> and <strong>+{submittedResult.pointsEarned} Advisory Points</strong> have been credited to your ledger!</>
                        : '.'}
                    </span>
                  ) : (
                    <span>
                      You scored {submittedResult.scorePercent}% (previous best {submittedResult.preScore}%). A minimum of {threshold}% is required to clear this gap.
                      {submittedResult.pointsEarned > 0 && <> You earned <strong>+{submittedResult.pointsEarned}</strong> points for improving.</>} Review the explanations below and retry.
                    </span>
                  )}
                </p>
              </div>

              {/* Explanations */}
              <div className="space-y-3">
                <h4 className="text-xs font-bold text-[#1E1F20] uppercase tracking-wider">
                  Diagnostic Solutions & AI Explanations:
                </h4>
                {submittedResult.explanationList.map((exp, idx) => (
                  <div key={idx} className="p-3 rounded-xl bg-[#F7F7F4] border border-[#EAEAE6] space-y-1">
                    <div className="flex items-center justify-between text-[11px]">
                      <span className="font-bold text-[#1E1F20]">Question {exp.qIndex}</span>
                      <span className={`px-2 py-0.5 rounded text-[10px] font-bold ${
                        exp.correct ? 'bg-academic-green-light text-academic-green-dark' : 'bg-jit-red-light text-jit-red'
                      }`}>
                        {exp.correct ? 'Correct' : 'Needs Review'}
                      </span>
                    </div>
                    <p className="text-[11px] text-[#454746] leading-relaxed">
                      {exp.explanation}
                    </p>
                  </div>
                ))}
              </div>
            </div>
          )}
        </div>

        {/* Footer */}
        <div className="p-4 border-t border-[#E2E2DE] bg-[#FBFBFA] flex items-center justify-between">
          <span className="text-[11px] text-[#737775]">
            {!submittedResult 
              ? `${Object.keys(selectedAnswers).length} of ${questions.length} questions answered`
              : 'Permanent transcript updated'}
          </span>

          <div className="flex items-center gap-2">
            {!submittedResult ? (
              <>
                <button
                  type="button"
                  onClick={onClose}
                  className="px-3.5 py-2 text-xs font-semibold text-[#737775] hover:text-[#1E1F20] cursor-pointer"
                >
                  Cancel
                </button>
                {activeTab === 'quiz' && (
                  <button
                    type="button"
                    disabled={isSubmitting || attemptId == null || questions.length === 0 || Object.keys(selectedAnswers).length < questions.length}
                    onClick={handleSubmit}
                    className="px-5 py-2 text-xs font-semibold text-white bg-jit-red hover:bg-jit-red-hover disabled:bg-[#D1D1CD] rounded-xl transition-colors cursor-pointer flex items-center gap-1.5 shadow-xs"
                  >
                    {isSubmitting ? (
                      <span>Evaluating...</span>
                    ) : (
                      <>
                        <span>Submit Answers</span>
                        <ArrowRight className="w-3.5 h-3.5" />
                      </>
                    )}
                  </button>
                )}
              </>
            ) : (
              <button
                type="button"
                onClick={onClose}
                className="px-5 py-2 text-xs font-semibold text-white bg-[#1E1F20] hover:bg-black rounded-xl cursor-pointer"
              >
                Done & Return to Dashboard
              </button>
            )}
          </div>
        </div>
      </div>
    </div>
  );
};
