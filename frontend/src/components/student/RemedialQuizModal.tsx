import React, { useState, useEffect } from 'react';
import { 
  X, 
  Sparkles, 
  HelpCircle, 
  Award, 
  ArrowRight, 
  RotateCw
} from 'lucide-react';

interface QuestionItem {
  id: number;
  question: string;
  options: string[];
  correctIndex: number;
  explanation: string;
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
  const [questions, setQuestions] = useState<QuestionItem[]>([]);
  const [selectedAnswers, setSelectedAnswers] = useState<Record<number, number>>({});
  const [isSubmitting, setIsSubmitting] = useState(false);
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
      return;
    }

    const fetchQuestions = async () => {
      try {
        const token = localStorage.getItem('nslb_token') || localStorage.getItem('token');
        const res = await fetch(`/api/v1/assessments/remedial-questions?topicId=${topicId}&topicTitle=${encodeURIComponent(topicTitle)}`, {
          headers: token ? { Authorization: `Bearer ${token}` } : {}
        });
        if (res.ok) {
          const data: QuestionItem[] = await res.json();
          if (data && data.length > 0) {
            setQuestions(data);
            return;
          }
        }
      } catch (err) {
        console.warn('Using client-side fallback questions:', err);
      }

      // High-quality client fallback questions tailored to the topic
      const titleLower = topicTitle.toLowerCase();
      if (titleLower.includes('virtual memory') || titleLower.includes('paging')) {
        setQuestions([
          {
            id: 1,
            question: 'What is the primary condition that induces severe system thrashing in an operating system?',
            options: [
              'Excessive thread context switching latency',
              'The total working set size of processes exceeds available physical RAM frames',
              'A deadlock between high-priority background services',
              'Disk fragmentation on the root filesystem partition'
            ],
            correctIndex: 1,
            explanation: 'Thrashing occurs when the system cannot keep the working sets of active processes in physical memory, leading to continuous page faulting.'
          },
          {
            id: 2,
            question: 'Which page replacement algorithm is theoretically proven to NEVER suffer from Belady’s Anomaly?',
            options: [
              'FIFO (First-In, First-Out)',
              'Second-Chance Clock Algorithm',
              'LRU (Least Recently Used)',
              'Random Page Eviction'
            ],
            correctIndex: 2,
            explanation: 'Stack-based algorithms such as LRU guarantee that a set of page frames of size N is always a strict subset of size N+1.'
          },
          {
            id: 3,
            question: 'If a 32-bit virtual address architecture uses 4 KB pages (2^12 bytes), how many bits are used for the page offset?',
            options: ['8 bits', '10 bits', '12 bits', '20 bits'],
            correctIndex: 2,
            explanation: '4 KB = 4096 bytes = 2^12 bytes, so exactly 12 bits are required for addressing the page offset.'
          }
        ]);
      } else if (titleLower.includes('normalization') || titleLower.includes('bcnf') || titleLower.includes('dependency')) {
        setQuestions([
          {
            id: 1,
            question: 'Which relational normal form strictly eliminates transitive functional dependencies on candidate keys?',
            options: ['1NF (First Normal Form)', '2NF (Second Normal Form)', '3NF (Third Normal Form)', 'BCNF (Boyce-Codd Normal Form)'],
            correctIndex: 2,
            explanation: '3NF removes transitive dependencies (X -> Y and Y -> Z where Z is non-prime).'
          },
          {
            id: 2,
            question: 'Under Boyce-Codd Normal Form (BCNF), what property must the determinant X hold for every non-trivial FD X -> Y?',
            options: ['X must be a prime attribute', 'X must strictly be a superkey of the relation', 'X must be indexed with a B-tree', 'X must be a foreign key reference'],
            correctIndex: 1,
            explanation: 'In BCNF, the left-hand side determinant X must strictly be a superkey of the table.'
          },
          {
            id: 3,
            question: 'What is the main advantage of 3NF over BCNF during database schema decomposition?',
            options: ['3NF always preserves all functional dependencies without loss', '3NF uses smaller disk storage', '3NF has zero data redundancy', '3NF automatically generates foreign keys'],
            correctIndex: 0,
            explanation: '3NF guarantees dependency preservation along with lossless join, whereas BCNF may lose dependency preservation.'
          }
        ]);
      } else {
        setQuestions([
          {
            id: 1,
            question: 'What fundamental property is required for a problem to be solvable via Dynamic Programming?',
            options: ['Greedy choice property with O(1) space', 'Optimal substructure and overlapping subproblems', 'Non-overlapping divide and conquer recursion', 'Strictly monotonic input keys'],
            correctIndex: 1,
            explanation: 'Dynamic programming requires overlapping subproblems whose optimal solutions combine into the optimal overall solution.'
          },
          {
            id: 2,
            question: 'What is the worst-case search time complexity in a skewed Binary Search Tree?',
            options: ['O(1)', 'O(log n)', 'O(n)', 'O(n log n)'],
            correctIndex: 2,
            explanation: 'When a BST becomes unbalanced or degenerate, it effectively behaves like a linked list with O(n) search time.'
          },
          {
            id: 3,
            question: 'In an AVL tree, what sequence of rotations is required to resolve a Left-Right (LR) imbalance?',
            options: ['Single Left Rotation', 'Single Right Rotation', 'Left Rotation on child followed by Right Rotation on node', 'Double Right Rotation'],
            correctIndex: 2,
            explanation: 'An LR imbalance requires first a left rotation on the left child, followed by a right rotation on the parent node.'
          }
        ]);
      }
    };

    fetchQuestions();
  }, [isOpen, topicId, topicTitle]);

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
      const token = localStorage.getItem('nslb_token') || localStorage.getItem('token');
      const url = `/api/v1/assessments/reassess?topicId=${topicId}&preScore=${currentMasteryPercent}&postScore=${scorePercent}`;
      await fetch(url, {
        method: 'POST',
        headers: token ? { Authorization: `Bearer ${token}` } : {}
      });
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
      <div className="bg-white rounded-2xl max-w-2xl w-full max-h-[90vh] flex flex-col border border-[#E2E2DE] shadow-2xl overflow-hidden">
        {/* Header */}
        <div className="p-5 border-b border-[#E2E2DE] bg-[#FBFBFA] flex items-center justify-between">
          <div className="flex items-center gap-3">
            <div className="w-10 h-10 rounded-xl bg-jit-red/10 text-jit-red flex items-center justify-center font-bold">
              <Sparkles className="w-5 h-5 text-jit-red" />
            </div>
            <div>
              <div className="flex items-center gap-2">
                <span className="text-[11px] font-bold text-jit-red bg-jit-red-light px-2 py-0.5 rounded font-mono">
                  {subjectName}
                </span>
                <span className="text-[11px] text-[#737775]">
                  Initial Exam Score: <strong className="text-jit-red">{currentMasteryPercent}%</strong>
                </span>
              </div>
              <h2 className="text-base font-bold text-[#1E1F20] font-heading mt-0.5">
                Remedial Mastery Drill: {topicTitle}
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

        {/* Modal Body */}
        <div className="p-5 overflow-y-auto space-y-5 flex-1 text-xs">
          {!submittedResult ? (
            <>
              {/* Context Alert */}
              <div className="p-3.5 rounded-xl bg-[#FAF8F5] border border-[#E8DEC8] flex items-start gap-3">
                <HelpCircle className="w-4 h-4 text-jit-gold shrink-0 mt-0.5" />
                <div className="text-[11px] text-[#6B5838] leading-relaxed">
                  <strong>Target Goal:</strong> Complete this 3-question drill with a score of <strong>≥ 65%</strong> to verify conceptual recovery. Passing this drill resolves your academic gap in the faculty mentor ledger and awards <strong>+50 Advisory Performance Points</strong>.
                </div>
              </div>

              {/* Questions List */}
              <div className="space-y-4">
                {questions.map((q, idx) => (
                  <div key={q.id} className="p-4 rounded-xl bg-[#F7F7F4] border border-[#EAEAE6] space-y-3">
                    <div className="flex items-center justify-between text-[11px]">
                      <span className="font-bold text-[#1E1F20]">Question {idx + 1} of {questions.length}</span>
                      <span className="text-[10px] text-[#737775] bg-white px-2 py-0.5 rounded border border-[#E2E2DE]">
                        Conceptual Reasoning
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
            </>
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
                      You achieved <strong className="text-academic-green-dark">{submittedResult.scorePercent}% mastery</strong> (improved from {currentMasteryPercent}%). Your weak-topic alert has been cleared and <strong>+{submittedResult.pointsEarned} Advisory Points</strong> have been added to your profile!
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
                  Diagnostic Solutions & Explanations:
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
