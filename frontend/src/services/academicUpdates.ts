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
