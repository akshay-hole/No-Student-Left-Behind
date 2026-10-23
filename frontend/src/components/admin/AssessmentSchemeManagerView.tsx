import React, { useState, useEffect } from 'react';
import { 
  Calculator, 
  Plus, 
  Edit2, 
  Trash2, 
  CheckCircle2, 
  AlertCircle, 
  X, 
  Save, 
  ShieldCheck
} from 'lucide-react';
import type { SubjectItem } from './CurriculumManagementView';

interface AssessmentComponentItem {
  id: number;
  schemeId: number;
  componentCode: string;
  displayName: string;
  category: string;
  maxRawMarks: number;
  weightagePercent: number;
  passingMarks: number;
  isMandatory: boolean;
  sequenceOrder: number;
  isActive: boolean;
}

interface AssessmentSchemeData {
  id: number;
  subjectId: number;
  subjectCode: string;
  subjectName: string;
  department: string;
  semesterNumber: number;
  schemeName: string;
  academicYear: string;
  calculationMethod: string;
  totalMaxMarks: number;
  overallPassingPercentage: number;
  remediationThresholdPercentage: number;
  status: string;
  components: AssessmentComponentItem[];
}

export const AssessmentSchemeManagerView: React.FC = () => {
  const [subjects, setSubjects] = useState<SubjectItem[]>([]);
  const [selectedSubjectId, setSelectedSubjectId] = useState<number | null>(null);
  const [scheme, setScheme] = useState<AssessmentSchemeData | null>(null);
  const [isLoadingScheme, setIsLoadingScheme] = useState(false);
  const [toastMessage, setToastMessage] = useState<string | null>(null);

  // Component Modal
  const [isComponentModalOpen, setIsComponentModalOpen] = useState(false);
  const [editingComponent, setEditingComponent] = useState<AssessmentComponentItem | null>(null);
  const [compCode, setCompCode] = useState('');
  const [compDisplayName, setCompDisplayName] = useState('');
  const [compCategory, setCompCategory] = useState('THEORY_INTERNAL');
  const [compMaxMarks, setCompMaxMarks] = useState<number>(25);
  const [compWeightage, setCompWeightage] = useState<number>(20);
  const [compPassingMarks, setCompPassingMarks] = useState<number>(10);
  const [compIsMandatory, setCompIsMandatory] = useState(true);
  const [compError, setCompError] = useState('');
  const [isSubmittingComp, setIsSubmittingComp] = useState(false);

  const showToast = (msg: string) => {
    setToastMessage(msg);
    setTimeout(() => setToastMessage(null), 3000);
  };

  // 1. Fetch available subjects
  useEffect(() => {
    const fetchSubjects = async () => {
      try {
        const token = localStorage.getItem('nslb_token') || localStorage.getItem('token');
        const res = await fetch('/api/v1/subjects', {
          headers: token ? { Authorization: `Bearer ${token}` } : {}
        });
        if (res.ok) {
          const list: SubjectItem[] = await res.json();
          setSubjects(list);
          if (list.length > 0) {
            setSelectedSubjectId(list[0].id);
          }
        }
      } catch (e) {
        console.warn('Failed to load courses:', e);
      }
    };
    fetchSubjects();
  }, []);

  // 2. Fetch published scheme when selectedSubjectId changes
  const fetchScheme = async (subjectId: number) => {
    setIsLoadingScheme(true);
    try {
      const token = localStorage.getItem('nslb_token') || localStorage.getItem('token');
      const res = await fetch(`/api/v1/assessments/schemes/published?subjectId=${subjectId}`, {
        headers: token ? { Authorization: `Bearer ${token}` } : {}
      });
      if (res.ok) {
        const data: AssessmentSchemeData = await res.json();
        setScheme(data);
      } else {
        setScheme(null);
      }
    } catch (e) {
      console.warn('Failed to load scheme:', e);
      setScheme(null);
    } finally {
      setIsLoadingScheme(false);
    }
  };

  useEffect(() => {
    if (selectedSubjectId) {
      fetchScheme(selectedSubjectId);
    }
  }, [selectedSubjectId]);

  const openAddComponent = () => {
    setEditingComponent(null);
    setCompCode('CUSTOM_EXAM');
    setCompDisplayName('Custom Practical / Examination');
    setCompCategory('THEORY_INTERNAL');
    setCompMaxMarks(25);
    setCompWeightage(20);
    setCompPassingMarks(10);
    setCompIsMandatory(true);
    setCompError('');
    setIsComponentModalOpen(true);
  };

  const openEditComponent = (c: AssessmentComponentItem) => {
    setEditingComponent(c);
    setCompCode(c.componentCode);
    setCompDisplayName(c.displayName);
    setCompCategory(c.category);
    setCompMaxMarks(c.maxRawMarks);
    setCompWeightage(c.weightagePercent);
    setCompPassingMarks(c.passingMarks);
    setCompIsMandatory(c.isMandatory);
    setCompError('');
    setIsComponentModalOpen(true);
  };

  const handleSubmitComponent = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!compCode.trim() || !compDisplayName.trim()) {
      setCompError('Component Code and Display Name are required.');
      return;
    }

    if (!scheme) {
      setCompError('No active scheme found.');
      return;
    }

    setIsSubmittingComp(true);
    setCompError('');

    try {
      const token = localStorage.getItem('nslb_token') || localStorage.getItem('token');
      const isEdit = !!editingComponent;
      const url = isEdit 
        ? `/api/v1/assessments/components/${editingComponent.id}`
        : `/api/v1/assessments/schemes/${scheme.id}/components`;
      const method = isEdit ? 'PUT' : 'POST';

      const payload = isEdit
        ? {
            displayName: compDisplayName.trim(),
            category: compCategory,
            maxRawMarks: Number(compMaxMarks),
            weightagePercent: Number(compWeightage),
            passingMarks: Number(compPassingMarks),
            isMandatory: compIsMandatory
          }
        : {
            componentCode: compCode.trim().toUpperCase(),
            displayName: compDisplayName.trim(),
            category: compCategory,
            maxRawMarks: Number(compMaxMarks),
            weightagePercent: Number(compWeightage),
            passingMarks: Number(compPassingMarks),
            isMandatory: compIsMandatory
          };

      const res = await fetch(url, {
        method,
        headers: {
          'Content-Type': 'application/json',
          ...(token ? { Authorization: `Bearer ${token}` } : {})
        },
        body: JSON.stringify(payload)
      });

      const data = await res.json();
      setIsSubmittingComp(false);

      if (res.ok) {
        showToast(isEdit ? `Updated component ${compDisplayName}` : `Added component ${compDisplayName}`);
        setIsComponentModalOpen(false);
        if (selectedSubjectId) fetchScheme(selectedSubjectId);
      } else {
        setCompError(data.message || 'Failed to save component.');
      }
    } catch (err) {
      setIsSubmittingComp(false);
      setCompError('Network error occurred while saving assessment component.');
    }
  };

  const handleDeleteComponent = async (componentId: number, name: string) => {
    if (!window.confirm(`Are you sure you want to delete component "${name}"?`)) return;

    try {
      const token = localStorage.getItem('nslb_token') || localStorage.getItem('token');
      const res = await fetch(`/api/v1/assessments/components/${componentId}`, {
        method: 'DELETE',
        headers: token ? { Authorization: `Bearer ${token}` } : {}
      });

      if (res.ok) {
        showToast(`Removed component ${name}`);
        if (selectedSubjectId) fetchScheme(selectedSubjectId);
      }
    } catch (err) {
      console.warn('Failed to delete component:', err);
    }
  };

  const handleCreateSchemeForSubject = async () => {
    if (!selectedSubjectId) return;
    try {
      const token = localStorage.getItem('nslb_token') || localStorage.getItem('token');
      const currentSub = subjects.find(s => s.id === selectedSubjectId);
      const res = await fetch('/api/v1/assessments/schemes', {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          ...(token ? { Authorization: `Bearer ${token}` } : {})
        },
        body: JSON.stringify({
          subjectId: selectedSubjectId,
          schemeName: `${currentSub?.code || 'Course'} Autonomous Assessment Scheme`,
          academicYear: 'AY 2025-2026',
          calculationMethod: 'RAW_SUM',
          totalMaxMarks: 100.0,
          overallPassingPercentage: 40.0,
          remediationThresholdPercentage: 50.0
        })
      });

      if (res.ok) {
        showToast('Created and published new assessment scheme.');
        fetchScheme(selectedSubjectId);
      }
    } catch (e) {
      console.warn('Failed to create scheme:', e);
    }
  };

  const activeComponents = scheme?.components ? scheme.components.filter(c => c.isActive) : [];
  const totalWeight = activeComponents.reduce((acc, c) => acc + Number(c.weightagePercent || 0), 0);
  const totalRawMax = activeComponents.reduce((acc, c) => acc + Number(c.maxRawMarks || 0), 0);

  return (
    <div className="space-y-4">
      {/* Toast Notification */}
      {toastMessage && (
        <div className="fixed bottom-5 right-5 z-50 bg-[#1E1F20] text-white text-xs px-4 py-2.5 rounded-xl shadow-xl flex items-center gap-2 animate-in fade-in slide-in-from-bottom-2">
          <CheckCircle2 className="w-4 h-4 text-academic-green" />
          <span>{toastMessage}</span>
        </div>
      )}

      {/* Header & Course Selector */}
      <div className="bg-white rounded-2xl border border-[#E2E2DE] p-5 shadow-card space-y-4">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
          <div>
            <h2 className="text-base font-bold text-[#1E1F20] font-heading flex items-center gap-2">
              <Calculator className="w-5 h-5 text-jit-red" />
              <span>Dynamic Assessment Scheme & Component Weightage Engine</span>
            </h2>
            <p className="text-xs text-[#737775] mt-0.5">
              Configurable evaluation components (UT1, UT2, UT3, In-Sem, Practical, Oral/Viva, Term Work) and passing rules
            </p>
          </div>

          <div className="flex items-center gap-2.5">
            {scheme && (
              <button
                type="button"
                onClick={openAddComponent}
                className="bg-jit-red hover:bg-jit-red-hover text-white text-xs font-bold px-3.5 py-2 rounded-xl flex items-center gap-1.5 shadow-xs transition-colors cursor-pointer"
              >
                <Plus className="w-4 h-4" />
                <span>+ Add Component</span>
              </button>
            )}
          </div>
        </div>

        {/* Course Select Dropdown */}
        <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-3 pt-2 border-t border-[#E2E2DE]">
          <div className="flex items-center gap-2 w-full sm:w-auto">
            <label className="text-xs font-bold text-[#454746] whitespace-nowrap">Selected Course:</label>
            <select
              value={selectedSubjectId || ''}
              onChange={(e) => setSelectedSubjectId(Number(e.target.value))}
              className="bg-[#F7F7F4] text-xs font-semibold text-[#1E1F20] px-3 py-1.5 rounded-xl border border-[#E2E2DE] focus:border-jit-red focus:outline-none cursor-pointer max-w-md truncate"
            >
              {subjects.map((s) => (
                <option key={s.id} value={s.id}>
                  [{s.code}] {s.name} ({s.department} &bull; Sem {s.semesterNumber})
                </option>
              ))}
            </select>
          </div>

          {scheme && (
            <div className="flex items-center gap-3 text-xs">
              <div className="px-3 py-1 rounded-xl bg-academic-green-light border border-academic-green/30 text-academic-green-dark font-bold flex items-center gap-1.5">
                <ShieldCheck className="w-4 h-4" />
                <span>Scheme Status: {scheme.status}</span>
              </div>
              <div className="px-3 py-1 rounded-xl bg-[#F7F7F4] border border-[#E2E2DE] text-[#454746] font-semibold">
                Method: <strong>{scheme.calculationMethod}</strong>
              </div>
            </div>
          )}
        </div>
      </div>

      {/* Scheme Details or Empty Prompt */}
      {isLoadingScheme ? (
        <div className="py-16 text-center text-xs text-[#737775] bg-white rounded-2xl border border-[#E2E2DE]">
          <div className="w-6 h-6 border-2 border-jit-red border-t-transparent rounded-full animate-spin mx-auto mb-2" />
          <span>Loading published assessment scheme...</span>
        </div>
      ) : !scheme ? (
        <div className="p-8 text-center bg-white rounded-2xl border border-dashed border-[#E2E2DE] space-y-3">
          <AlertCircle className="w-8 h-8 text-amber-500 mx-auto" />
          <h3 className="text-sm font-bold text-[#1E1F20]">No Published Assessment Scheme</h3>
          <p className="text-xs text-[#737775] max-w-md mx-auto">
            This subject currently does not have a published evaluation scheme. To allow faculty marks recording, generate the scheme foundation.
          </p>
          <button
            type="button"
            onClick={handleCreateSchemeForSubject}
            className="px-4 py-2 bg-jit-red text-white text-xs font-bold rounded-xl shadow-xs hover:bg-jit-red-hover transition-colors cursor-pointer"
          >
            Initialize Standard Assessment Scheme
          </button>
        </div>
      ) : (
        <div className="space-y-4">
          {/* Scheme Summary Metric Cards */}
          <div className="grid grid-cols-1 sm:grid-cols-4 gap-3">
            <div className="bg-white p-4 rounded-2xl border border-[#E2E2DE] shadow-card">
              <div className="text-[11px] font-bold text-[#737775] uppercase">Total Scheme Max Marks</div>
              <div className="text-xl font-bold font-mono text-[#1E1F20] mt-1">{scheme.totalMaxMarks} M</div>
              <div className="text-[10px] text-[#737775] mt-0.5">Sum of raw components: {totalRawMax} M</div>
            </div>

            <div className="bg-white p-4 rounded-2xl border border-[#E2E2DE] shadow-card">
              <div className="text-[11px] font-bold text-[#737775] uppercase">Passing Threshold</div>
              <div className="text-xl font-bold font-mono text-academic-green-dark mt-1">
                {scheme.overallPassingPercentage}%
              </div>
              <div className="text-[10px] text-[#737775] mt-0.5">Minimum cumulative score required</div>
            </div>

            <div className="bg-white p-4 rounded-2xl border border-[#E2E2DE] shadow-card">
              <div className="text-[11px] font-bold text-[#737775] uppercase">AI Remediation Threshold</div>
              <div className="text-xl font-bold font-mono text-jit-red mt-1">
                {scheme.remediationThresholdPercentage}%
              </div>
              <div className="text-[10px] text-[#737775] mt-0.5">Configurable trigger for diagnostic tasks</div>
            </div>

            <div className="bg-white p-4 rounded-2xl border border-[#E2E2DE] shadow-card">
              <div className="text-[11px] font-bold text-[#737775] uppercase">Normalized Weightage</div>
              <div className={`text-xl font-bold font-mono mt-1 ${totalWeight === 100 ? 'text-academic-green-dark' : 'text-amber-600'}`}>
                {totalWeight}%
              </div>
              <div className="text-[10px] text-[#737775] mt-0.5">Target: 100% normalized allocation</div>
            </div>
          </div>

          {/* Components Table */}
          <div className="bg-white rounded-2xl border border-[#E2E2DE] shadow-card overflow-hidden">
            <div className="p-4 border-b border-[#E2E2DE] bg-[#F7F7F4]/60 flex items-center justify-between">
              <div>
                <h3 className="text-xs font-bold text-[#1E1F20] uppercase tracking-wider">
                  Configured Assessment Components ({activeComponents.length})
                </h3>
                <p className="text-[11px] text-[#737775]">
                  Dynamic evaluation components visible to faculty during marks recording
                </p>
              </div>
              <div className="text-xs text-[#737775]">
                Academic Year: <strong>{scheme.academicYear}</strong>
              </div>
            </div>

            <div className="overflow-x-auto">
              <table className="w-full text-left text-xs">
                <thead>
                  <tr className="border-b border-[#E2E2DE] bg-[#F7F7F4]/80 text-[#737775] font-semibold text-[11px]">
                    <th className="py-3 px-4 w-10 text-center">#</th>
                    <th className="py-3 px-4">Component Code</th>
                    <th className="py-3 px-4">Display Name</th>
                    <th className="py-3 px-4">Category</th>
                    <th className="py-3 px-4 text-center">Max Raw Marks</th>
                    <th className="py-3 px-4 text-center">Weightage (%)</th>
                    <th className="py-3 px-4 text-center">Passing Marks</th>
                    <th className="py-3 px-4 text-center">Mandatory</th>
                    <th className="py-3 px-4 text-right">Actions</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-[#E2E2DE]">
                  {activeComponents.map((comp, idx) => (
                    <tr key={comp.id} className="hover:bg-[#F7F7F4]/50 transition-colors">
                      <td className="py-3 px-4 text-center text-[#737775] font-mono">{idx + 1}</td>
                      <td className="py-3 px-4 font-mono font-bold text-jit-red">{comp.componentCode}</td>
                      <td className="py-3 px-4 font-semibold text-[#1E1F20]">{comp.displayName}</td>
                      <td className="py-3 px-4">
                        <span className="px-2 py-0.5 rounded-md bg-[#E5E5E2] font-mono text-[10px] font-bold text-[#454746]">
                          {comp.category}
                        </span>
                      </td>
                      <td className="py-3 px-4 text-center font-mono font-bold text-[#1E1F20]">
                        {comp.maxRawMarks}
                      </td>
                      <td className="py-3 px-4 text-center font-mono font-bold text-academic-green-dark">
                        {comp.weightagePercent}%
                      </td>
                      <td className="py-3 px-4 text-center font-mono text-[#454746]">
                        {comp.passingMarks}
                      </td>
                      <td className="py-3 px-4 text-center">
                        {comp.isMandatory ? (
                          <span className="text-[10px] font-bold text-emerald-800 bg-emerald-100 px-2 py-0.5 rounded-full">
                            YES
                          </span>
                        ) : (
                          <span className="text-[10px] font-semibold text-[#737775] bg-[#E5E5E2] px-2 py-0.5 rounded-full">
                            OPTIONAL
                          </span>
                        )}
                      </td>
                      <td className="py-3 px-4 text-right">
                        <div className="flex items-center justify-end gap-1.5">
                          <button
                            type="button"
                            onClick={() => openEditComponent(comp)}
                            className="p-1.5 rounded-lg text-[#737775] hover:text-[#1E1F20] hover:bg-[#E5E5E2] transition-colors cursor-pointer"
                            title="Edit Component Weightage"
                          >
                            <Edit2 className="w-3.5 h-3.5" />
                          </button>
                          <button
                            type="button"
                            onClick={() => handleDeleteComponent(comp.id, comp.displayName)}
                            className="p-1.5 rounded-lg text-[#737775] hover:text-jit-red hover:bg-jit-red/10 transition-colors cursor-pointer"
                            title="Delete Component"
                          >
                            <Trash2 className="w-3.5 h-3.5" />
                          </button>
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        </div>
      )}

      {/* Add / Edit Assessment Component Modal */}
      {isComponentModalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/60 backdrop-blur-xs">
          <div className="bg-white rounded-2xl max-w-lg w-full border border-[#E2E2DE] shadow-2xl overflow-hidden animate-in fade-in zoom-in-95 duration-150">
            <div className="p-5 border-b border-[#E2E2DE] flex items-center justify-between bg-[#F7F7F4]/80">
              <div className="flex items-center gap-3">
                <div className="p-2 rounded-xl bg-jit-red-light text-jit-red">
                  <Calculator className="w-5 h-5" />
                </div>
                <div>
                  <h2 className="text-base font-bold text-[#1E1F20] font-heading">
                    {editingComponent ? `Edit ${editingComponent.displayName}` : 'Add Assessment Component'}
                  </h2>
                  <p className="text-xs text-[#737775]">
                    Configure maximum raw score, normalized weightage, and passing rules
                  </p>
                </div>
              </div>
              <button
                type="button"
                onClick={() => setIsComponentModalOpen(false)}
                className="p-1.5 rounded-lg text-[#737775] hover:text-[#1E1F20] hover:bg-[#E5E5E2] transition-colors cursor-pointer"
              >
                <X className="w-5 h-5" />
              </button>
            </div>

            <form onSubmit={handleSubmitComponent} className="p-6 space-y-4">
              {compError && (
                <div className="p-3 rounded-xl bg-jit-red/10 border border-jit-red/20 text-jit-red text-xs flex items-center gap-2">
                  <AlertCircle className="w-4 h-4 shrink-0" />
                  <span>{compError}</span>
                </div>
              )}

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-bold text-[#454746] mb-1.5">
                    Component Code *
                  </label>
                  <input
                    type="text"
                    required
                    disabled={!!editingComponent}
                    value={compCode}
                    onChange={(e) => setCompCode(e.target.value.toUpperCase())}
                    placeholder="e.g. UNIT_TEST_3, ORAL_VIVA"
                    className="w-full text-xs font-mono font-bold bg-white text-[#1E1F20] px-3 py-2 rounded-xl border border-[#E2E2DE] focus:border-jit-red focus:outline-none uppercase disabled:bg-[#F7F7F4]"
                  />
                </div>

                <div>
                  <label className="block text-xs font-bold text-[#454746] mb-1.5">
                    Category
                  </label>
                  <select
                    value={compCategory}
                    onChange={(e) => setCompCategory(e.target.value)}
                    className="w-full text-xs bg-white text-[#1E1F20] px-3 py-2 rounded-xl border border-[#E2E2DE] focus:border-jit-red focus:outline-none"
                  >
                    <option value="THEORY_INTERNAL">THEORY_INTERNAL</option>
                    <option value="PRACTICAL_VIVA">PRACTICAL_VIVA</option>
                    <option value="TERM_WORK">TERM_WORK</option>
                    <option value="SUMMATIVE">SUMMATIVE / PRELIM</option>
                  </select>
                </div>
              </div>

              <div>
                <label className="block text-xs font-bold text-[#454746] mb-1.5">
                  Display Name *
                </label>
                <input
                  type="text"
                  required
                  value={compDisplayName}
                  onChange={(e) => setCompDisplayName(e.target.value)}
                  placeholder="e.g. Unit Test 3 / Practical Lab Examination"
                  className="w-full text-xs bg-white text-[#1E1F20] px-3 py-2 rounded-xl border border-[#E2E2DE] focus:border-jit-red focus:outline-none"
                />
              </div>

              <div className="grid grid-cols-3 gap-3">
                <div>
                  <label className="block text-xs font-bold text-[#454746] mb-1.5">
                    Max Raw Marks *
                  </label>
                  <input
                    type="number"
                    min="1"
                    max="200"
                    step="0.5"
                    required
                    value={compMaxMarks}
                    onChange={(e) => setCompMaxMarks(Number(e.target.value))}
                    className="w-full text-xs bg-white text-[#1E1F20] px-3 py-2 rounded-xl border border-[#E2E2DE] focus:border-jit-red focus:outline-none"
                  />
                </div>

                <div>
                  <label className="block text-xs font-bold text-[#454746] mb-1.5">
                    Weightage (%) *
                  </label>
                  <input
                    type="number"
                    min="1"
                    max="100"
                    step="0.5"
                    required
                    value={compWeightage}
                    onChange={(e) => setCompWeightage(Number(e.target.value))}
                    className="w-full text-xs bg-white text-[#1E1F20] px-3 py-2 rounded-xl border border-[#E2E2DE] focus:border-jit-red focus:outline-none"
                  />
                </div>

                <div>
                  <label className="block text-xs font-bold text-[#454746] mb-1.5">
                    Passing Marks *
                  </label>
                  <input
                    type="number"
                    min="0"
                    max="100"
                    step="0.5"
                    required
                    value={compPassingMarks}
                    onChange={(e) => setCompPassingMarks(Number(e.target.value))}
                    className="w-full text-xs bg-white text-[#1E1F20] px-3 py-2 rounded-xl border border-[#E2E2DE] focus:border-jit-red focus:outline-none"
                  />
                </div>
              </div>

              <div className="pt-2">
                <label className="flex items-center gap-2 cursor-pointer">
                  <input
                    type="checkbox"
                    checked={compIsMandatory}
                    onChange={(e) => setCompIsMandatory(e.target.checked)}
                    className="rounded border-[#E2E2DE] text-jit-red focus:ring-jit-red"
                  />
                  <span className="text-xs font-medium text-[#1E1F20]">
                    Mandatory Component (Failure results in course backlog)
                  </span>
                </label>
              </div>

              <div className="pt-4 border-t border-[#E2E2DE] flex items-center justify-end gap-2.5">
                <button
                  type="button"
                  onClick={() => setIsComponentModalOpen(false)}
                  className="px-4 py-2 rounded-xl text-xs font-semibold text-[#454746] hover:bg-[#E5E5E2] transition-colors cursor-pointer"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  disabled={isSubmittingComp}
                  className="bg-jit-red hover:bg-jit-red-hover text-white text-xs font-bold px-4 py-2 rounded-xl shadow-xs transition-colors flex items-center gap-1.5 cursor-pointer disabled:opacity-50"
                >
                  <Save className="w-3.5 h-3.5" />
                  <span>{isSubmittingComp ? 'Saving...' : editingComponent ? 'Update Component' : 'Add Component'}</span>
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
};
