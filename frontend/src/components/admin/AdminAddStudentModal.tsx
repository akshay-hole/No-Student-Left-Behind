import React, { useState } from 'react';
import { X, GraduationCap, CheckCircle2 } from 'lucide-react';
import type { AdminUserRecord } from '../../services/mockAdminData';

interface AdminAddStudentModalProps {
  isOpen: boolean;
  onClose: () => void;
  onAddStudent: (newStudent: AdminUserRecord) => void;
}

export const AdminAddStudentModal: React.FC<AdminAddStudentModalProps> = ({
  isOpen,
  onClose,
  onAddStudent
}) => {
  const [rollNumber, setRollNumber] = useState('');
  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [department, setDepartment] = useState('Computer Engineering');
  const [year, setYear] = useState('FE');
  const [isSuccess, setIsSuccess] = useState(false);

  if (!isOpen) return null;

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!rollNumber.trim() || !name.trim() || !email.trim()) return;

    const studentUser: AdminUserRecord = {
      id: `usr_stu_${Date.now()}`,
      name: name.trim(),
      email: email.trim(),
      role: 'Student',
      department,
      identifier: rollNumber.trim(),
      status: 'Active',
      registeredDate: 'Today'
    };

    setIsSuccess(true);
    setTimeout(() => {
      onAddStudent(studentUser);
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
              <GraduationCap className="w-4 h-4" />
            </span>
            <div>
              <h3 className="text-sm font-bold text-[#1E1F20] font-heading">
                Register Student (System Admin)
              </h3>
              <p className="text-[11px] text-[#737775]">
                Institution-Wide Admissions Registry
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

        {/* Content */}
        {isSuccess ? (
          <div className="p-8 text-center space-y-3">
            <CheckCircle2 className="w-12 h-12 text-academic-green mx-auto animate-bounce" />
            <h4 className="text-base font-bold text-[#1E1F20]">Student Registered in Master Database</h4>
            <p className="text-xs text-[#737775]">
              {name} ({rollNumber}) has been added to {department} with 4-year longitudinal tracking initialized.
            </p>
          </div>
        ) : (
          <form onSubmit={handleSubmit} className="p-5 space-y-4 text-xs">
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
              <div>
                <label className="block font-medium text-[#454746] mb-1">
                  Roll Number / Registration No *
                </label>
                <input
                  type="text"
                  required
                  value={rollNumber}
                  onChange={(e) => setRollNumber(e.target.value)}
                  placeholder="e.g. 2026-MECH-012"
                  className="w-full bg-[#F7F7F4] focus:bg-white border border-[#E2E2DE] rounded-lg px-3 py-2 text-xs text-[#1E1F20] focus:border-jit-red focus:outline-none"
                />
              </div>

              <div>
                <label className="block font-medium text-[#454746] mb-1">
                  Student Full Name *
                </label>
                <input
                  type="text"
                  required
                  value={name}
                  onChange={(e) => setName(e.target.value)}
                  placeholder="e.g. Rahul Sharma"
                  className="w-full bg-[#F7F7F4] focus:bg-white border border-[#E2E2DE] rounded-lg px-3 py-2 text-xs text-[#1E1F20] focus:border-jit-red focus:outline-none"
                />
              </div>
            </div>

            <div>
              <label className="block font-medium text-[#454746] mb-1">
                Institutional Email Address *
              </label>
              <input
                type="email"
                required
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                placeholder="e.g. rahul.sharma@jit.edu.in"
                className="w-full bg-[#F7F7F4] focus:bg-white border border-[#E2E2DE] rounded-lg px-3 py-2 text-xs text-[#1E1F20] focus:border-jit-red focus:outline-none"
              />
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
              <div>
                <label className="block font-medium text-[#454746] mb-1">
                  Engineering Branch *
                </label>
                <select
                  value={department}
                  onChange={(e) => setDepartment(e.target.value)}
                  className="w-full bg-[#F7F7F4] border border-[#E2E2DE] rounded-lg px-3 py-2 text-xs text-[#1E1F20]"
                >
                  <option value="Computer Engineering">Computer Engineering</option>
                  <option value="Information Technology">Information Technology</option>
                  <option value="Mechanical Engineering">Mechanical Engineering</option>
                  <option value="Electronics & Telecommunication">Electronics & Telecom</option>
                  <option value="Civil Engineering">Civil Engineering</option>
                </select>
              </div>

              <div>
                <label className="block font-medium text-[#454746] mb-1">
                  Starting Year *
                </label>
                <select
                  value={year}
                  onChange={(e) => setYear(e.target.value)}
                  className="w-full bg-[#F7F7F4] border border-[#E2E2DE] rounded-lg px-3 py-2 text-xs text-[#1E1F20]"
                >
                  <option value="FE">FE (First Year)</option>
                  <option value="SE">SE (Second Year Direct Entry)</option>
                  <option value="TE">TE (Third Year)</option>
                  <option value="BE">BE (Final Year)</option>
                </select>
              </div>
            </div>

            <div className="p-3 bg-[#F7F7F4] rounded-lg border border-[#E2E2DE] text-[11px] text-[#737775]">
              <span className="font-semibold text-[#1E1F20]">Four-Year Tracking Initiation: </span>
              Account receives default `ROLE_STUDENT`. Access to diagnostic quizzes and AI micro-tasks will be automatically configured for their curriculum.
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
                Enroll Student
              </button>
            </div>
          </form>
        )}
      </div>
    </div>
  );
};
