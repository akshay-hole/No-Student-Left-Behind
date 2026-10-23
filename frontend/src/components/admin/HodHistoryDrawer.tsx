import React, { useState, useEffect } from 'react';
import { X, History, UserCheck, Calendar } from 'lucide-react';
import type { DepartmentRecord } from './CreateDepartmentModal';

interface HodHistoryDrawerProps {
  isOpen: boolean;
  onClose: () => void;
  department: DepartmentRecord | null;
}

interface HodHistoryItem {
  id: number;
  departmentId: number;
  departmentName: string;
  facultyId: number;
  facultyName: string;
  employeeCode: string;
  startDate: string;
  endDate: string | null;
  status: 'ACTIVE' | 'SUPERSEDED';
  remarks: string;
}

export const HodHistoryDrawer: React.FC<HodHistoryDrawerProps> = ({
  isOpen,
  onClose,
  department
}) => {
  const [history, setHistory] = useState<HodHistoryItem[]>([]);
  const [isLoading, setIsLoading] = useState(false);

  useEffect(() => {
    if (!isOpen || !department) return;

    const fetchHistory = async () => {
      setIsLoading(true);
      try {
        const token = localStorage.getItem('nslb_token') || localStorage.getItem('token');
        const res = await fetch(`/api/v1/departments/${department.id}/hod/history`, {
          headers: token ? { Authorization: `Bearer ${token}` } : {}
        });
        if (res.ok) {
          const data: HodHistoryItem[] = await res.json();
          setHistory(data);
        }
      } catch (e) {
        console.warn('Could not load HOD history:', e);
      } finally {
        setIsLoading(false);
      }
    };

    fetchHistory();
  }, [isOpen, department]);

  if (!isOpen || !department) return null;

  return (
    <div className="fixed inset-0 z-50 flex justify-end bg-black/50 backdrop-blur-xs">
      <div className="bg-white w-full max-w-md h-full shadow-2xl flex flex-col border-l border-[#E2E2DE] animate-in slide-in-from-right duration-200">
        <div className="p-5 border-b border-[#E2E2DE] flex items-center justify-between bg-[#F7F7F4]/80">
          <div className="flex items-center gap-3">
            <div className="p-2 rounded-xl bg-jit-red-light text-jit-red">
              <History className="w-5 h-5" />
            </div>
            <div>
              <h2 className="text-base font-bold text-[#1E1F20] font-heading">
                H.O.D. Leadership Ledger
              </h2>
              <p className="text-xs text-[#737775]">
                {department.name} ({department.code})
              </p>
            </div>
          </div>
          <button
            type="button"
            onClick={onClose}
            className="p-1.5 rounded-lg text-[#737775] hover:text-[#1E1F20] hover:bg-[#E5E5E2] transition-colors cursor-pointer"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        <div className="p-6 overflow-y-auto flex-1 space-y-4">
          <div className="p-3 bg-[#F7F7F4] rounded-xl border border-[#E2E2DE] text-xs text-[#454746]">
            Complete historical lineage of appointed Department Heads for accreditation and institutional audit compliance.
          </div>

          {isLoading ? (
            <div className="py-12 text-center text-xs text-[#737775]">
              <div className="w-5 h-5 border-2 border-jit-red border-t-transparent rounded-full animate-spin mx-auto mb-2" />
              <span>Retrieving tenure history...</span>
            </div>
          ) : history.length === 0 ? (
            <div className="py-12 text-center text-xs text-[#737775] bg-[#F7F7F4] rounded-xl border border-dashed border-[#E2E2DE]">
              No past H.O.D. tenure records found for this department. Current HOD is {department.hodName || 'unassigned'}.
            </div>
          ) : (
            <div className="relative border-l-2 border-[#E2E2DE] ml-4 pl-4 space-y-6">
              {history.map((item) => {
                const isActive = item.status === 'ACTIVE';
                return (
                  <div key={item.id} className="relative group">
                    <div className={`absolute -left-[25px] top-0 w-4 h-4 rounded-full border-2 bg-white flex items-center justify-center ${
                      isActive ? 'border-academic-green text-academic-green' : 'border-[#A0A2A0] text-[#A0A2A0]'
                    }`}>
                      <div className={`w-1.5 h-1.5 rounded-full ${isActive ? 'bg-academic-green' : 'bg-[#A0A2A0]'}`} />
                    </div>

                    <div className="bg-[#F7F7F4] p-4 rounded-xl border border-[#E2E2DE] space-y-2">
                      <div className="flex items-center justify-between">
                        <span className="text-xs font-bold text-[#1E1F20] flex items-center gap-1.5">
                          <UserCheck className="w-3.5 h-3.5 text-jit-red" />
                          <span>{item.facultyName}</span>
                        </span>
                        <span className={`text-[10px] font-bold px-2 py-0.5 rounded-full uppercase tracking-wider ${
                          isActive 
                            ? 'bg-academic-green-light text-academic-green-dark border border-academic-green/30' 
                            : 'bg-[#E5E5E2] text-[#454746]'
                        }`}>
                          {item.status}
                        </span>
                      </div>

                      <div className="text-[11px] text-[#737775] font-mono">
                        Emp ID: {item.employeeCode}
                      </div>

                      <div className="flex items-center gap-2 text-[11px] text-[#454746]">
                        <Calendar className="w-3 h-3 text-[#737775]" />
                        <span>
                          {item.startDate} &rarr; {item.endDate ? item.endDate : 'Present (Active)'}
                        </span>
                      </div>

                      {item.remarks && (
                        <div className="text-[11px] text-[#737775] italic bg-white p-2 rounded-lg border border-[#E2E2DE]">
                          "{item.remarks}"
                        </div>
                      )}
                    </div>
                  </div>
                );
              })}
            </div>
          )}
        </div>

        <div className="p-4 border-t border-[#E2E2DE] bg-[#F7F7F4] text-right">
          <button
            type="button"
            onClick={onClose}
            className="px-4 py-2 bg-white border border-[#E2E2DE] hover:bg-[#E5E5E2] text-[#1E1F20] text-xs font-semibold rounded-xl cursor-pointer"
          >
            Close Ledger
          </button>
        </div>
      </div>
    </div>
  );
};
