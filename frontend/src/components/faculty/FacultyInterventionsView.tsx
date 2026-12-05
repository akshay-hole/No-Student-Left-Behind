import React, { useState, useEffect } from 'react';
import { 
  AlertTriangle, 
  ShieldAlert, 
  CheckCircle2, 
  Clock, 
  Zap, 
  Calendar, 
  Search, 
  ArrowUpRight,
  TrendingDown,
  Sparkles,
  Loader2
} from 'lucide-react';
import apiClient from '../../services/apiClient';
import type { AtRiskStudentAlert } from '../../services/mockFacultyData';

interface FacultyInterventionsViewProps {
  onSelectStudent?: (studentId: string) => void;
}

export const FacultyInterventionsView: React.FC<FacultyInterventionsViewProps> = ({ onSelectStudent }) => {
  const [filterSeverity, setFilterSeverity] = useState<'All' | 'Critical' | 'Warning'>('All');
  const [searchQuery, setSearchQuery] = useState('');
  const [toastMessage, setToastMessage] = useState<string | null>(null);
  const [allAlerts, setAllAlerts] = useState<AtRiskStudentAlert[]>([]);
  const [totalCohortCount, setTotalCohortCount] = useState(0);
  const [goodStandingCount, setGoodStandingCount] = useState(0);
  const [avgCgpa, setAvgCgpa] = useState<number | null>(null);
  const [isLoading, setIsLoading] = useState(true);

  useEffect(() => {
    const fetchLiveAlerts = async () => {
      setIsLoading(true);
      try {
        const res = await apiClient.get<any[]>('/faculty/cohort');
        const cohortList = Array.isArray(res.data) ? res.data : [];
        setTotalCohortCount(cohortList.length);

        const cgpList = cohortList.map((s) => s.currentCgpa).filter((c): c is number => typeof c === 'number' && c > 0);
        setAvgCgpa(cgpList.length > 0 ? Number((cgpList.reduce((a, b) => a + b, 0) / cgpList.length).toFixed(2)) : null);

        const flagged = cohortList.filter(
          (s) => s.riskLevel === 'High' || s.riskLevel === 'Moderate' || (typeof s.currentCgpa === 'number' && s.currentCgpa < 7.0)
        );
        setGoodStandingCount(Math.max(0, cohortList.length - flagged.length));

        const mappedAlerts: AtRiskStudentAlert[] = flagged.map((s) => {
          const isCritical = s.riskLevel === 'High' || (typeof s.currentCgpa === 'number' && s.currentCgpa < 6.0);
          return {
            id: `alert_${s.id}`,
            studentId: String(s.id),
            name: s.name || 'Student',
            rollNumber: s.rollNumber || `STU-${s.id}`,
            attendance: null,
            weakTopicsCount: isCritical ? 3 : 1,
            primaryRisk: s.currentCgpa != null
              ? `CGPA ${Number(s.currentCgpa).toFixed(2)} (${s.riskLevel || 'Attention Needed'})`
              : `Academic Risk Flag: ${s.riskLevel || 'Attention Needed'}`,
            persistentGap: `${s.department || 'Department'} · ${s.currentYearCode || ''} Sem ${s.currentSemester || 1}`.trim(),
            severity: isCritical ? 'Critical' : 'Warning',
            recommendedIntervention: 'Schedule 1-on-1 Academic Review & Assign Subject Remedial Drill'
          };
        });
        setAllAlerts(mappedAlerts);
      } catch (err) {
        console.warn('Could not load live intervention alerts:', err);
        setAllAlerts([]);
      } finally {
        setIsLoading(false);
      }
    };
    fetchLiveAlerts();
  }, []);

  const showToast = (msg: string) => {
    setToastMessage(msg);
    setTimeout(() => setToastMessage(null), 3500);
  };

  const filteredAlerts = allAlerts.filter((a) => {
    const matchesSev = filterSeverity === 'All' || a.severity === filterSeverity;
    const matchesQuery = !searchQuery || 
      a.name.toLowerCase().includes(searchQuery.toLowerCase()) ||
      a.rollNumber.toLowerCase().includes(searchQuery.toLowerCase()) ||
      a.primaryRisk.toLowerCase().includes(searchQuery.toLowerCase());
    return matchesSev && matchesQuery;
  });

  return (
    <div className="space-y-6 max-w-7xl mx-auto pb-8 font-sans animate-in fade-in">
      {/* Toast */}
      {toastMessage && (
        <div className="fixed bottom-6 right-6 z-50 bg-[#1E1F20] text-white px-4 py-3 rounded-xl shadow-lg text-xs flex items-center gap-2 border border-[#454746] animate-in fade-in slide-in-from-bottom-2">
          <CheckCircle2 className="w-4 h-4 text-academic-green" />
          <span>{toastMessage}</span>
        </div>
      )}

      {/* Header Banner */}
      <div className="bg-white rounded-2xl p-5 md:p-6 border border-[#E2E2DE] shadow-card flex flex-col md:flex-row md:items-center justify-between gap-4">
        <div className="flex items-start gap-3.5">
          <div className="w-11 h-11 rounded-xl bg-jit-red-light text-jit-red flex items-center justify-center shrink-0 mt-0.5">
            <ShieldAlert className="w-6 h-6" />
          </div>
          <div>
            <div className="inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-full bg-jit-red-light text-jit-red text-[11px] font-bold uppercase tracking-wider mb-1">
              Early Warning & Mentorship Protocol · Step 2: Intervene
            </div>
            <h1 className="text-xl md:text-2xl font-bold text-[#1E1F20] font-heading tracking-tight">
              At-Risk Student Interventions & Remedial Action Center
            </h1>
            <p className="text-xs text-[#737775] mt-1 max-w-2xl">
              Algorithmic early-warning flags for students falling below attendance thresholds (&lt;75%), failing continuous CIE evaluations, or carrying unresolved multi-semester prerequisite gaps.
            </p>
          </div>
        </div>

        <div className="flex items-center gap-2 shrink-0">
          <button
            onClick={() => showToast('Batch intervention dispatched: 10-day diagnostic micro-drills assigned to all flagged mentees.')}
            className="px-4 py-2 text-xs font-semibold rounded-xl bg-jit-red hover:bg-jit-red-hover text-white transition-colors cursor-pointer flex items-center gap-1.5 shadow-xs"
          >
            <Zap className="w-3.5 h-3.5" />
            <span>Dispatch Batch Micro-Drill</span>
          </button>
        </div>
      </div>

      {/* Key Metric Cards */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3.5">
        <div className="bg-white rounded-xl p-4 border border-[#E2E2DE] shadow-2xs">
          <div className="flex items-center justify-between text-[#737775] text-xs mb-1">
            <span>Critical Interventions</span>
            <AlertTriangle className="w-4 h-4 text-jit-red" />
          </div>
          <div className="text-2xl font-bold text-jit-red font-heading">
            {allAlerts.filter(a => a.severity === 'Critical').length} Students
          </div>
          <p className="text-[11px] text-[#737775] mt-1">Attendance &lt; 70% or 3+ failed units</p>
        </div>

        <div className="bg-white rounded-xl p-4 border border-[#E2E2DE] shadow-2xs">
          <div className="flex items-center justify-between text-[#737775] text-xs mb-1">
            <span>Early Warning Alerts</span>
            <Clock className="w-4 h-4 text-amber-600" />
          </div>
          <div className="text-2xl font-bold text-amber-600 font-heading">
            {allAlerts.filter(a => a.severity === 'Warning').length} Students
          </div>
          <p className="text-[11px] text-[#737775] mt-1">Marginal attendance (70% - 75%)</p>
        </div>

        <div className="bg-white rounded-xl p-4 border border-[#E2E2DE] shadow-2xs">
          <div className="flex items-center justify-between text-[#737775] text-xs mb-1">
            <span>Cohort Average CGPA</span>
            <TrendingDown className="w-4 h-4 text-jit-red" />
          </div>
          <div className="text-2xl font-bold text-[#1E1F20] font-heading">
            {avgCgpa != null ? avgCgpa.toFixed(2) : '—'}
          </div>
          <p className="text-[11px] text-[#737775] mt-1">Across {totalCohortCount} enrolled mentees</p>
        </div>

        <div className="bg-white rounded-xl p-4 border border-[#E2E2DE] shadow-2xs">
          <div className="flex items-center justify-between text-[#737775] text-xs mb-1">
            <span>Good Standing</span>
            <CheckCircle2 className="w-4 h-4 text-academic-green" />
          </div>
          <div className="text-2xl font-bold text-academic-green-dark font-heading">
            {goodStandingCount} Students
          </div>
          <p className="text-[11px] text-[#737775] mt-1">Meeting academic thresholds</p>
        </div>
      </div>

      {/* Filter and Search Bar */}
      <div className="bg-white rounded-xl p-4 border border-[#E2E2DE] shadow-2xs flex flex-col sm:flex-row sm:items-center justify-between gap-3">
        <div className="flex items-center gap-2">
          <span className="text-xs font-semibold text-[#1E1F20]">Severity Filter:</span>
          {(['All', 'Critical', 'Warning'] as const).map((sev) => (
            <button
              key={sev}
              type="button"
              onClick={() => setFilterSeverity(sev)}
              className={`px-3 py-1.5 rounded-lg text-xs font-semibold transition-colors cursor-pointer ${
                filterSeverity === sev
                  ? 'bg-[#1E1F20] text-white'
                  : 'bg-[#F7F7F4] text-[#454746] hover:bg-[#EAEAE6]'
              }`}
            >
              {sev} {sev === 'All' ? `(${allAlerts.length})` : `(${allAlerts.filter(a => a.severity === sev).length})`}
            </button>
          ))}
        </div>

        <div className="relative w-full sm:w-72">
          <input
            type="text"
            value={searchQuery}
            onChange={(e) => setSearchQuery(e.target.value)}
            placeholder="Search mentee name, roll number, topic..."
            className="w-full bg-[#F7F7F4] border border-[#E2E2DE] rounded-xl pl-8 pr-3 py-1.5 text-xs text-[#1E1F20] placeholder-[#737775] focus:outline-none focus:ring-1 focus:ring-jit-red"
          />
          <Search className="w-3.5 h-3.5 text-[#737775] absolute left-2.5 top-1/2 -translate-y-1/2 pointer-events-none" />
        </div>
      </div>

      {/* Detailed Intervention Cards */}
      <div className="space-y-4">
        {isLoading ? (
          <div className="bg-white rounded-2xl p-12 text-center border border-[#E2E2DE]">
            <Loader2 className="w-8 h-8 text-jit-red animate-spin mx-auto mb-2" />
            <p className="text-xs text-[#737775]">Loading live cohort intervention alerts...</p>
          </div>
        ) : filteredAlerts.length === 0 ? (
          <div className="bg-white rounded-2xl p-12 text-center border border-[#E2E2DE]">
            <CheckCircle2 className="w-10 h-10 text-academic-green mx-auto mb-2" />
            <h3 className="text-sm font-bold text-[#1E1F20]">No Students Matching Selected Filter</h3>
            <p className="text-xs text-[#737775] mt-1">All other cohort mentees meet safety guidelines.</p>
          </div>
        ) : (
          filteredAlerts.map((alert) => (
            <div
              key={alert.id}
              className="bg-white rounded-2xl p-5 border border-[#E2E2DE] shadow-2xs hover:border-[#C8C8C4] transition-all flex flex-col md:flex-row md:items-center justify-between gap-5"
            >
              {/* Student Bio & Risk Summary */}
              <div className="space-y-3 flex-1">
                <div className="flex flex-wrap items-center gap-2.5">
                  <span className={`px-2.5 py-0.5 rounded-full text-[10px] font-bold uppercase tracking-wider ${
                    alert.severity === 'Critical'
                      ? 'bg-jit-red text-white'
                      : 'bg-amber-100 text-amber-800 border border-amber-300'
                  }`}>
                    {alert.severity} Risk
                  </span>
                  <h3 className="text-base font-bold text-[#1E1F20]">
                    {alert.name}
                  </h3>
                  <span className="text-xs font-mono bg-[#F7F7F4] text-[#454746] px-2 py-0.5 rounded border border-[#E2E2DE]">
                    {alert.rollNumber}
                  </span>
                  <span className={`text-xs font-bold px-2 py-0.5 rounded ${
                    alert.attendance != null && alert.attendance < 75 ? 'bg-jit-red-light text-jit-red' : 'bg-academic-green-light text-academic-green-dark'
                  }`}>
                    Attendance: {alert.attendance != null ? `${alert.attendance}%` : '—'}
                  </span>
                </div>

                <div className="grid grid-cols-1 md:grid-cols-2 gap-3 pt-1">
                  <div className="p-3 rounded-xl bg-[#FDF9F8] border border-[#F5E2DE] space-y-1">
                    <div className="text-[11px] font-bold text-jit-red flex items-center gap-1.5">
                      <AlertTriangle className="w-3.5 h-3.5" />
                      <span>Primary Academic Risk</span>
                    </div>
                    <p className="text-xs text-[#1E1F20] font-medium">
                      {alert.primaryRisk}
                    </p>
                  </div>

                  <div className="p-3 rounded-xl bg-[#FAF8F5] border border-[#E8DEC8] space-y-1">
                    <div className="text-[11px] font-bold text-[#6B5838] flex items-center gap-1.5">
                      <Sparkles className="w-3.5 h-3.5 text-jit-gold" />
                      <span>Multi-Year Persistent Root Cause</span>
                    </div>
                    <p className="text-xs text-[#454746]">
                      {alert.persistentGap}
                    </p>
                  </div>
                </div>

                <div className="text-xs text-[#454746] flex items-center gap-2 pt-1">
                  <span className="font-semibold text-[#1E1F20]">Recommended Intervention:</span>
                  <span className="text-jit-red font-medium">{alert.recommendedIntervention}</span>
                </div>
              </div>

              {/* Action Buttons */}
              <div className="flex md:flex-col gap-2 shrink-0 md:w-56 pt-3 md:pt-0 border-t md:border-t-0 md:border-l border-[#F0F0EC] md:pl-5">
                <button
                  type="button"
                  onClick={() => showToast(`1-on-1 Academic Remedial Clinic scheduled with ${alert.name}. Meeting invite sent to student portal.`)}
                  className="flex-1 md:flex-none px-3.5 py-2 text-xs font-semibold text-white bg-jit-red hover:bg-jit-red-hover rounded-xl transition-colors cursor-pointer flex items-center justify-center gap-1.5 shadow-xs"
                >
                  <Calendar className="w-3.5 h-3.5" />
                  <span>Schedule 1-on-1 Clinic</span>
                </button>

                <button
                  type="button"
                  onClick={() => showToast(`Targeted micro-drill assigned to ${alert.name} (${alert.rollNumber}). Progress tracking active.`)}
                  className="flex-1 md:flex-none px-3.5 py-2 text-xs font-semibold text-[#1E1F20] bg-[#F7F7F4] hover:bg-[#EAEAE6] border border-[#E2E2DE] rounded-xl transition-colors cursor-pointer flex items-center justify-center gap-1.5"
                >
                  <Zap className="w-3.5 h-3.5 text-jit-red" />
                  <span>Assign Micro-Drill</span>
                </button>

                <button
                  type="button"
                  onClick={() => {
                    if (onSelectStudent) {
                      onSelectStudent(alert.studentId);
                    } else {
                      showToast(`Navigating to 4-year transcript for ${alert.name}...`);
                    }
                  }}
                  className="flex-1 md:flex-none px-3.5 py-2 text-xs font-semibold text-[#737775] hover:text-[#1E1F20] hover:bg-[#F7F7F4] rounded-xl transition-colors cursor-pointer flex items-center justify-center gap-1.5"
                >
                  <ArrowUpRight className="w-3.5 h-3.5" />
                  <span>View Trajectory</span>
                </button>
              </div>
            </div>
          ))
        )}
      </div>
    </div>
  );
};
