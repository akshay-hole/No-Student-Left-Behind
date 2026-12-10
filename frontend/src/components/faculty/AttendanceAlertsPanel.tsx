import React, { useEffect, useMemo, useState } from 'react';
import { AlertTriangle, Loader2, Search, Download, RefreshCw, CheckCircle2 } from 'lucide-react';
import apiClient, { getApiErrorMessage } from '../../services/apiClient';

type Level = 'CRITICAL' | 'WARNING' | 'WATCH';

interface AlertItem { level: Level; code: string; text: string }

interface AlertRow {
  studentProfileId: number;
  name: string;
  rollNumber: string | null;
  department: string | null;
  division: string | null;
  subjectId: number;
  subjectCode: string;
  subjectName: string;
  held: number;
  attended: number;
  percentage: number | null;
  classesNeeded: number;
  absenceStreak: number;
  level: Level;
  alerts: AlertItem[];
}

interface AlertsResponse {
  thresholdPercentage: number;
  criticalPercentage: number;
  minSessions: number;
  streakLimit: number;
  counts: Record<Level, number>;
  studentsFlagged: number;
  alerts: AlertRow[];
}

const LEVEL_STYLE: Record<Level, { pill: string; label: string }> = {
  CRITICAL: { pill: 'bg-jit-red text-white', label: 'Critical' },
  WARNING: { pill: 'bg-amber-100 text-amber-900', label: 'Warning' },
  WATCH: { pill: 'bg-[#EFEFEC] text-[#454746]', label: 'Watch' },
};

const csvCell = (v: string | number | null | undefined) => {
  const s = v == null ? '' : String(v);
  return /[",\r\n]/.test(s) ? `"${s.replace(/"/g, '""')}"` : s;
};

/** Per-subject early-warning list for the caller's classes (FR-FAC-04). */
export const AttendanceAlertsPanel: React.FC = () => {
  const [data, setData] = useState<AlertsResponse | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [level, setLevel] = useState<Level | 'ALL'>('ALL');
  const [subject, setSubject] = useState<string>('ALL');
  const [search, setSearch] = useState('');

  const load = async () => {
    setLoading(true);
    setError(null);
    try {
      const res = await apiClient.get<AlertsResponse>('/attendance/alerts');
      setData(res.data);
    } catch (err) {
      setError(getApiErrorMessage(err, 'Could not load attendance alerts.'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { load(); }, []);

  const subjects = useMemo(() => {
    const m = new Map<string, string>();
    (data?.alerts ?? []).forEach((r) => m.set(String(r.subjectId), `${r.subjectCode} · ${r.subjectName}`));
    return [...m.entries()].sort((a, b) => a[1].localeCompare(b[1]));
  }, [data]);

  const rows = useMemo(() => {
    const q = search.trim().toLowerCase();
    return (data?.alerts ?? []).filter((r) =>
      (level === 'ALL' || r.level === level)
      && (subject === 'ALL' || String(r.subjectId) === subject)
      && (!q || r.name.toLowerCase().includes(q) || (r.rollNumber || '').toLowerCase().includes(q)));
  }, [data, level, subject, search]);

  const download = () => {
    const lines = [
      'level,roll_number,name,division,subject_code,subject,attended,held,percentage,absence_streak,alerts',
      ...rows.map((r) => [
        r.level, r.rollNumber, r.name, r.division, r.subjectCode, r.subjectName, r.attended, r.held,
        r.percentage != null ? r.percentage.toFixed(1) : '', r.absenceStreak, r.alerts.map((a) => a.text).join(' | '),
      ].map(csvCell).join(',')),
    ];
    const blob = new Blob([lines.join('\n') + '\n'], { type: 'text/csv;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `attendance-alerts-${new Date().toISOString().slice(0, 10)}.csv`;
    a.click();
    setTimeout(() => URL.revokeObjectURL(url), 1000);
  };

  if (loading && !data) {
    return <div className="p-8 flex justify-center text-[#737775] text-xs gap-2"><Loader2 className="w-4 h-4 animate-spin" /> Loading alerts…</div>;
  }
  if (error) {
    return (
      <div className="p-3 rounded-lg bg-jit-red-light border border-jit-red/30 text-xs text-jit-red flex items-center gap-2">
        <AlertTriangle className="w-4 h-4" /> {error}
      </div>
    );
  }
  if (!data) return null;

  return (
    <div className="space-y-4">
      <div className="grid grid-cols-2 md:grid-cols-4 gap-3">
        <Stat label="Students flagged" value={data.studentsFlagged} />
        <Stat label={`Critical (< ${data.criticalPercentage}%)`} value={data.counts.CRITICAL ?? 0} tone="bad" />
        <Stat label={`Warning (< ${data.thresholdPercentage}% or absent ${data.streakLimit}+ in a row)`} value={data.counts.WARNING ?? 0} tone="warn" />
        <Stat label="Watch (no lectures left to miss)" value={data.counts.WATCH ?? 0} />
      </div>
      <p className="text-[11px] text-[#737775]">
        Counted per subject, so one weak subject is not hidden by a good overall average. Percentage alerts start once a
        subject has at least {data.minSessions} lectures recorded.
      </p>

      <div className="bg-white rounded-2xl border border-[#E2E2DE] shadow-2xs overflow-hidden">
        <div className="p-4 flex flex-col lg:flex-row lg:items-center justify-between gap-3 border-b border-[#E2E2DE]">
          <div className="flex flex-wrap gap-2 items-center">
            <select value={level} onChange={(e) => setLevel(e.target.value as Level | 'ALL')} className={selectCls}>
              <option value="ALL">All levels</option>
              <option value="CRITICAL">Critical</option>
              <option value="WARNING">Warning</option>
              <option value="WATCH">Watch</option>
            </select>
            <select value={subject} onChange={(e) => setSubject(e.target.value)} className={`${selectCls} max-w-[260px]`}>
              <option value="ALL">All subjects</option>
              {subjects.map(([id, label]) => <option key={id} value={id}>{label}</option>)}
            </select>
            <div className="relative">
              <Search className="w-3.5 h-3.5 absolute left-2.5 top-1/2 -translate-y-1/2 text-[#737775]" />
              <input value={search} onChange={(e) => setSearch(e.target.value)} placeholder="Roll no. or name" className="pl-8 pr-3 py-1.5 text-xs border border-[#E2E2DE] rounded-lg w-44" />
            </div>
          </div>
          <div className="flex gap-2">
            <button onClick={load} disabled={loading} className={btnCls}>
              <RefreshCw className={`w-3.5 h-3.5 ${loading ? 'animate-spin' : ''}`} /> Refresh
            </button>
            <button onClick={download} disabled={rows.length === 0} className={btnCls}>
              <Download className="w-3.5 h-3.5" /> Download list
            </button>
          </div>
        </div>

        {data.alerts.length === 0 ? (
          <div className="p-8 text-center text-xs text-[#737775] flex flex-col items-center gap-2">
            <CheckCircle2 className="w-6 h-6 text-academic-green" />
            No attendance alerts in your classes right now.
          </div>
        ) : rows.length === 0 ? (
          <div className="p-6 text-center text-xs text-[#737775]">No alerts match these filters.</div>
        ) : (
          <div className="overflow-x-auto max-h-[60vh]">
            <table className="w-full text-xs">
              <thead className="bg-[#F7F7F4] text-[#737775] uppercase text-[10px] tracking-wider sticky top-0">
                <tr>
                  <th className="text-left px-4 py-2">Level</th>
                  <th className="text-left px-4 py-2">Roll no.</th>
                  <th className="text-left px-4 py-2">Student</th>
                  <th className="text-left px-4 py-2">Subject</th>
                  <th className="text-right px-4 py-2">Attendance</th>
                  <th className="text-right px-4 py-2">Absent in a row</th>
                  <th className="text-left px-4 py-2">Details</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-[#EFEFEC]">
                {rows.map((r) => (
                  <tr key={`${r.studentProfileId}-${r.subjectId}`} className="align-top">
                    <td className="px-4 py-2">
                      <span className={`px-2 py-0.5 rounded-full text-[10px] font-bold ${LEVEL_STYLE[r.level].pill}`}>{LEVEL_STYLE[r.level].label}</span>
                    </td>
                    <td className="px-4 py-2 font-mono whitespace-nowrap">{r.rollNumber || '—'}</td>
                    <td className="px-4 py-2">
                      <div className="font-semibold text-[#1E1F20]">{r.name}</div>
                      {r.division && <div className="text-[10px] text-[#737775]">Div {r.division}</div>}
                    </td>
                    <td className="px-4 py-2"><span className="font-mono">{r.subjectCode}</span> <span className="text-[#737775]">{r.subjectName}</span></td>
                    <td className={`px-4 py-2 text-right whitespace-nowrap ${r.percentage != null && r.percentage < data.thresholdPercentage ? 'text-jit-red font-bold' : 'text-[#1E1F20]'}`}>
                      {r.percentage != null ? `${r.percentage.toFixed(1)}%` : '—'}
                      <div className="text-[10px] text-[#737775] font-normal">{r.attended}/{r.held}</div>
                    </td>
                    <td className={`px-4 py-2 text-right ${r.absenceStreak >= data.streakLimit ? 'text-jit-red font-bold' : ''}`}>{r.absenceStreak}</td>
                    <td className="px-4 py-2 text-[#454746]">
                      <ul className="space-y-0.5 min-w-[220px]">
                        {r.alerts.map((a) => <li key={a.code}>{a.text}</li>)}
                      </ul>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
};

const selectCls = 'px-2.5 py-1.5 text-xs border border-[#E2E2DE] rounded-lg bg-white';
const btnCls = 'px-2.5 py-1.5 rounded-lg text-[11px] font-semibold border border-[#E2E2DE] hover:bg-[#F7F7F4] disabled:opacity-50 flex items-center gap-1.5';

const Stat: React.FC<{ label: string; value: number; tone?: 'bad' | 'warn' }> = ({ label, value, tone }) => (
  <div className="bg-white rounded-xl p-4 border border-[#E2E2DE] shadow-2xs">
    <div className="text-[10px] font-bold text-[#737775] uppercase tracking-wider leading-snug">{label}</div>
    <div className={`text-2xl font-bold mt-1.5 font-heading ${tone === 'bad' && value > 0 ? 'text-jit-red' : tone === 'warn' && value > 0 ? 'text-amber-600' : 'text-[#1E1F20]'}`}>{value}</div>
  </div>
);
