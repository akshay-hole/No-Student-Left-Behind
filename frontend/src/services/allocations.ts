export type Course = {
  id: number; department: string; stage: string; semester: number; code: string; name: string;
  available: boolean; divisions: string[]
}
export type Teacher = { username: string; name: string; employeeCode: string; department: string }
export type Allocation = {
  id: number; subjectId: number; facultyUsername: string; facultyName: string; academicYear: string; division: string
}
export type Board = { courses: Course[]; teachers: Teacher[]; years: string[]; rows: Allocation[] }

export function classOverlaps(rows: Allocation[], subjectId: number, year: string, division: string, exclude?: number) {
  return rows.filter(r => r.id !== exclude && r.subjectId === subjectId && r.academicYear === year &&
    (r.division === division || r.division === 'ALL' || division === 'ALL'))
}

export function workload(rows: Allocation[], username: string, year: string) {
  const assigned = rows.filter(r => r.facultyUsername === username && (!year || r.academicYear === year))
  return { classes: assigned.length, subjects: new Set(assigned.map(r => r.subjectId)).size }
}
