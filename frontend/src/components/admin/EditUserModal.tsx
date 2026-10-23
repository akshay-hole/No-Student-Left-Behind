import React, { useState, useEffect } from 'react';
import { X, GraduationCap, Users, Shield, Lock, AlertCircle, Save, Loader2 } from 'lucide-react';
import type { AdminUserRecord } from '../../services/mockAdminData';
import type { DepartmentRecord } from './CreateDepartmentModal';

interface EditUserModalProps {
  user: AdminUserRecord | null;
  isOpen: boolean;
  onClose: () => void;
  onUserUpdated: (updatedUser: AdminUserRecord) => void;
  currentUserRole?: string;
  currentUserDepartment?: string;
  availableDepartments?: DepartmentRecord[];
}

export const EditUserModal: React.FC<EditUserModalProps> = ({
  user,
  isOpen,
  onClose,
  onUserUpdated,
  currentUserRole,
  currentUserDepartment,
  availableDepartments = []
}) => {
  const [firstName, setFirstName] = useState('');
  const [lastName, setLastName] = useState('');
  const [email, setEmail] = useState('');
  const [phoneNumber, setPhoneNumber] = useState('');
  const [department, setDepartment] = useState('');
  
  // Student-specific fields
  const [rollNumber, setRollNumber] = useState('');
  const [currentYearCode, setCurrentYearCode] = useState('FE');
  const [currentSemester, setCurrentSemester] = useState(1);

  // Faculty-specific fields
  const [employeeCode, setEmployeeCode] = useState('');
  const [designation, setDesignation] = useState('');

  const [isSubmitting, setIsSubmitting] = useState(false);
  const [errorMessage, setErrorMessage] = useState('');

  const isDeptAdmin = currentUserRole === 'DEPT_ADMIN';
  const isStudent = user?.role === 'Student';
  const isFaculty = user?.role === 'Faculty';
  const isAdmin = user?.role === 'Admin';

  // Populate state when modal opens or user changes
  useEffect(() => {
    if (user) {
      const parts = (user.name || '').trim().split(/\s+/);
      setFirstName(user.firstName || parts[0] || '');
      setLastName(user.lastName || (parts.length > 1 ? parts.slice(1).join(' ') : ''));
      setEmail(user.email || '');
      setPhoneNumber(user.phoneNumber || '');
      setDepartment(user.department || '');
      
      if (user.role === 'Student') {
        setRollNumber(user.identifier || '');
        setCurrentYearCode(user.currentYearCode || 'FE');
        setCurrentSemester(user.currentSemester || 1);
      } else if (user.role === 'Faculty') {
        setEmployeeCode(user.identifier || '');
        setDesignation(user.designation || 'Associate Professor');
      }

      setErrorMessage('');
    }
  }, [user, isOpen]);

  if (!isOpen || !user) return null;

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();

    if (!firstName.trim()) {
      setErrorMessage('First name is required.');
      return;
    }
    if (!email.trim()) {
      setErrorMessage('Valid email address is required.');
      return;
    }

    if (isStudent && !rollNumber.trim()) {
      setErrorMessage('Student Roll Number is required.');
      return;
    }

    if (isFaculty && !employeeCode.trim()) {
      setErrorMessage('Faculty Employee Code is required.');
      return;
    }

    setIsSubmitting(true);
    setErrorMessage('');

    try {
      const numericId = user.id.replace(/\D/g, '') || user.id;
      const token = localStorage.getItem('nslb_token') || localStorage.getItem('token');

      // Department scoping: If dept admin, department is locked to their authorized department
      const targetDept = isDeptAdmin ? (user.department || currentUserDepartment || department) : department;

      const payload = {
        firstName: firstName.trim(),
        lastName: lastName.trim(),
        email: email.trim(),
        phoneNumber: phoneNumber.trim(),
        ...(isStudent
          ? {
              rollNumber: rollNumber.trim().toUpperCase(),
              branch: targetDept,
              currentSemester: Number(currentSemester),
              currentYearCode
            }
          : {}),
        ...(isFaculty
          ? {
              employeeCode: employeeCode.trim().toUpperCase(),
              designation: designation.trim(),
              department: targetDept
            }
          : {})
      };

      const response = await fetch(`/api/v1/admin/users/${numericId}`, {
        method: 'PUT',
        headers: {
          'Content-Type': 'application/json',
          ...(token ? { Authorization: `Bearer ${token}` } : {})
        },
        body: JSON.stringify(payload)
      });

      if (!response.ok) {
        let errDetail = 'Failed to update user account';
        try {
          const errJson = await response.json();
          if (errJson.message) errDetail = errJson.message;
        } catch {
          // ignore
        }
        setErrorMessage(errDetail);
        setIsSubmitting(false);
        return;
      }

      const resData = await response.json();

      const updatedRecord: AdminUserRecord = {
        ...user,
        name: resData.name || `${firstName.trim()} ${lastName.trim()}`.trim(),
        firstName: resData.firstName || firstName.trim(),
        lastName: resData.lastName || lastName.trim(),
        email: resData.email || email.trim(),
        phoneNumber: resData.phoneNumber || phoneNumber.trim(),
        department: resData.department || targetDept,
        identifier: resData.identifier || (isStudent ? rollNumber.trim().toUpperCase() : employeeCode.trim().toUpperCase()),
        role: (resData.role || user.role) as 'Student' | 'Faculty' | 'Admin',
        designation: resData.designation || designation.trim(),
        currentSemester: resData.currentSemester !== undefined ? resData.currentSemester : currentSemester,
        currentYearCode: resData.currentYearCode || currentYearCode,
        status: (resData.status || user.status) as 'Active' | 'Inactive'
      };

      onUserUpdated(updatedRecord);
      onClose();
    } catch (err: any) {
      console.error('Error updating user record:', err);
      setErrorMessage(err.message || 'Network error encountered while updating user.');
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/60 backdrop-blur-xs animate-in fade-in duration-150">
      <div 
        className="bg-white rounded-2xl max-w-xl w-full border border-[#E2E2DE] shadow-xl overflow-hidden flex flex-col max-h-[90vh]"
        onClick={(e) => e.stopPropagation()}
      >
        {/* Header */}
        <div className="p-5 border-b border-[#E2E2DE] bg-[#F7F7F4]/80 flex items-center justify-between">
          <div className="flex items-center gap-3">
            <div className={`w-10 h-10 rounded-xl flex items-center justify-center font-bold text-white shadow-xs ${
              isStudent ? 'bg-jit-red' : isFaculty ? 'bg-academic-green-dark' : 'bg-[#1E1F20]'
            }`}>
              {isStudent && <GraduationCap className="w-5 h-5" />}
              {isFaculty && <Users className="w-5 h-5" />}
              {isAdmin && <Shield className="w-5 h-5" />}
            </div>
            <div>
              <h3 className="text-base font-bold text-[#1E1F20] font-heading flex items-center gap-2">
                <span>Edit {user.role} Profile</span>
                <span className={`text-[11px] font-semibold px-2 py-0.5 rounded-full ${
                  isStudent 
                    ? 'bg-jit-red-light text-jit-red border border-jit-red/20' 
                    : isFaculty 
                    ? 'bg-academic-green-light text-academic-green-dark border border-academic-green/20' 
                    : 'bg-zinc-200 text-zinc-800'
                }`}>
                  {user.identifier}
                </span>
              </h3>
              <p className="text-xs text-[#737775]">
                {isDeptAdmin 
                  ? `Departmental Scope Locked to ${currentUserDepartment || user.department}`
                  : 'Institutional Administrator privilege — full edit access'}
              </p>
            </div>
          </div>
          <button
            type="button"
            onClick={onClose}
            className="p-1.5 rounded-lg text-[#737775] hover:text-[#1E1F20] hover:bg-black/5 transition-colors cursor-pointer"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        {/* Form Body */}
        <form onSubmit={handleSubmit} className="p-6 space-y-4 overflow-y-auto flex-1">
          {errorMessage && (
            <div className="p-3 bg-red-50 border border-red-200 rounded-xl text-xs text-red-700 flex items-start gap-2">
              <AlertCircle className="w-4 h-4 shrink-0 mt-0.5 text-red-600" />
              <span>{errorMessage}</span>
            </div>
          )}

          {/* Name Fields */}
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div>
              <label className="block text-xs font-semibold text-[#1E1F20] mb-1">
                First Name <span className="text-jit-red">*</span>
              </label>
              <input
                type="text"
                required
                value={firstName}
                onChange={(e) => setFirstName(e.target.value)}
                placeholder="e.g. Rahul"
                className="w-full text-xs bg-white text-[#1E1F20] px-3 py-2 rounded-xl border border-[#E2E2DE] focus:border-jit-red focus:outline-none transition-colors"
              />
            </div>
            <div>
              <label className="block text-xs font-semibold text-[#1E1F20] mb-1">
                Last Name
              </label>
              <input
                type="text"
                value={lastName}
                onChange={(e) => setLastName(e.target.value)}
                placeholder="e.g. Deshmukh"
                className="w-full text-xs bg-white text-[#1E1F20] px-3 py-2 rounded-xl border border-[#E2E2DE] focus:border-jit-red focus:outline-none transition-colors"
              />
            </div>
          </div>

          {/* Email & Phone */}
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div>
              <label className="block text-xs font-semibold text-[#1E1F20] mb-1">
                Email Address <span className="text-jit-red">*</span>
              </label>
              <input
                type="email"
                required
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                placeholder="name@jit.edu.in"
                className="w-full text-xs bg-white text-[#1E1F20] px-3 py-2 rounded-xl border border-[#E2E2DE] focus:border-jit-red focus:outline-none transition-colors"
              />
            </div>
            <div>
              <label className="block text-xs font-semibold text-[#1E1F20] mb-1">
                Phone Number
              </label>
              <input
                type="tel"
                value={phoneNumber}
                onChange={(e) => setPhoneNumber(e.target.value)}
                placeholder="+91 98765 43210"
                className="w-full text-xs bg-white text-[#1E1F20] px-3 py-2 rounded-xl border border-[#E2E2DE] focus:border-jit-red focus:outline-none transition-colors"
              />
            </div>
          </div>

          {/* Department / Scope */}
          <div>
            <div className="flex items-center justify-between mb-1">
              <label className="block text-xs font-semibold text-[#1E1F20]">
                Department / Academic Branch <span className="text-jit-red">*</span>
              </label>
              {isDeptAdmin && (
                <span className="inline-flex items-center gap-1 text-[10px] text-amber-700 font-semibold bg-amber-50 px-2 py-0.5 rounded border border-amber-200">
                  <Lock className="w-3 h-3 text-amber-600" />
                  Locked (Dept Admin Scope)
                </span>
              )}
            </div>

            {isDeptAdmin ? (
              <input
                type="text"
                disabled
                value={user.department || currentUserDepartment || 'Assigned Department'}
                className="w-full text-xs bg-[#F7F7F4] text-[#737775] px-3 py-2 rounded-xl border border-[#E2E2DE] cursor-not-allowed font-medium"
              />
            ) : (
              <select
                value={department}
                onChange={(e) => setDepartment(e.target.value)}
                className="w-full text-xs bg-white text-[#1E1F20] px-3 py-2 rounded-xl border border-[#E2E2DE] focus:border-jit-red focus:outline-none cursor-pointer"
              >
                {availableDepartments.length > 0 ? (
                  availableDepartments.map((d) => (
                    <option key={d.id} value={d.name}>
                      {d.name} ({d.code})
                    </option>
                  ))
                ) : (
                  <>
                    <option value="Computer Engineering">Computer Engineering (COMP)</option>
                    <option value="Information Technology">Information Technology (IT)</option>
                    <option value="Artificial Intelligence & Data Science">Artificial Intelligence & Data Science (AIDS)</option>
                    <option value="Electronics & Telecommunication">Electronics & Telecommunication (ENTC)</option>
                    <option value="Mechanical Engineering">Mechanical Engineering (MECH)</option>
                    <option value="Civil Engineering">Civil Engineering (CIVIL)</option>
                  </>
                )}
              </select>
            )}
          </div>

          {/* Student Specific Fields */}
          {isStudent && (
            <div className="space-y-3 pt-2 border-t border-[#E2E2DE]">
              <div className="text-xs font-bold text-[#737775] uppercase tracking-wider flex items-center gap-1.5">
                <GraduationCap className="w-3.5 h-3.5 text-jit-red" />
                <span>Academic Enrollment Details</span>
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
                <div>
                  <label className="block text-xs font-semibold text-[#1E1F20] mb-1">
                    Roll Number <span className="text-jit-red">*</span>
                  </label>
                  <input
                    type="text"
                    required
                    value={rollNumber}
                    onChange={(e) => setRollNumber(e.target.value)}
                    placeholder="e.g. 24CS1001"
                    className="w-full text-xs bg-white text-[#1E1F20] font-mono px-3 py-2 rounded-xl border border-[#E2E2DE] focus:border-jit-red focus:outline-none uppercase"
                  />
                </div>

                <div>
                  <label className="block text-xs font-semibold text-[#1E1F20] mb-1">
                    Current Year
                  </label>
                  <select
                    value={currentYearCode}
                    onChange={(e) => {
                      const yr = e.target.value;
                      setCurrentYearCode(yr);
                      if (yr === 'FE') setCurrentSemester(1);
                      else if (yr === 'SE') setCurrentSemester(3);
                      else if (yr === 'TE') setCurrentSemester(5);
                      else if (yr === 'BE') setCurrentSemester(7);
                    }}
                    className="w-full text-xs bg-white text-[#1E1F20] px-3 py-2 rounded-xl border border-[#E2E2DE] focus:border-jit-red focus:outline-none cursor-pointer"
                  >
                    <option value="FE">First Year (FE)</option>
                    <option value="SE">Second Year (SE)</option>
                    <option value="TE">Third Year (TE)</option>
                    <option value="BE">Final Year (BE)</option>
                  </select>
                </div>

                <div>
                  <label className="block text-xs font-semibold text-[#1E1F20] mb-1">
                    Semester
                  </label>
                  <select
                    value={currentSemester}
                    onChange={(e) => setCurrentSemester(Number(e.target.value))}
                    className="w-full text-xs bg-white text-[#1E1F20] px-3 py-2 rounded-xl border border-[#E2E2DE] focus:border-jit-red focus:outline-none cursor-pointer"
                  >
                    {[1, 2, 3, 4, 5, 6, 7, 8].map((sem) => (
                      <option key={sem} value={sem}>
                        Semester {sem}
                      </option>
                    ))}
                  </select>
                </div>
              </div>
            </div>
          )}

          {/* Faculty Specific Fields */}
          {isFaculty && (
            <div className="space-y-3 pt-2 border-t border-[#E2E2DE]">
              <div className="text-xs font-bold text-[#737775] uppercase tracking-wider flex items-center gap-1.5">
                <Users className="w-3.5 h-3.5 text-academic-green-dark" />
                <span>Faculty Employment Details</span>
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-semibold text-[#1E1F20] mb-1">
                    Employee Code <span className="text-jit-red">*</span>
                  </label>
                  <input
                    type="text"
                    required
                    value={employeeCode}
                    onChange={(e) => setEmployeeCode(e.target.value)}
                    placeholder="e.g. EMP-COMP-01"
                    className="w-full text-xs bg-white text-[#1E1F20] font-mono px-3 py-2 rounded-xl border border-[#E2E2DE] focus:border-jit-red focus:outline-none uppercase"
                  />
                </div>

                <div>
                  <label className="block text-xs font-semibold text-[#1E1F20] mb-1">
                    Academic Designation
                  </label>
                  <input
                    type="text"
                    value={designation}
                    onChange={(e) => setDesignation(e.target.value)}
                    placeholder="e.g. Associate Professor & Class Advisor"
                    className="w-full text-xs bg-white text-[#1E1F20] px-3 py-2 rounded-xl border border-[#E2E2DE] focus:border-jit-red focus:outline-none"
                  />
                </div>
              </div>
            </div>
          )}

          {/* Action Buttons */}
          <div className="flex items-center justify-end gap-3 pt-4 border-t border-[#E2E2DE]">
            <button
              type="button"
              onClick={onClose}
              disabled={isSubmitting}
              className="px-4 py-2 rounded-xl text-xs font-semibold text-[#737775] hover:text-[#1E1F20] hover:bg-[#F7F7F4] border border-[#E2E2DE] transition-colors cursor-pointer"
            >
              Cancel
            </button>
            <button
              type="submit"
              disabled={isSubmitting}
              className="bg-jit-red hover:bg-jit-red-hover text-white px-5 py-2 rounded-xl text-xs font-semibold flex items-center gap-2 shadow-xs transition-colors cursor-pointer disabled:opacity-50"
            >
              {isSubmitting ? (
                <>
                  <Loader2 className="w-3.5 h-3.5 animate-spin" />
                  <span>Saving...</span>
                </>
              ) : (
                <>
                  <Save className="w-3.5 h-3.5" />
                  <span>Save Profile Changes</span>
                </>
              )}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
};
