import React, { useState, useEffect } from 'react';
import { 
   BookOpen, 
   Plus, 
   Search, 
   Edit2, 
   Trash2, 
   AlertCircle, 
   X, 
   Save,
   Award,
   RotateCcw
} from 'lucide-react';
import apiClient, { getApiErrorMessage } from '../../services/apiClient';
import { notify } from '../ui/notify';
import { useConfirm } from '../ui/ConfirmDialog';

export interface SubjectItem {
  id: number;
  code: string;
  name: string;
  department: string;
  semesterNumber: number;
  yearCode: string;
  credits: number;
  category?: string;
  status?: string;
  curriculumPattern?: string;
  isActive?: boolean;
  topics?: Array<{
    id: number;
    unitNumber: number;
    title: string;
    difficultyLevel: string;
  }>;
}

interface CurriculumManagementViewProps {
  departments: Array<{ id: string | number; name: string; code: string }>;
  searchQuery?: string;
}

export const CurriculumManagementView: React.FC<CurriculumManagementViewProps> = ({ departments, searchQuery = '' }) => {
  const confirm = useConfirm();
  const [subjects, setSubjects] = useState<SubjectItem[]>([]);
  // 0 = All Semesters (the default view)
  const [selectedSemester, setSelectedSemester] = useState<number>(0);
  const [selectedDepartment, setSelectedDepartment] = useState<string>('ALL');
  const [statusFilter, setStatusFilter] = useState<'ACTIVE' | 'ARCHIVED' | 'ALL'>('ACTIVE');
  const [searchTerm, setSearchTerm] = useState('');
  const activeSearch = searchQuery || searchTerm;
  const [isLoading, setIsLoading] = useState(false);

  // Modal States
  const [isAddModalOpen, setIsAddModalOpen] = useState(false);
  const [editingSubject, setEditingSubject] = useState<SubjectItem | null>(null);

  // Form State for Add / Edit
  const [formCode, setFormCode] = useState('');
  const [formName, setFormName] = useState('');
  const [formDepartment, setFormDepartment] = useState('');
  const [formSemester, setFormSemester] = useState<number>(3);
  const [formCredits, setFormCredits] = useState<number>(4);
  const [formCategory, setFormCategory] = useState('THEORY');
  const [formCurriculumPattern, setFormCurriculumPattern] = useState('Autonomous 2024');
  const [formTopics, setFormTopics] = useState<string[]>(['', '', '', '', '']);
  const [formError, setFormError] = useState('');
  const [isSubmitting, setIsSubmitting] = useState(false);

  const showToast = notify;

  const fetchSubjects = async () => {
    setIsLoading(true);
    try {
      const res = await apiClient.get<SubjectItem[]>('/subjects');
      setSubjects(res.data);
    } catch (e) {
      console.warn('Failed to load subjects:', e);
    } finally {
      setIsLoading(false);
    }
  };

  useEffect(() => {
    fetchSubjects();
  }, []);

  const openAddModal = () => {
    setEditingSubject(null);
    setFormCode('');
    setFormName('');
    const matchedDept = selectedDepartment !== 'ALL'
      ? departments.find(d => d.name.toLowerCase() === selectedDepartment.toLowerCase() || d.code.toLowerCase() === selectedDepartment.toLowerCase())?.name
      : null;
    setFormDepartment(matchedDept || departments[0]?.name || 'Computer Engineering');
    setFormSemester(selectedSemester !== 0 ? selectedSemester : 1);
    setFormCredits(4);
    setFormCategory('THEORY');
    setFormCurriculumPattern('Autonomous 2024');
    setFormTopics(['', '', '', '', '']);
    setFormError('');
    setIsAddModalOpen(true);
  };

  const openEditModal = (sub: SubjectItem) => {
    setEditingSubject(sub);
    setFormCode(sub.code);
    setFormName(sub.name);
    setFormDepartment(sub.department);
    setFormSemester(sub.semesterNumber || 3);
    setFormCredits(sub.credits || 4);
    setFormCategory(sub.category || 'THEORY');
    setFormCurriculumPattern(sub.curriculumPattern || 'Autonomous 2024');
    const existingTitles = sub.topics && sub.topics.length > 0
      ? sub.topics.map(t => t.title.replace(/^Unit\s+\d+[:.-]\s*/i, ''))
      : ['', '', '', '', ''];
    setFormTopics(existingTitles);
    setFormError('');
    setIsAddModalOpen(true);
  };

  const handleTopicChange = (index: number, val: string) => {
    const updated = [...formTopics];
    updated[index] = val;
    setFormTopics(updated);
  };

  const handleAddTopicRow = () => {
    if (formTopics.length >= 8) return;
    setFormTopics([...formTopics, '']);
  };

  const handleRemoveTopicRow = (index: number) => {
    if (formTopics.length <= 1) return;
    setFormTopics(formTopics.filter((_, i) => i !== index));
  };

  const handleSubmitSubject = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!formCode.trim() || !formName.trim() || !formDepartment.trim()) {
      setFormError('Course Code, Course Name, and Department are required.');
      return;
    }

    setIsSubmitting(true);
    setFormError('');

    try {
      const isEdit = !!editingSubject;

      const formattedTopics = formTopics
        .map((t) => {
          const trimmed = t.trim();
          if (!trimmed) return '';
          return trimmed.replace(/^Unit\s+\d+[:.-]\s*/i, '');
        })
        .filter(t => t.length > 0);

      const payload = {
        code: formCode.trim().toUpperCase(),
        name: formName.trim(),
        department: formDepartment.trim(),
        semesterNumber: Number(formSemester),
        credits: Number(formCredits),
        category: formCategory,
        curriculumPattern: formCurriculumPattern,
        topicTitles: formattedTopics
      };

      const res = isEdit 
        ? await apiClient.put<any>(`/subjects/${editingSubject.id}`, payload)
        : await apiClient.post<any>('/subjects', payload);

      const data = res.data;
      setIsSubmitting(false);

      if (data) {
        showToast(isEdit ? `Updated course ${data.code}` : `Created course ${data.code}`);
        setIsAddModalOpen(false);
        fetchSubjects();
      }
    } catch (err) {
      setIsSubmitting(false);
      setFormError(getApiErrorMessage(err, 'Failed to save subject.'));
    }
  };

  const handleArchiveSubject = async (id: number, code: string) => {
    const ok = await confirm({
      title: `Archive course ${code}?`,
      description: 'It is hidden from faculty and students until you restore it. Marks and history are kept.',
      confirmLabel: 'Archive course',
      tone: 'danger',
    });
    if (!ok) return;
    try {
      await apiClient.delete(`/subjects/${id}`);
      showToast(`Archived course ${code}`);
      fetchSubjects();
    } catch (err) {
      console.warn('Error archiving subject:', err);
    }
  };

  const handleRestoreSubject = async (id: number, code: string) => {
    const ok = await confirm({
      title: `Restore course ${code}?`,
      description: 'It becomes active and visible to faculty and students again.',
      confirmLabel: 'Restore course',
    });
    if (!ok) return;
    try {
      await apiClient.post(`/subjects/${id}/restore`);
      showToast(`Restored course ${code}`);
      fetchSubjects();
    } catch (err) {
      console.warn('Error restoring subject:', err);
      notify.error(getApiErrorMessage(err, `Failed to restore course ${code}.`));
    }
  };

  const isSubjectArchived = (s: SubjectItem) =>
    s.isActive === false || (s.status || '').toUpperCase() === 'ARCHIVED';

  const filteredSubjects = subjects.filter((s) => {
    const matchesSem = selectedSemester === 0 || s.semesterNumber === selectedSemester;
    const matchesDept = selectedDepartment === 'ALL'
      || (s.department || '').trim().toLowerCase() === selectedDepartment.trim().toLowerCase();
    const matchesSearch = s.code.toLowerCase().includes(activeSearch.toLowerCase()) || s.name.toLowerCase().includes(activeSearch.toLowerCase());
    const archived = isSubjectArchived(s);
    const matchesStatus =
      statusFilter === 'ALL' ? true : statusFilter === 'ARCHIVED' ? archived : !archived;
    return matchesSem && matchesDept && matchesSearch && matchesStatus;
  });

  return (
    <div className="space-y-4">
      {/* Toast Notification */}

      {/* Header & Controls */}
      <div className="bg-white rounded-2xl border border-[#E2E2DE] p-5 shadow-card space-y-4">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
          <div>
            <h2 className="text-base font-bold text-[#1E1F20] font-heading flex items-center gap-2">
              <BookOpen className="w-5 h-5 text-jit-red" />
              <span>Academic Curriculum & Syllabus Units Management</span>
            </h2>
            <p className="text-xs text-[#737775] mt-0.5">
              Autonomous curriculum specifications, credit schemes, and 5–6 dynamic units for Semesters 1 to 8
            </p>
          </div>

          <div className="flex items-center gap-2.5">
            <button
              type="button"
              onClick={openAddModal}
              className="bg-jit-red hover:bg-jit-red-hover text-white text-xs font-bold px-3.5 py-2 rounded-xl flex items-center gap-1.5 shadow-xs transition-colors cursor-pointer"
            >
              <Plus className="w-4 h-4" />
              <span>+ Add Course Subject</span>
            </button>
          </div>
        </div>

        {/* Semester Navigator (Sem 1 to Sem 8) */}
        <div className="flex items-center gap-1.5 overflow-x-auto pb-1 border-t border-[#E2E2DE] pt-3">
          <button
            type="button"
            onClick={() => setSelectedSemester(0)}
            className={`px-3 py-1.5 rounded-xl text-xs font-bold transition-all cursor-pointer whitespace-nowrap ${
              selectedSemester === 0
                ? 'bg-[#1E1F20] text-white shadow-xs'
                : 'bg-[#F7F7F4] text-[#454746] hover:bg-[#E5E5E2]'
            }`}
          >
            All Semesters
          </button>
          {[1, 2, 3, 4, 5, 6, 7, 8].map((sem) => {
            const yearTag = sem <= 2 ? 'FE' : sem <= 4 ? 'SE' : sem <= 6 ? 'TE' : 'BE';
            return (
              <button
                key={sem}
                type="button"
                onClick={() => setSelectedSemester(sem)}
                className={`px-3 py-1.5 rounded-xl text-xs font-semibold transition-all cursor-pointer whitespace-nowrap flex items-center gap-1.5 ${
                  selectedSemester === sem
                    ? 'bg-jit-red text-white font-bold shadow-xs'
                    : 'bg-[#F7F7F4] text-[#454746] hover:bg-[#E5E5E2]'
                }`}
              >
                <span>Sem {sem}</span>
                <span className={`text-[10px] px-1.5 py-0.2 rounded-md ${
                  selectedSemester === sem ? 'bg-white/20 text-white' : 'bg-[#E5E5E2] text-[#737775]'
                }`}>
                  {yearTag}
                </span>
              </button>
            );
          })}
        </div>

        {/* Filter Bar: Department & Search */}
        <div className="flex flex-col sm:flex-row items-center justify-between gap-3 pt-1">
          <div className="flex flex-wrap items-center gap-2 w-full sm:w-auto">
            <label className="text-xs font-bold text-[#454746]">Department:</label>
            <select
              value={selectedDepartment}
              onChange={(e) => setSelectedDepartment(e.target.value)}
              className="bg-[#F7F7F4] text-xs text-[#1E1F20] font-semibold px-3 py-1.5 rounded-xl border border-[#E2E2DE] focus:border-jit-red focus:outline-none cursor-pointer"
            >
              <option value="ALL">All Academic Departments</option>
              {departments.map((d) => (
                <option key={d.id} value={d.name}>{d.name} ({d.code})</option>
              ))}
            </select>

            <div className="inline-flex rounded-xl bg-[#F7F7F4] p-0.5 border border-[#E2E2DE]">
              {(['ACTIVE', 'ARCHIVED', 'ALL'] as const).map((st) => (
                <button
                  key={st}
                  type="button"
                  onClick={() => setStatusFilter(st)}
                  className={`px-2.5 py-1 rounded-lg text-[11px] font-semibold transition-all cursor-pointer ${
                    statusFilter === st
                      ? 'bg-jit-red text-white shadow-2xs'
                      : 'text-[#454746] hover:text-[#1E1F20]'
                  }`}
                >
                  {st === 'ACTIVE' ? 'Active' : st === 'ARCHIVED' ? 'Archived' : 'All'}
                </button>
              ))}
            </div>
          </div>

          <div className="relative w-full sm:w-64">
            <Search className="w-3.5 h-3.5 text-[#737775] absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none" />
            <input
              type="text"
              value={searchTerm}
              onChange={(e) => setSearchTerm(e.target.value)}
              placeholder="Search course code or title..."
              className="w-full bg-[#F7F7F4] text-xs text-[#1E1F20] pl-8 pr-3 py-1.5 rounded-xl border border-[#E2E2DE] focus:border-jit-red focus:outline-none"
            />
          </div>
        </div>
      </div>

      {/* Courses List Table */}
      <div className="bg-white rounded-2xl border border-[#E2E2DE] shadow-card overflow-hidden">
        <div className="overflow-x-auto">
          <table className="w-full text-left text-xs">
            <thead>
              <tr className="border-b border-[#E2E2DE] bg-[#F7F7F4]/80 text-[#737775] font-semibold text-[11px]">
                <th className="py-3 px-4">Course Code</th>
                <th className="py-3 px-4">Subject Title</th>
                <th className="py-3 px-4">Department & Level</th>
                <th className="py-3 px-4">Credits & Pattern</th>
                <th className="py-3 px-4">Syllabus Units</th>
                <th className="py-3 px-4">Category</th>
                <th className="py-3 px-4 text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[#E2E2DE]">
              {isLoading ? (
                <tr>
                  <td colSpan={7} className="py-12 text-center text-xs text-[#737775]">
                    <div className="w-5 h-5 border-2 border-jit-red border-t-transparent rounded-full animate-spin mx-auto mb-2" />
                    <span>Loading courses and syllabus specifications...</span>
                  </td>
                </tr>
              ) : filteredSubjects.length === 0 ? (
                <tr>
                  <td colSpan={7} className="py-10 text-center text-xs text-[#737775]">
                    No subjects found{selectedSemester !== 0 ? ` for Semester ${selectedSemester}` : ''}. Click "+ Add Course Subject" to create one.
                  </td>
                </tr>
              ) : (
                filteredSubjects.map((sub) => (
                  <tr key={sub.id} className="hover:bg-[#F7F7F4]/50 transition-colors">
                    <td className="py-3 px-4 font-mono font-bold text-jit-red">
                      {sub.code}
                    </td>
                    <td className="py-3 px-4 font-semibold text-[#1E1F20]">
                      <div className="flex items-center gap-2">
                        <span>{sub.name}</span>
                        {isSubjectArchived(sub) && (
                          <span className="px-1.5 py-0.5 rounded bg-zinc-200 text-zinc-700 font-mono text-[9px] font-bold">
                            ARCHIVED
                          </span>
                        )}
                      </div>
                      <div className="text-[10px] text-[#737775] font-normal">
                        Pattern: {sub.curriculumPattern || 'Autonomous 2024'}
                      </div>
                    </td>
                    <td className="py-3 px-4">
                      <div className="text-[#1E1F20] font-medium">{sub.department}</div>
                      <div className="text-[10px] text-[#737775]">
                        {sub.yearCode || 'Level'} &bull; Sem {sub.semesterNumber}
                      </div>
                    </td>
                    <td className="py-3 px-4">
                      <span className="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full bg-academic-green-light text-academic-green-dark font-semibold text-[11px]">
                        <Award className="w-3 h-3" />
                        {sub.credits} Credits
                      </span>
                    </td>
                    <td className="py-3 px-4">
                      <div className="flex items-center gap-1.5">
                        <span className="font-semibold text-[#1E1F20]">
                          {sub.topics ? sub.topics.length : 0} Units
                        </span>
                        {sub.topics && sub.topics.length > 0 && (
                          <div className="text-[10px] text-[#737775] truncate max-w-[180px]" title={sub.topics.map(t => `Unit ${t.unitNumber}: ${t.title}`).join('\n')}>
                            ({sub.topics[0]?.title.substring(0, 20)}...)
                          </div>
                        )}
                      </div>
                    </td>
                    <td className="py-3 px-4">
                      <span className="px-2 py-0.5 rounded-md bg-[#E5E5E2] font-mono text-[10px] font-bold text-[#454746]">
                        {sub.category || 'THEORY'}
                      </span>
                    </td>
                    <td className="py-3 px-4 text-right">
                      <div className="flex items-center justify-end gap-1.5">
                        <button
                          type="button"
                          onClick={() => openEditModal(sub)}
                          className="p-1.5 rounded-lg text-[#737775] hover:text-[#1E1F20] hover:bg-[#E5E5E2] transition-colors cursor-pointer"
                          title="Edit Course & Syllabus"
                        >
                          <Edit2 className="w-3.5 h-3.5" />
                        </button>
                        {!isSubjectArchived(sub) && (
                          <button
                            type="button"
                            onClick={() => handleArchiveSubject(sub.id, sub.code)}
                            className="p-1.5 rounded-lg text-[#737775] hover:text-jit-red hover:bg-jit-red/10 transition-colors cursor-pointer"
                            title="Archive Course"
                          >
                            <Trash2 className="w-3.5 h-3.5" />
                          </button>
                        )}
                        {isSubjectArchived(sub) && (
                          <button
                            type="button"
                            onClick={() => handleRestoreSubject(sub.id, sub.code)}
                            className="inline-flex items-center gap-1 px-2 py-1 rounded-lg text-[11px] font-semibold text-academic-green-dark hover:bg-academic-green-light transition-colors cursor-pointer"
                            title="Restore Course"
                          >
                            <RotateCcw className="w-3.5 h-3.5" />
                            <span>Restore</span>
                          </button>
                        )}
                      </div>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </div>

      {/* Add / Edit Course Modal */}
      {isAddModalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/60 backdrop-blur-xs overflow-y-auto nslb-overlay animate-in fade-in duration-200">
          <div className="bg-white rounded-2xl max-w-2xl w-full border border-[#E2E2DE] shadow-2xl overflow-hidden my-8 flex flex-col max-h-[92vh]">
            <div className="p-5 border-b border-[#E2E2DE] flex items-center justify-between bg-[#F7F7F4]/80">
              <div className="flex items-center gap-3">
                <div className="p-2 rounded-xl bg-jit-red-light text-jit-red">
                  <BookOpen className="w-5 h-5" />
                </div>
                <div>
                  <h2 className="text-base font-bold text-[#1E1F20] font-heading">
                    {editingSubject ? `Edit Course ${editingSubject.code}` : 'Add New Course Subject'}
                  </h2>
                  <p className="text-xs text-[#737775]">
                    Configure course metadata and dynamic unit-wise syllabus specifications
                  </p>
                </div>
              </div>
              <button
            aria-label="Close"
                type="button"
                onClick={() => setIsAddModalOpen(false)}
                className="p-1.5 rounded-lg text-[#737775] hover:text-[#1E1F20] hover:bg-[#E5E5E2] transition-colors cursor-pointer"
              >
                <X className="w-5 h-5" />
              </button>
            </div>

            <form onSubmit={handleSubmitSubject} className="p-6 overflow-y-auto space-y-4 flex-1">
              {formError && (
                <div className="p-3 rounded-xl bg-jit-red/10 border border-jit-red/20 text-jit-red text-xs flex items-center gap-2">
                  <AlertCircle className="w-4 h-4 shrink-0" />
                  <span>{formError}</span>
                </div>
              )}

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                <div>
                  <label className="block text-xs font-bold text-[#454746] mb-1.5">
                    Course Code *
                  </label>
                  <input
                    type="text"
                    required
                    value={formCode}
                    onChange={(e) => setFormCode(e.target.value.toUpperCase())}
                    placeholder="e.g. CS505, IT502"
                    className="w-full text-xs font-mono font-bold bg-white text-[#1E1F20] px-3 py-2 rounded-xl border border-[#E2E2DE] focus:border-jit-red focus:outline-none uppercase"
                  />
                </div>

                <div>
                  <label className="block text-xs font-bold text-[#454746] mb-1.5">
                    Course Title *
                  </label>
                  <input
                    type="text"
                    required
                    value={formName}
                    onChange={(e) => setFormName(e.target.value)}
                    placeholder="e.g. Cloud Computing & DevOps"
                    className="w-full text-xs bg-white text-[#1E1F20] px-3 py-2 rounded-xl border border-[#E2E2DE] focus:border-jit-red focus:outline-none"
                  />
                </div>
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
                <div>
                  <label className="block text-xs font-bold text-[#454746] mb-1.5">
                    Department *
                  </label>
                  <select
                    value={formDepartment}
                    onChange={(e) => setFormDepartment(e.target.value)}
                    className="w-full text-xs bg-white text-[#1E1F20] px-3 py-2 rounded-xl border border-[#E2E2DE] focus:border-jit-red focus:outline-none"
                  >
                    {departments.map((d) => (
                      <option key={d.id} value={d.name}>{d.name}</option>
                    ))}
                  </select>
                </div>

                <div>
                  <label className="block text-xs font-bold text-[#454746] mb-1.5">
                    Semester (1 to 8) *
                  </label>
                  <select
                    value={formSemester}
                    onChange={(e) => setFormSemester(Number(e.target.value))}
                    className="w-full text-xs bg-white text-[#1E1F20] px-3 py-2 rounded-xl border border-[#E2E2DE] focus:border-jit-red focus:outline-none"
                  >
                    {[1, 2, 3, 4, 5, 6, 7, 8].map((s) => (
                      <option key={s} value={s}>Semester {s}</option>
                    ))}
                  </select>
                </div>

                <div>
                  <label className="block text-xs font-bold text-[#454746] mb-1.5">
                    Credits
                  </label>
                  <input
                    type="number"
                    min="1"
                    max="10"
                    value={formCredits}
                    onChange={(e) => setFormCredits(Number(e.target.value))}
                    className="w-full text-xs bg-white text-[#1E1F20] px-3 py-2 rounded-xl border border-[#E2E2DE] focus:border-jit-red focus:outline-none"
                  />
                </div>
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-bold text-[#454746] mb-1.5">
                    Category
                  </label>
                  <select
                    value={formCategory}
                    onChange={(e) => setFormCategory(e.target.value)}
                    className="w-full text-xs bg-white text-[#1E1F20] px-3 py-2 rounded-xl border border-[#E2E2DE] focus:border-jit-red focus:outline-none"
                  >
                    <option value="THEORY">THEORY</option>
                    <option value="PRACTICAL">PRACTICAL</option>
                    <option value="INTEGRATED">INTEGRATED (Theory + Lab)</option>
                    <option value="PROJECT">PROJECT / SEMINAR</option>
                  </select>
                </div>

                <div>
                  <label className="block text-xs font-bold text-[#454746] mb-1.5">
                    Curriculum Pattern
                  </label>
                  <input
                    type="text"
                    value={formCurriculumPattern}
                    onChange={(e) => setFormCurriculumPattern(e.target.value)}
                    placeholder="e.g. Autonomous 2024"
                    className="w-full text-xs bg-white text-[#1E1F20] px-3 py-2 rounded-xl border border-[#E2E2DE] focus:border-jit-red focus:outline-none"
                  />
                </div>
              </div>

              {/* Dynamic Syllabus Units */}
              <div className="space-y-2 pt-2 border-t border-[#E2E2DE]">
                <div className="flex items-center justify-between">
                  <div>
                    <label className="block text-xs font-bold text-[#1E1F20] uppercase tracking-wider">
                      Dynamic Syllabus Units ({formTopics.length})
                    </label>
                    <p className="text-[11px] text-[#737775]">
                      Specify 5–6 core units with titles for diagnostic remediation mapping
                    </p>
                  </div>
                  <button
                    type="button"
                    onClick={handleAddTopicRow}
                    className="text-xs font-bold text-jit-red hover:underline flex items-center gap-1 cursor-pointer"
                  >
                    <Plus className="w-3.5 h-3.5" />
                    <span>Add Unit</span>
                  </button>
                </div>

                <div className="space-y-2 max-h-48 overflow-y-auto pr-1">
                  {formTopics.map((topicTitle, idx) => (
                    <div key={idx} className="flex items-center gap-2">
                      <span className="text-[11px] font-mono font-bold text-[#737775] w-14 shrink-0">
                        Unit {idx + 1}:
                      </span>
                      <input
                        type="text"
                        value={topicTitle}
                        onChange={(e) => handleTopicChange(idx, e.target.value)}
                        placeholder={`Enter Unit ${idx + 1} topic title (e.g. Core Principles & Architecture)`}
                        className="flex-1 text-xs bg-white text-[#1E1F20] px-3 py-1.5 rounded-lg border border-[#E2E2DE] focus:border-jit-red focus:outline-none"
                      />
                      {formTopics.length > 1 && (
                        <button
                          type="button"
                          onClick={() => handleRemoveTopicRow(idx)}
                          className="p-1 rounded-md text-[#737775] hover:text-jit-red transition-colors cursor-pointer"
                          title="Remove Unit"
                        >
                          <X className="w-3.5 h-3.5" />
                        </button>
                      )}
                    </div>
                  ))}
                </div>
              </div>

              <div className="pt-4 border-t border-[#E2E2DE] flex items-center justify-end gap-2.5">
                <button
                  type="button"
                  onClick={() => setIsAddModalOpen(false)}
                  className="px-4 py-2 rounded-xl text-xs font-semibold text-[#454746] hover:bg-[#E5E5E2] transition-colors cursor-pointer"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  disabled={isSubmitting}
                  className="bg-jit-red hover:bg-jit-red-hover text-white text-xs font-bold px-5 py-2 rounded-xl shadow-xs transition-colors flex items-center gap-1.5 cursor-pointer disabled:opacity-50"
                >
                  <Save className="w-3.5 h-3.5" />
                  <span>{isSubmitting ? 'Saving...' : editingSubject ? 'Update Course' : 'Create Course'}</span>
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
};
