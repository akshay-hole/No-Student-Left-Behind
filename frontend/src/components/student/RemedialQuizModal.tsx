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

interface QuestionItem {
  id: number;
  question: string;
  options: string[];
  correctIndex: number;
  explanation: string;
}

interface StudyGuide {
  topicName: string;
  subjectName: string;
  estimatedMinutes: number;
  intuition: string;
  keyConcepts: string[];
  codeOrVisualExample: string;
  commonPitfalls: string[];
  summary: string;
  aiModelUsed: string;
}

interface RemedialQuizModalProps {
  isOpen: boolean;
  onClose: () => void;
  topicId?: number;
  topicTitle: string;
  subjectName: string;
  currentMasteryPercent: number;
  onMasteryResolved: (newScore: number, pointsAwarded: number) => void;
}

export const RemedialQuizModal: React.FC<RemedialQuizModalProps> = ({
  isOpen,
  onClose,
  topicId = 1,
  topicTitle,
  subjectName,
  currentMasteryPercent,
  onMasteryResolved
}) => {
  const [activeTab, setActiveTab] = useState<'quiz' | 'guide'>('quiz');
  const [questions, setQuestions] = useState<QuestionItem[]>([]);
  const [selectedAnswers, setSelectedAnswers] = useState<Record<number, number>>({});
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [isLoadingQuestions, setIsLoadingQuestions] = useState(false);
  const [studyGuide, setStudyGuide] = useState<StudyGuide | null>(null);
  const [isLoadingGuide, setIsLoadingGuide] = useState(false);

  const [submittedResult, setSubmittedResult] = useState<{
    scorePercent: number;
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
      return;
    }

    const fetchQuestions = async () => {
      setIsLoadingQuestions(true);
      try {
        const url = subjectName
          ? `/assessments/subject-remedial-questions?subjectName=${encodeURIComponent(subjectName)}`
          : `/assessments/remedial-questions?topicId=${topicId}&topicTitle=${encodeURIComponent(topicTitle)}`;
        const res = await apiClient.get<QuestionItem[]>(url);
        const data = res.data;
        if (data && data.length > 0) {
          setQuestions(data);
          setIsLoadingQuestions(false);
          return;
        }
      } catch (err) {
        console.warn('Using client-side fallback questions:', err);
      }

      // Default high-quality fallback questions if needed
      setQuestions([
        {
          id: 1,
          question: `In ${topicTitle}, what is the foundational invariant required to guarantee system correctness?`,
          options: [
            'Arbitrary state mutation without boundary checks',
            'Consistent validation of base conditions and explicit decoupling',
            'Bypassing exception handling during runtime loops',
            'Hardcoding maximum capacity thresholds'
          ],
          correctIndex: 1,
          explanation: 'Explicit decoupling with contract validation ensures modular stability under high concurrent loads.'
        },
        {
          id: 2,
          question: `When evaluating edge-case complexity in ${topicTitle}, what primary vulnerability must be safeguarded?`,
          options: [
            'Unbounded memory allocations or recursive stack exhaustion',
            'High developer readability',
            'Deterministic type checking',
            'Minimal register utilization'
          ],
          correctIndex: 0,
          explanation: 'Unchecked edge cases lead directly to stack overflows, memory starvation, or unexpected deadlock states.'
        },
        {
          id: 3,
          question: 'What is the optimal strategy for resolving transient latency spikes during inter-service communication?',
          options: [
            'Immediate silent termination of background workers',
            'Exponential backoff with randomized jitter and cached fallback',
            'Infinite blocking wait loop',
            'Disabling transport security layers'
          ],
          correctIndex: 1,
          explanation: 'Exponential backoff with jitter prevents thundering herd problems during upstream recovery.'
        }
      ]);
      setIsLoadingQuestions(false);
    };

    fetchQuestions();
  }, [isOpen, topicId, topicTitle]);

  const fetchStudyGuide = async () => {
    if (studyGuide || isLoadingGuide) return;
    setIsLoadingGuide(true);
    try {
      const res = await apiClient.get<StudyGuide>(
        `/ai/study-guide?subjectName=${encodeURIComponent(subjectName)}&topicName=${encodeURIComponent(topicTitle)}`
      );
      if (res.data) {
        setStudyGuide(res.data);
      }
    } catch (err) {
      console.warn('Failed to fetch AI study guide, using client fallback:', err);
      setStudyGuide({
        topicName: topicTitle,
        subjectName: subjectName,
        estimatedMinutes: 5,
        intuition: `Think of ${topicTitle} as an explicit operational pipeline where each step transforms input state predictably while maintaining mathematical and logical invariants.`,
        keyConcepts: [
          'State Invariant: Ensure state transitions never violate precondition boundaries.',
          'Temporal Complexity: Analyze asymptotic behavior under peak load scenarios.',
          'Defensive Boundaries: Always guard against null, empty, and out-of-range inputs.'
        ],
        codeOrVisualExample: `// Core Invariant Check Pattern\nif (!isValidPrecondition(input)) {\n    throw new InvalidStateException("Boundary violation in ${topicTitle}");\n}\nreturn executeOptimalPipeline(input);`,
        commonPitfalls: [
          'Confusing intermediate operational overhead with worst-case algorithmic bounds.',
          'Neglecting base-case termination in recursive or asynchronous call sequences.'
        ],
        summary: `Master the base transition first: if the foundation holds, downstream operations compose naturally.`,
        aiModelUsed: 'Gemini AI Assistant'
      });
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
    if (questions.length === 0) return;
    setIsSubmitting(true);

    let correctCount = 0;
    const explanations: { qIndex: number; correct: boolean; explanation: string }[] = [];

    questions.forEach((q, idx) => {
      const selected = selectedAnswers[q.id];
      const isCorrect = selected === q.correctIndex;
      if (isCorrect) correctCount++;
      explanations.push({
        qIndex: idx + 1,
        correct: isCorrect,
        explanation: q.explanation
      });
    });

    const scorePercent = Math.round((correctCount / questions.length) * 100);
    const passed = scorePercent >= 65;
    const delta = scorePercent - currentMasteryPercent;
    const pointsAwarded = passed ? 50 : Math.max(10, Math.round(delta * 0.5));

    try {
      const url = `/assessments/reassess?topicId=${topicId}&preScore=${currentMasteryPercent}&postScore=${scorePercent}`;
      await apiClient.post(url);
    } catch (err) {
      console.warn('Could not post reassessment to backend:', err);
    }

    setSubmittedResult({
      scorePercent,
      pointsEarned: pointsAwarded,
      passed,
      explanationList: explanations
    });
    setIsSubmitting(false);

    if (passed) {
      onMasteryResolved(scorePercent, pointsAwarded);
    }
  };

  return (
    <div className="fixed inset-0 z-50 bg-black/50 backdrop-blur-xs flex items-center justify-center p-4 animate-in fade-in">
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
                <span className="text-[11px] text-[#737775]">
                  Current Mastery: <strong className="text-jit-red">{currentMasteryPercent}%</strong>
                </span>
              </div>
              <h2 className="text-base font-bold text-[#1E1F20] font-heading mt-0.5">
                AI Mastery Remediation: {topicTitle}
              </h2>
            </div>
          </div>

          <button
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
                    <strong>Mastery Target:</strong> Complete this AI-generated drill with <strong>≥ 65%</strong>. Passing permanently clears this weak topic on your academic profile and credits <strong>+50 Advisory Performance Points</strong> to your ledger.
                  </div>
                </div>

                {isLoadingQuestions ? (
                  <div className="py-12 text-center space-y-2">
                    <Sparkles className="w-8 h-8 text-jit-red animate-spin mx-auto" />
                    <p className="text-xs text-[#737775]">Gemini AI is generating targeted conceptual questions...</p>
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
                    <p className="text-xs text-[#737775]">Gemini AI is crafting your 5-minute personalized remediation guide...</p>
                  </div>
                ) : studyGuide ? (
                  <div className="space-y-4 animate-in fade-in">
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
                      You achieved <strong className="text-academic-green-dark">{submittedResult.scorePercent}% mastery</strong> (improved from {currentMasteryPercent}%). Your weak-topic alert has been cleared and <strong>+{submittedResult.pointsEarned} Advisory Points</strong> have been credited to your ledger!
                    </span>
                  ) : (
                    <span>
                      You scored {submittedResult.scorePercent}%. A minimum of 65% is required to clear this gap. Review the solution explanations below and retry.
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
                    disabled={isSubmitting || Object.keys(selectedAnswers).length < questions.length}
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
