import React, { useEffect, useState } from 'react';
import { CalendarCheck, AlertTriangle, CheckCircle2, Loader2 } from 'lucide-react';
import apiClient, { getApiErrorMessage } from '../../services/apiClient';

interface SubjectAttendance {
  id: number;
  code: string;
  name: string;
  semesterNumber: number | null;
  held: number;
  attended: number;
  percentage: number | null;
  belowThreshold: boolean;
  classesNeeded: number;
  classesCanMiss: number;
}

interface RecentEntry {
  sessionDate: string;
  lectureSlot: number;
  subjectCode: string;
  subjectName: string;
  sessionType: string;
  topicCovered: string | null;
  status: 'PRESENT' | 'ABSENT';
}

interface StudentAttendanceResponse {
  thresholdPercentage: number;
  overall: { held: number; attended: number; percentage: number | null };
  subjects: SubjectAttendance[];
  recent: RecentEntry[];
}

const formatDate = (iso: string) =>
  new Date(`${iso}T00:00:00`).toLocaleDateString(undefined, { weekday: 'short', day: 'numeric', month: 'short' });

/** Read-only, lecture-level attendance recorded by faculty. Students cannot edit attendance. */
export const StudentAttendanceView: React.FC = () => {
  const [data, setData] = useState<StudentAttendanceResponse | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    let cancelled = false;
    apiClient
      .get<StudentAttendanceResponse>('/attendance/me')
      .then((res) => { if (!cancelled) setData(res.data); })
      .catch((err) => { if (!cancelled) setError(getApiErrorMessage(err, 'Could not load your attendance.')); })
      .finally(() => { if (!cancelled) setLoading(false); });
    return () => { cancelled = true; };
  }, []);

  const threshold = data?.thresholdPercentage ?? 75;
  const overall = data?.overall;

  return (
    <div className="space-y-5 animate-in fade-in">
      <div className="bg-white border border-[#E2E2DE] rounded-xl p-5 shadow-2xs flex items-center gap-3">
        <div className="w-10 h-10 rounded-lg bg-jit-red/10 text-jit-red flex items-center justify-center">
          <CalendarCheck className="w-5 h-5" />
        </div>
        <div>
          <h2 className="text-lg font-bold text-[#1E1F20] font-heading">My Attendance</h2>
          <p className="text-xs text-[#737775]">
            Lecture-by-lecture attendance recorded by your faculty. The minimum required is {threshold}% in every subject.
          </p>
        </div>
      </div>

      {loading && (
        <div className="p-8 flex justify-center text-xs text-[#737775] gap-2"><Loader2 className="w-4 h-4 animate-spin" /> Loading attendance…</div>
      )}
      {error && (
        <div className="p-3 rounded-lg bg-jit-red-light border border-jit-red/30 text-xs text-jit-red flex items-center gap-2">
          <AlertTriangle className="w-4 h-4" /> {error}
        </div>
      )}

      {data && data.subjects.length === 0 && (
        <div className="bg-white border border-[#E2E2DE] rounded-xl p-6 text-sm text-[#737775]">
          No lectures have been recorded for you yet. Attendance appears here as soon as your faculty start taking
          attendance in the app. Earlier semester percentages are on the <b>Academic &amp; Points</b> page.
        </div>
      )}

      {data && data.subjects.length > 0 && overall && (
        <>
          <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
            <Tile label="Overall attendance" value={overall.percentage != null ? `${overall.percentage.toFixed(1)}%` : '—'}
              tone={overall.percentage != null && overall.percentage < threshold ? 'bad' : 'good'} />
            <Tile label="Lectures attended" value={`${overall.attended} / ${overall.held}`} />
            <Tile label="Subjects below requirement"
              value={String(data.subjects.filter((s) => s.belowThreshold).length)}
              tone={data.subjects.some((s) => s.belowThreshold) ? 'bad' : 'good'} />
          </div>

          <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
            {data.subjects.map((s) => {
              const pct = s.percentage ?? 0;
              return (
                <div key={s.id} className={`bg-white border rounded-xl p-4 shadow-2xs ${s.belowThreshold ? 'border-jit-red/40' : 'border-[#E2E2DE]'}`}>
                  <div className="flex items-start justify-between gap-2">
                    <div className="min-w-0">
                      <div className="text-[11px] font-mono text-[#737775]">{s.code}</div>
                      <div className="text-sm font-bold text-[#1E1F20] truncate">{s.name}</div>
                    </div>
                    <div className={`text-xl font-black font-heading ${s.belowThreshold ? 'text-jit-red' : 'text-academic-green-dark'}`}>
                      {s.percentage != null ? `${s.percentage.toFixed(1)}%` : '—'}
                    </div>
                  </div>
                  <div className="mt-3 h-2 rounded-full bg-[#EFEFEC] relative overflow-hidden" role="img" aria-label={`${pct}% attendance`}>
                    <div className={`h-full rounded-full ${s.belowThreshold ? 'bg-jit-red' : 'bg-academic-green'}`} style={{ width: `${Math.min(100, pct)}%` }} />
                    <div className="absolute top-0 bottom-0 w-0.5 bg-[#1E1F20]/60" style={{ left: `${threshold}%` }} title={`${threshold}% requirement`} />
                  </div>
                  <div className="mt-2 text-[11px] text-[#737775]">{s.attended} of {s.held} lectures attended</div>
                  <div className={`mt-1.5 text-xs flex items-center gap-1.5 ${s.belowThreshold ? 'text-jit-red' : 'text-academic-green-dark'}`}>
                    {s.belowThreshold ? <AlertTriangle className="w-3.5 h-3.5" /> : <CheckCircle2 className="w-3.5 h-3.5" />}
                    {s.belowThreshold
                      ? s.classesNeeded > 0
                        ? `Attend the next ${s.classesNeeded} lecture${s.classesNeeded === 1 ? '' : 's'} in a row to reach ${threshold}%.`
                        : `Below the ${threshold}% requirement.`
                      : s.classesCanMiss > 0
                        ? `On track. You can miss at most ${s.classesCanMiss} more lecture${s.classesCanMiss === 1 ? '' : 's'} and stay at ${threshold}%.`
                        : `Exactly at the limit. Missing the next lecture takes you below ${threshold}%.`}
                  </div>
                </div>
              );
            })}
          </div>

          <div className="bg-white border border-[#E2E2DE] rounded-xl shadow-2xs overflow-hidden">
            <div className="p-4 border-b border-[#E2E2DE] text-sm font-bold text-[#1E1F20]">Recent lectures</div>
            <div className="overflow-x-auto">
              <table className="w-full text-xs">
                <thead className="bg-[#F7F7F4] text-[#737775] uppercase text-[10px] tracking-wider">
                  <tr>
                    <th className="text-left px-4 py-2">Date</th>
                    <th className="text-left px-4 py-2">Subject</th>
                    <th className="text-left px-4 py-2">Lecture</th>
                    <th className="text-left px-4 py-2">Topic</th>
                    <th className="text-left px-4 py-2">Status</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-[#EFEFEC]">
                  {data.recent.map((r, i) => (
                    <tr key={`${r.sessionDate}-${r.lectureSlot}-${r.subjectCode}-${i}`}>
                      <td className="px-4 py-2 whitespace-nowrap">{formatDate(r.sessionDate)}</td>
                      <td className="px-4 py-2"><span className="font-mono">{r.subjectCode}</span> <span className="text-[#737775]">{r.subjectName}</span></td>
                      <td className="px-4 py-2">L{r.lectureSlot} · <span className="capitalize">{r.sessionType.toLowerCase()}</span></td>
                      <td className="px-4 py-2 max-w-[240px] truncate" title={r.topicCovered || ''}>{r.topicCovered || '—'}</td>
                      <td className="px-4 py-2">
                        <span className={`px-2 py-0.5 rounded-full text-[10px] font-bold ${r.status === 'PRESENT' ? 'bg-academic-green-light text-academic-green-dark' : 'bg-jit-red-light text-jit-red'}`}>
                          {r.status === 'PRESENT' ? 'Present' : 'Absent'}
                        </span>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        </>
      )}
    </div>
  );
};

const Tile: React.FC<{ label: string; value: string; tone?: 'good' | 'bad' }> = ({ label, value, tone }) => (
  <div className="bg-white border border-[#E2E2DE] rounded-xl p-4 shadow-2xs">
    <div className="text-[11px] font-semibold uppercase tracking-wide text-[#737775]">{label}</div>
    <div className={`text-xl font-black font-heading mt-1 ${tone === 'bad' ? 'text-jit-red' : tone === 'good' ? 'text-academic-green-dark' : 'text-[#1E1F20]'}`}>{value}</div>
  </div>
);
