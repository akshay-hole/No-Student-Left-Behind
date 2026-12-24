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
