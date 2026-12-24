import { assignStudentWork } from '../../services/facultyInsights';
import React, { useState } from 'react';
import { ClipboardList, Loader2, X } from 'lucide-react';
import apiClient, { getApiErrorMessage } from '../../services/apiClient';

interface LogInterventionModalProps {
  student: { studentId: string; name: string; rollNumber: string; reasons?: string[] };
  suggestedAction: string;
  onClose: () => void;
  onSaved: (message: string) => void;
}

const MAX_NOTE = 2000;

/**
 * Records an intervention as a mentorship note on the student's longitudinal record
 * (POST /faculty/students/{id}/notes). The note is append-only and visible to staff.
 */
export const LogInterventionModal: React.FC<LogInterventionModalProps> = ({ student, suggestedAction, onClose, onSaved }) => {
  const [action, setAction] = useState(suggestedAction);
  const [details, setDetails] = useState('');
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const reasons = student.reasons && student.reasons.length > 0 ? `Flags: ${student.reasons.join('; ')}.` : '';
  const note = [`[Intervention] ${action.trim()}`, reasons, details.trim()].filter(Boolean).join('\n');

  const save = async () => {
    if (!action.trim()) {
      setError('Describe the action taken.');
      return;
    }
    if (note.length > MAX_NOTE) {
      setError(`The note must be at most ${MAX_NOTE} characters.`);
      return;
    }
    setSaving(true);
    setError(null);
    try {
      await apiClient.post(`/faculty/students/${student.studentId}/notes`, { note });
      onSaved(`Intervention logged on ${student.name}'s record.`);
      onClose();
    } catch (err) {
      setError(getApiErrorMessage(err, 'Could not save the intervention.'));
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="fixed inset-0 z-50 bg-black/40 flex items-center justify-center p-4 nslb-overlay animate-in fade-in duration-200" onClick={() => !saving && onClose()}>
      <div className="bg-white rounded-2xl max-w-lg w-full p-5 shadow-xl" onClick={(e) => e.stopPropagation()}>
        <div className="flex items-start justify-between gap-3">
          <div className="flex items-center gap-2.5">
            <span className="w-9 h-9 rounded-lg bg-jit-red/10 text-jit-red flex items-center justify-center">
              <ClipboardList className="w-5 h-5" />
            </span>
            <div>
              <h3 className="text-base font-bold text-[#1E1F20] font-heading">Log intervention</h3>
              <p className="text-xs text-[#737775]">{student.name} · {student.rollNumber}</p>
            </div>
          </div>
          <button onClick={onClose} disabled={saving} className="p-1 rounded hover:bg-[#F4F4F2]" aria-label="Close">
            <X className="w-4 h-4" />
          </button>
        </div>

        {student.reasons && student.reasons.length > 0 && (
          <ul className="mt-3 text-xs text-jit-red list-disc pl-5 space-y-0.5">
            {student.reasons.map((r) => <li key={r}>{r}</li>)}
          </ul>
        )}

        <button className="mt-4 text-xs font-semibold underline text-jit-red" type="button"
        onClick={() => assignStudentWork(student.studentId)}>Assign a task to {student.name}</button>
      <label className="block mt-4">
          <span className="text-[11px] font-bold uppercase tracking-wider text-[#737775]">Action taken</span>
          <input value={action} onChange={(e) => setAction(e.target.value)} maxLength={300}
            className="mt-1 w-full px-3 py-2 text-xs border border-[#E2E2DE] rounded-lg" />
        </label>
        <label className="block mt-3">
          <span className="text-[11px] font-bold uppercase tracking-wider text-[#737775]">Details (optional)</span>
          <textarea value={details} onChange={(e) => setDetails(e.target.value)} rows={4}
            placeholder="What was discussed, what was agreed, follow-up date…"
            className="mt-1 w-full px-3 py-2 text-xs border border-[#E2E2DE] rounded-lg resize-y" />
        </label>
        <p className="text-[11px] text-[#737775] mt-1">
          Saved as a mentorship note on the student's longitudinal record. Notes cannot be edited later.
        </p>

        {error && <p className="text-xs text-jit-red mt-2">{error}</p>}

        <div className="mt-4 flex justify-end gap-2">
          <button disabled={saving} onClick={onClose} className="px-4 py-2 rounded-xl text-xs font-semibold border border-[#E2E2DE]">Cancel</button>
          <button disabled={saving} onClick={save} className="px-4 py-2 rounded-xl text-xs font-bold bg-jit-red text-white flex items-center gap-1.5 disabled:opacity-60">
            {saving && <Loader2 className="w-3.5 h-3.5 animate-spin" />} Save to record
          </button>
        </div>
      </div>
    </div>
  );
};
