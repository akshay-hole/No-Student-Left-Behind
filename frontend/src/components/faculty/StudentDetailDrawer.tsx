import React from 'react';
import { X, AlertTriangle, History, BookOpen } from 'lucide-react';
import type { FacultyStudentItem } from '../../services/mockFacultyData';

interface StudentDetailDrawerProps {
  student: FacultyStudentItem | null;
  onClose: () => void;
}

export const StudentDetailDrawer: React.FC<StudentDetailDrawerProps> = ({
  student,
  onClose
}) => {
  if (!student) return null;

  return (
    <div className="fixed inset-0 z-50 overflow-hidden bg-black/40 backdrop-blur-xs flex justify-end animate-in fade-in">
      <div className="w-full max-w-2xl bg-white h-full shadow-2xl flex flex-col justify-between border-l border-[#E2E2DE] animate-in slide-in-from-right duration-200">
        
        {/* Top Header */}
        <div className="p-5 border-b border-[#E2E2DE] flex items-center justify-between bg-[#F7F7F4]">
          <div className="flex items-center gap-3">
            <div className="w-10 h-10 rounded-full bg-[#353738] text-white flex items-center justify-center font-bold text-sm">
              {student.name.split(' ').map(n => n[0]).join('')}
            </div>
            <div>
              <div className="flex items-center gap-2">
                <h3 className="text-base font-bold text-[#1E1F20] font-heading">
                  {student.name}
                </h3>
                <span className="text-xs font-mono bg-[#E5E5E2] text-[#454746] px-2 py-0.5 rounded">
                  {student.rollNumber}
                </span>
              </div>
              <p className="text-xs text-[#737775]">
                {student.branch} · {student.year} Division {student.division}
              </p>
            </div>
          </div>

          <button
            onClick={onClose}
            className="p-2 rounded-lg text-[#737775] hover:text-[#1E1F20] hover:bg-[#E5E5E2] transition-colors"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        {/* Scrollable Body Content */}
        <div className="flex-1 overflow-y-auto p-5 space-y-6 text-xs text-[#454746]">
          {/* Quick Metrics Banner */}
          <div className="grid grid-cols-4 gap-3 bg-[#F7F7F4] p-3.5 rounded-xl border border-[#E2E2DE]">
            <div>
              <div className="text-[11px] text-[#737775]">CGPA</div>
              <div className="text-lg font-bold text-[#1E1F20]">{student.cgpa.toFixed(2)}</div>
            </div>
            <div>
              <div className="text-[11px] text-[#737775]">Attendance</div>
              <div className={`text-lg font-bold ${student.attendance < 75 ? 'text-jit-red' : 'text-academic-green-dark'}`}>
                {student.attendance}%
              </div>
            </div>
            <div>
              <div className="text-[11px] text-[#737775]">Advisory Points</div>
              <div className="text-lg font-bold text-jit-red">{student.advisoryPoints} pts</div>
            </div>
            <div>
              <div className="text-[11px] text-[#737775]">Academic Standing</div>
              <div className="text-xs font-bold mt-1 text-[#1E1F20]">{student.status}</div>
            </div>
          </div>

          {/* Longitudinal Continuous Memory Demonstration */}
          <div className="space-y-3">
            <div className="flex items-center gap-2 text-xs font-bold text-[#1E1F20] uppercase tracking-wider">
              <History className="w-4 h-4 text-jit-red" />
              <span>Four-Year Longitudinal Learning Record</span>
            </div>
            
            <p className="text-xs text-[#737775] leading-relaxed">
              Unlike traditional single-semester amnesia, the system remembers topic mastery across all four engineering years.
            </p>

            <div className="relative pl-6 space-y-4 before:absolute before:left-2 before:top-2 before:bottom-2 before:w-0.5 before:bg-[#E2E2DE]">
              {student.fourYearGaps && student.fourYearGaps.length > 0 ? (
                student.fourYearGaps.map((item, idx) => (
                  <div key={idx} className="relative bg-[#F7F7F4] p-3 rounded-lg border border-[#E2E2DE] space-y-1">
                    <span className="absolute -left-[23px] top-3.5 w-2.5 h-2.5 rounded-full bg-jit-red border-2 border-white ring-2 ring-[#E2E2DE]" />
                    <div className="flex items-center justify-between text-[11px]">
                      <span className="font-bold text-[#1E1F20]">{item.year} · {item.semester} ({item.subject})</span>
                      <span className={`font-semibold px-2 py-0.2 rounded-full ${
                        item.status === 'Resolved'
                          ? 'bg-academic-green-light text-academic-green-dark'
                          : item.status === 'Persistent'
                          ? 'bg-jit-red-light text-jit-red'
                          : 'bg-amber-100 text-amber-800'
                      }`}>
                        {item.status}
                      </span>
                    </div>
                    <div className="text-xs text-[#454746] font-medium">
                      Diagnosed Gap: <span className="text-[#1E1F20]">{item.gapDetected}</span>
                    </div>
                  </div>
                ))
              ) : (
                <div className="bg-[#F7F7F4] p-3 rounded-lg border border-[#E2E2DE]">
                  <span className="text-[11px] text-[#737775]">
                    No historical cross-year gaps recorded for this student profile.
                  </span>
                </div>
              )}
            </div>
          </div>

          {/* Academic Advisor Mentoring Notes */}
          <div className="bg-white p-4 rounded-xl border border-[#E2E2DE] shadow-xs space-y-2">
            <h4 className="font-bold text-[#1E1F20] flex items-center gap-1.5 text-xs">
              <BookOpen className="w-3.5 h-3.5 text-jit-red" />
              Advisor Clinical Assessment & Notes
            </h4>
            <p className="text-xs text-[#454746] leading-relaxed bg-[#F7F7F4] p-3 rounded-lg border border-[#E2E2DE]">
              {student.longitudinalNotes || 'Student is maintaining satisfactory academic progress across core computing units.'}
            </p>
          </div>

          {/* Non-Negotiable Grading Disclaimer */}
          <div className="p-3 bg-jit-red-light/60 rounded-xl border border-jit-red-subtle text-[11px] text-[#454746] space-y-1">
            <div className="font-bold text-jit-red flex items-center gap-1">
              <AlertTriangle className="w-3.5 h-3.5" />
              Grading Principle Guarantee
            </div>
            <p className="leading-normal">
              Performance points and diagnostic suggestions are strictly advisory indicators to aid your mentoring. 
              The system never overrides official marks or University grading authority.
            </p>
          </div>
        </div>

        {/* Footer Actions */}
        <div className="p-4 border-t border-[#E2E2DE] bg-[#F7F7F4] flex items-center justify-between">
          <span className="text-[11px] text-[#737775]">
            Last updated: Today, 10:45 AM
          </span>
          <div className="flex items-center gap-2">
            <button
              onClick={onClose}
              className="px-4 py-2 rounded-lg border border-[#E2E2DE] bg-white hover:bg-[#F7F7F4] text-xs font-medium text-[#454746] transition-colors"
            >
              Close Inspection
            </button>
            <button
              onClick={() => alert(`Assigned remedial micro-task drill to ${student.name}`)}
              className="px-4 py-2 rounded-lg bg-jit-red hover:bg-jit-red-hover text-white text-xs font-semibold shadow-xs transition-colors cursor-pointer"
            >
              Assign Remedial Drill
            </button>
          </div>
        </div>
      </div>
    </div>
  );
};
