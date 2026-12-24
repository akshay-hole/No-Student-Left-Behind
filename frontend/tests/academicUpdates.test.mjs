import test from 'node:test'
import assert from 'node:assert/strict'
import {matchesInsight, matchesAssignment, activeAssessments, hasMarkChange, saveTaskAndRefresh} from '../src/services/academicUpdates.ts'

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
