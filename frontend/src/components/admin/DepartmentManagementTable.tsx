import React, { useState } from 'react';
import { Building2, Plus, Users, GraduationCap, Search, Edit2, UserCheck, History, ShieldCheck } from 'lucide-react';
import type { DepartmentRecord } from './CreateDepartmentModal';

interface DepartmentManagementTableProps {
  departments: DepartmentRecord[];
  canCreateDepartment?: boolean;
  onCreateDepartmentClick: () => void;
  onEditDepartmentClick?: (dept: DepartmentRecord) => void;
  onAppointHodClick?: (dept: DepartmentRecord) => void;
  onViewHodHistoryClick?: (dept: DepartmentRecord) => void;
  onAssignDeptAdminClick?: (dept: DepartmentRecord) => void;
  searchQuery?: string;
}

export const DepartmentManagementTable: React.FC<DepartmentManagementTableProps> = ({
  departments,
  canCreateDepartment = true,
  onCreateDepartmentClick,
  onEditDepartmentClick,
  onAppointHodClick,
  onViewHodHistoryClick,
  onAssignDeptAdminClick,
  searchQuery = ''
}) => {
  const [searchTerm, setSearchTerm] = useState('');
  const activeSearch = searchQuery || searchTerm;

  const filteredDepts = departments.filter((d) => 
    d.name.toLowerCase().includes(activeSearch.toLowerCase()) ||
    d.code.toLowerCase().includes(activeSearch.toLowerCase()) ||
    (d.hodName && d.hodName.toLowerCase().includes(activeSearch.toLowerCase()))
  );

  return (
    <div className="bg-white rounded-2xl border border-[#E2E2DE] shadow-card overflow-hidden">
      {/* Table Header Bar */}
      <div className="p-4 sm:p-5 border-b border-[#E2E2DE] flex flex-col sm:flex-row sm:items-center justify-between gap-3 bg-[#F7F7F4]/40">
        <div>
          <h2 className="text-sm font-bold text-[#1E1F20] font-heading flex items-center gap-2">
            <Building2 className="w-4 h-4 text-jit-red" />
            <span>Academic Departments Directory ({departments.length})</span>
          </h2>
          <p className="text-[11px] text-[#737775] mt-0.5">
            Institutional branch faculties, student enrollments, H.O.D. leadership and Department Admin delegation
          </p>
        </div>

        <div className="flex items-center gap-2.5">
          <div className="relative">
            <Search className="w-3.5 h-3.5 text-[#737775] absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none" />
            <input
              type="text"
              value={searchTerm}
              onChange={(e) => setSearchTerm(e.target.value)}
              placeholder="Search departments..."
              className="bg-white border border-[#E2E2DE] rounded-xl pl-8 pr-3 py-1.5 text-xs text-[#1E1F20] focus:border-jit-red focus:outline-none w-48"
            />
          </div>

          {canCreateDepartment && (
            <button
              type="button"
              onClick={onCreateDepartmentClick}
              className="bg-jit-red hover:bg-jit-red-hover text-white text-xs font-semibold px-3 py-1.5 rounded-xl flex items-center gap-1.5 shadow-xs transition-colors cursor-pointer"
            >
              <Plus className="w-3.5 h-3.5" />
              <span>New Department</span>
            </button>
          )}
        </div>
      </div>

      {/* Table */}
      <div className="overflow-x-auto">
        <table className="w-full text-left text-xs">
          <thead>
            <tr className="border-b border-[#E2E2DE] bg-[#F7F7F4]/80 text-[#737775] font-semibold text-[11px]">
              <th className="py-3 px-4">Department Name</th>
              <th className="py-3 px-4">Code</th>
              <th className="py-3 px-4">Head of Department</th>
              <th className="py-3 px-4">Faculty Members</th>
              <th className="py-3 px-4">Enrolled Students</th>
              <th className="py-3 px-4">Intake Capacity</th>
              <th className="py-3 px-4 text-right">Governance Actions</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-[#E2E2DE]">
            {filteredDepts.length === 0 ? (
              <tr>
                <td colSpan={7} className="py-8 text-center text-xs text-[#737775]">
                  No departments found. Click "New Department" to provision one.
                </td>
              </tr>
            ) : (
              filteredDepts.map((dept) => (
                <tr key={dept.id} className="hover:bg-[#F7F7F4]/50 transition-colors">
                  <td className="py-3 px-4 font-semibold text-[#1E1F20]">
                    <div className="flex items-center gap-2">
                      <div className="w-7 h-7 rounded-lg bg-jit-red-light text-jit-red flex items-center justify-center font-bold text-xs shrink-0">
                        {dept.code.substring(0, 2)}
                      </div>
                      <div>
                        <div>{dept.name}</div>
                        {dept.description && (
                          <div className="text-[10px] text-[#737775] font-normal truncate max-w-xs">
                            {dept.description}
                          </div>
                        )}
                      </div>
                    </div>
                  </td>
                  <td className="py-3 px-4">
                    <span className="px-2 py-0.5 rounded-md bg-[#E5E5E2] font-mono text-[10px] font-bold text-[#454746]">
                      {dept.code}
                    </span>
                  </td>
                  <td className="py-3 px-4 text-[#454746] font-medium">
                    <div className="flex items-center gap-1.5">
                      <UserCheck className="w-3.5 h-3.5 text-academic-green shrink-0" />
                      <span>{dept.hodName || 'To be appointed'}</span>
                    </div>
                  </td>
                  <td className="py-3 px-4">
                    <span className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full bg-academic-green-light text-academic-green-dark text-[11px] font-semibold">
                      <Users className="w-3 h-3" />
                      {dept.facultyCount} Faculty
                    </span>
                  </td>
                  <td className="py-3 px-4">
                    <span className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full bg-[#F7F7F4] border border-[#E2E2DE] text-[#1E1F20] text-[11px] font-semibold">
                      <GraduationCap className="w-3 h-3 text-jit-red" />
                      {dept.studentCount} Students
                    </span>
                  </td>
                  <td className="py-3 px-4 text-[#737775]">
                    {dept.intakeCapacity || 120} seats/yr
                  </td>
                  <td className="py-3 px-4 text-right">
                    <div className="flex items-center justify-end gap-1.5">
                      {onEditDepartmentClick && (
                        <button
                          type="button"
                          onClick={() => onEditDepartmentClick(dept)}
                          className="p-1.5 rounded-lg text-[#737775] hover:text-[#1E1F20] hover:bg-[#E5E5E2] transition-colors cursor-pointer"
                          title="Edit Department Details"
                        >
                          <Edit2 className="w-3.5 h-3.5" />
                        </button>
                      )}

                      {onAppointHodClick && (
                        <button
                          type="button"
                          onClick={() => onAppointHodClick(dept)}
                          className="px-2 py-1 rounded-lg text-[10px] font-bold text-academic-green-dark bg-academic-green-light hover:bg-academic-green/20 transition-colors cursor-pointer flex items-center gap-1"
                          title="Appoint or Replace H.O.D."
                        >
                          <UserCheck className="w-3 h-3" />
                          <span>H.O.D.</span>
                        </button>
                      )}

                      {onViewHodHistoryClick && (
                        <button
                          type="button"
                          onClick={() => onViewHodHistoryClick(dept)}
                          className="p-1.5 rounded-lg text-[#737775] hover:text-[#1E1F20] hover:bg-[#E5E5E2] transition-colors cursor-pointer"
                          title="View HOD Tenure History"
                        >
                          <History className="w-3.5 h-3.5" />
                        </button>
                      )}

                      {onAssignDeptAdminClick && (
                        <button
                          type="button"
                          onClick={() => onAssignDeptAdminClick(dept)}
                          className="px-2 py-1 rounded-lg text-[10px] font-bold text-[#8B1812] bg-[#8B1812]/10 hover:bg-[#8B1812]/20 transition-colors cursor-pointer flex items-center gap-1"
                          title="Assign Department Admin"
                        >
                          <ShieldCheck className="w-3 h-3" />
                          <span>Dept Admin</span>
                        </button>
                      )}
                    </div>
                  </td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>
    </div>
  );
};

