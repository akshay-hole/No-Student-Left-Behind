# Faculty task review

## Assign and verify work

1. In **At-Risk Interventions**, find the student and choose **Assign task**. Faculty can also open **Task Review** and choose a student from the subject roster.
2. Confirm the subject and student. Add an optional topic, instructions, title, type, priority, deadline, points and the required form of evidence. For example, ask the student to correct three missed problems and upload their calculations.
3. The student opens **Daily Micro-Tasks**, optionally starts the task, provides evidence and selects **Submit for review**. The student can see the status and previous attempts.
4. In **Task Review**, inspect the latest evidence and enter feedback. Choose **Mark completed** to verify the work and award points once. Choose **Return for revision** to request changes. The student can then **Resubmit work**. If a different attempt arrived while the review was open, refresh and review that attempt.
5. Use **Remind student** for outstanding work. For overdue work, add a reason and choose **Escalate to department**. The student can read these messages in the task history. Administrators see outstanding escalations under **Task Escalations**, with department administrators limited to their scope. Handing in the work clears it from the active queue. The history remains available.

Reminders and escalations are manual and in-app only. Keep comments appropriate for the student to read.

## Evidence options

| Mode | What verifies completion |
| --- | --- |
| File or certificate | Faculty inspect one PDF, PNG or JPEG per attempt, up to 5 MB. |
| Link | Faculty open an HTTPS link and review the work. The student must grant the reviewer access. |
| Physical hand-in or demonstration | The student describes the hand-in. Faculty check the notebook or observe the demonstration before approving. |
| Quiz | The system checks one short answer automatically. It ignores surrounding whitespace and letter case. Incorrect answers can be retried. |

Faculty assignments and exam remediation require the submission workflow. Students can still mark independent practice complete. For older exam records missing a task, the hand-in route can create the eligible remediation task before recording the submission.

## Integration and storage

All paths below are relative to `/api/v1`.

- Faculty list and create tasks with `GET /faculty/work?subjectId=...` and `POST /faculty/work`. The server checks teaching allocation and enrollment. Send review actions to `POST /faculty/work/{id}/review`. Approval and return require feedback and the latest submission ID.
- Students list their work with `GET /students/work`, start with `POST /students/work/{id}/start`, and send multipart evidence to `POST /students/work/{id}/submit` using the applicable file, url or notes fields. Older exam records use `POST /students/work/hand-in-exam`.
- The student who owns the work and allocated faculty can download proof with `GET /tasks/evidence/{activityId}`. Administrators use `GET /admin/task-escalations` for follow-up.
- Hibernate schema update adds task metadata, `task_activity_logs` for the timeline and `task_attachments` for binary evidence. Include attachments in database capacity, retention and backup planning. The upload checks size and file signatures. Malware scanning is outside this implementation.
