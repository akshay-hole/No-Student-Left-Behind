import React, { useState } from 'react';
import { Stethoscope, CheckCircle2, Play, ArrowLeft } from 'lucide-react';

export const DiagnosticsView: React.FC = () => {
  const [selectedQuiz, setSelectedQuiz] = useState<string | null>(null);
  const [answers, setAnswers] = useState<Record<number, number>>({});
  const [quizSubmitted, setQuizSubmitted] = useState(false);

  const quizList = [
    {
      id: 'q_dbms',
      subject: 'Database Management Systems',
      title: 'Diagnostic Quiz: Unit 3 - Relational Normalization',
      topicsCovered: ['Functional Dependencies', '2NF & 3NF', 'BCNF Decomposition'],
      questionCount: 5,
      estimatedTime: '10 mins',
      status: 'Ready to Take'
    },
    {
      id: 'q_os',
      subject: 'Operating Systems',
      title: 'Diagnostic Quiz: Unit 4 - Virtual Memory & Page Replacement',
      topicsCovered: ['Page Tables', 'TLB Hits/Misses', 'LRU & FIFO Algorithms'],
      questionCount: 5,
      estimatedTime: '12 mins',
      status: 'Pending'
    },
    {
      id: 'q_cn',
      subject: 'Computer Networks',
      title: 'Diagnostic Quiz: Unit 2 - Data Link & Transport Protocols',
      topicsCovered: ['Sliding Window', 'TCP Flow Control', 'UDP Datagrams'],
      questionCount: 5,
      estimatedTime: '10 mins',
      status: 'Completed (58% - Weakness Flagged)'
    }
  ];

  const sampleQuestions = [
    {
      id: 1,
      question: 'Which normal form eliminates partial functional dependencies on candidate keys?',
      options: ['First Normal Form (1NF)', 'Second Normal Form (2NF)', 'Third Normal Form (3NF)', 'Boyce-Codd Normal Form (BCNF)'],
      correct: 1,
      topic: '2NF & Functional Dependencies'
    },
    {
      id: 2,
      question: 'If a relation R has functional dependency X -> Y, for BCNF to hold, what must X be?',
      options: ['A prime attribute', 'A superkey of R', 'A foreign key', 'A candidate key with single attribute'],
      correct: 1,
      topic: 'BCNF Decomposition'
    },
    {
      id: 3,
      question: 'What is the primary trade-off when decomposing a relation into BCNF instead of 3NF?',
      options: ['Loss of atomicity', 'Loss of dependency preservation', 'Loss of lossless join property', 'Increase in null values'],
      correct: 1,
      topic: 'Dependency Preservation'
    }
  ];

  const handleSelectOption = (qId: number, optIndex: number) => {
    setAnswers(prev => ({ ...prev, [qId]: optIndex }));
  };

  const handleSubmit = () => {
    setQuizSubmitted(true);
  };

  return (
    <div className="space-y-5 animate-in fade-in">
      <div className="bg-white border border-[#E2E2DE] rounded-xl p-5 shadow-2xs">
        <div className="flex items-center gap-3">
          <div className="w-10 h-10 rounded-lg bg-jit-red/10 text-jit-red flex items-center justify-center">
            <Stethoscope className="w-5 h-5" />
          </div>
          <div>
            <h2 className="text-lg font-bold text-[#1E1F20] font-heading">
              Subject-Wise Diagnostic Quizzes (Step 1: Diagnose)
            </h2>
            <p className="text-xs text-[#737775]">
              Quizzes pinpoint specific topic weaknesses at a granular level rather than issuing passive letter grades.
            </p>
          </div>
        </div>
      </div>

      {!selectedQuiz ? (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
          {quizList.map((q) => (
            <div key={q.id} className="bg-white border border-[#E2E2DE] rounded-xl p-4 shadow-2xs flex flex-col justify-between hover:border-[#C8C8C4] transition-all">
              <div>
                <span className="text-[10px] font-bold uppercase tracking-wider text-jit-red">
                  {q.subject}
                </span>
                <h3 className="text-sm font-bold text-[#1E1F20] mt-1 leading-snug">
                  {q.title}
                </h3>
                <div className="mt-3 space-y-1">
                  <span className="text-[11px] font-medium text-[#737775]">Topics Tested:</span>
                  <div className="flex flex-wrap gap-1">
                    {q.topicsCovered.map((t, i) => (
                      <span key={i} className="text-[10px] px-2 py-0.5 rounded bg-[#F7F7F4] text-[#454746] border border-[#E2E2DE]">
                        {t}
                      </span>
                    ))}
                  </div>
                </div>
              </div>

              <div className="pt-4 mt-4 border-t border-[#F0F0EC] flex items-center justify-between">
                <span className="text-[11px] text-[#737775]">{q.estimatedTime} • {q.questionCount} Questions</span>
                <button
                  onClick={() => {
                    setSelectedQuiz(q.id);
                    setAnswers({});
                    setQuizSubmitted(false);
                  }}
                  className="inline-flex items-center gap-1.5 px-3 py-1.5 text-xs font-semibold text-white bg-jit-red hover:bg-jit-red-hover rounded-lg transition-colors cursor-pointer"
                >
                  <Play className="w-3.5 h-3.5" />
                  <span>Start Quiz</span>
                </button>
              </div>
            </div>
          ))}
        </div>
      ) : (
        <div className="bg-white border border-[#E2E2DE] rounded-xl p-6 shadow-2xs space-y-6">
          <div className="flex items-center justify-between pb-3 border-b border-[#E2E2DE]">
            <div>
              <button
                onClick={() => setSelectedQuiz(null)}
                className="text-xs text-[#737775] hover:text-[#1E1F20] inline-flex items-center gap-1 mb-1"
              >
                <ArrowLeft className="w-3.5 h-3.5" /> Back to Quizzes
              </button>
              <h3 className="text-base font-bold text-[#1E1F20]">
                DBMS Unit 3: Normalization & Dependencies Diagnostic Drill
              </h3>
            </div>
            <span className="text-xs bg-[#E5E5E2] px-2.5 py-1 rounded-full font-medium text-[#454746]">
              Question {Object.keys(answers).length} / {sampleQuestions.length}
            </span>
          </div>

          <div className="space-y-6">
            {sampleQuestions.map((q, idx) => (
              <div key={q.id} className="p-4 rounded-xl bg-[#F7F7F4] border border-[#EAEAE6] space-y-3">
                <p className="text-xs font-bold text-[#1E1F20]">
                  {idx + 1}. {q.question}
                </p>
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
                  {q.options.map((opt, oIdx) => {
                    const isSelected = answers[q.id] === oIdx;
                    return (
                      <button
                        key={oIdx}
                        disabled={quizSubmitted}
                        onClick={() => handleSelectOption(q.id, oIdx)}
                        className={`text-left text-xs p-2.5 rounded-lg border transition-all cursor-pointer ${
                          isSelected
                            ? 'bg-jit-red/10 border-jit-red text-jit-red font-semibold'
                            : 'bg-white border-[#E2E2DE] text-[#454746] hover:border-[#C8C8C4]'
                        }`}
                      >
                        {opt}
                      </button>
                    );
                  })}
                </div>
              </div>
            ))}
          </div>

          {!quizSubmitted ? (
            <div className="flex justify-end pt-4 border-t border-[#E2E2DE]">
              <button
                onClick={handleSubmit}
                disabled={Object.keys(answers).length < sampleQuestions.length}
                className="px-5 py-2 text-xs font-semibold text-white bg-jit-red hover:bg-jit-red-hover disabled:bg-[#D1D1CD] rounded-lg transition-colors cursor-pointer"
              >
                Submit Diagnostic Quiz
              </button>
            </div>
          ) : (
            <div className="p-4 rounded-xl bg-academic-green-light border border-academic-green/30 space-y-2">
              <div className="flex items-center gap-2 text-academic-green-dark font-bold text-sm">
                <CheckCircle2 className="w-4 h-4 text-academic-green" />
                <span>Diagnostic Assessment Complete</span>
              </div>
              <p className="text-xs text-[#454746]">
                Identified strength in <strong>2NF</strong>. Identified gap in <strong>BCNF Dependency Preservation</strong> (35% mastery). Daily micro-tasks have been dynamically assigned to reinforce this topic.
              </p>
              <button
                onClick={() => setSelectedQuiz(null)}
                className="mt-2 text-xs font-bold text-jit-red hover:underline"
              >
                ← Return to Dashboard
              </button>
            </div>
          )}
        </div>
      )}
    </div>
  );
};
