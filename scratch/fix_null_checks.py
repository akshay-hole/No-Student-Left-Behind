import os

path = 'frontend/src/components/student/StudentExamAssessmentsView.tsx'
with open(path, 'r', encoding='utf-8') as f:
    c = f.read()

# 1. Update KPI
old_kpi = """  // KPI Calculations
  const totalExams = assessments.length;
  const clearedCount = assessments.filter(a => !a.scoredBelow70).length;
  const remedialNeededCount = assessments.filter(a => a.scoredBelow70).length;
  const completedRemedials = assessments.filter(a => a.isPhysicallyVerified).length;"""

new_kpi = """  // KPI Calculations
  const recordedExams = assessments.filter(a => a.percentage != null);
  const totalExams = assessments.length;
  const clearedCount = recordedExams.filter(a => !a.scoredBelow70).length;
  const remedialNeededCount = assessments.filter(a => a.scoredBelow70).length;
  const completedRemedials = assessments.filter(a => a.isPhysicallyVerified).length;"""

c = c.replace(old_kpi.replace('\r\n', '\n'), new_kpi.replace('\r\n', '\n'))
c = c.replace(old_kpi, new_kpi)

# 2. Update Badge
old_badge = """                  {item.scoredBelow70 ? (
                    <span className="px-2.5 py-1 rounded-full text-[10px] font-bold bg-jit-red-light text-jit-red border border-jit-red/20 inline-flex items-center gap-1 shrink-0">
                      <AlertTriangle className="w-3 h-3" />
                      <span>&lt; 70% Remedial</span>
                    </span>
                  ) : (
                    <span className="px-2.5 py-1 rounded-full text-[10px] font-bold bg-academic-green-light text-academic-green-dark border border-academic-green/20 inline-flex items-center gap-1 shrink-0">
                      <CheckCircle2 className="w-3 h-3 text-academic-green" />
                      <span>Competency Met</span>
                    </span>
                  )}"""

new_badge = """                  {item.percentage == null ? (
                    <span className="px-2.5 py-1 rounded-full text-[10px] font-bold bg-[#F0F0EC] text-[#737775] border border-[#E2E2DE] inline-flex items-center gap-1 shrink-0">
                      <Clock className="w-3 h-3 text-[#737775]" />
                      <span>Pending Evaluation</span>
                    </span>
                  ) : item.scoredBelow70 ? (
                    <span className="px-2.5 py-1 rounded-full text-[10px] font-bold bg-jit-red-light text-jit-red border border-jit-red/20 inline-flex items-center gap-1 shrink-0">
                      <AlertTriangle className="w-3 h-3" />
                      <span>&lt; 70% Remedial</span>
                    </span>
                  ) : (
                    <span className="px-2.5 py-1 rounded-full text-[10px] font-bold bg-academic-green-light text-academic-green-dark border border-academic-green/20 inline-flex items-center gap-1 shrink-0">
                      <CheckCircle2 className="w-3 h-3 text-academic-green" />
                      <span>Competency Met</span>
                    </span>
                  )}"""

c = c.replace(old_badge.replace('\r\n', '\n'), new_badge.replace('\r\n', '\n'))
c = c.replace(old_badge, new_badge)

# 3. Update scores and progress bar
old_scores = """                  <div className="flex items-center justify-between text-xs">
                    <span className="text-[#737775] font-medium">Marks Obtained:</span>
                    <span className="font-bold text-[#1E1F20]">
                      {item.obtainedMarks} / {item.maxMarks}
                    </span>
                  </div>

                  <div className="flex items-center justify-between text-xs">
                    <span className="text-[#737775] font-medium">Percentage:</span>
                    <span className={`font-bold ${item.scoredBelow70 ? 'text-jit-red' : 'text-academic-green-dark'}`}>
                      {item.percentage.toFixed(1)}%
                    </span>
                  </div>

                  {/* Progress bar */}
                  <div className="w-full bg-[#E2E2DE] rounded-full h-2 overflow-hidden">
                    <div 
                      className={`h-2 rounded-full transition-all duration-500 ${
                        item.scoredBelow70 ? 'bg-jit-red' : 'bg-academic-green'
                      }`}
                      style={{ width: `${Math.min(100, item.percentage)}%` }}
                    />
                  </div>"""

new_scores = """                  <div className="flex items-center justify-between text-xs">
                    <span className="text-[#737775] font-medium">Marks Obtained:</span>
                    <span className="font-bold text-[#1E1F20]">
                      {item.obtainedMarks != null ? `${item.obtainedMarks} / ${item.maxMarks}` : `Pending / ${item.maxMarks}`}
                    </span>
                  </div>

                  <div className="flex items-center justify-between text-xs">
                    <span className="text-[#737775] font-medium">Percentage:</span>
                    <span className={`font-bold ${item.percentage == null ? 'text-[#737775]' : item.scoredBelow70 ? 'text-jit-red' : 'text-academic-green-dark'}`}>
                      {item.percentage != null ? `${item.percentage.toFixed(1)}%` : 'Pending Evaluation'}
                    </span>
                  </div>

                  {/* Progress bar */}
                  <div className="w-full bg-[#E2E2DE] rounded-full h-2 overflow-hidden">
                    <div 
                      className={`h-2 rounded-full transition-all duration-500 ${
                        item.percentage == null ? 'bg-transparent' : item.scoredBelow70 ? 'bg-jit-red' : 'bg-academic-green'
                      }`}
                      style={{ width: `${item.percentage != null ? Math.min(100, Math.max(0, item.percentage)) : 0}%` }}
                    />
                  </div>"""

c = c.replace(old_scores.replace('\r\n', '\n'), new_scores.replace('\r\n', '\n'))
c = c.replace(old_scores, new_scores)

# 4. Update footer
old_footer = """                {!item.scoredBelow70 ? (
                  <span className="text-[11px] text-academic-green-dark font-medium flex items-center gap-1">
                    <CheckCircle2 className="w-3.5 h-3.5 text-academic-green" />
                    <span>No assignment required. Keep up the great work!</span>
                  </span>"""

new_footer = """                {item.percentage == null ? (
                  <span className="text-[11px] text-[#737775] font-medium flex items-center gap-1">
                    <Clock className="w-3.5 h-3.5 text-[#737775]" />
                    <span>Continuous internal assessment scheduled or pending entry.</span>
                  </span>
                ) : !item.scoredBelow70 ? (
                  <span className="text-[11px] text-academic-green-dark font-medium flex items-center gap-1">
                    <CheckCircle2 className="w-3.5 h-3.5 text-academic-green" />
                    <span>No assignment required. Keep up the great work!</span>
                  </span>"""

c = c.replace(old_footer.replace('\r\n', '\n'), new_footer.replace('\r\n', '\n'))
c = c.replace(old_footer, new_footer)

# 5. Modal safe toFixed
c = c.replace(
    'Because you scored {inspectItem.percentage.toFixed(1)}% in {inspectItem.examDisplayName}',
    'Because you scored {inspectItem.percentage != null ? `${inspectItem.percentage.toFixed(1)}%` : "below benchmark"} in {inspectItem.examDisplayName}'
)

with open(path, 'w', encoding='utf-8') as f:
    f.write(c)

print('Updated StudentExamAssessmentsView.tsx successfully!')

