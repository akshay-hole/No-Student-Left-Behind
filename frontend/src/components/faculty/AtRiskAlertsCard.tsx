import React from 'react';
import { AlertCircle, ArrowUpRight, Zap, ShieldAlert } from 'lucide-react';
import type { AtRiskStudentAlert } from '../../services/mockFacultyData';

interface AtRiskAlertsCardProps {
  alerts: AtRiskStudentAlert[];
  onSelectStudent: (studentId: string) => void;
  onIntervene: (student: AtRiskStudentAlert) => void;
}

export const AtRiskAlertsCard: React.FC<AtRiskAlertsCardProps> = ({
  alerts,
  onSelectStudent,
  onIntervene
}) => {
  return (
    <div className="bg-white rounded-xl p-5 border border-[#E2E2DE] shadow-card flex flex-col justify-between h-full">
      <div>
        <div className="flex items-center justify-between pb-3 mb-3 border-b border-[#E2E2DE]">
          <div className="flex items-center gap-2">
            <span className="p-1.5 rounded-lg bg-jit-red-light text-jit-red">
              <ShieldAlert className="w-4 h-4" />
            </span>
            <div>
              <h3 className="text-sm font-bold text-[#1E1F20] font-heading">
                Students Requiring Academic Attention
              </h3>
              <p className="text-[11px] text-[#737775]">
                Early warning alerts triggered prior to semester exams
              </p>
            </div>
          </div>
          <span className="text-[11px] bg-jit-red-light text-jit-red font-semibold px-2 py-0.5 rounded-full border border-jit-red/20">
            {alerts.length} Flagged
          </span>
        </div>

        <div className="space-y-3">
          {alerts.length === 0 ? (
            <div className="py-8 px-4 text-center rounded-xl bg-[#F7F7F4] border border-dashed border-[#D2D2CC]">
              <div className="w-8 h-8 mx-auto mb-2 rounded-full bg-academic-green-light flex items-center justify-center text-academic-green-dark">
                <AlertCircle className="w-4 h-4 text-academic-green-dark" />
              </div>
              <h4 className="text-xs font-bold text-[#1E1F20]">No Mentees Currently At-Risk</h4>
              <p className="text-[11px] text-[#737775] mt-1 max-w-xs mx-auto leading-relaxed">
                No student in this cohort is flagged by the attendance, weak-topic, CGPA or overdue-task rules.
              </p>
            </div>
          ) : (
            alerts.map((alert) => (
              <div
                key={alert.id}
              className="p-3 rounded-lg border border-[#E2E2DE] hover:border-jit-red/40 bg-[#F7F7F4]/60 hover:bg-white transition-all space-y-2 group"
            >
              <div className="flex items-start justify-between gap-2">
                <div>
                  <div className="flex items-center gap-2">
                    <span className="text-xs font-bold text-[#1E1F20] group-hover:text-jit-red transition-colors">
                      {alert.name}
                    </span>
                    <span className="text-[10px] text-[#737775] font-mono bg-[#E5E5E2] px-1.5 py-0.2 rounded">
                      {alert.rollNumber}
                    </span>
                    <span
                      className={`text-[10px] font-semibold px-1.5 py-0.2 rounded ${
                        alert.severity === 'Critical'
                          ? 'bg-jit-red text-white'
                          : 'bg-amber-100 text-amber-800'
                      }`}
                    >
                      {alert.severity}
                    </span>
                  </div>
                  <div className="text-[11px] text-jit-red font-medium mt-0.5 flex items-center gap-1">
                    <AlertCircle className="w-3 h-3" />
                    {alert.primaryRisk}{alert.attendance != null ? ` · Attendance ${alert.attendance}%` : ''}
                  </div>
                </div>

                <div className="flex items-center gap-1.5">
                  <button
                    type="button"
                    onClick={() => onIntervene(alert)}
                    className="px-2.5 py-1 rounded bg-jit-red hover:bg-jit-red-hover text-white text-[11px] font-semibold flex items-center gap-1 transition-colors cursor-pointer"
                    title="Assign targeted micro-drill or mentoring task"
                  >
                    <Zap className="w-3 h-3" />
                    <span>Intervene</span>
                  </button>
                  <button
                    type="button"
                    onClick={() => onSelectStudent(alert.studentId)}
                    className="p-1 rounded text-[#737775] hover:text-[#1E1F20] hover:bg-[#E5E5E2] transition-colors cursor-pointer"
                    title="Inspect 4-Year Trajectory"
                  >
                    <ArrowUpRight className="w-4 h-4" />
                  </button>
                </div>
              </div>

              {/* Longitudinal Persistent Gap Note */}
              <div className="bg-white p-2 rounded border border-[#E2E2DE] text-[11px] text-[#454746]">
                <span className="font-semibold text-[#1E1F20]">Longitudinal Gap: </span>
                {alert.persistentGap}
              </div>
            </div>
          ))
        )}
        </div>
      </div>

      <div className="pt-3 mt-3 border-t border-[#E2E2DE] flex items-center justify-between text-[11px] text-[#737775]">
        <span>Automated risk detection rules (Cao & Mai 2025 predictive model)</span>
        <span className="font-medium text-jit-red">Advisory flags · Faculty retains grading</span>
      </div>
    </div>
  );
};
