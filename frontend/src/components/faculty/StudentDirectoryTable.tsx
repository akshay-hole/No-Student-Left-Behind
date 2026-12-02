import React, { useState } from 'react';
import { Search, UserPlus, FileSpreadsheet, Eye, ChevronRight } from 'lucide-react';
import type { FacultyStudentItem } from '../../services/mockFacultyData';

interface StudentDirectoryTableProps {
  students: FacultyStudentItem[];
  selectedBatch?: string;
  onSelectStudent: (student: FacultyStudentItem) => void;
  onOpenAddStudent: () => void;
}

export const StudentDirectoryTable: React.FC<StudentDirectoryTableProps> = ({
  students,
  selectedBatch,
  onSelectStudent,
  onOpenAddStudent
}) => {
  const [searchQuery, setSearchQuery] = useState('');
  const [statusFilter, setStatusFilter] = useState<'ALL' | 'Good Standing' | 'Attention Needed' | 'Critical At-Risk'>('ALL');

  const filtered = students.filter((s) => {
    const matchesSearch =
      s.name.toLowerCase().includes(searchQuery.toLowerCase()) ||
      s.rollNumber.toLowerCase().includes(searchQuery.toLowerCase()) ||
      s.email.toLowerCase().includes(searchQuery.toLowerCase());

    const matchesStatus = statusFilter === 'ALL' || s.status === statusFilter;

    return matchesSearch && matchesStatus;
  });

  return (
    <div className="bg-white rounded-xl border border-[#E2E2DE] shadow-card overflow-hidden">
      {/* Table Header & Controls */}
      <div className="p-4 border-b border-[#E2E2DE] flex flex-col sm:flex-row items-stretch sm:items-center justify-between gap-3 bg-[#F7F7F4]/50">
        <div>
          <h3 className="text-sm font-bold text-[#1E1F20] font-heading">
            Authorized Student Directory
          </h3>
          <p className="text-[11px] text-[#737775]">
            Class section roster: {selectedBatch || 'Current Cohort'} ({students.length} Total Enrolled Mentees)
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          {/* Search Box */}
          <div className="relative min-w-[200px]">
            <Search className="w-3.5 h-3.5 text-[#737775] absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none" />
            <input
              type="text"
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              placeholder="Search name, roll no..."
              className="w-full bg-white text-xs text-[#1E1F20] placeholder-[#737775] pl-8 pr-3 py-1.5 rounded-lg border border-[#E2E2DE] focus:border-jit-red focus:outline-none transition-all"
            />
          </div>

          {/* Status Filter Dropdown */}
          <select
            value={statusFilter}
            onChange={(e) => setStatusFilter(e.target.value as any)}
            className="bg-white text-xs text-[#454746] px-2.5 py-1.5 rounded-lg border border-[#E2E2DE] focus:border-jit-red focus:outline-none cursor-pointer"
          >
            <option value="ALL">All Standings ({students.length})</option>
            <option value="Good Standing">Good Standing</option>
            <option value="Attention Needed">Attention Needed</option>
            <option value="Critical At-Risk">Critical At-Risk</option>
          </select>

          {/* Add Student Action */}
          <button
            type="button"
            onClick={onOpenAddStudent}
            className="bg-jit-red hover:bg-jit-red-hover text-white text-xs font-semibold px-3 py-1.5 rounded-lg flex items-center gap-1.5 shadow-xs transition-colors cursor-pointer"
          >
            <UserPlus className="w-3.5 h-3.5" />
            <span>Add Student</span>
          </button>
        </div>
      </div>

      {/* Responsive Table */}
      <div className="overflow-x-auto">
        <table className="w-full text-left border-collapse">
          <thead>
            <tr className="bg-[#F7F7F4] text-[11px] font-semibold text-[#737775] uppercase tracking-wider border-b border-[#E2E2DE]">
              <th className="py-3 px-4">Roll No</th>
              <th className="py-3 px-4">Student Name</th>
              <th className="py-3 px-4">Attendance</th>
              <th className="py-3 px-4">Diagnosed Gaps</th>
              <th className="py-3 px-4">Advisory Points</th>
              <th className="py-3 px-4">Academic CGPA</th>
              <th className="py-3 px-4">Standing Status</th>
              <th className="py-3 px-4 text-right">Actions</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-[#E2E2DE] text-xs text-[#454746]">
            {filtered.length === 0 ? (
              <tr>
                <td colSpan={8} className="py-8 text-center text-xs text-[#737775]">
                  No students matched your search criteria.
                </td>
              </tr>
            ) : (
              filtered.map((student) => (
                <tr
                  key={student.id}
                  className="hover:bg-[#F7F7F4]/60 transition-colors group cursor-pointer"
                  onClick={() => onSelectStudent(student)}
                >
                  <td className="py-3 px-4 font-mono font-medium text-[#1E1F20]">
                    {student.rollNumber}
                  </td>
                  <td className="py-3 px-4">
                    <div className="font-semibold text-[#1E1F20] group-hover:text-jit-red transition-colors">
                      {student.name}
                    </div>
                    <div className="text-[10px] text-[#737775]">{student.email}</div>
                  </td>
                  <td className="py-3 px-4">
                    <span
                      className={`font-semibold ${
                        student.attendance != null && student.attendance < 75
                          ? 'text-jit-red'
                          : 'text-academic-green-dark'
                      }`}
                    >
                      {student.attendance != null ? `${student.attendance}%` : '—'}
                    </span>
                  </td>
                  <td className="py-3 px-4">
                    {student.weakTopicsCount > 0 ? (
                      <span className="inline-flex items-center gap-1 bg-jit-red-light text-jit-red text-[11px] font-medium px-2 py-0.5 rounded-full">
                        {student.weakTopicsCount} Detected
                      </span>
                    ) : (
                      <span className="text-[11px] text-[#737775]">None</span>
                    )}
                  </td>
                  <td className="py-3 px-4 font-semibold text-[#1E1F20]">
                    {student.advisoryPoints} <span className="text-[10px] font-normal text-[#737775]">pts</span>
                  </td>
                  <td className="py-3 px-4 font-bold text-[#1E1F20]">
                    {student.cgpa != null ? student.cgpa.toFixed(2) : '—'}
                  </td>
                  <td className="py-3 px-4">
                    <span
                      className={`text-[11px] font-semibold px-2 py-0.5 rounded-full border ${
                        student.status === 'Good Standing'
                          ? 'bg-academic-green-light text-academic-green-dark border-academic-green/20'
                          : student.status === 'Attention Needed'
                          ? 'bg-amber-50 text-amber-800 border-amber-200'
                          : 'bg-jit-red-light text-jit-red border-jit-red/20'
                      }`}
                    >
                      {student.status}
                    </span>
                  </td>
                  <td className="py-3 px-4 text-right" onClick={(e) => e.stopPropagation()}>
                    <button
                      type="button"
                      onClick={() => onSelectStudent(student)}
                      className="px-2.5 py-1 rounded bg-[#E5E5E2] hover:bg-jit-red hover:text-white text-[#454746] text-[11px] font-medium transition-colors inline-flex items-center gap-1 cursor-pointer"
                    >
                      <Eye className="w-3 h-3" />
                      <span>Inspect 4-Yr</span>
                      <ChevronRight className="w-3 h-3" />
                    </button>
                  </td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>

      {/* Footer Summary */}
      <div className="p-3 border-t border-[#E2E2DE] bg-[#F7F7F4]/40 flex items-center justify-between text-[11px] text-[#737775]">
        <span>Showing {filtered.length} of {students.length} authorized students</span>
        <div className="flex items-center gap-2">
          <button type="button" className="text-jit-red hover:underline flex items-center gap-1 cursor-pointer">
            <FileSpreadsheet className="w-3 h-3" /> Export Cohort CSV
          </button>
        </div>
      </div>
    </div>
  );
};
