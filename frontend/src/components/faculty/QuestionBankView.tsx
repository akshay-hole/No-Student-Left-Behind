import React, { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import {
  Library,
  Plus,
  Upload,
  Download,
  Search,
  Pencil,
  Archive,
  RotateCcw,
  CheckCircle2,
  AlertTriangle,
  Loader2,
  X,
  FileWarning,
} from 'lucide-react';
import apiClient, { getApiErrorMessage } from '../../services/apiClient';

type Letter = 'A' | 'B' | 'C' | 'D';
type Difficulty = 'EASY' | 'MEDIUM' | 'HARD';

interface SubjectOption {
  id: number;
  code: string;
  name: string;
  department: string | null;
  semesterNumber: number | null;
  activeQuestions: number;
}

interface TopicInfo {
  id: number;
  unitNumber: number | null;
  title: string;
  activeQuestions: number;
}

interface BankQuestion {
  id: number;
  topicId: number | null;
  topicTitle: string | null;
  unitNumber: number | null;
  questionText: string;
  optionA: string;
  optionB: string;
  optionC: string;
  optionD: string;
  correctOption: Letter;
  explanation: string | null;
  difficulty: Difficulty;
  active: boolean;
  createdBy: string | null;
  updatedBy: string | null;
  updatedAt: string | null;
}

interface BankResponse {
  subject: Omit<SubjectOption, 'activeQuestions'>;
  topics: TopicInfo[];
  questions: BankQuestion[];
  activeQuestions: number;
  archivedQuestions: number;
  diagnosticQuiz: { id: number; title: string; active: boolean; activeQuestions: number } | null;
}

interface ImportRow {
  line: number;
  topic: string | null;
  question: string | null;
  correctOption: string | null;
  errors: string[];
}

interface ImportResult {
  rows: ImportRow[];
  validRows: number;
  errorRows: number;
  imported: number;
  dryRun: boolean;
}

interface QuestionForm {
  topicId: number | '';
  questionText: string;
  optionA: string;
  optionB: string;
  optionC: string;
  optionD: string;
  correctOption: Letter;
  explanation: string;
  difficulty: Difficulty;
}

const LETTERS: Letter[] = ['A', 'B', 'C', 'D'];
const DIFFICULTIES: Difficulty[] = ['EASY', 'MEDIUM', 'HARD'];
const optionKey = (l: Letter) => `option${l}` as const;

const DIFFICULTY_STYLE: Record<Difficulty, string> = {
  EASY: 'bg-green-50 text-green-800 border-green-200',
  MEDIUM: 'bg-amber-50 text-amber-800 border-amber-200',
  HARD: 'bg-red-50 text-red-800 border-red-200',
};

const CSV_TEMPLATE =
  'topic,question,option_a,option_b,option_c,option_d,correct,explanation,difficulty\n' +
  '1,"Which scheduling algorithm minimises average waiting time for a fixed set of jobs?",FCFS,Round Robin,SJF,Priority,C,"SJF is optimal for average waiting time when burst times are known.",MEDIUM\n' +
  '"Virtual Memory","What happens when a process accesses a page that is not in RAM?",The CPU halts,A page fault is raised,The process is killed,The TLB is cleared,B,,EASY\n';

const emptyForm = (topicId: number | ''): QuestionForm => ({
  topicId,
  questionText: '',
  optionA: '',
  optionB: '',
  optionC: '',
  optionD: '',
  correctOption: 'A',
  explanation: '',
  difficulty: 'MEDIUM',
});

/** Mirrors the server rules so most mistakes are caught before saving. */
const validateForm = (f: QuestionForm): string[] => {
  const errors: string[] = [];
  if (f.topicId === '') errors.push('Choose the syllabus topic this question tests.');
  if (!f.questionText.trim()) errors.push('Question text is required.');
  const seen = new Set<string>();
  LETTERS.forEach((l) => {
    const v = f[optionKey(l)].trim();
    if (!v) errors.push(`Option ${l} is required.`);
    else {
      const key = v.replace(/\s+/g, ' ').toLowerCase();
      if (seen.has(key)) errors.push(`Option ${l} repeats another option.`);
      seen.add(key);
    }
  });
  return errors;
};

const topicLabel = (t: { unitNumber: number | null; title: string | null }) =>
  `${t.unitNumber != null ? `Unit ${t.unitNumber} · ` : ''}${t.title ?? 'Topic'}`;

export const QuestionBankView: React.FC = () => {
  const [subjects, setSubjects] = useState<SubjectOption[]>([]);
  const [subjectId, setSubjectId] = useState<number | null>(null);
  const [bank, setBank] = useState<BankResponse | null>(null);
  const [loadingSubjects, setLoadingSubjects] = useState(true);
  const [loadingBank, setLoadingBank] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  const [search, setSearch] = useState('');
  const [topicFilter, setTopicFilter] = useState<number | 'ALL'>('ALL');
  const [difficultyFilter, setDifficultyFilter] = useState<Difficulty | 'ALL'>('ALL');
  const [showArchived, setShowArchived] = useState(false);
  const [busyId, setBusyId] = useState<number | null>(null);

  const [editor, setEditor] = useState<{ id: number | null; form: QuestionForm } | null>(null);
  const [showImport, setShowImport] = useState(false);

  const loadSubjects = useCallback(async () => {
    setLoadingSubjects(true);
    try {
      const res = await apiClient.get<SubjectOption[]>('/question-bank/subjects');
      setSubjects(res.data);
      setSubjectId((prev) => prev ?? (res.data[0]?.id ?? null));
      setError(null);
    } catch (err) {
      setError(getApiErrorMessage(err, 'Could not load your subjects.'));
    } finally {
      setLoadingSubjects(false);
    }
  }, []);

  const loadBank = useCallback(async (id: number) => {
    setLoadingBank(true);
    try {
      const res = await apiClient.get<BankResponse>(`/question-bank/subjects/${id}`);
      setBank(res.data);
      setSubjects((prev) => prev.map((s) => (s.id === id ? { ...s, activeQuestions: res.data.activeQuestions } : s)));
      setError(null);
    } catch (err) {
      setBank(null);
      setError(getApiErrorMessage(err, 'Could not load the question bank.'));
    } finally {
      setLoadingBank(false);
    }
  }, []);

  useEffect(() => { loadSubjects(); }, [loadSubjects]);
  useEffect(() => {
    if (subjectId != null) {
      setTopicFilter('ALL');
      loadBank(subjectId);
    }
  }, [subjectId, loadBank]);

  const flash = (msg: string) => {
    setNotice(msg);
    window.setTimeout(() => setNotice(null), 3500);
  };

  const visible = useMemo(() => {
    if (!bank) return [];
    const q = search.trim().toLowerCase();
    return bank.questions.filter((x) =>
      (showArchived || x.active)
      && (topicFilter === 'ALL' || x.topicId === topicFilter)
      && (difficultyFilter === 'ALL' || x.difficulty === difficultyFilter)
      && (!q || [x.questionText, x.optionA, x.optionB, x.optionC, x.optionD, x.explanation ?? '']
        .some((t) => t.toLowerCase().includes(q))));
  }, [bank, search, topicFilter, difficultyFilter, showArchived]);

  const uncoveredTopics = bank ? bank.topics.filter((t) => t.activeQuestions === 0) : [];

  const toggleActive = async (q: BankQuestion) => {
    setBusyId(q.id);
    try {
      await apiClient.post(`/question-bank/questions/${q.id}/${q.active ? 'archive' : 'restore'}`);
      flash(q.active ? 'Question archived. Students will no longer get it.' : 'Question restored.');
      if (subjectId != null) await loadBank(subjectId);
    } catch (err) {
      setError(getApiErrorMessage(err, 'Could not update the question.'));
    } finally {
      setBusyId(null);
    }
  };

  const openNew = () => {
    const defaultTopic = topicFilter !== 'ALL' ? topicFilter : (bank?.topics[0]?.id ?? '');
    setEditor({ id: null, form: emptyForm(defaultTopic) });
  };

  const openEdit = (q: BankQuestion) => setEditor({
    id: q.id,
    form: {
      topicId: q.topicId ?? '',
      questionText: q.questionText,
      optionA: q.optionA,
      optionB: q.optionB,
      optionC: q.optionC,
      optionD: q.optionD,
      correctOption: q.correctOption,
      explanation: q.explanation ?? '',
      difficulty: q.difficulty,
    },
  });

  const selectedSubject = subjects.find((s) => s.id === subjectId) ?? null;

  return (
    <div className="space-y-5 animate-in fade-in">
      {/* Header */}
      <div className="bg-white border border-[#E2E2DE] rounded-xl p-5 shadow-2xs flex flex-col md:flex-row md:items-center justify-between gap-4">
        <div className="flex items-start gap-3">
          <div className="w-10 h-10 rounded-lg bg-jit-red/10 text-jit-red flex items-center justify-center shrink-0">
            <Library className="w-5 h-5" />
          </div>
          <div>
            <h2 className="text-lg font-bold text-[#1E1F20] font-heading">Question Bank</h2>
            <p className="text-xs text-[#737775] max-w-2xl">
              Questions here are used for diagnostic tests and remedial re-assessments. Students never see the correct
              answer before submitting. Topics without questions fall back to AI-generated questions.
            </p>
          </div>
        </div>
        <div className="flex items-center gap-2">
          <button
            type="button"
            onClick={() => setShowImport(true)}
            disabled={!bank || bank.topics.length === 0}
            className="px-3.5 py-2 text-xs font-semibold rounded-lg border border-[#E2E2DE] bg-white hover:bg-[#F7F7F4] flex items-center gap-1.5 disabled:opacity-50 cursor-pointer"
          >
            <Upload className="w-3.5 h-3.5" /> Import CSV
          </button>
          <button
            type="button"
            onClick={openNew}
            disabled={!bank || bank.topics.length === 0}
            className="px-3.5 py-2 text-xs font-semibold rounded-lg bg-jit-red hover:bg-jit-red-hover text-white flex items-center gap-1.5 disabled:opacity-50 cursor-pointer shadow-xs"
          >
            <Plus className="w-3.5 h-3.5" /> Add Question
          </button>
        </div>
      </div>

      {notice && (
        <div className="px-4 py-2.5 rounded-lg bg-academic-green-light border border-academic-green/30 text-xs text-academic-green-dark flex items-center gap-2">
          <CheckCircle2 className="w-4 h-4" /> {notice}
        </div>
      )}
      {error && (
        <div className="px-4 py-2.5 rounded-lg bg-red-50 border border-red-200 text-xs text-red-800 flex items-center justify-between gap-2">
          <span className="flex items-center gap-2"><AlertTriangle className="w-4 h-4" /> {error}</span>
          <button type="button" onClick={() => setError(null)} aria-label="Dismiss"><X className="w-3.5 h-3.5" /></button>
        </div>
      )}

      {loadingSubjects ? (
        <div className="bg-white border border-[#E2E2DE] rounded-xl p-10 text-center text-xs text-[#737775]">
          <Loader2 className="w-5 h-5 animate-spin mx-auto mb-2" /> Loading your subjects...
        </div>
      ) : subjects.length === 0 ? (
        <div className="bg-white border border-[#E2E2DE] rounded-xl p-10 text-center space-y-1">
          <p className="text-sm font-semibold text-[#1E1F20]">No subjects to manage yet</p>
          <p className="text-xs text-[#737775]">You can add questions once you are allocated to teach a subject.</p>
        </div>
      ) : (
        <>
          {/* Subject + coverage */}
          <div className="bg-white border border-[#E2E2DE] rounded-xl p-5 shadow-2xs space-y-4">
            <div className="flex flex-col md:flex-row md:items-end gap-3 justify-between">
              <label className="text-xs font-semibold text-[#454746] space-y-1 flex-1 max-w-xl">
                <span>Subject</span>
                <select
                  value={subjectId ?? ''}
                  onChange={(e) => setSubjectId(Number(e.target.value))}
                  className="w-full px-3 py-2 rounded-lg border border-[#E2E2DE] bg-white text-xs text-[#1E1F20]"
                >
                  {subjects.map((s) => (
                    <option key={s.id} value={s.id}>
                      {s.code} · {s.name}{s.semesterNumber ? ` (Sem ${s.semesterNumber})` : ''} — {s.activeQuestions} question{s.activeQuestions === 1 ? '' : 's'}
                    </option>
                  ))}
                </select>
              </label>
              {bank && (
                <div className="flex flex-wrap gap-2 text-[11px]">
                  <span className="px-2.5 py-1 rounded-full bg-[#F7F7F4] border border-[#E2E2DE] text-[#454746]">
                    <strong>{bank.activeQuestions}</strong> active
                  </span>
                  <span className="px-2.5 py-1 rounded-full bg-[#F7F7F4] border border-[#E2E2DE] text-[#454746]">
                    <strong>{bank.archivedQuestions}</strong> archived
                  </span>
                  <span className={`px-2.5 py-1 rounded-full border ${bank.diagnosticQuiz?.active
                    ? 'bg-academic-green-light border-academic-green/30 text-academic-green-dark'
                    : 'bg-amber-50 border-amber-200 text-amber-800'}`}>
                    Diagnostic test {bank.diagnosticQuiz?.active ? `live · ${bank.diagnosticQuiz.activeQuestions} questions` : 'not available to students yet'}
                  </span>
                </div>
              )}
            </div>

            {bank && bank.topics.length === 0 && (
              <p className="text-xs text-amber-800 bg-amber-50 border border-amber-200 rounded-lg px-3 py-2">
                {selectedSubject?.code} has no syllabus topics yet. Ask an administrator to add topics under Curriculum &amp; Syllabus first.
              </p>
            )}

            {bank && bank.topics.length > 0 && (
              <div className="space-y-2">
                <div className="text-[11px] font-bold uppercase tracking-wider text-[#737775]">Coverage by topic</div>
                <div className="flex flex-wrap gap-2">
                  {bank.topics.map((t) => (
                    <button
                      key={t.id}
                      type="button"
                      onClick={() => setTopicFilter(topicFilter === t.id ? 'ALL' : t.id)}
                      className={`px-2.5 py-1 rounded-lg border text-[11px] flex items-center gap-1.5 cursor-pointer transition-colors ${
                        topicFilter === t.id ? 'ring-2 ring-jit-red/40' : ''
                      } ${t.activeQuestions === 0
                        ? 'bg-red-50 border-red-200 text-red-800'
                        : 'bg-[#F7F7F4] border-[#E2E2DE] text-[#454746] hover:border-jit-red/40'}`}
                    >
                      <span className="font-medium">{topicLabel(t)}</span>
                      <span className="font-bold">{t.activeQuestions}</span>
                    </button>
                  ))}
                </div>
                {uncoveredTopics.length > 0 && (
                  <p className="text-[11px] text-[#737775]">
                    {uncoveredTopics.length} topic{uncoveredTopics.length === 1 ? ' has' : 's have'} no questions. Students re-assessed on {uncoveredTopics.length === 1 ? 'it' : 'them'} get AI-generated questions instead.
                  </p>
                )}
              </div>
            )}
          </div>

          {/* Filters */}
          {bank && bank.topics.length > 0 && (
            <div className="bg-white border border-[#E2E2DE] rounded-xl p-3 shadow-2xs flex flex-col md:flex-row gap-2 md:items-center">
              <div className="relative flex-1">
                <Search className="w-3.5 h-3.5 absolute left-3 top-1/2 -translate-y-1/2 text-[#A8ABB4]" />
                <input
                  value={search}
                  onChange={(e) => setSearch(e.target.value)}
                  placeholder="Search question or option text"
                  className="w-full pl-8 pr-3 py-2 rounded-lg border border-[#E2E2DE] text-xs"
                />
              </div>
              <select
                value={topicFilter}
                onChange={(e) => setTopicFilter(e.target.value === 'ALL' ? 'ALL' : Number(e.target.value))}
                className="px-3 py-2 rounded-lg border border-[#E2E2DE] bg-white text-xs"
              >
                <option value="ALL">All topics</option>
                {bank.topics.map((t) => <option key={t.id} value={t.id}>{topicLabel(t)}</option>)}
              </select>
              <select
                value={difficultyFilter}
                onChange={(e) => setDifficultyFilter(e.target.value as Difficulty | 'ALL')}
                className="px-3 py-2 rounded-lg border border-[#E2E2DE] bg-white text-xs"
              >
                <option value="ALL">All difficulties</option>
                {DIFFICULTIES.map((d) => <option key={d} value={d}>{d}</option>)}
              </select>
              <label className="flex items-center gap-1.5 text-xs text-[#454746] px-1 cursor-pointer select-none">
                <input type="checkbox" checked={showArchived} onChange={(e) => setShowArchived(e.target.checked)} />
                Show archived
              </label>
            </div>
          )}

          {/* Questions */}
          {loadingBank ? (
            <div className="bg-white border border-[#E2E2DE] rounded-xl p-10 text-center text-xs text-[#737775]">
              <Loader2 className="w-5 h-5 animate-spin mx-auto mb-2" /> Loading questions...
            </div>
          ) : bank && bank.topics.length > 0 && visible.length === 0 ? (
            <div className="bg-white border border-dashed border-[#D5D5D0] rounded-xl p-10 text-center space-y-2">
              <p className="text-sm font-semibold text-[#1E1F20]">
                {bank.questions.length === 0 ? 'No questions in this subject yet' : 'No questions match these filters'}
              </p>
              {bank.questions.length === 0 && (
                <p className="text-xs text-[#737775]">Add questions one at a time, or import many at once from a CSV file.</p>
              )}
            </div>
          ) : (
            <div className="space-y-3">
              {visible.map((q, idx) => (
                <div
                  key={q.id}
                  className={`bg-white border rounded-xl p-4 shadow-2xs space-y-3 ${q.active ? 'border-[#E2E2DE]' : 'border-dashed border-[#D5D5D0] opacity-70'}`}
                >
                  <div className="flex flex-col md:flex-row md:items-start justify-between gap-3">
                    <div className="space-y-1.5 min-w-0">
                      <div className="flex flex-wrap items-center gap-1.5 text-[10px]">
                        <span className="px-2 py-0.5 rounded-full bg-[#F7F7F4] border border-[#E2E2DE] text-[#454746] font-semibold">
                          {topicLabel({ unitNumber: q.unitNumber, title: q.topicTitle })}
                        </span>
                        <span className={`px-2 py-0.5 rounded-full border font-bold ${DIFFICULTY_STYLE[q.difficulty] ?? DIFFICULTY_STYLE.MEDIUM}`}>
                          {q.difficulty}
                        </span>
                        {!q.active && (
                          <span className="px-2 py-0.5 rounded-full bg-[#EDEDEA] border border-[#D5D5D0] text-[#454746] font-bold">ARCHIVED</span>
                        )}
                      </div>
                      <p className="text-sm text-[#1E1F20] font-medium whitespace-pre-wrap break-words">
                        <span className="text-[#A8ABB4] mr-1">{idx + 1}.</span>{q.questionText}
                      </p>
                    </div>
                    <div className="flex items-center gap-1.5 shrink-0">
                      <button
                        type="button"
                        onClick={() => openEdit(q)}
                        className="px-2.5 py-1.5 text-[11px] font-semibold rounded-lg border border-[#E2E2DE] hover:bg-[#F7F7F4] flex items-center gap-1 cursor-pointer"
                      >
                        <Pencil className="w-3 h-3" /> Edit
                      </button>
                      <button
                        type="button"
                        onClick={() => toggleActive(q)}
                        disabled={busyId === q.id}
                        className="px-2.5 py-1.5 text-[11px] font-semibold rounded-lg border border-[#E2E2DE] hover:bg-[#F7F7F4] flex items-center gap-1 disabled:opacity-50 cursor-pointer"
                      >
                        {busyId === q.id
                          ? <Loader2 className="w-3 h-3 animate-spin" />
                          : q.active ? <Archive className="w-3 h-3" /> : <RotateCcw className="w-3 h-3" />}
                        {q.active ? 'Archive' : 'Restore'}
                      </button>
                    </div>
                  </div>

                  <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
                    {LETTERS.map((l) => {
                      const correct = q.correctOption === l;
                      return (
                        <div
                          key={l}
                          className={`px-3 py-2 rounded-lg border text-xs flex items-start gap-2 ${correct
                            ? 'bg-academic-green-light border-academic-green/40 text-academic-green-dark font-semibold'
                            : 'bg-[#FAFAF8] border-[#EDEDEA] text-[#454746]'}`}
                        >
                          <span className="font-bold">{l}.</span>
                          <span className="break-words">{q[optionKey(l)]}</span>
                          {correct && <CheckCircle2 className="w-3.5 h-3.5 ml-auto shrink-0" />}
                        </div>
                      );
                    })}
                  </div>

                  {q.explanation && (
                    <p className="text-[11px] text-[#454746] bg-[#F7F7F4] rounded-lg px-3 py-2 whitespace-pre-wrap">
                      <strong>Explanation:</strong> {q.explanation}
                    </p>
                  )}
                  <div className="text-[10px] text-[#A8ABB4]">
                    {q.createdBy ? `Added by ${q.createdBy}` : 'Seeded question'}
                    {q.updatedBy && q.updatedBy !== q.createdBy ? ` · last edited by ${q.updatedBy}` : ''}
                    {q.updatedAt ? ` · ${new Date(q.updatedAt).toLocaleDateString()}` : ''}
                  </div>
                </div>
              ))}
            </div>
          )}
        </>
      )}

      {editor && bank && (
        <QuestionEditorModal
          subjectId={bank.subject.id}
          topics={bank.topics}
          questionId={editor.id}
          initial={editor.form}
          onClose={() => setEditor(null)}
          onSaved={async (created) => {
            setEditor(null);
            flash(created ? 'Question added to the bank.' : 'Question updated.');
            await loadBank(bank.subject.id);
          }}
        />
      )}

      {showImport && bank && (
        <ImportCsvModal
          subjectId={bank.subject.id}
          subjectCode={bank.subject.code}
          topics={bank.topics}
          onClose={() => setShowImport(false)}
          onImported={async (count) => {
            setShowImport(false);
            flash(`${count} question${count === 1 ? '' : 's'} imported.`);
            await loadBank(bank.subject.id);
          }}
        />
      )}
    </div>
  );
};

// ---------------------------------------------------------------------------------------------
// Add / edit modal

interface EditorProps {
  subjectId: number;
  topics: TopicInfo[];
  questionId: number | null;
  initial: QuestionForm;
  onClose: () => void;
  onSaved: (created: boolean) => void;
}

const QuestionEditorModal: React.FC<EditorProps> = ({ subjectId, topics, questionId, initial, onClose, onSaved }) => {
  const [form, setForm] = useState<QuestionForm>(initial);
  const [saving, setSaving] = useState(false);
  const [errors, setErrors] = useState<string[]>([]);

  const set = <K extends keyof QuestionForm>(key: K, value: QuestionForm[K]) =>
    setForm((f) => ({ ...f, [key]: value }));

  const save = async () => {
    const problems = validateForm(form);
    setErrors(problems);
    if (problems.length > 0) return;
    setSaving(true);
    try {
      const body = { ...form, topicId: form.topicId === '' ? null : form.topicId };
      if (questionId == null) {
        await apiClient.post(`/question-bank/subjects/${subjectId}/questions`, body);
      } else {
        await apiClient.put(`/question-bank/questions/${questionId}`, body);
      }
      onSaved(questionId == null);
    } catch (err) {
      setErrors([getApiErrorMessage(err, 'Could not save the question.')]);
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="fixed inset-0 z-50 bg-black/40 flex items-center justify-center p-4" onClick={() => !saving && onClose()}>
      <div className="bg-white rounded-2xl max-w-2xl w-full max-h-[90vh] overflow-y-auto p-5 shadow-xl space-y-4" onClick={(e) => e.stopPropagation()}>
        <div className="flex items-center justify-between">
          <h3 className="text-base font-bold text-[#1E1F20] font-heading">{questionId == null ? 'Add question' : 'Edit question'}</h3>
          <button onClick={onClose} disabled={saving} className="p-1 rounded hover:bg-[#F4F4F2]" aria-label="Close">
            <X className="w-4 h-4" />
          </button>
        </div>

        <div className="grid grid-cols-1 md:grid-cols-3 gap-3">
          <label className="md:col-span-2 text-xs font-semibold text-[#454746] space-y-1">
            <span>Syllabus topic</span>
            <select
              value={form.topicId}
              onChange={(e) => set('topicId', e.target.value === '' ? '' : Number(e.target.value))}
              className="w-full px-3 py-2 rounded-lg border border-[#E2E2DE] bg-white text-xs"
            >
              <option value="">Select a topic</option>
              {topics.map((t) => <option key={t.id} value={t.id}>{topicLabel(t)}</option>)}
            </select>
          </label>
          <div className="text-xs font-semibold text-[#454746] space-y-1">
            <span>Difficulty</span>
            <div className="flex rounded-lg border border-[#E2E2DE] overflow-hidden">
              {DIFFICULTIES.map((d) => (
                <button
                  key={d}
                  type="button"
                  onClick={() => set('difficulty', d)}
                  className={`flex-1 py-2 text-[11px] font-semibold cursor-pointer ${form.difficulty === d ? 'bg-jit-red text-white' : 'bg-white text-[#454746] hover:bg-[#F7F7F4]'}`}
                >
                  {d}
                </button>
              ))}
            </div>
          </div>
        </div>

        <label className="block text-xs font-semibold text-[#454746] space-y-1">
          <span>Question</span>
          <textarea
            value={form.questionText}
            onChange={(e) => set('questionText', e.target.value)}
            rows={3}
            maxLength={2000}
            className="w-full px-3 py-2 rounded-lg border border-[#E2E2DE] text-xs font-normal"
            placeholder="Write the question students will see"
          />
        </label>

        <div className="space-y-2">
          <div className="text-xs font-semibold text-[#454746]">Options <span className="font-normal text-[#737775]">(select the correct one)</span></div>
          {LETTERS.map((l) => (
            <div key={l} className="flex items-center gap-2">
              <input
                type="radio"
                name="correct"
                checked={form.correctOption === l}
                onChange={() => set('correctOption', l)}
                aria-label={`Option ${l} is correct`}
                className="accent-jit-red"
              />
              <span className="text-xs font-bold w-4">{l}</span>
              <input
                value={form[optionKey(l)]}
                onChange={(e) => set(optionKey(l), e.target.value)}
                maxLength={500}
                className={`flex-1 px-3 py-2 rounded-lg border text-xs ${form.correctOption === l ? 'border-academic-green bg-academic-green-light/40' : 'border-[#E2E2DE]'}`}
                placeholder={`Option ${l}`}
              />
            </div>
          ))}
        </div>

        <label className="block text-xs font-semibold text-[#454746] space-y-1">
          <span>Explanation <span className="font-normal text-[#737775]">(optional, shown to students after they submit)</span></span>
          <textarea
            value={form.explanation}
            onChange={(e) => set('explanation', e.target.value)}
            rows={2}
            maxLength={2000}
            className="w-full px-3 py-2 rounded-lg border border-[#E2E2DE] text-xs font-normal"
          />
        </label>

        {errors.length > 0 && (
          <ul className="text-xs text-red-800 bg-red-50 border border-red-200 rounded-lg px-3 py-2 space-y-0.5 list-disc pl-6">
            {errors.map((e, i) => <li key={i}>{e}</li>)}
          </ul>
        )}

        <div className="flex justify-end gap-2">
          <button disabled={saving} onClick={onClose} className="px-4 py-2 rounded-xl text-xs font-semibold border border-[#E2E2DE]">Cancel</button>
          <button disabled={saving} onClick={save} className="px-4 py-2 rounded-xl text-xs font-bold bg-jit-red text-white flex items-center gap-1.5 disabled:opacity-60">
            {saving && <Loader2 className="w-3.5 h-3.5 animate-spin" />}
            {questionId == null ? 'Add question' : 'Save changes'}
          </button>
        </div>
      </div>
    </div>
  );
};

// ---------------------------------------------------------------------------------------------
// CSV import modal

interface ImportProps {
  subjectId: number;
  subjectCode: string;
  topics: TopicInfo[];
  onClose: () => void;
  onImported: (count: number) => void;
}

const ImportCsvModal: React.FC<ImportProps> = ({ subjectId, subjectCode, topics, onClose, onImported }) => {
  const [csv, setCsv] = useState('');
  const [fileName, setFileName] = useState<string | null>(null);
  const [result, setResult] = useState<ImportResult | null>(null);
  const [busy, setBusy] = useState<'validate' | 'import' | null>(null);
  const [error, setError] = useState<string | null>(null);
  const fileRef = useRef<HTMLInputElement>(null);

  const downloadTemplate = () => {
    const blob = new Blob([CSV_TEMPLATE], { type: 'text/csv;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `question-bank-template-${subjectCode}.csv`;
    a.click();
    URL.revokeObjectURL(url);
  };

  const readFile = (file: File) => {
    if (file.size > 1_000_000) {
      setError('The file is larger than 1 MB.');
      return;
    }
    const reader = new FileReader();
    reader.onload = () => {
      setCsv(String(reader.result ?? ''));
      setFileName(file.name);
      setResult(null);
      setError(null);
    };
    reader.readAsText(file);
  };

  const run = async (dryRun: boolean) => {
    setBusy(dryRun ? 'validate' : 'import');
    setError(null);
    try {
      const res = await apiClient.post<ImportResult>(`/question-bank/subjects/${subjectId}/import`, { csv, dryRun });
      if (!dryRun && res.data.imported > 0) {
        onImported(res.data.imported);
        return;
      }
      setResult(res.data);
    } catch (err) {
      setError(getApiErrorMessage(err, 'Could not read the CSV file.'));
    } finally {
      setBusy(null);
    }
  };

  const canImport = result != null && result.errorRows === 0 && result.validRows > 0;

  return (
    <div className="fixed inset-0 z-50 bg-black/40 flex items-center justify-center p-4" onClick={() => !busy && onClose()}>
      <div className="bg-white rounded-2xl max-w-3xl w-full max-h-[90vh] overflow-y-auto p-5 shadow-xl space-y-4" onClick={(e) => e.stopPropagation()}>
        <div className="flex items-center justify-between">
          <h3 className="text-base font-bold text-[#1E1F20] font-heading">Import questions into {subjectCode}</h3>
          <button onClick={onClose} disabled={busy != null} className="p-1 rounded hover:bg-[#F4F4F2]" aria-label="Close">
            <X className="w-4 h-4" />
          </button>
        </div>

        <div className="text-xs text-[#454746] bg-[#F7F7F4] border border-[#E2E2DE] rounded-lg p-3 space-y-1.5">
          <p>
            Columns: <code className="font-mono">topic, question, option_a, option_b, option_c, option_d, correct, explanation, difficulty</code>.
            <strong> topic</strong> is the unit number (e.g. <code>2</code>) or the exact topic title;
            <strong> correct</strong> is A, B, C or D; <strong>difficulty</strong> is EASY, MEDIUM or HARD (blank = MEDIUM).
          </p>
          <p className="text-[#737775]">
            Topics in this subject: {topics.map((t) => topicLabel(t)).join(' · ')}
          </p>
          <button type="button" onClick={downloadTemplate} className="text-jit-red font-semibold flex items-center gap-1 cursor-pointer">
            <Download className="w-3.5 h-3.5" /> Download template
          </button>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <input
            ref={fileRef}
            type="file"
            accept=".csv,text/csv"
            className="hidden"
            onChange={(e) => { const f = e.target.files?.[0]; if (f) readFile(f); e.target.value = ''; }}
          />
          <button
            type="button"
            onClick={() => fileRef.current?.click()}
            className="px-3 py-2 text-xs font-semibold rounded-lg border border-[#E2E2DE] hover:bg-[#F7F7F4] flex items-center gap-1.5 cursor-pointer"
          >
            <Upload className="w-3.5 h-3.5" /> Choose CSV file
          </button>
          <span className="text-[11px] text-[#737775]">{fileName ?? 'or paste the CSV below'}</span>
        </div>

        <textarea
          value={csv}
          onChange={(e) => { setCsv(e.target.value); setResult(null); setFileName(null); }}
          rows={6}
          spellCheck={false}
          className="w-full px-3 py-2 rounded-lg border border-[#E2E2DE] text-[11px] font-mono"
          placeholder="topic,question,option_a,option_b,option_c,option_d,correct,explanation,difficulty"
        />

        {error && (
          <p className="text-xs text-red-800 bg-red-50 border border-red-200 rounded-lg px-3 py-2">{error}</p>
        )}

        {result && (
          <div className="space-y-2">
            <div className={`text-xs rounded-lg px-3 py-2 border flex items-center gap-2 ${result.errorRows === 0
              ? 'bg-academic-green-light border-academic-green/30 text-academic-green-dark'
              : 'bg-amber-50 border-amber-200 text-amber-900'}`}>
              {result.errorRows === 0 ? <CheckCircle2 className="w-4 h-4" /> : <FileWarning className="w-4 h-4" />}
              {result.errorRows === 0
                ? `All ${result.validRows} rows are valid and ready to import.`
                : `${result.errorRows} row${result.errorRows === 1 ? ' has' : 's have'} problems. Fix them and validate again; nothing is imported until every row is valid.`}
            </div>
            <div className="max-h-64 overflow-y-auto border border-[#E2E2DE] rounded-lg">
              <table className="w-full text-[11px]">
                <thead className="bg-[#F7F7F4] text-[#737775] sticky top-0">
                  <tr>
                    <th className="text-left px-2 py-1.5 w-12">Line</th>
                    <th className="text-left px-2 py-1.5">Topic</th>
                    <th className="text-left px-2 py-1.5">Question</th>
                    <th className="text-left px-2 py-1.5 w-14">Answer</th>
                    <th className="text-left px-2 py-1.5">Status</th>
                  </tr>
                </thead>
                <tbody>
                  {result.rows.map((r) => (
                    <tr key={r.line} className={`border-t border-[#EDEDEA] align-top ${r.errors.length ? 'bg-red-50/50' : ''}`}>
                      <td className="px-2 py-1.5 text-[#737775]">{r.line}</td>
                      <td className="px-2 py-1.5">{r.topic ?? '-'}</td>
                      <td className="px-2 py-1.5 max-w-xs truncate" title={r.question ?? ''}>{r.question ?? '-'}</td>
                      <td className="px-2 py-1.5">{r.correctOption ?? '-'}</td>
                      <td className="px-2 py-1.5">
                        {r.errors.length === 0
                          ? <span className="text-academic-green-dark font-semibold">OK</span>
                          : <ul className="text-red-800 space-y-0.5">{r.errors.map((e, i) => <li key={i}>{e}</li>)}</ul>}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        )}

        <div className="flex justify-end gap-2">
          <button disabled={busy != null} onClick={onClose} className="px-4 py-2 rounded-xl text-xs font-semibold border border-[#E2E2DE]">Cancel</button>
          <button
            disabled={busy != null || !csv.trim()}
            onClick={() => run(true)}
            className="px-4 py-2 rounded-xl text-xs font-semibold border border-[#E2E2DE] flex items-center gap-1.5 disabled:opacity-60"
          >
            {busy === 'validate' && <Loader2 className="w-3.5 h-3.5 animate-spin" />} Validate
          </button>
          <button
            disabled={busy != null || !canImport}
            onClick={() => run(false)}
            className="px-4 py-2 rounded-xl text-xs font-bold bg-jit-red text-white flex items-center gap-1.5 disabled:opacity-60"
          >
            {busy === 'import' && <Loader2 className="w-3.5 h-3.5 animate-spin" />}
            Import {canImport ? result?.validRows : ''} question{result?.validRows === 1 ? '' : 's'}
          </button>
        </div>
      </div>
    </div>
  );
};
