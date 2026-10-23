import React, { useState, useEffect } from 'react';
import { X, UserCheck, Calendar, AlertCircle } from 'lucide-react';
import type { DepartmentRecord } from './CreateDepartmentModal';

interface AppointHodModalProps {
  isOpen: boolean;
  onClose: () => void;
  department: DepartmentRecord | null;
  onHodAppointed: (departmentId: number, hodName: string) => void;
}

interface FacultyOption {
  id: number;
  name: string;
  employeeCode: string;
  department: string;
  designation: string;
}

export const AppointHodModal: React.FC<AppointHodModalProps> = ({
  isOpen,
  onClose,
  department,
  onHodAppointed
}) => {
  const [facultyList, setFacultyList] = useState<FacultyOption[]>([]);
  const [selectedFacultyId, setSelectedFacultyId] = useState<number | ''>('');
  const [startDate, setStartDate] = useState<string>(() => new Date().toISOString().split('T')[0]);
  const [remarks, setRemarks] = useState('');
  const [isLoadingFaculty, setIsLoadingFaculty] = useState(false);
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [errorMessage, setErrorMessage] = useState('');

  useEffect(() => {
    if (!isOpen || !department) return;

    const fetchFaculty = async () => {
      setIsLoadingFaculty(true);
      setErrorMessage('');
      try {
        const token = localStorage.getItem('nslb_token') || localStorage.getItem('token');
        const res = await fetch('/api/v1/faculty', {
          headers: token ? { Authorization: `Bearer ${token}` } : {}
        });
        if (res.ok) {
          const data: any[] = await res.json();
          // Filter to department faculty first or fallback to all
          const deptFaculty = data.filter((f) => 
            f.department && f.department.toLowerCase().includes(department.name.toLowerCase().substring(0, 4))
          );
          const list = deptFaculty.length > 0 ? deptFaculty : data;
          setFacultyList(list);
          if (list.length > 0) {
            setSelectedFacultyId(list[0].id);
          }
        }
      } catch (err) {
        setErrorMessage('Failed to load eligible faculty list.');
      } finally {
        setIsLoadingFaculty(false);
      }
    };

    fetchFaculty();
    setRemarks(`Appointed for Academic Year ${new Date().getFullYear()}-${new Date().getFullYear() + 1} leadership tenure.`);
  }, [isOpen, department]);

  if (!isOpen || !department) return null;

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedFacultyId) {
      setErrorMessage('Please select a faculty member to appoint as H.O.D.');
      return;
    }

    setIsSubmitting(true);
    setErrorMessage('');

    try {
      const token = localStorage.getItem('nslb_token') || localStorage.getItem('token');
      const res = await fetch(`/api/v1/departments/${department.id}/hod`, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          ...(token ? { Authorization: `Bearer ${token}` } : {})
        },
        body: JSON.stringify({
          facultyId: Number(selectedFacultyId),
          startDate: startDate,
          remarks: remarks.trim()
        })
      });

      const data = await res.json();
      setIsSubmitting(false);

      if (res.ok) {
        onHodAppointed(Number(department.id), data.facultyName);
        onClose();
      } else {
        setErrorMessage(data.message || 'Failed to appoint Head of Department.');
      }
    } catch (err) {
      setIsSubmitting(false);
      setErrorMessage('Network error occurred while appointing H.O.D.');
    }
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/60 backdrop-blur-xs">
      <div className="bg-white rounded-2xl max-w-lg w-full border border-[#E2E2DE] shadow-2xl overflow-hidden animate-in fade-in zoom-in-95 duration-150">
        <div className="p-5 border-b border-[#E2E2DE] flex items-center justify-between bg-[#F7F7F4]/80">
          <div className="flex items-center gap-3">
            <div className="p-2 rounded-xl bg-academic-green-light text-academic-green-dark">
              <UserCheck className="w-5 h-5" />
            </div>
            <div>
              <h2 className="text-base font-bold text-[#1E1F20] font-heading">
                Appoint Head of Department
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

        <form onSubmit={handleSubmit} className="p-6 space-y-4">
          {errorMessage && (
            <div className="p-3 rounded-xl bg-jit-red/10 border border-jit-red/20 text-jit-red text-xs flex items-center gap-2">
              <AlertCircle className="w-4 h-4 shrink-0" />
              <span>{errorMessage}</span>
            </div>
          )}

          <div className="p-3 bg-amber-50/70 border border-amber-200/80 rounded-xl text-xs text-amber-900">
            Current H.O.D.: <strong>{department.hodName || 'None assigned'}</strong>. Appointing a new H.O.D. will automatically mark the preceding tenure as superseded and preserve full audit history.
          </div>

          <div>
            <label className="block text-xs font-bold text-[#454746] mb-1.5">
              Select Professor / Senior Faculty *
            </label>
            {isLoadingFaculty ? (
              <div className="text-xs text-[#737775] py-2">Loading faculty roster...</div>
            ) : (
              <select
                required
                value={selectedFacultyId}
                onChange={(e) => setSelectedFacultyId(Number(e.target.value))}
                className="w-full text-xs bg-white text-[#1E1F20] px-3 py-2 rounded-xl border border-[#E2E2DE] focus:border-jit-red focus:outline-none"
              >
                {facultyList.map((f) => (
                  <option key={f.id} value={f.id}>
                    {f.name} ({f.employeeCode || 'FAC'} - {f.designation || 'Faculty'})
                  </option>
                ))}
              </select>
            )}
          </div>

          <div>
            <label className="block text-xs font-bold text-[#454746] mb-1.5">
              Appointment Effective Date *
            </label>
            <div className="relative">
              <Calendar className="w-4 h-4 text-[#737775] absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none" />
              <input
                type="date"
                required
                value={startDate}
                onChange={(e) => setStartDate(e.target.value)}
                className="w-full text-xs bg-white text-[#1E1F20] pl-9 pr-3 py-2 rounded-xl border border-[#E2E2DE] focus:border-jit-red focus:outline-none"
              />
            </div>
          </div>

          <div>
            <label className="block text-xs font-bold text-[#454746] mb-1.5">
              Tenure Remarks / Council Resolution
            </label>
            <textarea
              rows={2}
              value={remarks}
              onChange={(e) => setRemarks(e.target.value)}
              placeholder="e.g. Appointed pursuant to Academic Governing Council Resolution No. 24/AY26"
              className="w-full text-xs bg-white text-[#1E1F20] px-3 py-2 rounded-xl border border-[#E2E2DE] focus:border-jit-red focus:outline-none resize-none"
            />
          </div>

          <div className="pt-3 border-t border-[#E2E2DE] flex items-center justify-end gap-2.5">
            <button
              type="button"
              onClick={onClose}
              className="px-4 py-2 rounded-xl text-xs font-semibold text-[#454746] hover:bg-[#E5E5E2] transition-colors cursor-pointer"
            >
              Cancel
            </button>
            <button
              type="submit"
              disabled={isSubmitting || isLoadingFaculty || facultyList.length === 0}
              className="bg-academic-green hover:bg-academic-green-dark text-white text-xs font-bold px-4 py-2 rounded-xl shadow-xs transition-colors flex items-center gap-1.5 cursor-pointer disabled:opacity-50"
            >
              <UserCheck className="w-3.5 h-3.5" />
              <span>{isSubmitting ? 'Confirming...' : 'Confirm Appointment'}</span>
            </button>
          </div>
        </form>
      </div>
    </div>
  );
};
