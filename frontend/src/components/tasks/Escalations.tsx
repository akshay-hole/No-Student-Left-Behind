import { useEffect, useState } from 'react';
import { AlertTriangle } from 'lucide-react';
import apiClient, { getApiErrorMessage } from '../../services/apiClient';

interface Escalation {
  taskId: number;
  title: string;
  student: string;
  rollNumber: string;
  department: string;
  subject: string;
  teacher: string;
  reason: string;
  dueDate: string;
  at: string;
}

export default function Escalations() {
  const [items, setItems] = useState<Escalation[]>();
  const [error, setError] = useState('');
  const [revision, setRevision] = useState(0);
  useEffect(() => {
    const controller = new AbortController();
    apiClient.get<Escalation[]>('/admin/task-escalations', { signal: controller.signal })
      .then(res => { setItems(res.data); setError(''); })
      .catch(err => { if (!controller.signal.aborted) setError(getApiErrorMessage(err, 'Unable to load escalations.')); });
    return () => controller.abort();
  }, [revision]);

  return <section className="rounded-2xl border border-[#E2E2DE] bg-white p-5 space-y-4">
    <div className="flex flex-wrap gap-3 justify-between">
      <h2 className="font-bold text-lg flex items-center gap-2"><AlertTriangle size={20} className="text-jit-red" />Task Escalations</h2>
      <button className="text-xs font-semibold border rounded-lg px-3 py-2" onClick={() => setRevision(r => r + 1)}>Refresh</button>
    </div>
    <p className="text-sm text-[#666]">Follow up with the faculty member listed below. Tasks leave this queue when the student submits work.</p>
    {error ? <p role="alert">{error}</p> : !items ? <p>Loading…</p> : !items.length ? <p>No overdue tasks flagged for follow-up.</p> :
      items.map(item => <article key={item.taskId} className="border-t pt-4 space-y-1 text-sm break-words">
        <p className="text-xs text-[#666]">{item.department} · {item.subject} · Due {item.dueDate}</p>
        <h3 className="font-bold">{item.student} ({item.rollNumber}) · {item.title}</h3>
        <p>{item.reason}</p>
        <p className="text-xs text-[#666]">Flagged by {item.teacher} · {new Date(item.at).toLocaleString()}</p>
      </article>)}
  </section>;
}
