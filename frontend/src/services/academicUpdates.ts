interface MarkRow {
  obtainedMarks: number | ''
  originalMarks?: number | null
  remarks: string
  originalRemarks?: string
  status: string
  originalStatus?: string
  isPreviouslyRecorded?: boolean
}

export function hasMarkChange(row: MarkRow) {
  if (row.status === 'SUBMITTED' && row.obtainedMarks === '') return false
  return !row.isPreviouslyRecorded || row.originalStatus !== row.status ||
    row.originalMarks !== row.obtainedMarks || row.originalRemarks !== row.remarks
}

// A failed write must leave both the task list and the server-derived metrics untouched.
export async function saveTaskAndRefresh(save: () => Promise<unknown>, refresh: () => Promise<void>) {
  await save()
  await refresh()
}

export function activeAssessments<T extends {isActive: boolean; sequenceOrder: number; componentCode: string}>(
  components?: readonly T[] | null
) {
  return (components ?? []).filter(item => item.isActive)
    .sort((left, right) => left.sequenceOrder - right.sequenceOrder || left.componentCode.localeCompare(right.componentCode))
}

type AssignmentState = {
  status: string
  overdue: boolean
  history: { action: string }[]
}

export function assignmentKind(category?: string, assignedBy?: string | null) {
  if (category === 'GENERAL_ASSIGNMENT') return 'General'
  // Diagnostic drills are created without a faculty author.
  if (category === 'EXAM_REMEDIAL' || (category === 'ASSIGNMENT' && !assignedBy)) return 'Remedial'
  return 'Individual'
}

type AssignmentRow = AssignmentState & {
  id: number; assignmentId?: number | null; title: string; studentId: number
}

export function assignmentKey(task: AssignmentRow) {
  return task.assignmentId ? 'upload-' + task.assignmentId : 'task-' + task.id
}

export function assignmentGroups(tasks: AssignmentRow[]) {
  const groups = new Map<string, { title: string; total: number; submitted: number; completed: number; overdue: number }>()
  for (const task of tasks) {
    const key = assignmentKey(task)
    const group = groups.get(key) ?? {title: task.title, total: 0, submitted: 0, completed: 0, overdue: 0}
    group.total++
    if (task.status === 'COMPLETED') group.completed++
    else if (task.status === 'SUBMITTED_FOR_REVIEW' || task.status === 'UNDER_REVIEW') group.submitted++
    else if (task.overdue) group.overdue++
    groups.set(key, group)
  }
  return groups
}

export function matchesAssignment(task: AssignmentState, filter: string) {
  if (filter === 'ESCALATED') return task.overdue && task.history.some(event => event.action === 'ESCALATE')
  if (filter === 'OVERDUE') return task.overdue
  return filter === 'ALL' || filter === task.status
}

export function matchesInsight(student: {name: string; roll: string; gaps: {id: number}[]; risk: string},
                               topicId: number, risk: string, query: string) {
  return (!risk || risk === student.risk) &&
    (!topicId || student.gaps.some(g => g.id === topicId)) &&
    (student.name + ' ' + student.roll).toLowerCase().includes(query.trim().toLowerCase())
}
