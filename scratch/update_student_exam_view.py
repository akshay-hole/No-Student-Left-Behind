path = 'frontend/src/components/student/StudentExamAssessmentsView.tsx'
with open(path, 'r', encoding='utf-8') as f:
    content = f.read()

# Replace badge logic
old_badge = """                  {item.percentage == null ? (
                    <span className="px-2.5 py-1 rounded-full text-[10px] font-bold bg-[#F0F0EC] text-[#737775] border border-[#E2E2DE] inline-flex items-center gap-1 shrink-0">
                      <Clock className="w-3 h-3 text-[#737775]" />
                      <span>Pending Evaluation</span>
                    </span>
                  ) : item.scoredBelow70 ? ("""

new_badge = """                  {(item as any).evaluationState === 'ABSENT' ? (
                    <span className="px-2.5 py-1 rounded-full text-[10px] font-bold bg-amber-50 text-amber-700 border border-amber-200 inline-flex items-center gap-1 shrink-0">
                      <Clock className="w-3 h-3 text-amber-700" />
                      <span>Absent</span>
                    </span>
                  ) : (item as any).evaluationState === 'EXEMPT' ? (
                    <span className="px-2.5 py-1 rounded-full text-[10px] font-bold bg-blue-50 text-blue-700 border border-blue-200 inline-flex items-center gap-1 shrink-0">
                      <CheckCircle2 className="w-3 h-3 text-blue-700" />
                      <span>Exempt</span>
                    </span>
                  ) : item.percentage == null ? (
                    <span className="px-2.5 py-1 rounded-full text-[10px] font-bold bg-[#F0F0EC] text-[#737775] border border-[#E2E2DE] inline-flex items-center gap-1 shrink-0">
                      <Clock className="w-3 h-3 text-[#737775]" />
                      <span>Pending Evaluation</span>
                    </span>
                  ) : item.scoredBelow70 ? ("""

content = content.replace(old_badge, new_badge)

# Replace marks obtained logic
old_marks = "{item.obtainedMarks != null ? `${item.obtainedMarks} / ${item.maxMarks}` : `Pending / ${item.maxMarks}`}"
new_marks = "{item.obtainedMarks != null ? `${item.obtainedMarks} / ${item.maxMarks != null ? item.maxMarks : '—'}` : (item.maxMarks != null ? `Pending / ${item.maxMarks}` : 'Pending Evaluation')}"
content = content.replace(old_marks, new_marks)

with open(path, 'w', encoding='utf-8') as f:
    f.write(content)

print("Updated StudentExamAssessmentsView.tsx successfully!")

