import {questionSourceLabel} from '../src/services/aiLabels.ts'
import {loginRole, staffWorkspaces} from '../src/services/staffRoles.ts'
import {classOverlaps, workload} from '../src/services/allocations.ts'
import test from 'node:test'
import assert from 'node:assert/strict'
import {assignmentGroups, assignmentKind, matchesInsight, matchesAssignment, activeAssessments, hasMarkChange, saveTaskAndRefresh} from '../src/services/academicUpdates.ts'

test('a rejected task update preserves the last confirmed summary', async () => {
  let progress = 5
  await assert.rejects(saveTaskAndRefresh(async () => { throw Error('denied') }, async () => { progress = 100 }))
  assert.equal(progress, 5)
})
test('refresh happens after the write', async () => {
  const trace = []
  await saveTaskAndRefresh(async () => { await Promise.resolve(); trace.push('saved') }, async () => { trace.push('summary') })
  assert.deepEqual(trace, ['saved','summary'])
})
test('marks omit untouched rows and preserve recorded zero and status changes', () => {
  const row = {obtainedMarks: 0, originalMarks: 0, isPreviouslyRecorded: true,
    status: 'ABSENT', originalStatus: 'ABSENT', remarks: '', originalRemarks: ''}
  assert.equal(hasMarkChange(row), false)
  assert.equal(hasMarkChange({...row, remarks: 'Updated'}), true)
  assert.equal(hasMarkChange({...row, status: 'SUBMITTED'}), true)
  assert.equal(hasMarkChange({...row, obtainedMarks: '', status:'SUBMITTED'}), false)
})

test('assessment options use only active rows in configured order without fallback exams', () => {
  const portfolio = {componentCode: 'STUDIO', displayName: 'Portfolio', maxRawMarks: 37, isActive: true, sequenceOrder: 2}
  const interview = {...portfolio, componentCode: 'INTERVIEW', sequenceOrder: 1}
  const retired = {...portfolio, componentCode: 'OLD', isActive: false}
  assert.deepEqual(activeAssessments([portfolio, retired, interview]), [interview, portfolio])
  assert.deepEqual(activeAssessments([retired]), [])
  assert.deepEqual(activeAssessments(null), [])
})

test('escalations remain visible after reminders and leave the queue at hand-in', () => {
  const task = {status: 'NEEDS_REVISION', overdue: true, history: [{action: 'REMIND'}, {action: 'ESCALATE'}]}
  assert.equal(matchesAssignment(task, 'ESCALATED'), true)
  assert.equal(matchesAssignment(task, 'OVERDUE'), true)
  assert.equal(matchesAssignment(task, 'NEEDS_REVISION'), true)
  const submitted = {...task, status: 'SUBMITTED_FOR_REVIEW', overdue: false}
  assert.equal(matchesAssignment(submitted, 'ESCALATED'), false)
  assert.equal(matchesAssignment(submitted, 'OVERDUE'), false)
  assert.equal(matchesAssignment(submitted, 'SUBMITTED_FOR_REVIEW'), true)
})

test('insights combine risk, topic and student search without hiding unassessed students by default', () => {
  const student = {name: 'Casey', roll: 'AB12', gaps: [{id: 42}], risk: 'Review'}
  assert.equal(matchesInsight(student, 42, 'Review', ' ab12 '), true)
  assert.equal(matchesInsight(student, 42, 'High', ''), false)
  assert.equal(matchesInsight(student, 41, '', 'Casey'), false)
  assert.equal(matchesInsight({...student, gaps: [], risk: 'Insufficient data'}, 0, '', ''), true)
})

test('allocation conflicts include ALL but exclude the edited row and other years', () => {
  const rows = [
    {id: 1, subjectId: 9, academicYear: 'Y1', division: 'A', facultyUsername: 'pat'},
    {id: 2, subjectId: 9, academicYear: 'Y1', division: 'B', facultyUsername: 'pat'},
    {id: 3, subjectId: 9, academicYear: 'Y2', division: 'ALL', facultyUsername: 'lee'},
  ]
  assert.deepEqual(classOverlaps(rows, 9, 'Y1', 'A', 1), [])
  assert.equal(classOverlaps(rows, 9, 'Y1', 'ALL').length, 2)
  assert.deepEqual(classOverlaps(rows, 9, 'Y2', 'B'), [rows[2]])
  assert.deepEqual(workload(rows, 'pat', 'Y1'), {classes: 2, subjects: 1})
  assert.deepEqual(workload(rows, 'lee', 'Y1'), {classes: 0, subjects: 0})
})

test('dual role login respects the portal and never adds an ungranted role', () => {
  const both = ['ROLE_FACULTY', 'ROLE_DEPT_ADMIN']
  assert.equal(loginRole(both, 'FACULTY'), 'FACULTY')
  assert.equal(loginRole(both, 'DEPT_ADMIN'), 'DEPT_ADMIN')
  assert.deepEqual(staffWorkspaces(both), ['DEPT_ADMIN', 'FACULTY'])
  assert.equal(loginRole(['ROLE_FACULTY'], 'DEPT_ADMIN'), 'FACULTY')
  assert.equal(loginRole(['ROLE_DEPT_ADMIN'], 'FACULTY'), 'DEPT_ADMIN')
  assert.equal(loginRole(['ROLE_STUDENT'], 'FACULTY'), 'STUDENT')
  assert.equal(loginRole(['ROLE_ADMIN'], 'DEPT_ADMIN'), 'ADMIN')
})

test('quiz questions show their own model or question bank', () => {
  assert.equal(questionSourceLabel({source: 'AI', aiModelUsed: 'Groq (test)'}), 'Groq (test)')
  assert.equal(questionSourceLabel({source: 'AI', aiModelUsed: 'Google Gemini (test)'}), 'Google Gemini (test)')
  assert.equal(questionSourceLabel({source: 'FACULTY_BANK'}), 'Faculty question bank')
  assert.equal(questionSourceLabel({source: 'BUILT_IN_BANK'}), 'Built-in question bank')
  assert.equal(questionSourceLabel({}), 'Practice question')
})

test('assignment totals isolate same-title uploads and individual work', () => {
  const rows = ['PENDING', 'SUBMITTED_FOR_REVIEW', 'UNDER_REVIEW', 'COMPLETED', 'NEEDS_REVISION'].map((status, i) =>
    ({id: i + 1, studentId: i + 1, assignmentId: 5, title: 'Lab', status, overdue: i === 4, history: []}))
  const groups = assignmentGroups([...rows, {...rows[0], assignmentId: 7}, {...rows[0], assignmentId: null}])
  assert.deepEqual(groups.get('upload-5'), {title: 'Lab', total: 5, submitted: 2, completed: 1, overdue: 1})
  assert.equal(groups.get('upload-7').total, 1)
  assert.equal(groups.get('task-1').total, 1)
  assert.equal(assignmentKind('GENERAL_ASSIGNMENT'), 'General')
  assert.equal(assignmentKind('EXAM_REMEDIAL'), 'Remedial')
  assert.equal(assignmentKind('ASSIGNMENT', 'Faculty'), 'Individual')
  assert.equal(assignmentKind('ASSIGNMENT', null), 'Remedial')
})
