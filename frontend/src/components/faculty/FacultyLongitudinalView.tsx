import React, { useState } from 'react';
import { 
  History, 
  CheckCircle2, 
  ChevronDown, 
  Sparkles,
  MessageSquare,
  Plus
} from 'lucide-react';
import { FACULTY_DATA } from '../../services/mockFacultyData';
import type { FacultyStudentItem } from '../../services/mockFacultyData';

export const FacultyLongitudinalView: React.FC = () => {
  const students = FACULTY_DATA.students;
  const [selectedStudentId, setSelectedStudentId] = useState<string>(students[0]?.id || 'std_2023_042');
  const [newNote, setNewNote] = useState('');
  const [advisorNotes, setAdvisorNotes] = useState<string[]>([
    'Oct 12, 2025: Advised Rohan to spend 15 minutes daily on pointer address arithmetic drills before attempting Unit 4 OS assignments.',
    'Sep 24, 2025: Noted persistent struggle in memory allocation that originated during FE C-Programming.'
  ]);
  const [toastMessage, setToastMessage] = useState<string | null>(null);

  const showToast = (msg: string) => {
    setToastMessage(msg);
    setTimeout(() => setToastMessage(null), 3500);
  };

  const currentStudent: FacultyStudentItem = students.find(s => s.id === selectedStudentId) || students[0];

  const handleAddNote = (e: React.FormEvent) => {
    e.preventDefault();
    if (!newNote.trim()) return;
    const dateStr = new Date().toLocaleDateString('en-US', { month: 'short', day: 'numeric', year: 'numeric' });
    setAdvisorNotes([`${dateStr}: ${newNote}`, ...advisorNotes]);
    setNewNote('');
    showToast('Mentorship note added to permanent longitudinal record.');
  };

  const yearsTimeline = [
    {
      year: 'First Year (FE)',
      period: 'AY 2023 - 2024',
      sgpa: '7.85',
      status: 'Completed',
      notes: 'Foundational C programming, differential calculus, basic digital electronics.',
      events: [
        'Sem 1: 7.80 SGPA',
        'Sem 2: 7.90 SGPA',
        'Diagnostic: Low-level pointers flagged as borderline (54%)'
      ]
    },
    {
      year: 'Second Year (SE)',
      period: 'AY 2024 - 2025',
      sgpa: '7.95',
      status: 'Completed',
      notes: 'Core CS algorithms, Data Structures, OOP in Java, Database Management Systems.',
      events: [
        'Sem 3: 7.75 SGPA (Data Structures Pointers & Trees gap resurfaced)',
        'Sem 4: 8.15 SGPA',
        'Diagnostic: Normalization Unit 3 scored 58%'
      ]
    },
    {
      year: 'Third Year (TE)',
      period: 'AY 2025 - 2026',
      sgpa: currentStudent.cgpa != null ? `${currentStudent.cgpa.toFixed(2)}` : '—',
      status: 'In Progress (Active Term)',
      notes: 'Advanced systems: Operating Systems, Computer Networks, Software Engineering.',
      events: [
        'Sem 5: Active Term (65% CIE Benchmark)',
        'Linked Gap: SE Pointers resurfaced in TE Virtual Memory Management',
        '10-Day Remedial Micro-Drill Assigned'
      ]
    },
    {
      year: 'Final Year (BE)',
      period: 'AY 2026 - 2027',
      sgpa: 'Projected 8.2+',
      status: 'Scheduled',
      notes: 'Distributed Systems, Cloud Computing, Major Capstone Project, Campus Placement Drives.',
      events: [
        'Industry Readiness Mapping Active',
        'System Architecture Capstone Preparation'
      ]
    }
  ];

  return (
    <div className="space-y-6 max-w-7xl mx-auto pb-8 font-sans animate-in fade-in">
      {/* Toast */}
      {toastMessage && (
        <div className="fixed bottom-6 right-6 z-50 bg-[#1E1F20] text-white px-4 py-3 rounded-xl shadow-lg text-xs flex items-center gap-2 border border-[#454746] animate-in fade-in slide-in-from-bottom-2">
          <CheckCircle2 className="w-4 h-4 text-academic-green" />
          <span>{toastMessage}</span>
        </div>
      )}

      {/* Header Banner */}
      <div className="bg-white rounded-2xl p-5 md:p-6 border border-[#E2E2DE] shadow-card flex flex-col md:flex-row md:items-center justify-between gap-4">
        <div className="flex items-start gap-3.5">
          <div className="w-11 h-11 rounded-xl bg-jit-red-light text-jit-red flex items-center justify-center shrink-0 mt-0.5">
            <History className="w-6 h-6" />
          </div>
          <div>
            <div className="inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-full bg-jit-red-light text-jit-red text-[11px] font-bold uppercase tracking-wider mb-1">
              Longitudinal Academic Memory · FE → SE → TE → BE
            </div>
            <h1 className="text-xl md:text-2xl font-bold text-[#1E1F20] font-heading tracking-tight">
              Four-Year Longitudinal Learning Record
            </h1>
            <p className="text-xs text-[#737775] mt-1 max-w-2xl">
              Unlike traditional single-semester amnesia where past gaps are discarded, the system maintains continuous memory across all 8 semesters to trace how early foundational flaws resurface in advanced subjects.
            </p>
          </div>
        </div>

        {/* Student Selector */}
        <div className="relative w-full md:w-72 shrink-0">
          <label className="text-[10px] font-bold text-[#737775] uppercase tracking-wider block mb-1">
            Inspect Student Longitudinal Profile:
          </label>
          <div className="relative">
            <select
              value={selectedStudentId}
              onChange={(e) => setSelectedStudentId(e.target.value)}
              className="w-full appearance-none bg-[#F7F7F4] hover:bg-[#EAEAE6] border border-[#E2E2DE] rounded-xl pl-3 pr-8 py-2 text-xs font-bold text-[#1E1F20] focus:outline-none focus:ring-1 focus:ring-jit-red cursor-pointer"
            >
              {students.map((s) => (
                <option key={s.id} value={s.id}>
                  {s.name} ({s.rollNumber})
                </option>
              ))}
            </select>
            <ChevronDown className="w-4 h-4 text-[#737775] absolute right-3 top-1/2 -translate-y-1/2 pointer-events-none" />
          </div>
        </div>
      </div>

      {/* Selected Student Banner */}
      <div className="bg-white rounded-2xl p-5 border border-[#E2E2DE] shadow-card flex flex-col md:flex-row md:items-center justify-between gap-4">
        <div className="flex items-center gap-3.5">
          <div className="w-12 h-12 rounded-full bg-[#1E1F20] text-white flex items-center justify-center font-bold text-base shadow-xs">
            {currentStudent.name.split(' ').map(n => n[0]).join('')}
          </div>
          <div>
            <div className="flex items-center gap-2">
              <h2 className="text-lg font-bold text-[#1E1F20]">
                {currentStudent.name}
              </h2>
              <span className="text-xs font-mono bg-[#E5E5E2] text-[#454746] px-2 py-0.5 rounded font-semibold">
                {currentStudent.rollNumber}
              </span>
              <span className={`text-[11px] font-bold px-2 py-0.5 rounded-full ${
                currentStudent.status === 'Good Standing'
                  ? 'bg-academic-green-light text-academic-green-dark'
                  : 'bg-jit-red-light text-jit-red'
              }`}>
                {currentStudent.status}
              </span>
            </div>
            <p className="text-xs text-[#737775] mt-0.5">
              {currentStudent.branch} · {currentStudent.year} Division {currentStudent.division} · Mentored by Dr. Ramesh Kulkarni
            </p>
          </div>
        </div>

        <div className="flex items-center gap-4 text-center">
          <div className="px-3 py-1.5 bg-[#F7F7F4] rounded-xl border border-[#E2E2DE]">
            <span className="text-[10px] text-[#737775] block font-bold">CUMULATIVE CGPA</span>
            <span className="text-base font-bold text-[#1E1F20]">{currentStudent.cgpa != null ? currentStudent.cgpa.toFixed(2) : '—'}</span>
          </div>
          <div className="px-3 py-1.5 bg-[#F7F7F4] rounded-xl border border-[#E2E2DE]">
            <span className="text-[10px] text-[#737775] block font-bold">ATTENDANCE</span>
            <span className={`text-base font-bold ${currentStudent.attendance != null && currentStudent.attendance < 75 ? 'text-jit-red' : 'text-academic-green-dark'}`}>
              {currentStudent.attendance != null ? `${currentStudent.attendance}%` : '—'}
            </span>
          </div>
          <div className="px-3 py-1.5 bg-[#F7F7F4] rounded-xl border border-[#E2E2DE]">
            <span className="text-[10px] text-[#737775] block font-bold">ADVISORY POINTS</span>
            <span className="text-base font-bold text-jit-red">{currentStudent.advisoryPoints} pts</span>
          </div>
        </div>
      </div>

      {/* 4-Year Journey Timeline Grid */}
      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-4">
        {yearsTimeline.map((y, idx) => (
          <div 
            key={idx}
            className="bg-white rounded-xl p-5 border border-[#E2E2DE] shadow-2xs flex flex-col justify-between space-y-3 relative overflow-hidden"
          >
            <div>
              <div className="flex items-center justify-between pb-2 border-b border-[#F0F0EC]">
                <div>
                  <span className="text-[10px] font-bold text-jit-red uppercase tracking-wider">
                    {y.period}
                  </span>
                  <h3 className="text-sm font-bold text-[#1E1F20]">
                    {y.year}
                  </h3>
                </div>
                <span className={`text-[10px] font-bold px-2 py-0.5 rounded-full ${
                  y.status === 'Completed'
                    ? 'bg-academic-green-light text-academic-green-dark'
                    : y.status.includes('Active')
                    ? 'bg-jit-red-light text-jit-red'
                    : 'bg-[#E5E5E2] text-[#454746]'
                }`}>
                  {y.status}
                </span>
              </div>

              <div className="mt-2 text-xs font-semibold text-[#1E1F20]">
                Average SGPA: <span className="font-bold text-jit-red">{y.sgpa}</span>
              </div>

              <p className="text-[11px] text-[#737775] mt-1 leading-relaxed">
                {y.notes}
              </p>
            </div>

            <div className="pt-2 border-t border-[#F0F0EC] space-y-1">
              <span className="text-[10px] font-bold text-[#1E1F20] uppercase tracking-wider">Milestones & Flags:</span>
              {y.events.map((ev, eIdx) => (
                <div key={eIdx} className="text-[11px] text-[#454746] flex items-start gap-1.5">
                  <span className="w-1.5 h-1.5 rounded-full bg-jit-red mt-1 shrink-0" />
                  <span>{ev}</span>
                </div>
              ))}
            </div>
          </div>
        ))}
      </div>

      {/* Cross-Semester Persistent Gap Analysis + Advisor Notes */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Left Column: 2/3 - Multi-Year Gaps Tracker */}
        <div className="lg:col-span-2 space-y-4">
          <div className="flex items-center justify-between">
            <h3 className="text-sm font-bold text-[#1E1F20] font-heading uppercase tracking-wider flex items-center gap-2">
              <Sparkles className="w-4 h-4 text-jit-gold" />
              <span>Cross-Semester Persistent Gaps (Knowledge Memory)</span>
            </h3>
          </div>

          <div className="bg-white rounded-xl border border-[#E2E2DE] shadow-2xs overflow-hidden">
            <div className="p-4 border-b border-[#E2E2DE] bg-[#FBFBFA] text-xs text-[#737775]">
              System tracks how concepts flagged in earlier semesters directly cause failures in subsequent degree tiers:
            </div>

            <div className="divide-y divide-[#E2E2DE]">
              {currentStudent.fourYearGaps && currentStudent.fourYearGaps.length > 0 ? (
                currentStudent.fourYearGaps.map((item, idx) => (
                  <div key={idx} className="p-4 flex flex-col sm:flex-row sm:items-center justify-between gap-3 hover:bg-[#FDF9F8] transition-colors">
                    <div className="space-y-1">
                      <div className="flex items-center gap-2">
                        <span className="text-xs font-bold text-[#1E1F20]">
                          {item.year} · {item.semester} ({item.subject})
                        </span>
                        <span className={`px-2 py-0.5 rounded-full text-[10px] font-bold ${
                          item.status === 'Resolved'
                            ? 'bg-academic-green-light text-academic-green-dark'
                            : item.status === 'Persistent'
                            ? 'bg-jit-red-light text-jit-red'
                            : 'bg-amber-100 text-amber-800'
                        }`}>
                          {item.status} Gap
                        </span>
                      </div>
                      <p className="text-xs text-[#454746]">
                        {item.gapDetected}
                      </p>
                    </div>

                    <button
                      type="button"
                      onClick={() => showToast(`Assigned dedicated remedial drill for ${item.gapDetected}.`)}
                      className="px-3 py-1.5 text-xs font-semibold rounded-lg bg-jit-red hover:bg-jit-red-hover text-white transition-colors cursor-pointer shrink-0"
                    >
                      Assign Targeted Drill
                    </button>
                  </div>
                ))
              ) : (
                <div className="p-8 text-center text-xs text-[#737775]">
                  No unresolved longitudinal gaps detected for this student.
                </div>
              )}
            </div>
          </div>
        </div>

        {/* Right Column: 1/3 - Advisor Notes */}
        <div className="space-y-4">
          <div className="flex items-center justify-between">
            <h3 className="text-sm font-bold text-[#1E1F20] font-heading uppercase tracking-wider flex items-center gap-2">
              <MessageSquare className="w-4 h-4 text-jit-red" />
              <span>Faculty Mentorship Notes</span>
            </h3>
          </div>

          <div className="bg-white rounded-xl p-4 border border-[#E2E2DE] shadow-2xs space-y-3">
            <form onSubmit={handleAddNote} className="space-y-2">
              <textarea
                value={newNote}
                onChange={(e) => setNewNote(e.target.value)}
                rows={3}
                placeholder="Add confidential longitudinal observation for student record..."
                className="w-full bg-[#F7F7F4] border border-[#E2E2DE] rounded-xl p-2.5 text-xs text-[#1E1F20] placeholder-[#737775] focus:outline-none focus:ring-1 focus:ring-jit-red resize-none"
              />
              <button
                type="submit"
                className="w-full py-1.5 text-xs font-semibold rounded-xl bg-[#1E1F20] hover:bg-black text-white transition-colors cursor-pointer flex items-center justify-center gap-1.5"
              >
                <Plus className="w-3.5 h-3.5 text-jit-red" />
                <span>Save Observation</span>
              </button>
            </form>

            <div className="space-y-2.5 pt-2 border-t border-[#F0F0EC] max-h-64 overflow-y-auto">
              {advisorNotes.map((note, nIdx) => (
                <div key={nIdx} className="p-2.5 rounded-lg bg-[#F7F7F4] border border-[#EAEAE6] text-xs text-[#454746] leading-relaxed">
                  {note}
                </div>
              ))}
            </div>
          </div>
        </div>
      </div>
    </div>
  );
};
