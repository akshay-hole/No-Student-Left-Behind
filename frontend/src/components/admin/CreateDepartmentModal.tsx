import React, { useState, useEffect, useRef } from 'react';
import { X, Building2, CheckCircle2, Search, UserCheck, ChevronDown } from 'lucide-react';

export interface DepartmentRecord {
  id: number;
  name: string;
  code: string;
  description?: string;
  hodName?: string;
  intakeCapacity?: number;
  facultyCount: number;
  studentCount: number;
  isActive: boolean;
  createdAt: string;
}

interface FacultyOption {
  id: number;
  userId: number;
  name: string;
  employeeCode: string;
  department: string;
  designation: string;
}

interface CreateDepartmentModalProps {
  isOpen: boolean;
  onClose: () => void;
  onDepartmentCreated: (dept: DepartmentRecord) => void;
}

export const CreateDepartmentModal: React.FC<CreateDepartmentModalProps> = ({
  isOpen,
  onClose,
  onDepartmentCreated
}) => {
  const [name, setName] = useState('');
  const [code, setCode] = useState('');
  const [hodName, setHodName] = useState('');
  const [intakeCapacity, setIntakeCapacity] = useState(120);
  const [description, setDescription] = useState('');
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [errorMessage, setErrorMessage] = useState('');
  const [isSuccess, setIsSuccess] = useState(false);

  // Searchable Faculty HOD Selection
  const [facultyList, setFacultyList] = useState<FacultyOption[]>([]);
  const [facultySearch, setFacultySearch] = useState('');
  const [selectedFaculty, setSelectedFaculty] = useState<FacultyOption | null>(null);
  const [isDropdownOpen, setIsDropdownOpen] = useState(false);
  const [isLoadingFaculty, setIsLoadingFaculty] = useState(false);
  const dropdownRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    if (!isOpen) return;

    // Reset form state on open
    setName('');
    setCode('');
    setHodName('');
    setSelectedFaculty(null);
    setFacultySearch('');
    setIntakeCapacity(120);
    setDescription('');
    setErrorMessage('');
    setIsSuccess(false);

    const fetchFaculties = async () => {
      setIsLoadingFaculty(true);
      try {
        const token = localStorage.getItem('nslb_token') || localStorage.getItem('token');
        const res = await fetch('/api/v1/faculty', {
          headers: token ? { Authorization: `Bearer ${token}` } : {}
        });
        if (res.ok) {
          const data: FacultyOption[] = await res.json();
          setFacultyList(data);
        }
      } catch (err) {
        console.warn('Failed to load faculties:', err);
      } finally {
        setIsLoadingFaculty(false);
      }
    };
    fetchFaculties();
  }, [isOpen]);

  useEffect(() => {
    const handleClickOutside = (event: MouseEvent) => {
      if (dropdownRef.current && !dropdownRef.current.contains(event.target as Node)) {
        setIsDropdownOpen(false);
      }
    };
    document.addEventListener('mousedown', handleClickOutside);
    return () => document.removeEventListener('mousedown', handleClickOutside);
  }, []);

  if (!isOpen) return null;

  const filteredFaculties = facultyList.filter((f) => {
    if (!facultySearch.trim()) return true;
    const query = facultySearch.toLowerCase();
    return (
      f.name.toLowerCase().includes(query) ||
      (f.employeeCode && f.employeeCode.toLowerCase().includes(query)) ||
      (f.department && f.department.toLowerCase().includes(query)) ||
      (f.designation && f.designation.toLowerCase().includes(query))
    );
  });

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!name.trim() || !code.trim()) {
      setErrorMessage('Please provide both Department Name and Code.');
      return;
    }

    setIsSubmitting(true);
    setErrorMessage('');

    try {
      const token = localStorage.getItem('nslb_token') || localStorage.getItem('token');
      const response = await fetch('/api/v1/departments', {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          ...(token ? { Authorization: `Bearer ${token}` } : {})
        },
        body: JSON.stringify({
          name: name.trim(),
          code: code.trim().toUpperCase(),
          hodFacultyId: selectedFaculty ? selectedFaculty.id : null,
          hodName: selectedFaculty ? selectedFaculty.name : (hodName.trim() || 'To be appointed'),
          intakeCapacity: Number(intakeCapacity) || 120,
          description: description.trim()
        })
      });

      if (!response.ok) {
        let errText = 'Failed to create department';
        try {
          const errJson = await response.json();
          if (errJson.message) errText = errJson.message;
        } catch {
          // ignore
        }
        setErrorMessage(errText);
        setIsSubmitting(false);
        return;
      }

      const newDept: DepartmentRecord = await response.json();
      setIsSubmitting(false);
      setIsSuccess(true);
      setTimeout(() => {
        onDepartmentCreated(newDept);
        setIsSuccess(false);
        onClose();
      }, 700);
    } catch (err) {
      console.warn('Department creation error:', err);
      setErrorMessage('Cannot connect to server. Please verify backend is running.');
      setIsSubmitting(false);
    }
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/40 backdrop-blur-xs animate-in fade-in">
      <div className="bg-white rounded-2xl max-w-lg w-full border border-[#E2E2DE] shadow-xl overflow-hidden">
        {/* Header */}
        <div className="p-4 sm:p-5 border-b border-[#E2E2DE] flex items-center justify-between bg-[#F7F7F4]/70">
          <div className="flex items-center gap-2">
            <span className="p-1.5 rounded-lg bg-jit-red-light text-jit-red">
              <Building2 className="w-4 h-4" />
            </span>
            <div>
              <h3 className="text-sm font-bold text-[#1E1F20] font-heading">
                Create Academic Department
              </h3>
              <p className="text-[11px] text-[#737775]">
                Institutional Console · Department Structural Provisioning & H.O.D. Leadership Selection
              </p>
            </div>
          </div>
          <button
            onClick={onClose}
            className="p-1.5 rounded-lg text-[#737775] hover:text-[#1E1F20] hover:bg-[#E5E5E2] transition-colors cursor-pointer"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        {/* Content */}
        {isSuccess ? (
          <div className="p-8 text-center space-y-3">
            <CheckCircle2 className="w-12 h-12 text-academic-green mx-auto animate-bounce" />
            <h4 className="text-base font-bold text-[#1E1F20]">Department Created</h4>
            <p className="text-xs text-[#737775]">
              {name} ({code}) has been created with {selectedFaculty ? selectedFaculty.name : 'assigned leadership'}.
            </p>
          </div>
        ) : (
          <form onSubmit={handleSubmit} className="p-5 space-y-4 text-xs">
            {errorMessage && (
              <div className="p-3 bg-jit-red-light border border-jit-red-subtle rounded-lg text-xs text-jit-red font-medium">
                {errorMessage}
              </div>
            )}

            <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
              <div className="sm:col-span-2">
                <label className="block font-medium text-[#454746] mb-1">
                  Department Name *
                </label>
                <input
                  type="text"
                  required
                  value={name}
                  onChange={(e) => setName(e.target.value)}
                  placeholder="e.g. Artificial Intelligence & Data Science"
                  className="w-full bg-[#F7F7F4] focus:bg-white border border-[#E2E2DE] rounded-lg px-3 py-2 text-xs text-[#1E1F20] focus:border-jit-red focus:outline-none"
                />
              </div>

              <div>
                <label className="block font-medium text-[#454746] mb-1">
                  Code *
                </label>
                <input
                  type="text"
                  required
                  value={code}
                  onChange={(e) => setCode(e.target.value)}
                  placeholder="e.g. AIDS"
                  className="w-full bg-[#F7F7F4] focus:bg-white border border-[#E2E2DE] rounded-lg px-3 py-2 text-xs text-[#1E1F20] focus:border-jit-red focus:outline-none uppercase"
                />
              </div>
            </div>

            {/* Searchable Head of Department (H.O.D) Selection */}
            <div>
              <label className="block font-medium text-[#454746] mb-1">
                Head of Department (H.O.D)
              </label>

              {selectedFaculty ? (
                <div className="flex items-center justify-between p-2.5 rounded-xl border border-academic-green/30 bg-academic-green-light/40">
                  <div className="flex items-center gap-2.5 min-w-0">
                    <div className="w-8 h-8 rounded-lg bg-academic-green-dark text-white flex items-center justify-center font-bold text-xs shrink-0">
                      <UserCheck className="w-4 h-4" />
                    </div>
                    <div className="min-w-0">
                      <div className="text-xs font-bold text-[#1E1F20] flex items-center gap-1.5 truncate">
                        <span className="truncate">{selectedFaculty.name}</span>
                        <span className="px-1.5 py-0.5 rounded text-[10px] bg-white border border-academic-green/30 text-academic-green-dark font-mono font-bold shrink-0">
                          {selectedFaculty.employeeCode}
                        </span>
                      </div>
                      <div className="text-[10px] text-[#737775] truncate">
                        {selectedFaculty.designation || 'Faculty Member'} · {selectedFaculty.department || 'Institute'}
                      </div>
                    </div>
                  </div>
                  <button
                    type="button"
                    onClick={() => {
                      setSelectedFaculty(null);
                      setHodName('');
                    }}
                    className="p-1.5 rounded-lg text-[#737775] hover:text-jit-red hover:bg-white transition-colors cursor-pointer shrink-0 ml-2"
                    title="Change / Deselect Faculty"
                  >
                    <X className="w-4 h-4" />
                  </button>
                </div>
              ) : (
                <div className="relative" ref={dropdownRef}>
                  <div className="relative">
                    <Search className="w-3.5 h-3.5 text-[#737775] absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none" />
                    <input
                      type="text"
                      value={facultySearch}
                      onChange={(e) => {
                        setFacultySearch(e.target.value);
                        setIsDropdownOpen(true);
                      }}
                      onFocus={() => setIsDropdownOpen(true)}
                      placeholder={isLoadingFaculty ? "Loading faculty list..." : "Search faculty by name (e.g., Dr. Ramesh Kulkarni, Anita Desai)..."}
                      className="w-full bg-[#F7F7F4] focus:bg-white border border-[#E2E2DE] rounded-lg pl-8 pr-8 py-2 text-xs text-[#1E1F20] focus:border-jit-red focus:outline-none"
                    />
                    <ChevronDown
                      className={`w-3.5 h-3.5 text-[#737775] absolute right-3 top-1/2 -translate-y-1/2 transition-transform cursor-pointer ${
                        isDropdownOpen ? 'rotate-180' : ''
                      }`}
                      onClick={() => setIsDropdownOpen(!isDropdownOpen)}
                    />
                  </div>

                  {isDropdownOpen && (
                    <div className="absolute top-full left-0 right-0 mt-1 max-h-52 overflow-y-auto bg-white border border-[#E2E2DE] rounded-xl shadow-lg z-50 divide-y divide-[#E2E2DE]">
                      {filteredFaculties.length === 0 ? (
                        <div className="p-3 text-center text-[11px] text-[#737775]">
                          {facultySearch ? `No faculty found matching "${facultySearch}"` : 'No faculties available in registry.'}
                        </div>
                      ) : (
                        filteredFaculties.map((fac) => (
                          <button
                            key={fac.id}
                            type="button"
                            onClick={() => {
                              setSelectedFaculty(fac);
                              setHodName(fac.name);
                              setIsDropdownOpen(false);
                              setFacultySearch('');
                            }}
                            className="w-full text-left p-2.5 hover:bg-[#F7F7F4] transition-colors flex items-center justify-between gap-2 group cursor-pointer"
                          >
                            <div className="flex items-center gap-2 min-w-0">
                              <div className="w-7 h-7 rounded-md bg-[#E5E5E2] group-hover:bg-academic-green-light group-hover:text-academic-green-dark text-[#454746] flex items-center justify-center font-bold text-[11px] shrink-0 transition-colors">
                                {fac.name.split(' ').map(n => n[0]).join('').substring(0, 2).toUpperCase()}
                              </div>
                              <div className="min-w-0">
                                <div className="text-xs font-semibold text-[#1E1F20] truncate">
                                  {fac.name}
                                </div>
                                <div className="text-[10px] text-[#737775] truncate">
                                  {fac.designation || 'Faculty'} · {fac.department || 'Institute'}
                                </div>
                              </div>
                            </div>
                            <span className="px-1.5 py-0.5 rounded text-[10px] bg-[#F7F7F4] border border-[#E2E2DE] text-[#454746] font-mono shrink-0">
                              {fac.employeeCode}
                            </span>
                          </button>
                        ))
                      )}
                      <div className="p-2 bg-[#F7F7F4]/60 text-right">
                        <button
                          type="button"
                          onClick={() => {
                            setSelectedFaculty(null);
                            setHodName('To be appointed');
                            setIsDropdownOpen(false);
                          }}
                          className="text-[10px] text-[#737775] hover:text-[#1E1F20] font-medium underline cursor-pointer"
                        >
                          Skip / Appoint H.O.D. later
                        </button>
                      </div>
                    </div>
                  )}
                </div>
              )}
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
              <div>
                <label className="block font-medium text-[#454746] mb-1">
                  Intake Capacity (Seats)
                </label>
                <input
                  type="number"
                  min={30}
                  max={300}
                  value={intakeCapacity}
                  onChange={(e) => setIntakeCapacity(Number(e.target.value))}
                  className="w-full bg-[#F7F7F4] focus:bg-white border border-[#E2E2DE] rounded-lg px-3 py-2 text-xs text-[#1E1F20] focus:border-jit-red focus:outline-none"
                />
              </div>

              <div>
                <label className="block font-medium text-[#454746] mb-1">
                  Academic Status
                </label>
                <div className="px-3 py-2 bg-[#F7F7F4] border border-[#E2E2DE] rounded-lg text-xs text-academic-green-dark font-medium flex items-center gap-1.5">
                  <span className="w-2 h-2 rounded-full bg-academic-green"></span>
                  <span>Active Institutional Department</span>
                </div>
              </div>
            </div>

            <div>
              <label className="block font-medium text-[#454746] mb-1">
                Description / Scope
              </label>
              <textarea
                rows={2}
                value={description}
                onChange={(e) => setDescription(e.target.value)}
                placeholder="Brief summary of department focus, labs, and research pillars..."
                className="w-full bg-[#F7F7F4] focus:bg-white border border-[#E2E2DE] rounded-lg px-3 py-2 text-xs text-[#1E1F20] focus:border-jit-red focus:outline-none resize-none"
              />
            </div>

            <div className="pt-2 flex items-center justify-end gap-2 border-t border-[#E2E2DE]">
              <button
                type="button"
                onClick={onClose}
                className="px-4 py-2 rounded-lg border border-[#E2E2DE] text-[#454746] hover:bg-[#F7F7F4] transition-colors cursor-pointer"
              >
                Cancel
              </button>
              <button
                type="submit"
                disabled={isSubmitting}
                className="px-4 py-2 rounded-lg bg-jit-red hover:bg-jit-red-hover text-white font-semibold shadow-xs transition-colors cursor-pointer disabled:opacity-60"
              >
                {isSubmitting ? 'Creating...' : 'Create Department'}
              </button>
            </div>
          </form>
        )}
      </div>
    </div>
  );
};
