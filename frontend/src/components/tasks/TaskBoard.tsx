import { useEffect, useState, type FormEvent } from 'react';
import { ClipboardCheck, Plus, RefreshCw, Download, ChevronDown } from 'lucide-react';
import { toast } from 'sonner';
import { ClassInsights, type Practice } from './ClassInsights';
import { UnpublishedAssignments } from './UnpublishedAssignments';
import { assignmentGroups, assignmentKey, assignmentKind, matchesAssignment } from '../../services/academicUpdates';
import apiClient, { getApiErrorMessage } from '../../services/apiClient';
import type { AssignedSubjectItem } from '../faculty/TeachingAssignmentsCard';

type Student = { id: number; name: string; rollNumber: string };
type Activity = { id: number; actor: string; action: string; notes?: string; url?: string; filename?: string; at: string };
type Task = {
  assignmentId?: number | null; category?: string; questions?: string[];
  id: number; student: string; studentId: number; rollNumber: string; subject: string; topic?: string;
  title: string; instructions: string; type: string; mode: string; priority: string; dueDate: string;
  points: number; assignedBy?: string; status: string; overdue: boolean; createdAt: string;
  submittedAt?: string; completedAt?: string; verifiedBy?: string; feedback?: string; history: Activity[];
};
const modes: Record<string, string> = {
  FILE: 'PDF or photo', LINK: 'Project link', PHYSICAL: 'Physical notebook',
  DEMO: 'Practical demonstration', CERTIFICATE: 'Certificate', QUIZ: 'Short-answer quiz',
};
const labels: Record<string, string> = {
  PENDING: 'Pending', IN_PROGRESS: 'In progress', NEEDS_REVISION: 'Needs revision',
  SUBMITTED_FOR_REVIEW: 'Submitted', UNDER_REVIEW: 'Under review', COMPLETED: 'Completed',
};
const actions: Record<string, string> = {
  ASSIGNED: 'Assigned', REVIEW_STARTED: 'Review started', STARTED: 'Started', SUBMITTED: 'Submitted', REMIND: 'Reminder',
  ESCALATE: 'Escalated', VERIFIED: 'Verified', RETURNED: 'Returned for revision',
};
const field = 'mt-1 block w-full rounded-lg border border-[#DADBD7] bg-white p-2.5 text-sm text-[#1E1F20] focus:ring-2 focus:ring-jit-red/20';
const button = 'rounded-lg px-3.5 py-2 text-xs font-semibold border border-[#DADBD7] bg-white hover:bg-[#F7F7F4] disabled:opacity-50';
const primary = 'rounded-lg px-4 py-2 text-xs font-bold text-white bg-jit-red hover:bg-jit-red-hover disabled:opacity-50';
const when = (value: string) => new Date(value).toLocaleString(undefined, { dateStyle: 'medium', timeStyle: 'short' });

function CreateTask({ course, focus, done, draft }: { draft?: Practice; course: AssignedSubjectItem; focus: number; done: () => void }) {
  const [students, setStudents] = useState<Student[]>();
  const [mode, setMode] = useState('FILE');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  useEffect(() => {
    const controller = new AbortController();
    apiClient.get<Student[]>('/faculty/students-by-subject/' + course.subjectId, { signal: controller.signal })
      .then(res => setStudents(res.data))
      .catch(err => { if (!controller.signal.aborted) setError(getApiErrorMessage(err, 'Could not load the class.')); });
    return () => controller.abort();
  }, [course.subjectId]);

  async function assign(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const values = Object.fromEntries(new FormData(event.currentTarget));
    setBusy(true);
    try {
      await apiClient.post('/faculty/work', {
        ...values, subjectId: course.subjectId, studentId: Number(values.studentId),
        topicId: Number(values.topicId) || null, points: Number(values.points), mode,
      });
      toast.success('Task assigned.');
      done();
    } catch (err) {
      setError(getApiErrorMessage(err, 'Could not assign task.'));
    } finally { setBusy(false); }
  }

  const missing = focus && students && !students.some(s => Number(s.id) === focus);
  return <form onSubmit={assign} className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3 rounded-xl border border-[#DDD] bg-white p-5 text-xs font-semibold">
    <h3 className="col-span-full text-base">Assign work · {course.subjectName}</h3>
    {draft && <p className="col-span-full rounded-lg bg-amber-50 p-3 text-amber-900">
      {draft.generated ? (draft.aiModelUsed ? 'Draft by ' + draft.aiModelUsed : 'AI draft') : 'AI unavailable or response invalid. Using a practice template'} · {draft.topic.title}
      {' · '}Latest result {Number(draft.topic.latest.toFixed(1))}%. Review and edit before assigning.
    </p>}
    {missing ? <p className="col-span-full text-jit-red">This student is outside the selected roster. Choose another subject above.</p> : null}
    {students && <label>Student
      <select name="studentId" required defaultValue={focus || ''} className={field}>
        <option value="">Select student</option>
        {students.filter(s => !focus || Number(s.id) === focus).map(s => <option key={s.id} value={s.id}>{s.rollNumber} · {s.name}</option>)}
      </select>
    </label>}
    <label>Topic<select name="topicId" defaultValue={draft?.topic.id ?? ""} className={field}><option value="">Whole subject</option>
      {draft && !course.topics?.some(t => t.id === draft.topic.id) && <option value={draft.topic.id}>{draft.topic.title}</option>}
      {course.topics?.map(t => <option value={t.id} key={t.id}>{t.title}</option>)}</select></label>
    <label>Task type<input required name="type" defaultValue={draft ? "Remedial practice" : ""} maxLength={80} placeholder="Written practice, lab, revision…" className={field} /></label>
    <label className="col-span-full">Title<input name="title" defaultValue={draft?.title} required maxLength={180} className={field} /></label>
    <label className="col-span-full">{mode === 'QUIZ' ? 'Quiz question' : 'Instructions and completion criteria'}
      <textarea name="instructions" defaultValue={draft?.instructions} required maxLength={4000} rows={3} className={field} /></label>
    <label>Proof required<select value={mode} onChange={e => setMode(e.target.value)} className={field}>
      {Object.entries(modes).map(([k,v]) => <option key={k} value={k}>{v}</option>)}</select></label>
    <label>Due date<input required name="dueDate" type="date" className={field} /></label>
    <label>Priority<select name="priority" defaultValue="MEDIUM" className={field}>
      {['HIGH','MEDIUM','LOW'].map(p => <option key={p}>{p}</option>)}</select></label>
    <label>Advisory points<input name="points" type="number" min={0} max={1000} defaultValue={0} required className={field} /></label>
    {mode === 'QUIZ' && <label>Correct answer · exact match ignoring case
      <input name="answer" required maxLength={255} autoComplete="off" className={field} /></label>}
    {error && <p role="alert" className="col-span-full text-jit-red">{error}</p>}
    <div className="col-span-full"><button disabled={busy || !students?.length || !!missing} className={primary}>Assign task</button></div>
  </form>;
}

async function download(event: Activity) {
  try {
    const res = await apiClient.get<Blob>('/tasks/evidence/' + event.id, { responseType: 'blob' });
    const link = document.createElement('a');
    link.href = URL.createObjectURL(res.data);
    link.download = event.filename!;
    link.click();
    URL.revokeObjectURL(link.href);
  } catch { toast.error('Unable to download evidence.'); }
}

function Details({ task, faculty, refresh }: { task: Task; faculty: boolean; refresh: () => void }) {
  const [busy, setBusy] = useState(false);
  const [feedback, setFeedback] = useState('');
  const [error, setError] = useState('');
  const submitted = task.status === 'SUBMITTED_FOR_REVIEW' || task.status === 'UNDER_REVIEW';
  const finished = task.status === 'COMPLETED';
  const file = ['FILE','CERTIFICATE'].includes(task.mode);
  const latest = task.history.find(event => event.action === 'SUBMITTED');

  async function send(action: string, form?: FormData) {
    setBusy(true);
    setError('');
    try {
      if (faculty) {
        await apiClient.post('/faculty/work/' + task.id + '/review', { action, feedback, submissionId: latest?.id });
      } else {
        await apiClient.post('/students/work/' + task.id + '/' + action, form,
          form ? { headers: { 'Content-Type': 'multipart/form-data' } } : undefined);
      }
      toast.success(({ BEGIN_REVIEW: 'Review started.', APPROVE: 'Task verified.', RETURN: 'Returned for revision.', REMIND: 'Reminder added to student tasks.',
        ESCALATE: 'Flagged for follow-up.', start: 'Task started.', submit: 'Submission recorded.' } as Record<string,string>)[action]);
      refresh();
    } catch (err) { setError(getApiErrorMessage(err, 'Could not save this action.')); }
    finally { setBusy(false); }
  }

  return <div className="border-t border-[#ECECE8] bg-[#FAFAF8] p-4 sm:p-5 grid gap-5 lg:grid-cols-2 text-sm">
    <div className="space-y-3 min-w-0">
      <p className="text-xs text-[#666]">{task.type.replaceAll('_', ' ')} · {task.priority} priority · {task.points} pts · {modes[task.mode]}</p>
      <p className="whitespace-pre-wrap break-words">{task.instructions}</p>
      {!!task.questions?.length && <div>
        <h4 className="mb-2 text-xs font-bold uppercase tracking-wide text-[#676C69]">Questions ({task.questions.length})</h4>
        <ol className="list-decimal space-y-2 pl-5">{task.questions.map((q, i) =>
          <li key={i} className="whitespace-pre-wrap break-words pl-1">{q}</li>)}</ol>
      </div>}
      {task.assignedBy && <p className="text-xs">Assigned by {task.assignedBy}</p>}
      {task.verifiedBy && <p className="font-semibold text-academic-green-dark">Verified by {task.verifiedBy}</p>}
      {task.feedback && <p className="p-3 rounded-lg bg-white border break-words">Feedback · {task.feedback}</p>}
      {!faculty && !submitted && !finished && <form className="space-y-3" onSubmit={e => {
        e.preventDefault(); void send('submit', new FormData(e.currentTarget));
      }}>
        {file && <label className="block">PDF, JPEG or PNG · up to 5 MB
          <input name="file" type="file" required accept=".pdf,.jpg,.jpeg,.png" className={field} /></label>}
        {task.mode === 'LINK' && <label className="block">Project link
          <input name="url" type="url" required placeholder="https://" maxLength={2048} className={field} /></label>}
        <label className="block">{task.mode === 'QUIZ' ? 'Your answer' : file || task.mode === 'LINK' ? 'Notes (optional)' : 'Describe what you handed in or demonstrated, when and to whom'}
          <textarea required={!file && task.mode !== 'LINK'} name="notes" rows={2} maxLength={2000} className={field} /></label>
        <div className="flex flex-wrap gap-2">
          {task.status === 'PENDING' && <button type="button" disabled={busy} onClick={() => send('start')} className={button}>Start task</button>}
          <button className={primary} disabled={busy}>{task.mode === 'QUIZ' ? 'Check answer' : task.status === 'NEEDS_REVISION' ? 'Resubmit work' : 'Submit for review'}</button>
        </div>
      </form>}
      {faculty && !finished && <div className="space-y-3">
        <label className="block">{submitted ? 'Review comments (required)' : task.overdue ? 'Message · include a reason for department escalation (visible to student)' : 'Message to student'}
          <textarea className={field} maxLength={255} value={feedback} onChange={e => setFeedback(e.target.value)} /></label>
        <div className="flex flex-wrap gap-2">{submitted ? <>
          {task.status === 'SUBMITTED_FOR_REVIEW' && <button className={button} disabled={busy} onClick={() => send('BEGIN_REVIEW')}>Begin review</button>}
          <button className={primary} disabled={busy || !feedback.trim()} onClick={() => send('APPROVE')}>Mark completed</button>
          <button className={button} disabled={busy || !feedback.trim()} onClick={() => send('RETURN')}>Return for revision</button>
        </> : <>
          <button disabled={busy} className={button} onClick={() => send('REMIND')}>Remind student</button>
          {task.overdue && <button disabled={busy || !feedback.trim()} className={button} onClick={() => send('ESCALATE')}>Escalate to department</button>}
        </>}</div>
      </div>}
      {error && <p role="alert" className="text-jit-red">{error}</p>}
    </div>
    <div className="min-w-0">
      <h4 className="text-xs font-bold uppercase tracking-wide text-[#676C69]">Evidence and activity</h4>
      <ol className="mt-3 space-y-2 max-h-80 overflow-auto">
        {task.history.map(event => <li key={event.id ?? 'legacy'} className="rounded-lg border bg-white p-3 text-xs break-words">
          <strong>{actions[event.action]} · {event.actor}</strong>
          <div className="mt-1 text-[#666]">{when(event.at)}</div>
          {event.notes && <p className="mt-2 whitespace-pre-wrap">{event.notes}</p>}
          {event.url && <a className="block mt-2 underline text-jit-red" href={event.url} target="_blank" rel="noopener noreferrer">{event.url}</a>}
          {event.filename && <button onClick={() => download(event)} className="mt-2 inline-flex items-center gap-2 underline text-jit-red">
            <Download size={15} />{event.filename}</button>}
        </li>)}
        {task.createdAt && <li className="text-xs text-[#666]">Created {when(task.createdAt)}</li>}
      </ol>
    </div>
  </div>;
}

export function TaskBoard({ faculty = false }: { faculty?: boolean }) {
  const [courses, setCourses] = useState<AssignedSubjectItem[]>();
  const [subject, setSubject] = useState(0);
  const [focus, setFocus] = useState(() => faculty ? Number(new URLSearchParams(location.search).get('student')) || 0 : 0);
  const [draft, setDraft] = useState<Practice>();
  const [creating, setCreating] = useState(!!focus);
  const [revision, setRevision] = useState(0);
  const [filter, setFilter] = useState('ALL');
  const [kind, setKind] = useState('All');
  const [group, setGroup] = useState('');
  const [query, setQuery] = useState('');
  const [result, setResult] = useState<{ key: string; tasks: Task[]; error?: string }>();
  const [courseError, setCourseError] = useState('');
  const course = courses?.find(c => c.subjectId === subject) ?? courses?.[0];
  const subjectId = course?.subjectId;
  const key = String(subjectId) + ':' + revision;

  useEffect(() => {
    if (!faculty) return;
    const controller = new AbortController();
    apiClient.get<AssignedSubjectItem[]>('/faculty/my-subjects', { signal: controller.signal })
      .then(res => setCourses([...new Map(res.data.map(c => [c.subjectId,c])).values()]))
      .catch(err => { if (!controller.signal.aborted) setCourseError(getApiErrorMessage(err, 'Could not load subjects.')); });
    return () => controller.abort();
  }, [faculty]);

  useEffect(() => {
    if (faculty && !subjectId) return;
    const controller = new AbortController();
    const url = faculty ? '/faculty/work?subjectId=' + subjectId : '/students/work';
    apiClient.get<Task[]>(url, { signal: controller.signal })
      .then(res => { if (!controller.signal.aborted) setResult({ key, tasks: res.data }); })
      .catch(err => { if (!controller.signal.aborted) setResult({ key, tasks: [], error: getApiErrorMessage(err, 'Could not load assignments.') }); });
    return () => controller.abort();
  }, [faculty, key, subjectId]);

  const refresh = () => setRevision(r => r + 1);
  const current = result?.key.startsWith(String(subjectId) + ':') ? result : undefined;
  const tasks = current?.tasks ?? [];
  const byKind = tasks.filter(t => kind === 'All' || assignmentKind(t.category, t.assignedBy) === kind);
  const groups = assignmentGroups(byKind);
  const selected = groups.get(group);
  const filtered = selected ? byKind.filter(t => assignmentKey(t) === group) : byKind;
  const options = { ALL: 'All work', OVERDUE: 'Overdue', ESCALATED: 'Escalated', ...labels };
  const shown = filtered.filter(t => matchesAssignment(t, filter) && [t.title,t.student,t.rollNumber,t.topic,t.subject].join(' ').toLowerCase().includes(query.trim().toLowerCase()));
  const error = courseError || current?.error;
  return <section className="space-y-4 text-[#1E1F20]">
    <div className="rounded-2xl border border-[#E2E2DE] bg-white p-5 space-y-4">
      <div className="flex flex-wrap justify-between gap-3 items-center">
        <div><h2 className="text-lg font-bold flex items-center gap-2"><ClipboardCheck size={21} className="text-jit-red" />
          {faculty ? 'Task Review' : 'My Assignments'}</h2>
          <p className="mt-1 text-xs text-[#656965]">{faculty ? 'Select an assignment to see who submitted, who completed it and who missed the deadline.' : 'Open a task to submit proof, read feedback or review previous attempts.'}</p>
        </div>
        <div className="flex gap-2">
          <button className={button} onClick={refresh} aria-label="Refresh tasks"><RefreshCw size={16} /></button>
          {faculty && course && <button className={primary} onClick={() => { setDraft(undefined); setFocus(0); setCreating(!creating); }}>
            {creating ? 'Cancel' : <><Plus className="inline" size={15} /> Assign task</>}
          </button>}
        </div>
      </div>
      <div className="flex flex-wrap gap-3">
        {faculty && <select aria-label="Subject" className={field + ' flex-1 min-w-44'} value={subjectId ?? ''} onChange={e => {
          if (draft) { setFocus(0); setCreating(false); setDraft(undefined); }
          setSubject(Number(e.target.value)); setGroup(''); setQuery(''); setFilter('ALL'); setKind('All');
        }}>
          {courses?.map(c => <option key={c.subjectId} value={c.subjectId}>{c.subjectCode} · {c.subjectName}</option>)}
        </select>}
        <select aria-label="Assignment type" className={field + ' flex-1 min-w-40'} value={kind} onChange={e => {
          setKind(e.target.value); setGroup(''); setFilter('ALL');
        }}>
          <option value="All">All assignment types</option>
          <option value="General">General assignments</option>
          <option value="Remedial">Remedial assignments</option>
          <option value="Individual">Individual tasks</option>
        </select>
        <input type="search" className={field + ' flex-1 min-w-40'} placeholder={faculty ? 'Search student, roll number or task' : 'Search subject or task'}
          aria-label="Search assignments" value={query} onChange={e => setQuery(e.target.value)} />
      </div>
      {faculty && groups.size > 0 && <div className="rounded-xl border border-[#E5E5DF] bg-[#FAFAF8] p-3">
        <label className="block text-xs font-semibold">Track assignment
          <select className={field} value={selected ? group : ''} onChange={e => { setGroup(e.target.value); setFilter('ALL'); setQuery(''); }}>
            <option value="">All assignments in this view</option>
            {Array.from(groups, ([id, g]) => <option key={id} value={id}>
              {g.title} · {id.startsWith('upload-') ? 'Upload #' + id.slice(7) : 'Task #' + id.slice(5)} · {g.total} assigned
            </option>)}
          </select>
        </label>
        {selected && <dl className="mt-3 grid grid-cols-2 gap-3 sm:grid-cols-4">
          {Object.entries({ Assigned: selected.total, 'Awaiting review': selected.submitted, Completed: selected.completed, Overdue: selected.overdue }).map(([name, value]) =>
            <div key={name}><dt className="text-xs text-[#656965]">{name}</dt><dd className="text-xl font-bold">{value}</dd></div>)}
        </dl>}
      </div>}
      <div className="flex flex-wrap gap-2">
        {Object.entries(options).map(([code,label]) => <button key={code} aria-pressed={filter === code}
          onClick={() => setFilter(code)} className={'px-3 py-1.5 rounded-full text-xs font-semibold ' + (code === filter ? 'bg-[#202522] text-white' : 'bg-[#F4F4F1] text-[#555955]')}>
          {label} · {filtered.filter(t => matchesAssignment(t, code)).length}</button>)}
      </div>
    </div>
    {faculty && course && !creating && <UnpublishedAssignments key={key} subjectId={course.subjectId} subjectName={course.subjectName} onPublished={id => {
      setKind('General'); setGroup('upload-' + id); setQuery(''); setFilter('ALL'); refresh();
    }} />}
    {faculty && course && !creating && <ClassInsights key={key} subjectId={course.subjectId} onDraft={practice => {
      setDraft(practice); setFocus(practice.studentId); setCreating(true);
    }} />}
    {faculty && course && creating && <CreateTask draft={draft} key={course.subjectId} course={course} focus={focus} done={() => {
      setDraft(undefined); setCreating(false); setFocus(0); setQuery(''); setFilter('ALL'); setGroup(''); setKind('All'); refresh();
    }} />}
    {error ? <p role="alert" className="p-4 bg-white rounded-xl text-jit-red">{error}</p> :
      faculty && courses?.length === 0 ? <p>No active teaching allocations.</p> :
      !current ? <p className="text-sm p-4">Loading assignments…</p> :
      !shown.length ? <p className="text-sm text-[#676C69] text-center p-5 rounded-xl border border-dashed bg-white">
        {tasks.length ? 'No assignments match these filters.' : 'No assignments yet.'}</p> :
      shown.map(task => <details key={task.id} className="group rounded-xl bg-white border border-[#E2E2DE] overflow-hidden">
        <summary className="flex flex-wrap cursor-pointer items-center gap-3 px-5 py-4">
          <div className="flex-1 min-w-44 break-words">
            <p className="text-xs text-[#676C69]">{assignmentKind(task.category, task.assignedBy)} · {faculty ? task.student + ' · ' + task.rollNumber : task.subject}{task.topic && ' · ' + task.topic}</p>
            <h3 className="font-semibold mt-1">{task.title}</h3>
            {task.history[0]?.action === 'REMIND' && <p className="text-xs mt-1 text-jit-red">Reminder · {task.history[0].notes}</p>}
          </div>
          <span className={'text-xs font-medium ' + (task.overdue ? 'text-jit-red' : 'text-[#676C69]')}>
            {matchesAssignment(task, 'ESCALATED') ? 'Escalated · ' : task.overdue ? 'Overdue · ' : task.dueDate ? 'Due ' : ''}{task.dueDate}</span>
          <span className={'text-xs font-semibold px-3 py-1.5 rounded-full ' + (task.status === 'COMPLETED' ? 'bg-green-50 text-green-800' :
            (task.status === 'SUBMITTED_FOR_REVIEW' || task.status === 'UNDER_REVIEW') ? 'bg-blue-50 text-blue-800' : 'bg-amber-50 text-amber-900')}>
            {labels[task.status] ?? task.status}</span>
          <ChevronDown size={17} className="group-open:rotate-180" />
        </summary>
        <Details key={task.history[0]?.id ?? task.id} task={task} faculty={faculty} refresh={refresh} />
      </details>)}
  </section>;
}
