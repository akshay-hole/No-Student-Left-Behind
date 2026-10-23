import React, { useState, useEffect } from 'react';
import { 
  AlertCircle, 
  CheckCircle2, 
  PenTool, 
  Sparkles, 
  X, 
  Zap,
  Pencil,
  RotateCcw,
  Edit3
} from 'lucide-react';
import type { AssignedSubjectItem } from './TeachingAssignmentsCard';

interface RecordExamMarksModalProps {
  isOpen: boolean;
  onClose: () => void;
  assignments: AssignedSubjectItem[];
  initialSubjectId?: number | null;
  onMarksSubmitted: (resultSummary: string) => void;
}

interface StudentScoreRow {
  studentProfileId: number;
  rollNumber: string;
  name: string;
  cgpa: number;
  obtainedMarks: number | '';
  remarks: string;
  isPreviouslyRecorded?: boolean;
  originalMarks?: number | null;
  isEditing?: boolean;
}

interface DynamicAssessmentComponent {
  id: number;
  componentCode: string;
  displayName: string;
  category: string;
  maxRawMarks: number;
  weightagePercent: number;
  passingMarks: number;
  isMandatory: boolean;
}

export const RecordExamMarksModal: React.FC<RecordExamMarksModalProps> = ({
  isOpen,
  onClose,
  assignments,
  initialSubjectId,
  onMarksSubmitted
}) => {
  const [selectedSubjectId, setSelectedSubjectId] = useState<number>(() => {
    return initialSubjectId || (assignments[0]?.subjectId ?? 1);
  });
  const [examType, setExamType] = useState('UNIT_TEST_1');
  const [maxMarks, setMaxMarks] = useState<number>(25);
  const [selectedTopicId, setSelectedTopicId] = useState<number | null>(null);
  const [students, setStudents] = useState<StudentScoreRow[]>([]);
  const [isLoadingStudents, setIsLoadingStudents] = useState(false);
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [errorMessage, setErrorMessage] = useState('');
  const [successInfo, setSuccessInfo] = useState<string | null>(null);

  // Dynamic published scheme state
  const [components, setComponents] = useState<DynamicAssessmentComponent[]>([]);
  const [hasPublishedScheme, setHasPublishedScheme] = useState<boolean>(true);
  const [remediationThreshold, setRemediationThreshold] = useState<number>(50);
  const [isLoadingScheme, setIsLoadingScheme] = useState<boolean>(false);

  // Sync initialSubjectId when changed
  useEffect(() => {
    if (initialSubjectId && assignments.some(a => a.subjectId === initialSubjectId)) {
      setSelectedSubjectId(initialSubjectId);
    }
  }, [initialSubjectId, assignments]);

  const currentSubject = assignments.find(a => a.subjectId === selectedSubjectId) || assignments[0];

  // Fetch published assessment scheme for current subject
  useEffect(() => {
    if (!isOpen || !selectedSubjectId) return;

    const fetchPublishedScheme = async () => {
      setIsLoadingScheme(true);
      try {
        const token = localStorage.getItem('nslb_token') || localStorage.getItem('token');
        const res = await fetch(`/api/v1/assessments/schemes/published?subjectId=${selectedSubjectId}`, {
          headers: token ? { Authorization: `Bearer ${token}` } : {}
        });

        if (res.ok) {
          const schemeData = await res.json();
          if (schemeData && schemeData.components && schemeData.components.length > 0) {
            setComponents(schemeData.components);
            setHasPublishedScheme(true);
            setRemediationThreshold(Number(schemeData.remediationThresholdPercentage || 50));
            // Default select the first component
            const first = schemeData.components[0];
            setExamType(first.componentCode);
            setMaxMarks(Number(first.maxRawMarks));
          } else {
            setComponents([]);
            setHasPublishedScheme(false);
          }
        } else {
          setComponents([]);
          setHasPublishedScheme(false);
        }
      } catch (err) {
        console.warn('Could not fetch published scheme:', err);
        setHasPublishedScheme(false);
      } finally {
        setIsLoadingScheme(false);
      }
    };

    fetchPublishedScheme();
  }, [isOpen, selectedSubjectId]);

  // Auto-select first topic when subject changes
  useEffect(() => {
    if (currentSubject && currentSubject.topics && currentSubject.topics.length > 0) {
      setSelectedTopicId(currentSubject.topics[0].id);
    } else {
      setSelectedTopicId(null);
    }
  }, [selectedSubjectId, currentSubject]);

  // Fetch cohort students & existing marks for this subject, exam type, and topic
  useEffect(() => {
    if (!isOpen || !selectedSubjectId) return;

    let isMounted = true;

    const fetchCohortAndMarks = async () => {
      setIsLoadingStudents(true);
      setErrorMessage('');
      try {
        const token = localStorage.getItem('nslb_token') || localStorage.getItem('token');
        const headers: Record<string, string> = token ? { Authorization: `Bearer ${token}` } : {};

        // 1. Fetch cohort students
        const cohortRes = await fetch(`/api/v1/faculty/students-by-subject/${selectedSubjectId}`, { headers });
        if (!cohortRes.ok) {
          if (isMounted) setErrorMessage('Could not load enrolled students for this course.');
          return;
        }
        const cohortData: any[] = await cohortRes.json();

        // 2. Fetch existing marks for this subject & examType
        const marksMap = new Map<number, { obtainedMarks: number; remarks?: string; maxMarks?: number }>();
        try {
          const marksUrl = `/api/v1/faculty/marks?subjectId=${selectedSubjectId}&examType=${examType}${selectedTopicId ? `&topicId=${selectedTopicId}` : ''}`;
          const marksRes = await fetch(marksUrl, { headers });
          if (marksRes.ok) {
            const marksData: any[] = await marksRes.json();
            marksData.forEach((m) => {
              if (m.studentProfileId != null && m.obtainedMarks != null) {
                marksMap.set(Number(m.studentProfileId), {
                  obtainedMarks: Number(m.obtainedMarks),
                  remarks: m.remarks,
                  maxMarks: m.maxMarks != null ? Number(m.maxMarks) : undefined
                });
              }
            });

            if (marksData.length > 0 && marksData[0].maxMarks) {
              setMaxMarks(Number(marksData[0].maxMarks));
            }
          }
        } catch (e) {
          console.warn('Could not check existing marks:', e);
        }

        // 3. Map students with previous marks and editable states
        if (isMounted) {
          const rows: StudentScoreRow[] = cohortData.map((st) => {
            const profileId = Number(st.id);
            const existing = marksMap.get(profileId);
            if (existing) {
              return {
                studentProfileId: profileId,
                rollNumber: st.rollNumber,
                name: st.name,
                cgpa: st.currentCgpa || 7.5,
                obtainedMarks: existing.obtainedMarks,
                remarks: existing.remarks || '',
                isPreviouslyRecorded: true,
                originalMarks: existing.obtainedMarks,
                isEditing: false
              };
            } else {
              return {
                studentProfileId: profileId,
                rollNumber: st.rollNumber,
                name: st.name,
                cgpa: st.currentCgpa || 7.5,
                obtainedMarks: '',
                remarks: '',
                isPreviouslyRecorded: false,
                originalMarks: null,
                isEditing: true
              };
            }
          });
          setStudents(rows);
        }
      } catch (err) {
        if (isMounted) setErrorMessage('Failed to connect to university server.');
      } finally {
        if (isMounted) setIsLoadingStudents(false);
      }
    };

    fetchCohortAndMarks();

    return () => {
      isMounted = false;
    };
  }, [isOpen, selectedSubjectId, examType, selectedTopicId]);

  if (!isOpen) return null;

  const handleScoreChange = (index: number, val: string) => {
    const updated = [...students];
    if (val === '') {
      updated[index].obtainedMarks = '';
    } else {
      const num = parseFloat(val);
      if (!isNaN(num)) {
        updated[index].obtainedMarks = Math.min(Math.max(0, num), maxMarks);
      }
    }
    setStudents(updated);
  };

  const handleRemarksChange = (index: number, val: string) => {
    const updated = [...students];
    updated[index].remarks = val;
    setStudents(updated);
  };

  const toggleEdit = (index: number) => {
    const updated = [...students];
    updated[index].isEditing = !updated[index].isEditing;
    setStudents(updated);
  };

  const handleEditAll = () => {
    const updated = students.map(s => ({
      ...s,
      isEditing: true
    }));
    setStudents(updated);
  };

  const revertStudent = (index: number) => {
    const updated = [...students];
    if (updated[index].originalMarks !== null && updated[index].originalMarks !== undefined) {
      updated[index].obtainedMarks = updated[index].originalMarks as number;
    }
    updated[index].isEditing = false;
    setStudents(updated);
  };

  const handleSimulateClass = () => {
    const updated = students.map((s, idx) => {
      // Intentionally give student 0 or index 0 a low mark (< 50%) to demonstrate weak area detection
      const score = idx === 0 
        ? Math.round(maxMarks * 0.32 * 10) / 10 // 32% = weak
        : Math.round((maxMarks * (0.65 + (idx % 4) * 0.08)) * 10) / 10;
      
      const remark = idx === 0 ? 'Struggled with unit calculations' : 'Solid conceptual clarity';
      return {
        ...s,
        obtainedMarks: Math.min(score, maxMarks),
        remarks: remark,
        isEditing: true
      };
    });
    setStudents(updated);
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedTopicId) {
      setErrorMessage('Please select a syllabus topic/unit.');
      return;
    }

    const filledEntries = students.filter(s => s.obtainedMarks !== '');
    if (filledEntries.length === 0) {
      setErrorMessage('Please enter marks for at least one student.');
      return;
    }

    setIsSubmitting(true);
    setErrorMessage('');
    setSuccessInfo(null);

    try {
      const token = localStorage.getItem('nslb_token') || localStorage.getItem('token');
      const payload = {
        subjectId: selectedSubjectId,
        topicId: selectedTopicId,
        examType: examType,
        maxMarks: maxMarks,
        academicYear: currentSubject?.academicYear || 'AY 2025-2026',
        entries: filledEntries.map(s => ({
          studentProfileId: s.studentProfileId,
          studentRollNumber: s.rollNumber,
          studentName: s.name,
          obtainedMarks: Number(s.obtainedMarks),
          remarks: s.remarks || undefined
        }))
      };

      const res = await fetch('/api/v1/faculty/marks', {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          ...(token ? { Authorization: `Bearer ${token}` } : {})
        },
        body: JSON.stringify(payload)
      });

      const data = await res.json();
      setIsSubmitting(false);

      if (res.ok && data.success) {
        setSuccessInfo(data.message || 'Marks saved and synced to database.');
        setTimeout(() => {
          onMarksSubmitted(data.message || 'Marks saved');
          onClose();
        }, 1200);
      } else {
        setErrorMessage(data.message || 'Failed to record marks.');
      }
    } catch (err) {
      setIsSubmitting(false);
      setErrorMessage('Network error occurred while submitting marks.');
    }
  };

  const previouslyRecordedCount = students.filter(s => s.isPreviouslyRecorded).length;

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/60 backdrop-blur-xs overflow-y-auto">
      <div className="bg-white rounded-2xl max-w-4xl w-full border border-[#E2E2DE] shadow-2xl overflow-hidden my-8 flex flex-col max-h-[92vh]">
        {/* Modal Header */}
        <div className="p-5 border-b border-[#E2E2DE] flex items-center justify-between bg-[#F7F7F4]/80">
          <div className="flex items-center gap-3">
            <div className="p-2.5 rounded-xl bg-jit-red text-white shadow-sm">
              <PenTool className="w-5 h-5" />
            </div>
            <div>
              <h2 className="text-base font-bold text-[#1E1F20] font-heading">
                Record & Edit Continuous Internal Evaluation (CIE) Marks
              </h2>
              <p className="text-xs text-[#737775]">
                Input or modify exam marks. Already entered scores are pre-loaded with in-place edit capability.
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

        {/* Form Body */}
        <form onSubmit={handleSubmit} className="p-6 overflow-y-auto space-y-5 flex-1">
          {errorMessage && (
            <div className="p-3.5 rounded-xl bg-jit-red/10 border border-jit-red/20 text-jit-red text-xs flex items-center gap-2">
              <AlertCircle className="w-4 h-4 shrink-0" />
              <span>{errorMessage}</span>
            </div>
          )}

          {successInfo && (
            <div className="p-3.5 rounded-xl bg-academic-green-light border border-academic-green/30 text-academic-green-dark text-xs flex items-center gap-2">
              <CheckCircle2 className="w-4 h-4 shrink-0 text-academic-green-dark" />
              <span className="font-semibold">{successInfo}</span>
            </div>
          )}

          {/* Top Controls: Subject, Exam, Topic, Max Marks */}
          <div className="grid grid-cols-1 md:grid-cols-4 gap-4 p-4 rounded-xl bg-[#F7F7F4] border border-[#E2E2DE]">
            {/* Subject Dropdown */}
            <div className="space-y-1.5">
              <label className="block text-[11px] font-bold text-[#454746] uppercase tracking-wider">
                1. Select Course / Allocation
              </label>
              <select
                value={selectedSubjectId}
                onChange={(e) => setSelectedSubjectId(Number(e.target.value))}
                className="w-full bg-white text-xs font-semibold rounded-lg px-3 py-2 border border-[#E2E2DE] focus:border-jit-red focus:outline-none"
              >
                {assignments.map((a) => (
                  <option key={a.subjectId} value={a.subjectId}>
                    [{a.yearCode} Sem {a.semesterNumber}] {a.subjectCode}: {a.subjectName}
                  </option>
                ))}
              </select>
            </div>

            {/* Assessment Component */}
            <div className="space-y-1.5">
              <label className="block text-[11px] font-bold text-[#454746] uppercase tracking-wider">
                {isLoadingScheme ? 'Loading Components...' : '2. Evaluation Component'}
              </label>
              <select
                value={examType}
                disabled={!hasPublishedScheme || components.length === 0}
                onChange={(e) => {
                  const newType = e.target.value;
                  setExamType(newType);
                  const found = components.find(t => t.componentCode === newType);
                  if (found) setMaxMarks(Number(found.maxRawMarks));
                }}
                className="w-full bg-white text-xs font-semibold rounded-lg px-3 py-2 border border-[#E2E2DE] focus:border-jit-red focus:outline-none disabled:bg-[#F7F7F4]"
              >
                {components.length === 0 ? (
                  <option value="">No components published</option>
                ) : (
                  components.map((t) => (
                    <option key={t.id} value={t.componentCode}>
                      {t.displayName} (Max {t.maxRawMarks} &bull; {t.weightagePercent}%)
                    </option>
                  ))
                )}
              </select>
            </div>

            {/* Syllabus Topic / Unit */}
            <div className="space-y-1.5">
              <label className="block text-[11px] font-bold text-[#454746] uppercase tracking-wider">
                3. Syllabus Topic / Unit
              </label>
              <select
                value={selectedTopicId || ''}
                onChange={(e) => setSelectedTopicId(Number(e.target.value))}
                className="w-full bg-white text-xs font-semibold rounded-lg px-3 py-2 border border-[#E2E2DE] focus:border-jit-red focus:outline-none"
              >
                {currentSubject?.topics && currentSubject.topics.length > 0 ? (
                  currentSubject.topics.map((t) => (
                    <option key={t.id} value={t.id}>
                      Unit {t.unitNumber}: {t.title}
                    </option>
                  ))
                ) : (
                  <option value="">Default Unit</option>
                )}
              </select>
            </div>

            {/* Max Marks */}
            <div className="space-y-1.5">
              <label className="block text-[11px] font-bold text-[#454746] uppercase tracking-wider">
                4. Max Marks
              </label>
              <input
                type="number"
                min="10"
                max="100"
                value={maxMarks}
                onChange={(e) => setMaxMarks(Math.max(1, parseFloat(e.target.value) || 30))}
                className="w-full bg-white text-xs font-semibold rounded-lg px-3 py-2 border border-[#E2E2DE] focus:border-jit-red focus:outline-none"
              />
            </div>
          </div>

          {/* Warning Banner if No Published Scheme */}
          {!hasPublishedScheme && (
            <div className="p-4 rounded-xl bg-red-50 border border-red-200 text-red-900 text-xs flex items-center gap-3">
              <AlertCircle className="w-5 h-5 text-jit-red shrink-0" />
              <div>
                <strong className="font-bold">No Authorized Assessment Scheme:</strong> This course does not have a published evaluation scheme. Marks cannot be entered with an unverified exam pattern. Please request the Academic Administrator or Department Admin to publish the scheme.
              </div>
            </div>
          )}

          {/* Previous Marks Notification Banner */}
          {previouslyRecordedCount > 0 && (
            <div className="p-3.5 rounded-xl bg-emerald-50 border border-emerald-200 flex flex-wrap items-center justify-between gap-3 animate-in fade-in">
              <div className="flex items-center gap-2 text-xs text-emerald-900">
                <CheckCircle2 className="w-4 h-4 text-emerald-600 shrink-0" />
                <span>
                  <strong>{previouslyRecordedCount} of {students.length} students</strong> already have marks recorded for{' '}
                  <strong>{components.find(t => t.componentCode === examType)?.displayName || examType}</strong>. You can view or click <strong>Edit</strong> to modify any score.
                </span>
              </div>
              <button
                type="button"
                onClick={handleEditAll}
                className="text-xs font-bold text-emerald-800 hover:text-emerald-950 bg-white hover:bg-emerald-100 border border-emerald-300 px-3 py-1 rounded-lg flex items-center gap-1.5 transition-colors cursor-pointer shadow-2xs"
              >
                <Edit3 className="w-3.5 h-3.5" />
                <span>Edit All Recorded Marks</span>
              </button>
            </div>
          )}

          {/* Student Scores Table */}
          <div className="space-y-2">
            <div className="flex items-center justify-between">
              <div>
                <h4 className="text-xs font-bold text-[#1E1F20] uppercase tracking-wider">
                  Enrolled Students ({students.length} Candidates in {currentSubject?.yearCode || 'Cohort'} Sem {currentSubject?.semesterNumber || 3})
                </h4>
                <p className="text-[11px] text-[#737775]">
                  Scores below {remediationThreshold}% automatically trigger the <strong>Weak Topic Diagnostic Engine</strong>.
                </p>
              </div>

              <button
                type="button"
                onClick={handleSimulateClass}
                className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg bg-jit-red/10 text-jit-red hover:bg-jit-red hover:text-white transition-all text-xs font-semibold cursor-pointer"
              >
                <Sparkles className="w-3.5 h-3.5" />
                <span>Simulate Demo Marks</span>
              </button>
            </div>

            {isLoadingStudents ? (
              <div className="py-12 text-center text-xs text-[#737775]">
                <div className="w-5 h-5 border-2 border-jit-red border-t-transparent rounded-full animate-spin mx-auto mb-2" />
                <span>Loading cohort and existing marks from database...</span>
              </div>
            ) : students.length === 0 ? (
              <div className="py-8 text-center text-xs text-[#737775] bg-[#F7F7F4] rounded-xl border border-dashed border-[#E2E2DE]">
                No students enrolled in this semester yet.
              </div>
            ) : (
              <div className="border border-[#E2E2DE] rounded-xl overflow-hidden shadow-2xs">
                <table className="w-full text-left border-collapse text-xs">
                  <thead>
                    <tr className="bg-[#F7F7F4] border-b border-[#E2E2DE] text-[#454746] font-bold">
                      <th className="py-2.5 px-3 w-10 text-center">#</th>
                      <th className="py-2.5 px-3">Roll No</th>
                      <th className="py-2.5 px-3">Student Name</th>
                      <th className="py-2.5 px-3 w-44">Marks (/{maxMarks})</th>
                      <th className="py-2.5 px-3 w-32 text-center">Status / Mastery</th>
                      <th className="py-2.5 px-3">Faculty Observation / Remarks</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-[#E2E2DE]">
                    {students.map((student, idx) => {
                      const scoreNum = student.obtainedMarks !== '' ? Number(student.obtainedMarks) : null;
                      const pct = scoreNum !== null ? Math.round((scoreNum / maxMarks) * 100) : null;
                      const isWeak = pct !== null && pct < remediationThreshold;
                      const isBorderline = pct !== null && pct >= remediationThreshold && pct < (remediationThreshold + 10);
                      const isModified = student.isPreviouslyRecorded && student.originalMarks !== null && student.obtainedMarks !== student.originalMarks;

                      return (
                        <tr key={student.studentProfileId} className={`hover:bg-[#F7F7F4]/50 transition-colors ${isModified ? 'bg-amber-50/30' : ''}`}>
                          <td className="py-2 px-3 text-center text-[#737775]">{idx + 1}</td>
                          <td className="py-2 px-3 font-mono font-semibold text-[#1E1F20]">{student.rollNumber}</td>
                          <td className="py-2 px-3 font-semibold text-[#1E1F20]">{student.name}</td>
                          <td className="py-2 px-3">
                            {student.isPreviouslyRecorded && !student.isEditing ? (
                              <div className="flex items-center justify-between gap-1.5 bg-emerald-50/80 border border-emerald-200/90 rounded-lg px-2.5 py-1.5 shadow-2xs">
                                <div className="flex items-center gap-1.5">
                                  <span className="font-mono font-bold text-xs text-emerald-950">
                                    {student.obtainedMarks}
                                  </span>
                                  <span className="text-[10px] font-medium text-emerald-700">/ {maxMarks}</span>
                                </div>
                                <button
                                  type="button"
                                  onClick={() => toggleEdit(idx)}
                                  className="text-[11px] font-bold text-emerald-800 hover:text-emerald-950 bg-emerald-100 hover:bg-emerald-200 px-2 py-0.5 rounded-md flex items-center gap-1 transition-colors cursor-pointer"
                                  title="Click to edit already recorded marks"
                                >
                                  <Pencil className="w-2.5 h-2.5" />
                                  <span>Edit</span>
                                </button>
                              </div>
                            ) : (
                              <div className="space-y-1">
                                <div className="relative flex items-center">
                                  <input
                                    type="number"
                                    min="0"
                                    max={maxMarks}
                                    step="0.5"
                                    value={student.obtainedMarks}
                                    onChange={(e) => handleScoreChange(idx, e.target.value)}
                                    placeholder={`0 - ${maxMarks}`}
                                    className={`w-full text-xs font-bold rounded-md px-2.5 py-1.5 border focus:outline-none transition-colors ${
                                      isWeak
                                        ? 'border-jit-red bg-jit-red/5 text-jit-red'
                                        : isModified
                                        ? 'border-amber-400 bg-amber-50/50 text-[#1E1F20]'
                                        : 'border-[#E2E2DE] bg-white text-[#1E1F20] focus:border-jit-red'
                                    }`}
                                  />
                                  {student.isPreviouslyRecorded && (
                                    <button
                                      type="button"
                                      onClick={() => toggleEdit(idx)}
                                      className="ml-1.5 text-[10px] font-semibold text-[#737775] hover:text-[#1E1F20] px-1.5 py-1 bg-[#F0F0EC] hover:bg-[#E2E2DE] rounded cursor-pointer whitespace-nowrap"
                                      title="Lock back to view mode"
                                    >
                                      Done
                                    </button>
                                  )}
                                </div>
                                {isModified && (
                                  <div className="flex items-center justify-between text-[10px] text-amber-700 font-medium">
                                    <span>Was {student.originalMarks}</span>
                                    <button
                                      type="button"
                                      onClick={() => revertStudent(idx)}
                                      className="hover:underline flex items-center gap-0.5 cursor-pointer text-[#737775] hover:text-jit-red"
                                    >
                                      <RotateCcw className="w-2.5 h-2.5" /> Revert
                                    </button>
                                  </div>
                                )}
                              </div>
                            )}
                          </td>
                          <td className="py-2 px-3 text-center">
                            {student.isPreviouslyRecorded && !student.isEditing ? (
                              <div className="flex flex-col items-center gap-0.5">
                                <span className={`text-[10px] font-bold px-2 py-0.5 rounded-full inline-flex items-center gap-1 ${
                                  isWeak
                                    ? 'bg-jit-red-light text-jit-red border border-jit-red/20'
                                    : isBorderline
                                    ? 'bg-amber-50 text-amber-700 border border-amber-200'
                                    : 'bg-emerald-100 text-emerald-800 border border-emerald-300'
                                }`}>
                                  <CheckCircle2 className="w-3 h-3 text-emerald-600" />
                                  <span>Recorded ({pct}%)</span>
                                </span>
                              </div>
                            ) : pct !== null ? (
                              <span
                                className={`text-[11px] font-bold px-2 py-0.5 rounded-full inline-flex items-center gap-1 ${
                                  isWeak
                                    ? 'bg-jit-red-light text-jit-red border border-jit-red/20'
                                    : isBorderline
                                    ? 'bg-amber-50 text-amber-700 border border-amber-200'
                                    : isModified
                                    ? 'bg-amber-100 text-amber-800 border border-amber-300'
                                    : 'bg-academic-green-light text-academic-green-dark border border-academic-green/30'
                                }`}
                              >
                                {isWeak && <AlertCircle className="w-3 h-3 text-jit-red" />}
                                <span>{isModified ? `Updated: ${pct}%` : `${pct}%`}</span>
                              </span>
                            ) : (
                              <span className="text-[11px] text-[#A0A2A0]">-</span>
                            )}
                          </td>
                          <td className="py-2 px-3">
                            <input
                              type="text"
                              value={student.remarks}
                              onChange={(e) => handleRemarksChange(idx, e.target.value)}
                              placeholder="e.g. Weak in recursive calls / Strong logic"
                              className="w-full text-xs rounded-md px-2 py-1 border border-[#E2E2DE] bg-white text-[#454746] focus:border-jit-red focus:outline-none"
                            />
                          </td>
                        </tr>
                      );
                    })}
                  </tbody>
                </table>
              </div>
            )}
          </div>

          {/* Action Footer */}
          <div className="pt-4 border-t border-[#E2E2DE] flex items-center justify-between">
            <div className="text-xs text-[#737775] flex items-center gap-1.5">
              <Zap className="w-3.5 h-3.5 text-jit-red" />
              <span>Auto-Remediation Active: Scores &lt; {remediationThreshold}% trigger targeted diagnostic drills without modifying official grades.</span>
            </div>

            <div className="flex items-center gap-2">
              <button
                type="button"
                onClick={onClose}
                className="px-4 py-2 rounded-xl text-xs font-semibold text-[#454746] hover:bg-[#E5E5E2] transition-colors cursor-pointer"
              >
                Cancel
              </button>
              <button
                type="submit"
                disabled={isSubmitting || students.length === 0 || !hasPublishedScheme}
                className="px-5 py-2.5 rounded-xl bg-jit-red hover:bg-jit-red-dark text-white text-xs font-bold uppercase tracking-wider shadow-sm transition-all disabled:opacity-50 flex items-center gap-2 cursor-pointer"
              >
                {isSubmitting ? (
                  <div className="w-3.5 h-3.5 border-2 border-white border-t-transparent rounded-full animate-spin" />
                ) : (
                  <CheckCircle2 className="w-3.5 h-3.5" />
                )}
                <span>
                  {previouslyRecordedCount > 0 ? 'Update & Save Marks' : 'Save Marks & Detect Gaps'}
                </span>
              </button>
            </div>
          </div>
        </form>
      </div>
    </div>
  );
};
