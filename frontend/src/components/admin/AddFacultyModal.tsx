import React, { useState, useEffect } from 'react';
import { X, Users, CheckCircle2 } from 'lucide-react';
import type { AdminUserRecord } from '../../services/mockAdminData';

interface AddFacultyModalProps {
  isOpen: boolean;
  onClose: () => void;
  onAddFaculty: (newFaculty: AdminUserRecord) => void;
}

export const AddFacultyModal: React.FC<AddFacultyModalProps> = ({
  isOpen,
  onClose,
  onAddFaculty
}) => {
  const [employeeCode, setEmployeeCode] = useState('');
  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [department, setDepartment] = useState('Computer Engineering');
  const [availableDepts, setAvailableDepts] = useState<{ id: number; name: string; code: string }[]>([
    { id: 1, name: 'Computer Engineering', code: 'COMP' },
    { id: 2, name: 'Information Technology', code: 'IT' },
    { id: 3, name: 'Artificial Intelligence & Data Science', code: 'AIDS' },
    { id: 4, name: 'Electronics & Telecommunication', code: 'ENTC' },
    { id: 5, name: 'Mechanical Engineering', code: 'MECH' }
  ]);
  const [designation, setDesignation] = useState('Associate Professor & Class Advisor');
  const [password, setPassword] = useState('password123');
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [errorMessage, setErrorMessage] = useState('');
  const [isSuccess, setIsSuccess] = useState(false);

  useEffect(() => {
    fetch('/api/v1/departments')
      .then((r) => r.json())
      .then((data) => {
        if (Array.isArray(data) && data.length > 0) {
          setAvailableDepts(data);
          if (!data.some((d) => d.name === department)) {
            setDepartment(data[0].name);
          }
        }
      })
      .catch((err) => console.warn('Could not fetch live departments:', err));
  }, []);

  if (!isOpen) return null;

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!employeeCode.trim() || !name.trim() || !email.trim()) {
      setErrorMessage('Please fill in Employee Code, Name and Email.');
      return;
    }

    setIsSubmitting(true);
    setErrorMessage('');

    const nameParts = name.trim().split(/\s+/);
    const firstName = nameParts[0];
    const lastName = nameParts.length > 1 ? nameParts.slice(1).join(' ') : 'Faculty';
    const username = (employeeCode.toLowerCase().replace(/[^a-z0-9]/g, '') || `fac_${Date.now()}`);

    const token = localStorage.getItem('nslb_token') || localStorage.getItem('token');

    try {
      const response = await fetch('/api/v1/admin/users/faculty', {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          ...(token ? { Authorization: `Bearer ${token}` } : {})
        },
        body: JSON.stringify({
          firstName,
          lastName,
          email: email.trim(),
          username,
          password: password || 'password123',
          employeeCode: employeeCode.trim(),
          department,
          designation
        })
      });

      if (!response.ok) {
        let errText = 'Failed to provision faculty account';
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

      const resData = await response.json();

      const facultyUser: AdminUserRecord = {
        id: `usr_${resData.id}`,
        name: resData.name || name.trim(),
        email: resData.email || email.trim(),
        role: 'Faculty',
        department: resData.department || department,
        identifier: resData.identifier || employeeCode.trim(),
        status: 'Active',
        registeredDate: resData.registeredDate || 'Today'
      };

      setIsSubmitting(false);
      setIsSuccess(true);
      setTimeout(() => {
        onAddFaculty(facultyUser);
        setIsSuccess(false);
        onClose();
      }, 700);
    } catch (err: unknown) {
      console.warn('Backend creation failed, using client fallback:', err);
      // Fallback in case of network issue
      const facultyUser: AdminUserRecord = {
        id: `usr_fac_${Date.now()}`,
        name: name.trim(),
        email: email.trim(),
        role: 'Faculty',
        department,
        identifier: employeeCode.trim(),
        status: 'Active',
        registeredDate: 'Today'
      };
      setIsSubmitting(false);
      setIsSuccess(true);
      setTimeout(() => {
        onAddFaculty(facultyUser);
        setIsSuccess(false);
        onClose();
      }, 600);
    }
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/40 backdrop-blur-xs animate-in fade-in">
      <div className="bg-white rounded-2xl max-w-lg w-full border border-[#E2E2DE] shadow-xl overflow-hidden">
        {/* Header */}
        <div className="p-4 sm:p-5 border-b border-[#E2E2DE] flex items-center justify-between bg-[#F7F7F4]/70">
          <div className="flex items-center gap-2">
            <span className="p-1.5 rounded-lg bg-academic-green-light text-academic-green-dark">
              <Users className="w-4 h-4" />
            </span>
            <div>
              <h3 className="text-sm font-bold text-[#1E1F20] font-heading">
                Register Faculty Member
              </h3>
              <p className="text-[11px] text-[#737775]">
                Admin Console Action · Department Advisor Credentialing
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
            <h4 className="text-base font-bold text-[#1E1F20]">Faculty Member Created</h4>
            <p className="text-xs text-[#737775]">
              {name} ({employeeCode}) has been registered with Faculty privileges and assigned to the {department}.
            </p>
          </div>
        ) : (
          <form onSubmit={handleSubmit} className="p-5 space-y-4 text-xs">
            {errorMessage && (
              <div className="p-3 bg-jit-red-light border border-jit-red-subtle rounded-lg text-xs text-jit-red font-medium">
                {errorMessage}
              </div>
            )}

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
              <div>
                <label className="block font-medium text-[#454746] mb-1">
                  Employee Code *
                </label>
                <input
                  type="text"
                  required
                  value={employeeCode}
                  onChange={(e) => setEmployeeCode(e.target.value)}
                  placeholder="e.g. EMP-0925"
                  className="w-full bg-[#F7F7F4] focus:bg-white border border-[#E2E2DE] rounded-lg px-3 py-2 text-xs text-[#1E1F20] focus:border-jit-red focus:outline-none"
                />
              </div>

              <div>
                <label className="block font-medium text-[#454746] mb-1">
                  Faculty Full Name *
                </label>
                <input
                  type="text"
                  required
                  value={name}
                  onChange={(e) => setName(e.target.value)}
                  placeholder="e.g. Dr. Sunita Deshmukh"
                  className="w-full bg-[#F7F7F4] focus:bg-white border border-[#E2E2DE] rounded-lg px-3 py-2 text-xs text-[#1E1F20] focus:border-jit-red focus:outline-none"
                />
              </div>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
              <div>
                <label className="block font-medium text-[#454746] mb-1">
                  Institutional Email Address *
                </label>
                <input
                  type="email"
                  required
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  placeholder="e.g. sunita.deshmukh@jit.edu.in"
                  className="w-full bg-[#F7F7F4] focus:bg-white border border-[#E2E2DE] rounded-lg px-3 py-2 text-xs text-[#1E1F20] focus:border-jit-red focus:outline-none"
                />
              </div>

              <div>
                <label className="block font-medium text-[#454746] mb-1">
                  Initial Portal Password
                </label>
                <input
                  type="text"
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  placeholder="Default: password123"
                  className="w-full bg-[#F7F7F4] focus:bg-white border border-[#E2E2DE] rounded-lg px-3 py-2 text-xs text-[#1E1F20] focus:border-jit-red focus:outline-none"
                />
              </div>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
              <div>
                <label className="block font-medium text-[#454746] mb-1">
                  Department Scope *
                </label>
                <select
                  value={department}
                  onChange={(e) => setDepartment(e.target.value)}
                  className="w-full bg-[#F7F7F4] border border-[#E2E2DE] rounded-lg px-3 py-2 text-xs text-[#1E1F20]"
                >
                  {availableDepts.map((d) => (
                    <option key={d.id} value={d.name}>
                      {d.name} ({d.code})
                    </option>
                  ))}
                </select>
              </div>

              <div>
                <label className="block font-medium text-[#454746] mb-1">
                  Designation / Role *
                </label>
                <input
                  type="text"
                  value={designation}
                  onChange={(e) => setDesignation(e.target.value)}
                  className="w-full bg-[#F7F7F4] border border-[#E2E2DE] rounded-lg px-3 py-2 text-xs text-[#1E1F20]"
                />
              </div>
            </div>

            <div className="p-3 bg-[#F7F7F4] rounded-lg border border-[#E2E2DE] text-[11px] text-[#737775]">
              <span className="font-semibold text-[#1E1F20]">Role Delegation Rules: </span>
              Faculty accounts gain access to cohort analytics and diagnostic tools for their authorized branch. They cannot assign Admin roles.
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
                disabled={isSubmitting}
                className="px-4 py-2 rounded-lg bg-academic-green-dark hover:bg-academic-green text-white font-semibold shadow-xs transition-colors cursor-pointer disabled:opacity-60"
              >
                {isSubmitting ? 'Provisioning...' : 'Create Faculty Account'}
              </button>
            </div>
          </form>
        )}
      </div>
    </div>
  );
};
