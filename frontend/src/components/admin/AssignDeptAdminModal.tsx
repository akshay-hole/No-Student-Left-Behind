import React, { useState, useEffect } from 'react';
import { X, AlertCircle, ShieldCheck } from 'lucide-react';
import type { DepartmentRecord } from './CreateDepartmentModal';

interface AssignDeptAdminModalProps {
  isOpen: boolean;
  onClose: () => void;
  department: DepartmentRecord | null;
  onAdminAssigned: (deptId: number, adminName: string) => void;
}

interface UserOption {
  id: number;
  name: string;
  email: string;
  role: string;
  department: string;
}

export const AssignDeptAdminModal: React.FC<AssignDeptAdminModalProps> = ({
  isOpen,
  onClose,
  department,
  onAdminAssigned
}) => {
  const [users, setUsers] = useState<UserOption[]>([]);
  const [selectedUserId, setSelectedUserId] = useState<number | ''>('');
  const [isLoading, setIsLoading] = useState(false);
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [errorMessage, setErrorMessage] = useState('');

  useEffect(() => {
    if (!isOpen || !department) return;

    const fetchUsers = async () => {
      setIsLoading(true);
      setErrorMessage('');
      try {
        const token = localStorage.getItem('nslb_token') || localStorage.getItem('token');
        const res = await fetch('/api/v1/admin/users', {
          headers: token ? { Authorization: `Bearer ${token}` } : {}
        });
        if (res.ok) {
          const data: any[] = await res.json();
          // Filter to non-student users (faculty or admins)
          const eligible = data.filter((u) => u.role !== 'Student');
          setUsers(eligible);
          if (eligible.length > 0) {
            setSelectedUserId(eligible[0].id);
          }
        }
      } catch (e) {
        setErrorMessage('Failed to load eligible user accounts.');
      } finally {
        setIsLoading(false);
      }
    };

    fetchUsers();
  }, [isOpen, department]);

  if (!isOpen || !department) return null;

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedUserId) {
      setErrorMessage('Please select a user to grant Department Admin authority.');
      return;
    }

    setIsSubmitting(true);
    setErrorMessage('');

    try {
      const token = localStorage.getItem('nslb_token') || localStorage.getItem('token');
      const res = await fetch('/api/v1/admin/department-admins', {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          ...(token ? { Authorization: `Bearer ${token}` } : {})
        },
        body: JSON.stringify({
          userId: Number(selectedUserId),
          departmentId: Number(department.id)
        })
      });

      const data = await res.json();
      setIsSubmitting(false);

      if (res.ok) {
        onAdminAssigned(Number(department.id), data.userName);
        onClose();
      } else {
        setErrorMessage(data.message || 'Failed to assign Department Administrator.');
      }
    } catch (err) {
      setIsSubmitting(false);
      setErrorMessage('Network error occurred while assigning Department Administrator.');
    }
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/60 backdrop-blur-xs">
      <div className="bg-white rounded-2xl max-w-lg w-full border border-[#E2E2DE] shadow-2xl overflow-hidden animate-in fade-in zoom-in-95 duration-150">
        <div className="p-5 border-b border-[#E2E2DE] flex items-center justify-between bg-[#F7F7F4]/80">
          <div className="flex items-center gap-3">
            <div className="p-2 rounded-xl bg-[#8B1812]/10 text-[#8B1812]">
              <ShieldCheck className="w-5 h-5" />
            </div>
            <div>
              <h2 className="text-base font-bold text-[#1E1F20] font-heading">
                Assign Department Administrator
              </h2>
              <p className="text-xs text-[#737775]">
                Scoped authority for {department.name} ({department.code})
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

          <div className="p-3 bg-red-50/70 border border-red-200/80 rounded-xl text-xs text-[#8B1812]">
            <strong>ROLE_DEPT_ADMIN Scope Guarantee:</strong> This user will receive administrative rights <em>strictly limited</em> to {department.name}. All cross-department modifications are verified and rejected on the server.
          </div>

          <div>
            <label className="block text-xs font-bold text-[#454746] mb-1.5">
              Select User / Faculty Profile *
            </label>
            {isLoading ? (
              <div className="text-xs text-[#737775] py-2">Loading eligible accounts...</div>
            ) : (
              <select
                required
                value={selectedUserId}
                onChange={(e) => setSelectedUserId(Number(e.target.value))}
                className="w-full text-xs bg-white text-[#1E1F20] px-3 py-2 rounded-xl border border-[#E2E2DE] focus:border-jit-red focus:outline-none"
              >
                {users.map((u) => (
                  <option key={u.id} value={u.id}>
                    {u.name} ({u.email} - {u.role})
                  </option>
                ))}
              </select>
            )}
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
              disabled={isSubmitting || isLoading || users.length === 0}
              className="bg-[#8B1812] hover:bg-[#6e130e] text-white text-xs font-bold px-4 py-2 rounded-xl shadow-xs transition-colors flex items-center gap-1.5 cursor-pointer disabled:opacity-50"
            >
              <ShieldCheck className="w-3.5 h-3.5" />
              <span>{isSubmitting ? 'Granting...' : 'Grant Dept Admin Rights'}</span>
            </button>
          </div>
        </form>
      </div>
    </div>
  );
};
