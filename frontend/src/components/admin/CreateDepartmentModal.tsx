import React, { useState } from 'react';
import { X, Building2, CheckCircle2 } from 'lucide-react';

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

  if (!isOpen) return null;

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!name.trim() || !code.trim()) {
      setErrorMessage('Please provide both Department Name and Code.');
      return;
    }

    setIsSubmitting(true);
    setErrorMessage('');

    try {
      const response = await fetch('/api/v1/admin/departments', {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json'
        },
        body: JSON.stringify({
          name: name.trim(),
          code: code.trim().toUpperCase(),
          hodName: hodName.trim() || 'To be appointed',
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
                Admin Console · Institute Structural Unit Provisioning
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
            <h4 className="text-base font-bold text-[#1E1F20]">Department Created</h4>
            <p className="text-xs text-[#737775]">
              {name} ({code}) has been created and registered into the academic hierarchy.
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
                  placeholder="e.g. Robotics & Automation"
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
                  placeholder="e.g. ROBO"
                  className="w-full bg-[#F7F7F4] focus:bg-white border border-[#E2E2DE] rounded-lg px-3 py-2 text-xs text-[#1E1F20] focus:border-jit-red focus:outline-none uppercase"
                />
              </div>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
              <div>
                <label className="block font-medium text-[#454746] mb-1">
                  Head of Department (H.O.D)
                </label>
                <input
                  type="text"
                  value={hodName}
                  onChange={(e) => setHodName(e.target.value)}
                  placeholder="e.g. Dr. Rajesh Sharma"
                  className="w-full bg-[#F7F7F4] focus:bg-white border border-[#E2E2DE] rounded-lg px-3 py-2 text-xs text-[#1E1F20] focus:border-jit-red focus:outline-none"
                />
              </div>

              <div>
                <label className="block font-medium text-[#454746] mb-1">
                  Intake Capacity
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
                className="px-4 py-2 rounded-lg border border-[#E2E2DE] text-[#454746] hover:bg-[#F7F7F4] transition-colors"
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
