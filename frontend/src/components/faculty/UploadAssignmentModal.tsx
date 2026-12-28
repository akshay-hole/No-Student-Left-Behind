import { usePublishedAssessments } from './usePublishedAssessments';
import React, { useState, useEffect } from 'react';
import { 
  X, 
  Upload, 
  Sparkles, 
  FileText, 
  Calendar, 
  Award, 
  CheckCircle2, 
  AlertCircle,
  Plus,
  Trash2,
  BookOpen
} from 'lucide-react';
import { apiService } from '../../services/api';
import type { AssignedSubjectItem } from './TeachingAssignmentsCard';

interface UploadAssignmentModalProps {
  isOpen: boolean;
  onClose: () => void;
  subjects: AssignedSubjectItem[];
  defaultSubjectId?: number | null;
  onSuccess: (message: string) => void;
}

export const UploadAssignmentModal: React.FC<UploadAssignmentModalProps> = ({
  isOpen,
  onClose,
  subjects,
  defaultSubjectId,
  onSuccess
}) => {
  const [selectedSubjectId, setSelectedSubjectId] = useState<number>(() => {
    return defaultSubjectId || (subjects[0]?.subjectId ?? 0);
  });
  const [assignmentType, setAssignmentType] = useState<'TEST_LINKED' | 'GENERAL'>('TEST_LINKED');
  const { components, selected, examType, setExamType, emptyMessage } =
    usePublishedAssessments(isOpen ? selectedSubjectId : null);
  const [title, setTitle] = useState('');
  const [description, setDescription] = useState('');
  const [questions, setQuestions] = useState<string[]>([]);
  const [dueDate, setDueDate] = useState<string>(() => {
    const d = new Date();
    d.setDate(d.getDate() + 7);
    return d.toISOString().split('T')[0];
  });
  const [submissionMode, setSubmissionMode] = useState<'FILE' | 'LINK' | 'PHYSICAL'>('FILE');
  const [pointsReward, setPointsReward] = useState<number>(100);
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [errorMsg, setErrorMsg] = useState('');

  const courses = [...new Map(subjects.map(s => [s.subjectId, s])).values()];
  const divisions = [...new Set(subjects.filter(s => s.subjectId === selectedSubjectId).map(s => s.division || 'All divisions'))].join(', ');
  const currentSubject = subjects.find(s => s.subjectId === selectedSubjectId) || subjects[0];

  useEffect(() => {
    if (defaultSubjectId) {
      setSelectedSubjectId(defaultSubjectId);
    }
  }, [defaultSubjectId]);

  // Update default title whenever subject or examType changes
  useEffect(() => {
    if (currentSubject) {
      if (assignmentType === 'TEST_LINKED') {
        const examName = selected?.displayName ?? "";
        setTitle(`${examName} Remedial Assignment: ${currentSubject.subjectName}`);
        setDescription(`Mandatory remedial assignment for students scoring below the course benchmark in ${examName}. Complete all 10 problem statements in your assignment notebook and submit physically for faculty verification.`);
      } else {
        setTitle(`General Practice Assignment: ${currentSubject.subjectName}`);
        setDescription(`Coursework practice assignment covering core concepts in ${currentSubject.subjectName}. Complete the questions below and submit your work in My Assignments.`);
      }
    }
  }, [selectedSubjectId, assignmentType, selected, currentSubject]);

  // Auto-fill 10 subject questions
  const handleAutoFillQuestions = () => {
    const sName = currentSubject ? currentSubject.subjectName.toLowerCase() : '';
    let autoQuestions: string[] = [];

    if (sName.includes('operating systems') || sName.includes('operating')) {
      autoQuestions = [
        "Explain the difference between preemptive and non-preemptive CPU scheduling with Gantt charts.",
        "What is the Translation Lookaside Buffer (TLB) and how does it speed up address translation?",
        "State and explain all four Coffman conditions necessary for deadlock occurrence.",
        "Walk through Banker's algorithm for deadlock avoidance with a 3-resource allocation matrix.",
        "Explain demand paging, page faults, and the step-by-step page fault handling sequence.",
        "Compare FIFO, LRU, and Optimal page replacement algorithms with an 8-page reference string.",
        "What causes thrashing in an operating system, and how does the working set model prevent it?",
        "Differentiate between user-level threads and kernel-level threads with architectural diagrams.",
        "Explain Peterson's solution for two-process mutual exclusion and prove its correctness.",
        "Describe Linux Virtual File System (VFS) architecture and inode metadata structures."
      ];
    } else if (sName.includes('network') || sName.includes('networks')) {
      autoQuestions = [
        "Explain the complete TCP 3-way handshake and 4-way termination process with packet flags.",
        "How does TCP sliding window flow control prevent receiver buffer overflows?",
        "Explain TCP Reno/Cubic congestion control states: Slow Start, Congestion Avoidance, and Fast Recovery.",
        "Differentiate between Distance Vector (Bellman-Ford) and Link State (Dijkstra) routing algorithms.",
        "What is the count-to-infinity problem in RIP, and how does split horizon with poison reverse resolve it?",
        "Calculate subnets and broadcast addresses for CIDR block 192.168.10.0/26 across 4 departments.",
        "Explain DNS resolution hierarchy: Root, TLD, Authoritative, and Recursive resolvers.",
        "How does Address Resolution Protocol (ARP) map IP addresses to MAC addresses in a LAN broadcast domain?",
        "Compare IPv4 and IPv6 packet headers and explain IPv6 SLAAC auto-configuration.",
        "Explain TLS 1.3 cryptographic key exchange and how forward secrecy is maintained."
      ];
    } else if (sName.includes('database') || sName.includes('dbms')) {
      autoQuestions = [
        "Explain all four ACID properties of relational transactions with real-world banking failure scenarios.",
        "Differentiate between 1NF, 2NF, 3NF, and BCNF with functional dependencies and schema decompositions.",
        "Explain how B+ Tree indexing optimizes both point lookups and range scans compared to standard Binary Trees.",
        "Describe Conflict Serializability and prove how precedence graphs detect non-serializable schedules.",
        "Explain the Two-Phase Locking (2PL) protocol: Growing phase, Shrinking phase, and Strict 2PL.",
        "How does Write-Ahead Logging (WAL) and the ARIES recovery algorithm guarantee durability after crashes?",
        "Compare Clustered Index vs Non-Clustered Index and explain their internal storage on disk pages.",
        "Write complex SQL queries utilizing Window Functions (ROW_NUMBER, RANK, DENSE_RANK) with PARTITION BY.",
        "Explain deadlock detection techniques in DBMS (Wait-For Graph) and victim selection criteria.",
        "Compare Relational Database indexing with NoSQL document stores (LSM-Tree vs B-Tree tradeoffs)."
      ];
    } else {
      autoQuestions = [
        "Analyze time and space complexity of Merge Sort vs Quick Sort with recurrence trees.",
        "Implement Dijkstra's Single Source Shortest Path algorithm using a min-heap priority queue.",
        "Explain the 0/1 Knapsack problem using Dynamic Programming and trace the state transition table.",
        "Compare Breadth-First Search (BFS) and Depth-First Search (DFS) traversal techniques and tree applications.",
        "Explain AVL Tree self-balancing rotations: LL, RR, LR, and RL with node balance factor examples.",
        "How does a Hash Table resolve hash collisions using Chaining versus Open Addressing (Quadratic Probing)?",
        "Explain Kruskal's and Prim's algorithms for Minimum Spanning Trees using Disjoint Set Union (DSU).",
        "Solve the Longest Common Subsequence (LCS) problem using Dynamic Programming tabulation.",
        "Explain Binary Search Tree (BST) deletion cases: leaf node, one child, and two children (inorder successor).",
        "Analyze Amortized Time Complexity using the Aggregate method and Banker's accounting method for dynamic arrays."
      ];
    }

    setQuestions(autoQuestions);
  };

  const handleAddQuestion = () => {
    setQuestions(prev => [...prev, '']);
  };

  const handleUpdateQuestion = (index: number, val: string) => {
    setQuestions(prev => {
      const next = [...prev];
      next[index] = val;
      return next;
    });
  };

  const handleRemoveQuestion = (index: number) => {
    setQuestions(prev => prev.filter((_, i) => i !== index));
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (assignmentType === 'TEST_LINKED' && !examType) return setErrorMsg(emptyMessage);
    if (!title.trim()) {
      setErrorMsg('Please enter an assignment title');
      return;
    }

    if (questions.some(q => !q.trim())) return setErrorMsg('Complete or remove blank questions.');
    if (questions.length === 0) {
      setErrorMsg('Please add at least 1 question (or click Auto-Fill 10 Questions)');
      return;
    }

    setIsSubmitting(true);
    setErrorMsg('');

    try {
      const saved = await apiService.uploadFacultyAssignment({
        subjectId: selectedSubjectId,
        assignmentType,
        submissionMode: assignmentType === 'GENERAL' ? submissionMode : 'PHYSICAL',
        examType: assignmentType === 'TEST_LINKED' ? examType : undefined,
        title,
        description,
        questions,
        dueDate,
        pointsReward
      });

      onSuccess(assignmentType === 'GENERAL'
        ? 'Published to ' + saved.assignedStudentsCount + ' students. Track submissions in Task Review.'
        : 'Remedial assignment published.');
      onClose();
    } catch (err: any) {
      setErrorMsg(err.response?.data?.message || err.message || 'Failed to upload assignment.');
    } finally {
      setIsSubmitting(false);
    }
  };

  if (!isOpen) return null;

  return (
    <div className="fixed inset-0 z-50 bg-black/60 backdrop-blur-xs flex items-center justify-center p-4 overflow-y-auto nslb-overlay animate-in fade-in duration-200">
      <div className="bg-white rounded-2xl max-w-3xl w-full max-h-[90vh] flex flex-col shadow-2xl border border-[#E2E2DE] animate-in fade-in zoom-in-95 duration-200">
        
        {/* Modal Header */}
        <div className="p-5 border-b border-[#E2E2DE] bg-[#FBFBFA] flex items-center justify-between rounded-t-2xl">
          <div className="flex items-center gap-2.5">
            <div className="w-10 h-10 rounded-xl bg-jit-red-light text-jit-red flex items-center justify-center font-bold">
              <Upload className="w-5 h-5" />
            </div>
            <div>
              <h2 className="text-lg font-bold text-[#1E1F20] font-heading">
                Upload Faculty Assignment
              </h2>
              <p className="text-xs text-[#737775]">
                Upload test-specific remedial assignments or general coursework sets
              </p>
            </div>
          </div>
          <button
            aria-label="Close"
            type="button"
            onClick={onClose}
            className="p-2 text-[#737775] hover:text-[#1E1F20] hover:bg-[#F0F0EC] rounded-xl transition-colors cursor-pointer"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        {/* Modal Body */}
        <form onSubmit={handleSubmit} className="p-6 overflow-y-auto flex-1 space-y-5 text-xs">
          
          {errorMsg && (
            <div className="p-3.5 rounded-xl bg-jit-red-light/70 border border-jit-red/30 text-jit-red flex items-center gap-2 text-xs font-medium">
              <AlertCircle className="w-4 h-4 shrink-0" />
              <span>{errorMsg}</span>
            </div>
          )}

          {/* Assignment Type Toggle */}
          <div>
            <label className="block text-xs font-bold text-[#1E1F20] mb-2 uppercase tracking-wider">
              Assignment Category
            </label>
            <div className="grid grid-cols-2 gap-3">
              <button
                type="button"
                onClick={() => setAssignmentType('TEST_LINKED')}
                className={`p-3.5 rounded-xl border text-left transition-all cursor-pointer flex items-start gap-2.5 ${
                  assignmentType === 'TEST_LINKED'
                    ? 'border-jit-red bg-jit-red-light/30 text-[#1E1F20] ring-1 ring-jit-red'
                    : 'border-[#E2E2DE] bg-white hover:bg-[#F7F7F4] text-[#454746]'
                }`}
              >
                <Award className={`w-4 h-4 mt-0.5 shrink-0 ${assignmentType === 'TEST_LINKED' ? 'text-jit-red' : 'text-[#737775]'}`} />
                <div>
                  <div className="font-bold text-xs">Test-Linked Remedial Assignment</div>
                  <div className="text-[11px] text-[#737775] mt-0.5 leading-relaxed">
                    Automatically assigned to students scoring below the configured benchmark in this specific test
                  </div>
                </div>
              </button>

              <button
                type="button"
                onClick={() => setAssignmentType('GENERAL')}
                className={`p-3.5 rounded-xl border text-left transition-all cursor-pointer flex items-start gap-2.5 ${
                  assignmentType === 'GENERAL'
                    ? 'border-jit-red bg-jit-red-light/30 text-[#1E1F20] ring-1 ring-jit-red'
                    : 'border-[#E2E2DE] bg-white hover:bg-[#F7F7F4] text-[#454746]'
                }`}
              >
                <BookOpen className={`w-4 h-4 mt-0.5 shrink-0 ${assignmentType === 'GENERAL' ? 'text-jit-red' : 'text-[#737775]'}`} />
                <div>
                  <div className="font-bold text-xs">General Subject Assignment</div>
                  <div className="text-[11px] text-[#737775] mt-0.5 leading-relaxed">
                    Coursework for all active students in your allocated divisions
                  </div>
                </div>
              </button>
            </div>
          </div>

          {/* Subject & Exam Dropdowns */}
          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            <div>
              <label className="block text-xs font-bold text-[#1E1F20] mb-1.5">
                Target Subject
              </label>
              <select
                value={selectedSubjectId}
                onChange={(e) => setSelectedSubjectId(Number(e.target.value))}
                className="w-full px-3 py-2 text-xs rounded-xl border border-[#E2E2DE] bg-white focus:outline-none focus:border-jit-red font-medium"
              >
                {courses.map(s => (
                  <option key={s.subjectId} value={s.subjectId}>
                    {s.subjectCode} - {s.subjectName}
                  </option>
                ))}
              </select>
            </div>

            {assignmentType === 'TEST_LINKED' ? (
              <div>
                <label className="block text-xs font-bold text-[#1E1F20] mb-1.5">
                  Linked Examination / Test
                </label>
                <select
                  value={examType}
                  disabled={!components.length}
                  onChange={(e) => setExamType(e.target.value)}
                  className="w-full px-3 py-2 text-xs rounded-xl border border-[#E2E2DE] bg-white focus:outline-none focus:border-jit-red font-medium"
                >
                  {!components.length && <option value="">{emptyMessage}</option>}
                  {components.map(item => <option key={item.id} value={item.componentCode}>{item.displayName}</option>)}
                </select>
              </div>
            ) : (
              <div>
                <label className="block text-xs font-bold text-[#1E1F20] mb-1.5">
                  Target Cohort Division
                </label>
                <input
                  type="text"
                  value={divisions || 'Your allocated divisions'}
                  readOnly
                  className="w-full px-3 py-2 text-xs rounded-xl border border-[#E2E2DE] bg-[#F7F7F4] text-[#737775] font-medium"
                />
              </div>
            )}
          </div>

          {/* Title */}
          <div>
            <label className="block text-xs font-bold text-[#1E1F20] mb-1.5">
              Assignment Title
            </label>
            <input
              type="text"
              maxLength={200}
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              placeholder="Assignment title"
              className="w-full px-3 py-2 text-xs rounded-xl border border-[#E2E2DE] bg-white focus:outline-none focus:border-jit-red font-semibold text-[#1E1F20]"
              required
            />
          </div>

          {/* Description & Submission Instructions */}
          <div>
            <label className="block text-xs font-bold text-[#1E1F20] mb-1.5">
              Instructions & Physical Submission Guidelines
            </label>
            <textarea
              value={description}
              onChange={(e) => setDescription(e.target.value)}
              rows={2}
              placeholder="Instructions for completing and submitting this assignment..."
              className="w-full px-3 py-2 text-xs rounded-xl border border-[#E2E2DE] bg-white focus:outline-none focus:border-jit-red text-[#454746]"
            />
          </div>

          {/* 10 Questions Section */}
          <div className="space-y-3 pt-2 border-t border-[#E2E2DE]">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <div className="flex items-center gap-2">
                <span className="text-xs font-bold text-[#1E1F20] uppercase tracking-wider">
                  Assignment Questions / Problem Statements
                </span>
                <span className="px-2 py-0.5 rounded-full text-[10px] font-bold bg-[#F0F0EC] text-[#1E1F20] border border-[#E2E2DE]">
                  {questions.length} Questions
                </span>
              </div>

              <div className="flex items-center gap-2">
                <button
                  type="button"
                  onClick={handleAutoFillQuestions}
                  className="px-3 py-1.5 text-xs font-bold rounded-xl bg-academic-green-light text-academic-green-dark border border-academic-green/30 hover:bg-academic-green/20 transition-colors cursor-pointer flex items-center gap-1.5"
                >
                  <Sparkles className="w-3.5 h-3.5 text-academic-green" />
                  <span>Auto-Fill 10 Subject Questions</span>
                </button>

                <button
                  type="button"
                  onClick={handleAddQuestion}
                  className="px-3 py-1.5 text-xs font-bold rounded-xl border border-[#E2E2DE] bg-white hover:bg-[#F7F7F4] text-[#1E1F20] transition-colors cursor-pointer flex items-center gap-1"
                >
                  <Plus className="w-3.5 h-3.5" />
                  <span>Add Question</span>
                </button>
              </div>
            </div>

            {questions.length === 0 ? (
              <div className="p-6 text-center border border-dashed border-[#E2E2DE] rounded-xl bg-[#FBFBFA]">
                <FileText className="w-8 h-8 text-[#737775] mx-auto mb-2 opacity-50" />
                <p className="text-xs text-[#737775]">
                  No questions added yet. Click <strong>"Auto-Fill 10 Subject Questions"</strong> to generate standard university-curated questions or add custom questions manually.
                </p>
              </div>
            ) : (
              <div className="space-y-2 max-h-56 overflow-y-auto pr-1">
                {questions.map((q, idx) => (
                  <div key={idx} className="flex items-start gap-2 bg-[#FBFBFA] p-2 rounded-xl border border-[#E2E2DE]">
                    <span className="w-6 h-6 rounded-lg bg-[#E2E2DE] text-[#1E1F20] font-bold flex items-center justify-center shrink-0 text-[11px] mt-0.5">
                      {idx + 1}
                    </span>
                    <textarea
                      placeholder={'Question ' + (idx + 1)}
                      required
                      value={q}
                      onChange={(e) => handleUpdateQuestion(idx, e.target.value)}
                      rows={1}
                      className="flex-1 px-2.5 py-1 text-xs rounded-lg border border-[#E2E2DE] bg-white focus:outline-none focus:border-jit-red"
                    />
                    <button
                      type="button"
                      onClick={() => handleRemoveQuestion(idx)}
                      className="p-1.5 text-[#737775] hover:text-jit-red transition-colors cursor-pointer"
                    >
                      <Trash2 className="w-3.5 h-3.5" />
                    </button>
                  </div>
                ))}
              </div>
            )}
          </div>

          {assignmentType === 'GENERAL' && <label className="block text-xs font-bold text-[#1E1F20]">
            Submission method
            <select value={submissionMode} onChange={e => setSubmissionMode(e.target.value as typeof submissionMode)}
              className="mt-1 block w-full rounded-xl border border-[#E2E2DE] bg-white px-3 py-2 text-xs">
              <option value="FILE">Upload a PDF or photo (up to 5 MB)</option>
              <option value="LINK">Submit an HTTPS link</option>
              <option value="PHYSICAL">Hand in a notebook in person</option>
            </select>
            <span className="mt-2 block font-normal text-[#656965]">This will appear in My Assignments for your current roster. Review submissions and give feedback in Task Review.</span>
          </label>}

          {/* Due Date & Points */}
          <div className="grid grid-cols-2 gap-4 pt-2 border-t border-[#E2E2DE]">
            <div>
              <label className="block text-xs font-bold text-[#1E1F20] mb-1 flex items-center gap-1">
                <Calendar className="w-3.5 h-3.5 text-[#737775]" />
                <span>Submission Deadline</span>
              </label>
              <input
                type="date"
                required
                value={dueDate}
                onChange={(e) => setDueDate(e.target.value)}
                className="w-full px-3 py-2 text-xs rounded-xl border border-[#E2E2DE] bg-white focus:outline-none focus:border-jit-red font-medium"
              />
            </div>

            <div>
              <label className="block text-xs font-bold text-[#1E1F20] mb-1 flex items-center gap-1">
                <Award className="w-3.5 h-3.5 text-academic-green" />
                <span>Reward Advisory Points</span>
              </label>
              <input
                type="number"
                value={pointsReward}
                onChange={(e) => setPointsReward(Number(e.target.value))}
                min={20}
                max={500}
                className="w-full px-3 py-2 text-xs rounded-xl border border-[#E2E2DE] bg-white focus:outline-none focus:border-jit-red font-medium"
              />
            </div>
          </div>

          {/* Auto-Assignment Notification Banner */}
          {assignmentType === 'TEST_LINKED' && (
            <div className="p-3.5 rounded-xl bg-amber-50 border border-amber-200 text-amber-900 flex items-start gap-2.5 text-xs">
              <CheckCircle2 className="w-4 h-4 text-amber-700 shrink-0 mt-0.5" />
              <div>
                <span className="font-bold">Automated Remedial Trigger Active:</span> Any student who receives a score below the configured benchmark in this examination will automatically receive this 10-question assignment on their dashboard. You will be able to review their physical notebook submission and verify completion directly from your tracker.
              </div>
            </div>
          )}

          {/* Modal Footer */}
          <div className="pt-4 border-t border-[#E2E2DE] flex items-center justify-end gap-3">
            <button
              type="button"
              onClick={onClose}
              disabled={isSubmitting}
              className="px-4 py-2 text-xs font-bold rounded-xl border border-[#E2E2DE] bg-white hover:bg-[#F0F0EC] text-[#454746] transition-colors cursor-pointer"
            >
              Cancel
            </button>

            <button
              type="submit"
          disabled={isSubmitting || (assignmentType === 'TEST_LINKED' && !examType)}
              className="px-5 py-2 text-xs font-bold rounded-xl bg-jit-red text-white hover:bg-jit-red-dark shadow-sm transition-colors cursor-pointer flex items-center gap-1.5"
            >
              {isSubmitting ? (
                <>
                  <div className="animate-spin w-3.5 h-3.5 border-2 border-white border-t-transparent rounded-full" />
                  <span>Uploading Assignment...</span>
                </>
              ) : (
                <>
                  <Upload className="w-3.5 h-3.5" />
                  <span>Upload & Publish Assignment</span>
                </>
              )}
            </button>
          </div>

        </form>

      </div>
    </div>
  );
};
