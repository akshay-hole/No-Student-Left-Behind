import React, { useState } from 'react';
import { KeyRound, X, Loader2, Check, Circle, LogOut } from 'lucide-react';
import { useAuth } from '../../context/AuthContext';
import { notify } from '../ui/notify';

interface ChangePasswordModalProps {
  /** True when the account still has a temporary password: the modal cannot be dismissed. */
  required?: boolean;
  onClose?: () => void;
  onChanged?: () => void;
}

const MIN = 8;
const MAX = 100;

/** Mirrors AccountService.passwordProblems on the server; the server stays the authority. */
const checks = (pw: string) => [
  { ok: pw.length >= MIN && pw.length <= MAX, label: `${MIN}–${MAX} characters` },
  { ok: /\p{L}/u.test(pw) && /\p{Nd}/u.test(pw), label: 'At least one letter and one number' },
];

export const ChangePasswordModal: React.FC<ChangePasswordModalProps> = ({ required = false, onClose, onChanged }) => {
  const { user, changePassword, logout } = useAuth();
  const [current, setCurrent] = useState('');
  const [next, setNext] = useState('');
  const [confirm, setConfirm] = useState('');
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const rules = checks(next);
  const matches = next.length > 0 && next === confirm;
  const differs = next.length > 0 && next !== current;
  const canSubmit = current.length > 0 && rules.every((r) => r.ok) && matches && differs && !saving;

  const submit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!canSubmit) return;
    setSaving(true);
    setError(null);
    const res = await changePassword(current, next);
    setSaving(false);
    if (!res.success) {
      setError(res.error || 'Could not change your password.');
      return;
    }
    setCurrent('');
    setNext('');
    setConfirm('');
    onChanged?.();
    onClose?.();
    notify.success('Password changed', 'Use your new password the next time you sign in.');
  };

  return (
    <div className="fixed inset-0 z-[60] flex items-center justify-center p-4 bg-black/50 backdrop-blur-xs animate-in fade-in nslb-overlay">
      <div className="bg-white rounded-2xl max-w-md w-full border border-[#E2E2DE] shadow-xl overflow-hidden" role="dialog" aria-modal="true" aria-labelledby="change-password-title">
        <div className="p-4 sm:p-5 border-b border-[#E2E2DE] flex items-center justify-between bg-[#F7F7F4]/70">
          <div className="flex items-center gap-2">
            <span className="p-1.5 rounded-lg bg-jit-red-light text-jit-red">
              <KeyRound className="w-4 h-4" />
            </span>
            <div>
              <h3 id="change-password-title" className="text-sm font-bold text-[#1E1F20] font-heading">
                {required ? 'Set your own password' : 'Change password'}
              </h3>
              <p className="text-[11px] text-[#737775]">{user?.name}</p>
            </div>
          </div>
          {!required && (
            <button onClick={onClose} className="p-1.5 rounded-lg hover:bg-[#E5E5E2] text-[#737775]" aria-label="Close">
              <X className="w-4 h-4" />
            </button>
          )}
        </div>

        <form onSubmit={submit} className="p-5 space-y-3.5 text-xs">
          {required && (
            <div className="p-3 rounded-lg bg-amber-50 border border-amber-200 text-amber-900">
              Your account was created with a temporary password. Choose a new password that only you know before
              continuing.
            </div>
          )}
          {error && (
            <div className="p-3 bg-jit-red-light border border-jit-red/30 text-jit-red rounded-lg font-medium">{error}</div>
          )}

          <PasswordField label={required ? 'Temporary password' : 'Current password'} value={current} onChange={setCurrent} autoComplete="current-password" autoFocus />
          <PasswordField label="New password" value={next} onChange={setNext} autoComplete="new-password" />
          <PasswordField label="Confirm new password" value={confirm} onChange={setConfirm} autoComplete="new-password" />

          <ul className="space-y-1 text-[11px]">
            {rules.map((r) => <Rule key={r.label} ok={r.ok} label={r.label} />)}
            <Rule ok={matches} label="Both new password fields match" />
            <Rule ok={differs} label="Different from the current password" />
            <li className="text-[#737775] pl-5">Must not contain your username.</li>
          </ul>

          <div className="pt-2 flex items-center justify-between gap-2 border-t border-[#E2E2DE]">
            {required ? (
              <button type="button" onClick={logout} className="px-3 py-2 rounded-lg text-[#454746] hover:bg-[#F7F7F4] flex items-center gap-1.5">
                <LogOut className="w-3.5 h-3.5" /> Sign out
              </button>
            ) : (
              <button type="button" onClick={onClose} className="px-4 py-2 rounded-lg border border-[#E2E2DE] text-[#454746] hover:bg-[#F7F7F4]">
                Cancel
              </button>
            )}
            <button
              type="submit"
              disabled={!canSubmit}
              className="px-4 py-2 rounded-lg bg-jit-red hover:bg-jit-red-hover text-white font-semibold shadow-xs disabled:opacity-50 disabled:cursor-not-allowed flex items-center gap-1.5"
            >
              {saving && <Loader2 className="w-3.5 h-3.5 animate-spin" />} Save new password
            </button>
          </div>
        </form>
      </div>
    </div>
  );
};

const PasswordField: React.FC<{
  label: string;
  value: string;
  onChange: (v: string) => void;
  autoComplete: string;
  autoFocus?: boolean;
}> = ({ label, value, onChange, autoComplete, autoFocus }) => (
  <label className="block">
    <span className="block font-medium text-[#454746] mb-1">{label}</span>
    <input
      type="password"
      value={value}
      maxLength={MAX}
      autoComplete={autoComplete}
      autoFocus={autoFocus}
      onChange={(e) => onChange(e.target.value)}
      className="w-full px-3 py-2 border border-[#E2E2DE] rounded-lg focus:outline-none focus:border-[#C8C8C4]"
    />
  </label>
);

const Rule: React.FC<{ ok: boolean; label: string }> = ({ ok, label }) => (
  <li className={`flex items-center gap-1.5 ${ok ? 'text-academic-green-dark' : 'text-[#737775]'}`}>
    {ok ? <Check className="w-3.5 h-3.5" /> : <Circle className="w-3 h-3 mx-[1px]" />}
    {label}
  </li>
);
