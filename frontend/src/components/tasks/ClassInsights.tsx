import { useEffect, useRef, useState } from 'react';
import { ChartNoAxesCombined, Sparkles } from 'lucide-react';
import { matchesInsight } from '../../services/academicUpdates';
import apiClient, { getApiErrorMessage } from '../../services/apiClient';

type Topic = { id: number; title: string; latest: number; consecutiveLows: number };
type Student = {
  id: number; name: string; roll: string; gaps: Topic[]; risk: string; reasons: string[];
  forecast: number | null; examDays: number; attendance: number | null; sessions: number;
};
type Report = {
  target: number; pass: number; students: Student[]; predictionsChecked: number; meanAbsoluteError: number | null;
  topics: { id: number; title: string; assessed: number; below: number; repeated: number; average: number }[];
};
export type Practice = { title: string; instructions: string; generated: boolean; aiModelUsed?: string | null; topic: Topic; studentId: number };
const percent = (n: number) => Number(n.toFixed(1)) + '%';
const pill = 'rounded-lg border border-[#DDD] px-3 py-2 text-xs font-semibold aria-pressed:bg-[#202522] aria-pressed:text-white';

export function ClassInsights({ subjectId, onDraft }: { subjectId: number; onDraft: (p: Practice) => void }) {
  const [open, setOpen] = useState(false);
  return <section className="rounded-2xl border border-[#E2E2DE] bg-white text-sm">
    <button className="flex w-full items-center gap-3 p-5 text-left" aria-expanded={open} onClick={() => setOpen(!open)}>
      <ChartNoAxesCombined className="text-jit-red" size={22} />
      <span className="flex-1"><strong>Class insights</strong>
        <span className="block text-xs text-[#656965] mt-1">Learning gaps, academic risk and AI practice drafts</span></span>
      <span className="text-xs font-semibold">{open ? 'Hide' : 'View report'}</span>
    </button>
    {open && <ReportView subjectId={subjectId} onDraft={onDraft} />}
  </section>;
}

function ReportView({ subjectId, onDraft }: { subjectId: number; onDraft: (p: Practice) => void }) {
  const [report, setReport] = useState<Report>();
  const [error, setError] = useState('');
  const [topicId, setTopicId] = useState(0);
  const [risk, setRisk] = useState('');
  const [query, setQuery] = useState('');
  const [pending, setPending] = useState('');
  const request = useRef<AbortController | null>(null);
  useEffect(() => {
    const controller = new AbortController();
    apiClient.get<Report>('/faculty/class-insights', { params: { subjectId }, signal: controller.signal })
      .then(res => setReport(res.data))
      .catch(err => { if (!controller.signal.aborted) setError(getApiErrorMessage(err, 'Could not load insights.')); });
    return () => { controller.abort(); request.current?.abort(); };
  }, [subjectId]);

  async function generate(studentId: number, topic: Topic) {
    const controller = new AbortController();
    request.current = controller;
    setPending(studentId + '-' + topic.id);
    setError('');
    try {
      const res = await apiClient.post<Practice>('/faculty/class-insights/draft', null, {
        params: { subjectId, studentId, topicId: topic.id }, signal: controller.signal,
      });
      if (!controller.signal.aborted) onDraft({ ...res.data, studentId, topic });
    } catch (err) {
      if (!controller.signal.aborted) setError(getApiErrorMessage(err, 'Could not generate practice.'));
    } finally { if (!controller.signal.aborted) setPending(''); }
  }

  if (!report) return <p role="status" className="px-5 pb-5">{error || 'Checking class results…'}</p>;
  const { students, topics, target, pass } = report;
  const shown = students.filter(s => matchesInsight(s, topicId, risk, query));
  const followUp = students.filter(s => s.reasons.length).length;
  return <div className="px-5 pb-5 space-y-4">
    <div className="rounded-xl bg-[#F6F7F4] p-4">
      <strong>{followUp} of {students.length} students flagged for follow-up</strong>
      <p className="mt-1 text-xs">{topics[0]?.below
        ? topics[0].title + ' affects the most students. ' + topics[0].below + ' of ' + topics[0].assessed + ' assessed scored below ' + percent(target) + '.'
        : topics.length ? 'All latest topic results meet the target.' : 'No scored topic results yet.'}</p>
    </div>
    <div className="flex flex-wrap gap-2">
      <button className={pill} aria-pressed={!topicId} onClick={() => setTopicId(0)}>All students</button>
      {topics.map(t => <button key={t.id} className={pill + ' text-left disabled:opacity-60'} disabled={!t.below}
        aria-pressed={topicId === t.id} onClick={() => setTopicId(topicId === t.id ? 0 : t.id)}>
        {t.title} · {t.below}/{t.assessed} below target
        <span className="block mt-1 font-normal">{t.repeated} repeated · {percent(t.average)} average</span>
      </button>)}
    </div>
    <details className="text-xs text-[#565C59] leading-5">
      <summary className="cursor-pointer font-semibold">How to read these estimates</summary>
      Latest topic results include reassessments. Repeated means at least two consecutive scores below {percent(target)}.
      Forecasts estimate the next exam score from the last two or three exam days, weighting recent days more heavily.
      High risk flags a forecast below {percent(pass)}, critically low attendance or multiple weak topics.
      Review flags include missed assessments, low attendance, weak topics or a forecast below target.
      Use these signals to start a conversation. They are provisional and do not determine grades.
      <p>{report.meanAbsoluteError == null ? 'No historical forecasts to check yet.'
        : 'Average absolute error across ' + report.predictionsChecked + ' past estimates was ' + report.meanAbsoluteError.toFixed(1) + ' percentage points.'}</p>
    </details>
    <p className="text-xs text-[#565C59]">Draft AI task sends the subject, topic, latest score, target and number of consecutive low results to the configured provider. Review the draft before assigning.</p>
    <div className="flex flex-wrap gap-2">
      <select className="rounded-lg border border-[#DDD] p-2 text-sm" aria-label="Academic risk" value={risk} onChange={e => setRisk(e.target.value)}>
        <option value="">All risk levels</option>
        {['High', 'Review', 'Insufficient data', 'On track'].map(level => <option key={level}>{level}</option>)}
      </select>
      <input type="search" value={query} onChange={e => setQuery(e.target.value)} aria-label="Find student in report"
      className="flex-1 min-w-40 rounded-lg border border-[#DDD] p-2 text-sm" placeholder="Find a student by name or roll number" />
    </div>
    {error && <p role="alert" className="text-jit-red">{error}</p>}
    <div className="max-h-[32rem] overflow-y-auto divide-y divide-[#EEE]">
      {!shown.length && <p>No matching students.</p>}
      {shown.map(s => <article key={s.id} className="grid gap-3 py-4 sm:grid-cols-2 text-xs">
        <div className="space-y-1">
          <strong className="text-sm">{s.name} · {s.roll}</strong>
          <p className={s.risk === 'High' ? 'text-jit-red' : s.risk === 'Review' ? 'text-amber-800' : ''}>
            <b>{s.risk}</b> {s.reasons.join(' · ')}</p>
          <p>Next exam estimate {s.forecast == null ? 'unavailable' : percent(s.forecast)} ({s.examDays} exam days)</p>
          <p>Attendance {s.attendance == null ? 'unavailable' : percent(s.attendance)} ({s.sessions} sessions)</p>
        </div>
        <div className="space-y-2">
          {s.gaps.filter(t => !topicId || topicId === t.id).map(t => <div key={t.id} className="flex flex-wrap items-center gap-2">
            <span className="flex-1">{t.title} · {percent(t.latest)}<br />{t.consecutiveLows === 1 ? 'One result below target' : t.consecutiveLows + ' consecutive results below target'}</span>
            <button className={pill + ' flex items-center gap-1 disabled:opacity-50'} disabled={!!pending}
              onClick={() => generate(s.id, t)}><Sparkles size={14} />
              {pending === s.id + '-' + t.id ? 'Drafting…' : 'Draft AI task'}</button>
          </div>)}
        </div>
      </article>)}
    </div>
  </div>;
}
