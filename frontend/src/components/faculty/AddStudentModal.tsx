import React, { useState } from 'react';
import { X, UserPlus, CheckCircle2 } from 'lucide-react';
import type { FacultyStudentItem } from '../../services/mockFacultyData';

interface AddStudentModalProps {
  isOpen: boolean;
  onClose: () => void;
  onAddStudent: (newStudent: FacultyStudentItem) => void;
}

export const AddStudentModal: React.FC<AddStudentModalProps> = ({
  isOpen,
  onClose,
  onAddStudent
}) => {
  const [rollNumber, setRollNumber] = useState('');
  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [branch, setBranch] = useState('Computer Engineering');
  const [year, setYear] = useState('TE');
  const [semester, setSemester] = useState(5);
  const [division, setDivision] = useState('B');
  const [cgpa, setCgpa] = useState('8.00');
  const [attendance, setAttendance] = useState('85.0');
  const [isSuccess, setIsSuccess] = useState(false);

  if (!isOpen) return null;

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!rollNumber.trim() || !name.trim() || !email.trim()) return;

    const student: FacultyStudentItem = {
      id: `std_${Date.now()}`,
      rollNumber: rollNumber.trim(),
      name: name.trim(),
      email: email.trim(),
      branch,
      year,
      semester,
      division,
      attendance: parseFloat(attendance) || 85.0,
      weakTopicsCount: 0,
      advisoryPoints: 100,
      cgpa: parseFloat(cgpa) || 8.0,
      status: 'Good Standing',
      diagnosticCompleted: false,
      tasksPending: 2,
      longitudinalNotes: 'Newly registered student cohort record. Initialized 4-year longitudinal memory profile.'
    };

    setIsSuccess(true);
    setTimeout(() => {
      onAddStudent(student);
      setIsSuccess(false);
      onClose();
    }, 600);
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/40 backdrop-blur-xs animate-in fade-in">
      <div className="bg-white rounded-2xl max-w-lg w-full border border-[#E2E2DE] shadow-xl overflow-hidden">
        {/* Header */}
        <div className="p-4 sm:p-5 border-b border-[#E2E2DE] flex items-center justify-between bg-[#F7F7F4]/70">
          <div className="flex items-center gap-2">
            <span className="p-1.5 rounded-lg bg-jit-red-light text-jit-red">
              <UserPlus className="w-4 h-4" />
            </span>
            <div>
              <h3 className="text-sm font-bold text-[#1E1F20] font-heading">
                Register Student to Cohort
              </h3>
              <p className="text-[11px] text-[#737775]">
                Authorized Faculty Action · Division B Mentee Enrollment
              </p>
            </div>
          </div>
          <button
            onClick={onClose}
            className="p-1.5 rounded-lg text-[#737775] hover:text-[#1E1F20] hover:bg-[#E5E5E2] transition-colors"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        {/* Form Body */}
        {isSuccess ? (
          <div className="p-8 text-center space-y-3">
            <CheckCircle2 className="w-12 h-12 text-academic-green mx-auto animate-bounce" />
            <h4 className="text-base font-bold text-[#1E1F20]">Student Enrolled Successfully</h4>
            <p className="text-xs text-[#737775]">
              {name} ({rollNumber}) has been registered into your cohort with longitudinal academic tracking enabled.
            </p>
          </div>
        ) : (
          <form onSubmit={handleSubmit} className="p-5 space-y-4 text-xs">
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
              <div>
                <label className="block font-medium text-[#454746] mb-1">
                  Roll Number *
                </label>
                <input
                  type="text"
                  required
                  value={rollNumber}
                  onChange={(e) => setRollNumber(e.target.value)}
                  placeholder="e.g. 2023-AIDS-065"
                  className="w-full bg-[#F7F7F4] focus:bg-white border border-[#E2E2DE] rounded-lg px-3 py-2 text-xs text-[#1E1F20] focus:border-jit-red focus:outline-none"
                />
              </div>

              <div>
                <label className="block font-medium text-[#454746] mb-1">
                  Full Student Name *
                </label>
                <input
                  type="text"
                  required
                  value={name}
                  onChange={(e) => setName(e.target.value)}
                  placeholder="e.g. Pooja Kulkarni"
                  className="w-full bg-[#F7F7F4] focus:bg-white border border-[#E2E2DE] rounded-lg px-3 py-2 text-xs text-[#1E1F20] focus:border-jit-red focus:outline-none"
                />
              </div>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
              <div>
                <label className="block font-medium text-[#454746] mb-1">
                  Institutional Email *
                </label>
                <input
                  type="email"
                  required
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  placeholder="e.g. pooja.kulkarni@jit.edu.in"
                  className="w-full bg-[#F7F7F4] focus:bg-white border border-[#E2E2DE] rounded-lg px-3 py-2 text-xs text-[#1E1F20] focus:border-jit-red focus:outline-none"
                />
              </div>

              <div>
                <label className="block font-medium text-[#454746] mb-1">
                  Branch / Department
                </label>
                <select
                  value={branch}
                  onChange={(e) => setBranch(e.target.value)}
                  className="w-full bg-[#F7F7F4] border border-[#E2E2DE] rounded-lg px-2.5 py-2 text-xs text-[#1E1F20]"
                >
                  <option value="Computer Engineering">Computer Engineering</option>
                  <option value="Information Technology">Information Technology</option>
                  <option value="Mechanical Engineering">Mechanical Engineering</option>
                </select>
              </div>
            </div>

            <div className="grid grid-cols-3 gap-3">
              <div>
                <label className="block font-medium text-[#454746] mb-1">Year</label>
                <select
                  value={year}
                  onChange={(e) => setYear(e.target.value)}
                  className="w-full bg-[#F7F7F4] border border-[#E2E2DE] rounded-lg px-2.5 py-2 text-xs text-[#1E1F20]"
                >
                  <option value="FE">FE (1st Year)</option>
                  <option value="SE">SE (2nd Year)</option>
                  <option value="TE">TE (3rd Year)</option>
                  <option value="BE">BE (Final Year)</option>
                </select>
              </div>

              <div>
                <label className="block font-medium text-[#454746] mb-1">Semester</label>
                <select
                  value={semester}
                  onChange={(e) => setSemester(Number(e.target.value))}
                  className="w-full bg-[#F7F7F4] border border-[#E2E2DE] rounded-lg px-2.5 py-2 text-xs text-[#1E1F20]"
                >
                  {[1, 2, 3, 4, 5, 6, 7, 8].map((s) => (
                    <option key={s} value={s}>
                      Semester {s}
                    </option>
                  ))}
                </select>
              </div>

              <div>
                <label className="block font-medium text-[#454746] mb-1">Division</label>
                <input
                  type="text"
                  value={division}
                  onChange={(e) => setDivision(e.target.value)}
                  className="w-full bg-[#F7F7F4] border border-[#E2E2DE] rounded-lg px-3 py-2 text-xs text-[#1E1F20]"
                />
              </div>
            </div>

            <div className="grid grid-cols-2 gap-3">
              <div>
                <label className="block font-medium text-[#454746] mb-1">Initial CGPA</label>
                <input
                  type="number"
                  step="0.01"
                  min="0"
                  max="10"
                  value={cgpa}
                  onChange={(e) => setCgpa(e.target.value)}
                  className="w-full bg-[#F7F7F4] border border-[#E2E2DE] rounded-lg px-3 py-2 text-xs text-[#1E1F20]"
                />
              </div>

              <div>
                <label className="block font-medium text-[#454746] mb-1">Attendance %</label>
                <input
                  type="number"
                  step="0.1"
                  min="0"
                  max="100"
                  value={attendance}
                  onChange={(e) => setAttendance(e.target.value)}
                  className="w-full bg-[#F7F7F4] border border-[#E2E2DE] rounded-lg px-3 py-2 text-xs text-[#1E1F20]"
                />
              </div>
            </div>

            <div className="p-3 bg-[#F7F7F4] rounded-lg border border-[#E2E2DE] text-[11px] text-[#737775]">
              <span className="font-semibold text-[#1E1F20]">Four-Year Longitudinal Memory: </span>
              Registering this student initializes a permanent tracking record from current term through BE graduation.
            </div>

            <div className="pt-2 flex items-center justify-end gap-2 border-t border-[#E2E2DE]">
              <button
                type="button"
                onClick={onClose}
                className="px-4 py-2 rounded-lg border border-[#E2E2DE] text-[#454746] hover:bg-[#F7F7F4] transition-colors"
              >
                Cancel
              </button>
              <button
                type="submit"
                className="px-4 py-2 rounded-lg bg-jit-red hover:bg-jit-red-hover text-white font-semibold shadow-xs transition-colors cursor-pointer"
              >
                Confirm & Enroll Student
              </button>
            </div>
          </form>
        )}
      </div>
    </div>
  );
};
