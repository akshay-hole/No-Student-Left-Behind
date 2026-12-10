import React, { useCallback, useEffect, useState } from 'react';
import { TrendingUp, Award, AlertTriangle, ChevronLeft, ChevronRight, CalendarCheck, Printer, Download } from 'lucide-react';
import {
  AreaChart,
  Area,
  BarChart,
  Bar,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
  ResponsiveContainer,
  ReferenceLine,
  Legend
} from 'recharts';
import apiClient from '../../services/apiClient';
import { renderProgressReportHtml, downloadReportJson, type ProgressReport } from '../student/progressReport';

interface SemesterRecord {
  semesterNumber: number;
  yearCode: string;
  status: string;
  sgpa: number | null;
  cumulativeCgpa: number | null;
  attendancePercentage: number | null;
  hasAttendanceDeficit: boolean | null;
}

interface LongitudinalHistory {
  currentCgpa: number | null;
  totalAdvisoryPoints: number | null;
  academicStanding: string | null;
  overallAttendancePercentage: number | null;
  completedDegreeCredits: number | null;
  totalDegreeCredits: number | null;
  semesters: SemesterRecord[];
}

interface LedgerEntry {
  id: number;
  pointsDelta: number;
  runningBalance: number;
  activityType: string;
  referenceId: string | null;
  description: string | null;
  recordedAt: string | null;
}

interface LedgerPage {
  currentBalance: number;
  entries: LedgerEntry[];
  page: number;
  totalPages: number;
  totalElements: number;
}

const ACTIVITY_LABELS: Record<string, string> = {
  MICRO_TASK_COMPLETION: 'Task completed',
  MICRO_TASK_REOPENED: 'Task reopened',
  REASSESSMENT_IMPROVEMENT: 'Re-assessment',
  PHYSICAL_ASSIGNMENT_VERIFICATION: 'Faculty verified',
  OPPORTUNITY_ENROLL: 'Opportunity',
  OPPORTUNITY_COMPLETION: 'Verified course completion',
  ENROLLMENT_BONUS: 'Enrollment bonus',
};

const LEDGER_PAGE_SIZE = 10;

const tooltipStyle = {
  backgroundColor: '#FFFFFF',
  borderColor: '#E2E2DE',
  borderRadius: '8px',
  fontSize: '12px'
};

export const ProgressView: React.FC = () => {
  const [history, setHistory] = useState<LongitudinalHistory | null>(null);
  const [historyError, setHistoryError] = useState<string | null>(null);
  const [isLoadingHistory, setIsLoadingHistory] = useState(true);

  const [ledger, setLedger] = useState<LedgerPage | null>(null);
  const [ledgerPage, setLedgerPage] = useState(0);
  const [ledgerError, setLedgerError] = useState<string | null>(null);

  useEffect(() => {
    let cancelled = false;
    apiClient.get<LongitudinalHistory>('/students/academic-history')
      .then((res) => { if (!cancelled) setHistory(res.data); })
      .catch((err) => {
        console.warn('Failed to load academic history:', err);
        if (!cancelled) setHistoryError('Could not load your academic history.');
      })
      .finally(() => { if (!cancelled) setIsLoadingHistory(false); });
    return () => { cancelled = true; };
  }, []);

  const [reportBusy, setReportBusy] = useState(false);
  const [reportError, setReportError] = useState<string | null>(null);

  const fetchReport = async (): Promise<{ report: ProgressReport; raw: string }> => {
    const res = await apiClient.get('/students/progress-report', { responseType: 'text', transformResponse: (d) => d });
    const raw = res.data as string;
    return { report: JSON.parse(raw) as ProgressReport, raw };
  };

  const printReport = async () => {
    // Open synchronously so popup blockers allow it, then fill once data arrives.
    const win = window.open('', '_blank');
    if (!win) { setReportError('Allow pop-ups for this site to print the report.'); return; }
    win.document.write('<p style="font-family:sans-serif">Preparing report…</p>');
    setReportBusy(true); setReportError(null);
    try {
      const { report } = await fetchReport();
      win.document.open();
      win.document.write(renderProgressReportHtml(report));
      win.document.close();
      win.focus();
      setTimeout(() => win.print(), 300);
    } catch (err) {
      console.warn('Failed to build progress report:', err);
      win.close();
      setReportError('Could not generate the progress report.');
    } finally { setReportBusy(false); }
  };

  const downloadReport = async () => {
    setReportBusy(true); setReportError(null);
    try {
      const { report, raw } = await fetchReport();
      downloadReportJson(report, raw);
    } catch (err) {
      console.warn('Failed to download progress report:', err);
      setReportError('Could not generate the progress report.');
    } finally { setReportBusy(false); }
  };

  const loadLedger = useCallback(async (page: number) => {
    setLedgerError(null);
    try {
      const res = await apiClient.get<LedgerPage>(`/students/points-ledger?page=${page}&size=${LEDGER_PAGE_SIZE}`);
      setLedger(res.data);
    } catch (err) {
      console.warn('Failed to load points ledger:', err);
      setLedgerError('Could not load your points history.');
    }
  }, []);

  useEffect(() => {
    loadLedger(ledgerPage);
  }, [ledgerPage, loadLedger]);

  // Only semesters with recorded results are plotted — no projected or synthetic values.
  const gradeTrend = (history?.semesters || [])
    .filter((s) => s.sgpa != null || s.cumulativeCgpa != null)
    .map((s) => ({
      semester: `${s.yearCode} Sem ${s.semesterNumber}`,
      sgpa: s.sgpa,
      cgpa: s.cumulativeCgpa,
    }));

  const attendanceTrend = (history?.semesters || [])
    .filter((s) => s.attendancePercentage != null)
    .map((s) => ({
      semester: `${s.yearCode} Sem ${s.semesterNumber}`,
      attendance: s.attendancePercentage,
    }));

  return (
    <div className="space-y-5 animate-in fade-in">
      <div className="bg-white border border-[#E2E2DE] rounded-xl p-5 shadow-2xs">
        <div className="flex items-center gap-3">
          <div className="w-10 h-10 rounded-lg bg-jit-red/10 text-jit-red flex items-center justify-center">
            <TrendingUp className="w-5 h-5" />
          </div>
          <div>
            <h2 className="text-lg font-bold text-[#1E1F20] font-heading">
              Longitudinal Academic Trajectory & CGPA Trends
            </h2>
            <p className="text-xs text-[#737775]">
              Your recorded results across every semester from FE onward, plus a complete audit trail of advisory points.
            </p>
          </div>
          <div className="ml-auto flex gap-2">
            <button onClick={printReport} disabled={reportBusy}
              className="px-3 py-1.5 rounded-lg text-xs font-bold bg-jit-red text-white flex items-center gap-1.5 disabled:opacity-50">
              <Printer className="w-3.5 h-3.5" /> Print report
            </button>
            <button onClick={downloadReport} disabled={reportBusy}
              className="px-3 py-1.5 rounded-lg text-xs font-bold border border-[#E2E2DE] text-[#1E1F20] flex items-center gap-1.5 disabled:opacity-50">
              <Download className="w-3.5 h-3.5" /> JSON
            </button>
          </div>
        </div>
        {reportError && <p className="mt-2 text-xs text-jit-red">{reportError}</p>}
      </div>

      {historyError && (
        <div className="p-3 rounded-lg bg-jit-red-light border border-jit-red/30 text-xs text-jit-red flex items-center gap-2">
          <AlertTriangle className="w-4 h-4" /> {historyError}
        </div>
      )}

      {/* Summary tiles */}
      {history && (
        <div className="grid grid-cols-2 lg:grid-cols-4 gap-3">
          <SummaryTile label="Current CGPA" value={history.currentCgpa != null ? history.currentCgpa.toFixed(2) : '—'} />
          <SummaryTile label="Standing" value={history.academicStanding || '—'} />
          <SummaryTile
            label="Overall Attendance"
            value={history.overallAttendancePercentage != null ? `${history.overallAttendancePercentage.toFixed(1)}%` : '—'}
          />
          <SummaryTile
            label="Credits Earned"
            value={history.completedDegreeCredits != null
              ? `${history.completedDegreeCredits}${history.totalDegreeCredits ? ` / ${history.totalDegreeCredits}` : ''}`
              : '—'}
          />
        </div>
      )}

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-4">
        <div className="bg-white border border-[#E2E2DE] rounded-xl p-5 shadow-2xs space-y-4">
          <h3 className="text-sm font-bold text-[#1E1F20]">SGPA / CGPA by Semester</h3>
          {isLoadingHistory ? (
            <p className="text-xs text-[#737775] py-16 text-center">Loading...</p>
          ) : gradeTrend.length === 0 ? (
            <p className="text-xs text-[#737775] py-16 text-center">No semester results have been recorded yet.</p>
          ) : (
            <div className="h-[260px] w-full">
              <ResponsiveContainer width="100%" height="100%">
                <AreaChart data={gradeTrend}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#F0F0EC" />
                  <XAxis dataKey="semester" stroke="#737775" fontSize={11} />
                  <YAxis domain={[0, 10]} stroke="#737775" fontSize={11} />
                  <Tooltip contentStyle={tooltipStyle} />
                  <Legend wrapperStyle={{ fontSize: '11px' }} />
                  <Area type="monotone" dataKey="cgpa" stroke="#A51E17" strokeWidth={2} fill="#A51E17" fillOpacity={0.12} name="Cumulative CGPA" connectNulls />
                  <Area type="monotone" dataKey="sgpa" stroke="#285B36" strokeWidth={2} fill="none" name="Semester SGPA" connectNulls />
                </AreaChart>
              </ResponsiveContainer>
            </div>
          )}
        </div>

        <div className="bg-white border border-[#E2E2DE] rounded-xl p-5 shadow-2xs space-y-4">
          <h3 className="text-sm font-bold text-[#1E1F20] flex items-center gap-2">
            <CalendarCheck className="w-4 h-4 text-[#737775]" /> Attendance by Semester
          </h3>
          {isLoadingHistory ? (
            <p className="text-xs text-[#737775] py-16 text-center">Loading...</p>
          ) : attendanceTrend.length === 0 ? (
            <p className="text-xs text-[#737775] py-16 text-center">No attendance has been recorded yet.</p>
          ) : (
            <div className="h-[260px] w-full">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={attendanceTrend}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#F0F0EC" />
                  <XAxis dataKey="semester" stroke="#737775" fontSize={11} />
                  <YAxis domain={[0, 100]} stroke="#737775" fontSize={11} />
                  <Tooltip contentStyle={tooltipStyle} />
                  <ReferenceLine y={75} stroke="#A51E17" strokeDasharray="4 4" label={{ value: '75% minimum', fontSize: 10, fill: '#A51E17', position: 'insideTopRight' }} />
                  <Bar dataKey="attendance" name="Attendance %" fill="#88BD2F" radius={[4, 4, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            </div>
          )}
        </div>
      </div>

      {/* Advisory points ledger */}
      <div className="bg-white border border-[#E2E2DE] rounded-xl p-5 shadow-2xs space-y-3">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <h3 className="text-sm font-bold text-[#1E1F20] flex items-center gap-2">
            <Award className="w-4 h-4 text-academic-green" /> Advisory Points History
          </h3>
          {ledger && (
            <span className="text-xs text-[#454746]">
              Current balance: <strong className="text-[#1E1F20]">{ledger.currentBalance}</strong> points
            </span>
          )}
        </div>
        <p className="text-[11px] text-[#737775]">
          Every credit and debit to your advisory points. Points are advisory only and never change official grades.
        </p>

        {ledgerError ? (
          <p className="text-xs text-jit-red py-4">{ledgerError}</p>
        ) : !ledger ? (
          <p className="text-xs text-[#737775] py-6 text-center">Loading...</p>
        ) : ledger.entries.length === 0 ? (
          <p className="text-xs text-[#737775] py-6 text-center">No points activity yet.</p>
        ) : (
          <>
            <div className="overflow-x-auto">
              <table className="w-full text-xs">
                <thead>
                  <tr className="text-left text-[11px] text-[#737775] border-b border-[#E2E2DE]">
                    <th className="py-2 pr-3 font-semibold">Date</th>
                    <th className="py-2 pr-3 font-semibold">Activity</th>
                    <th className="py-2 pr-3 font-semibold">Details</th>
                    <th className="py-2 pr-3 font-semibold text-right">Change</th>
                    <th className="py-2 font-semibold text-right">Balance</th>
                  </tr>
                </thead>
                <tbody>
                  {ledger.entries.map((e) => (
                    <tr key={e.id} className="border-b border-[#F0F0EC] text-[#454746] align-top">
                      <td className="py-2 pr-3 whitespace-nowrap">
                        {e.recordedAt ? new Date(e.recordedAt).toLocaleDateString() : '—'}
                      </td>
                      <td className="py-2 pr-3 whitespace-nowrap font-semibold text-[#1E1F20]">
                        {ACTIVITY_LABELS[e.activityType] || e.activityType}
                      </td>
                      <td className="py-2 pr-3">{e.description || e.referenceId || '—'}</td>
                      <td className={`py-2 pr-3 text-right font-bold ${e.pointsDelta >= 0 ? 'text-academic-green-dark' : 'text-jit-red'}`}>
                        {e.pointsDelta >= 0 ? `+${e.pointsDelta}` : e.pointsDelta}
                      </td>
                      <td className="py-2 text-right">{e.runningBalance}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>

            {ledger.totalPages > 1 && (
              <div className="flex items-center justify-end gap-2 pt-1 text-xs text-[#454746]">
                <button
                  type="button"
                  disabled={ledgerPage === 0}
                  onClick={() => setLedgerPage((p) => Math.max(0, p - 1))}
                  className="p-1.5 rounded-lg border border-[#E2E2DE] disabled:opacity-40 cursor-pointer disabled:cursor-not-allowed"
                  aria-label="Previous page"
                >
                  <ChevronLeft className="w-3.5 h-3.5" />
                </button>
                <span>Page {ledger.page + 1} of {ledger.totalPages}</span>
                <button
                  type="button"
                  disabled={ledgerPage >= ledger.totalPages - 1}
                  onClick={() => setLedgerPage((p) => p + 1)}
                  className="p-1.5 rounded-lg border border-[#E2E2DE] disabled:opacity-40 cursor-pointer disabled:cursor-not-allowed"
                  aria-label="Next page"
                >
                  <ChevronRight className="w-3.5 h-3.5" />
                </button>
              </div>
            )}
          </>
        )}
      </div>
    </div>
  );
};

const SummaryTile: React.FC<{ label: string; value: string }> = ({ label, value }) => (
  <div className="bg-white border border-[#E2E2DE] rounded-xl p-4 shadow-2xs">
    <div className="text-[11px] font-semibold uppercase tracking-wide text-[#737775]">{label}</div>
    <div className="text-xl font-black text-[#1E1F20] font-heading mt-1 truncate">{value}</div>
  </div>
);
