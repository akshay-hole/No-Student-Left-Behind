import React, { useState, useEffect } from 'react';
import { X, Building2, Save, AlertCircle } from 'lucide-react';
import type { DepartmentRecord } from './CreateDepartmentModal';

interface EditDepartmentModalProps {
  isOpen: boolean;
  onClose: () => void;
  department: DepartmentRecord | null;
  onDepartmentUpdated: (updatedDept: DepartmentRecord) => void;
}

export const EditDepartmentModal: React.FC<EditDepartmentModalProps> = ({
  isOpen,
  onClose,
  department,
  onDepartmentUpdated
}) => {
  const [name, setName] = useState('');
  const [code, setCode] = useState('');
  const [description, setDescription] = useState('');
  const [intakeCapacity, setIntakeCapacity] = useState<number>(120);
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [errorMessage, setErrorMessage] = useState('');

  useEffect(() => {
    if (department) {
      setName(department.name || '');
      setCode(department.code || '');
      setDescription(department.description || '');
      setIntakeCapacity(department.intakeCapacity || 120);
      setErrorMessage('');
    }
  }, [department]);

  if (!isOpen || !department) return null;

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!name.trim() || !code.trim()) {
      setErrorMessage('Department Name and Code are required.');
      return;
    }

    setIsSubmitting(true);
    setErrorMessage('');

    try {
      const token = localStorage.getItem('nslb_token') || localStorage.getItem('token');
      const res = await fetch(`/api/v1/departments/${department.id}`, {
        method: 'PUT',
        headers: {
          'Content-Type': 'application/json',
          ...(token ? { Authorization: `Bearer ${token}` } : {})
        },
        body: JSON.stringify({
          name: name.trim(),
          code: code.trim().toUpperCase(),
          description: description.trim(),
          intakeCapacity: Number(intakeCapacity)
        })
      });

      const data = await res.json();
      setIsSubmitting(false);

      if (res.ok) {
        onDepartmentUpdated({
          ...department,
          name: data.name,
          code: data.code,
          description: data.description,
          intakeCapacity: data.intakeCapacity,
          hodName: data.hodName || department.hodName
        });
        onClose();
      } else {
        setErrorMessage(data.message || 'Failed to update department.');
      }
    } catch (err) {
      setIsSubmitting(false);
      setErrorMessage('Network error occurred while updating department.');
    }
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/60 backdrop-blur-xs">
      <div className="bg-white rounded-2xl max-w-lg w-full border border-[#E2E2DE] shadow-2xl overflow-hidden animate-in fade-in zoom-in-95 duration-150">
        <div className="p-5 border-b border-[#E2E2DE] flex items-center justify-between bg-[#F7F7F4]/80">
          <div className="flex items-center gap-3">
            <div className="p-2 rounded-xl bg-jit-red-light text-jit-red">
              <Building2 className="w-5 h-5" />
            </div>
            <div>
              <h2 className="text-base font-bold text-[#1E1F20] font-heading">
                Edit Department Profile
              </h2>
              <p className="text-xs text-[#737775]">
                Modify academic branch specifications & intake capacity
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

          <div>
            <label className="block text-xs font-bold text-[#454746] mb-1.5">
              Department Name *
            </label>
            <input
              type="text"
              required
              value={name}
              onChange={(e) => setName(e.target.value)}
              placeholder="e.g. Computer Engineering"
              className="w-full text-xs bg-white text-[#1E1F20] px-3 py-2 rounded-xl border border-[#E2E2DE] focus:border-jit-red focus:outline-none"
            />
          </div>

          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="block text-xs font-bold text-[#454746] mb-1.5">
                Department Code *
              </label>
              <input
                type="text"
                required
                value={code}
                onChange={(e) => setCode(e.target.value.toUpperCase())}
                placeholder="e.g. COMP"
                className="w-full text-xs font-mono font-bold bg-white text-[#1E1F20] px-3 py-2 rounded-xl border border-[#E2E2DE] focus:border-jit-red focus:outline-none uppercase"
              />
            </div>

            <div>
              <label className="block text-xs font-bold text-[#454746] mb-1.5">
                Annual Intake Seats
              </label>
              <input
                type="number"
                min="10"
                max="500"
                value={intakeCapacity}
                onChange={(e) => setIntakeCapacity(Number(e.target.value))}
                className="w-full text-xs bg-white text-[#1E1F20] px-3 py-2 rounded-xl border border-[#E2E2DE] focus:border-jit-red focus:outline-none"
              />
            </div>
          </div>

          <div>
            <label className="block text-xs font-bold text-[#454746] mb-1.5">
              Description / Academic Scope
            </label>
            <textarea
              rows={3}
              value={description}
              onChange={(e) => setDescription(e.target.value)}
              placeholder="Brief description of department curriculum, laboratories, and specializations..."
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
              disabled={isSubmitting}
              className="bg-jit-red hover:bg-jit-red-hover text-white text-xs font-bold px-4 py-2 rounded-xl shadow-xs transition-colors flex items-center gap-1.5 cursor-pointer disabled:opacity-50"
            >
              <Save className="w-3.5 h-3.5" />
              <span>{isSubmitting ? 'Saving...' : 'Update Department'}</span>
            </button>
          </div>
        </form>
      </div>
    </div>
  );
};
