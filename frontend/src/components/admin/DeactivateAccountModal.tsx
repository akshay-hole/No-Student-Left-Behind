import React, { useState } from 'react';
import { X, AlertTriangle, ShieldAlert } from 'lucide-react';
import type { AdminUserRecord } from '../../services/mockAdminData';

interface DeactivateAccountModalProps {
  user: AdminUserRecord | null;
  isOpen: boolean;
  onClose: () => void;
  onConfirmDeactivation: (user: AdminUserRecord, reason: string) => void;
}

export const DeactivateAccountModal: React.FC<DeactivateAccountModalProps> = ({
  user,
  isOpen,
  onClose,
  onConfirmDeactivation
}) => {
  const [reasonCode, setReasonCode] = useState('STUDENT_TRANSFER');
  const [notes, setNotes] = useState('');

  if (!isOpen || !user) return null;

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const reasonText = `${reasonCode}: ${notes.trim() || 'Administrative request'}`;
    onConfirmDeactivation(user, reasonText);
    onClose();
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/40 backdrop-blur-xs animate-in fade-in nslb-overlay">
      <div className="bg-white rounded-2xl max-w-md w-full border border-jit-red/30 shadow-2xl overflow-hidden">
        {/* Header */}
        <div className="p-4 sm:p-5 border-b border-[#E2E2DE] flex items-center justify-between bg-jit-red-light/50">
          <div className="flex items-center gap-2">
            <span className="p-1.5 rounded-lg bg-jit-red text-white">
              <ShieldAlert className="w-4 h-4" />
            </span>
            <div>
              <h3 className="text-sm font-bold text-[#1E1F20] font-heading">
                Safe Account Deactivation
              </h3>
              <p className="text-[11px] text-jit-red font-medium">
                Soft-Deletion with Academic Record Preservation
              </p>
            </div>
          </div>
          <button
            aria-label="Close"
            onClick={onClose}
            className="p-1.5 rounded-lg text-[#737775] hover:text-[#1E1F20] hover:bg-[#E5E5E2] transition-colors"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        {/* Form Body */}
        <form onSubmit={handleSubmit} className="p-5 space-y-4 text-xs">
          <div className="bg-[#F7F7F4] p-3 rounded-xl border border-[#E2E2DE] space-y-1">
            <div className="text-[11px] text-[#737775]">Target User Account:</div>
            <div className="font-bold text-sm text-[#1E1F20]">{user.name}</div>
            <div className="text-[11px] text-[#454746] font-mono">
              Identifier: {user.identifier} · Role: {user.role} · {user.department}
            </div>
          </div>

          {/* Academic Safety Notice */}
          <div className="p-3 bg-amber-50 border border-amber-200 rounded-xl text-[11px] text-amber-900 space-y-1">
            <div className="font-bold flex items-center gap-1.5 text-amber-800">
              <AlertTriangle className="w-3.5 h-3.5" />
              Institutional Audit Policy Notice
            </div>
            <p className="leading-relaxed">
              This action <strong>soft-deactivates</strong> the account. The user will be unable to log in, but all 
              4-year academic records, diagnostic submissions, and advisory points are <strong>permanently preserved</strong> in the PostgreSQL database.
            </p>
          </div>

          <div>
            <label className="block font-medium text-[#454746] mb-1">
              Deactivation Reason Code *
            </label>
            <select
              value={reasonCode}
              onChange={(e) => setReasonCode(e.target.value)}
              className="w-full bg-[#F7F7F4] border border-[#E2E2DE] rounded-lg px-3 py-2 text-xs text-[#1E1F20] focus:border-jit-red focus:outline-none"
            >
              <option value="STUDENT_TRANSFER">Student University Transfer</option>
              <option value="DISCIPLINARY_HOLD">Academic / Disciplinary Suspension</option>
              <option value="LEAVE_OF_ABSENCE">Approved Sabbatical or Medical Leave</option>
              <option value="RETIREMENT_RESIGNATION">Faculty Resignation or Retirement</option>
              <option value="ADMIN_AUDIT">Administrative Inactivity Hold</option>
            </select>
          </div>

          <div>
            <label className="block font-medium text-[#454746] mb-1">
              Administrative Notes & Justification (Optional)
            </label>
            <textarea
              rows={2}
              value={notes}
              onChange={(e) => setNotes(e.target.value)}
              placeholder="Provide context for audit logging (e.g. transfer to external college)..."
              className="w-full bg-[#F7F7F4] border border-[#E2E2DE] rounded-lg p-2.5 text-xs text-[#1E1F20] focus:border-jit-red focus:outline-none"
            />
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
              Confirm Safe Deactivation
            </button>
          </div>
        </form>
      </div>
    </div>
  );
};
