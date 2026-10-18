import { BookOpen, ChevronRight, GraduationCap, Layers, PenTool } from 'lucide-react';

export interface AssignedSubjectItem {
  assignmentId: number;
  subjectId: number;
  subjectCode: string;
  subjectName: string;
  department: string;
  semesterNumber: number;
  yearCode: string;
  division: string;
  academicYear: string;
  topics: {
    id: number;
    unitNumber: number;
    title: string;
    difficultyLevel: string;
  }[];
}

interface TeachingAssignmentsCardProps {
  assignments: AssignedSubjectItem[];
  selectedSubjectId: number | null;
  onSelectSubject: (subjectId: number) => void;
  onOpenMarksModal: (subjectId?: number) => void;
}

export const TeachingAssignmentsCard: React.FC<TeachingAssignmentsCardProps> = ({
  assignments,
  selectedSubjectId,
  onSelectSubject,
  onOpenMarksModal
}) => {
  return (
    <div className="bg-white rounded-2xl border border-[#E2E2DE] p-5 shadow-sm space-y-4">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 pb-3 border-b border-[#F0F0EC]">
        <div className="flex items-center gap-2.5">
          <div className="p-2 rounded-xl bg-jit-red/10 text-jit-red">
            <BookOpen className="w-5 h-5" />
          </div>
          <div>
            <h3 className="text-sm font-bold text-[#1E1F20] font-heading tracking-tight">
              My Teaching Allocations & Course Portfolios
            </h3>
            <p className="text-xs text-[#737775]">
              Multi-semester course loads allocated for AY 2025–2026 across engineering tiers
            </p>
          </div>
        </div>

        <button
          type="button"
          onClick={() => onOpenMarksModal(selectedSubjectId || (assignments[0]?.subjectId))}
          className="inline-flex items-center justify-center gap-2 px-3.5 py-2 rounded-xl bg-jit-red hover:bg-jit-red-hover text-white text-xs font-bold uppercase tracking-wider shadow-sm transition-all cursor-pointer self-start sm:self-auto"
        >
          <PenTool className="w-3.5 h-3.5" />
          <span>Record Exam & CIE Marks</span>
        </button>
      </div>

      {assignments.length === 0 ? (
        <div className="py-8 text-center bg-[#F7F7F4] rounded-xl border border-dashed border-[#D2D2CC]">
          <p className="text-xs text-[#737775]">No active course allocations assigned yet.</p>
        </div>
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-3 gap-3">
          {assignments.map((assignment) => {
            const isSelected = selectedSubjectId === assignment.subjectId;
            return (
              <div
                key={assignment.assignmentId || assignment.subjectId}
                onClick={() => onSelectSubject(assignment.subjectId)}
                className={`p-3.5 rounded-xl border transition-all cursor-pointer text-left relative group ${
                  isSelected
                    ? 'border-jit-red bg-jit-red/5 ring-1 ring-jit-red shadow-sm'
                    : 'border-[#E2E2DE] bg-[#F7F7F4]/60 hover:bg-white hover:border-[#C8C8C4]'
                }`}
              >
                <div className="flex items-center justify-between mb-2">
                  <span className="text-[10px] font-bold px-2 py-0.5 rounded-full bg-white border border-[#E2E2DE] text-[#454746] flex items-center gap-1 shadow-2xs">
                    <GraduationCap className="w-3 h-3 text-jit-red" />
                    <span>{assignment.yearCode} · Sem {assignment.semesterNumber}</span>
                  </span>
                  <span className="text-[10px] font-semibold text-[#737775] bg-[#E5E5E2] px-2 py-0.5 rounded-md">
                    {assignment.division}
                  </span>
                </div>

                <div className="font-mono text-xs font-bold text-jit-red tracking-wide">
                  {assignment.subjectCode}
                </div>
                <h4 className="text-xs font-bold text-[#1E1F20] line-clamp-1 mt-0.5 group-hover:text-jit-red transition-colors">
                  {assignment.subjectName}
                </h4>

                <div className="flex items-center justify-between text-[11px] text-[#737775] mt-3 pt-2.5 border-t border-[#E8E8E4]">
                  <span className="flex items-center gap-1">
                    <Layers className="w-3 h-3 text-[#737775]" />
                    <span>{assignment.topics.length} Syllabus Units</span>
                  </span>
                  <button
                    type="button"
                    onClick={(e) => {
                      e.stopPropagation();
                      onOpenMarksModal(assignment.subjectId);
                    }}
                    className="text-jit-red hover:underline font-semibold flex items-center gap-0.5"
                  >
                    <span>Fill Marks</span>
                    <ChevronRight className="w-3 h-3" />
                  </button>
                </div>
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
};
