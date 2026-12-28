# Faculty task review

## Publish and track class assignments

1. As the allocated faculty member, go to **Exam Results & Remedial Tracker → Upload Assignment → General Subject Assignment**. Choose the subject, review the listed divisions, add questions and set the deadline and submission method. Choose **Upload & Publish Assignment**.
2. Each active student on that subject's current roster within your allocated divisions receives one task. The roster is captured at publication. Students added later can receive individual tasks. Test-linked uploads keep their separate exam and remediation threshold rules.
3. Students open **My Assignments** at `/student/assignments` and choose **General assignments**, **Remedial assignments** or **Individual tasks**. Open the assignment to see questions, instructions, due date, required evidence, submission history and feedback. **Daily Micro-Tasks** contains independent practice.
4. In **Task Review**, choose the subject and use **Track assignment**. Counts show the assigned roster, submissions awaiting a decision (including reviews in progress), completed work and overdue open work. Status filters list individual recipients. Late submissions leave the overdue queue. Faculty see only students in their current teaching scope.

**Earlier uploads** with no recipients stay private until the original uploader opens **Task Review → Earlier uploads without recipients**, confirms the subject, deadline and submission method, then selects **Publish to current roster**. This action is available once per active general upload. It prevents old coursework from being sent to a new class automatically.

## Assign and verify work

1. In **At-Risk Interventions**, find the student and choose **Assign task**. Faculty can also open **Task Review** and choose a student from the subject roster.
2. Confirm the subject and student. Add an optional topic, instructions, title, type, priority, deadline, points and the required form of evidence. For example, ask the student to correct three missed problems and upload their calculations.
3. The student opens **My Assignments**, optionally starts the task, provides evidence and selects **Submit for review**. The student can see the status and previous attempts.
4. In **Task Review**, choose **Begin review** to let the student know you are reviewing their work. Inspect the latest evidence and enter feedback. Choose **Mark completed** to verify the work and award points once. Choose **Return for revision** to request changes. The student can then **Resubmit work**. If a different attempt arrived while the review was open, refresh and review that attempt.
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

- Publish a class assignment with `POST /faculty/assignments` using `assignmentType=GENERAL` and a submission mode of `FILE`, `LINK` or `PHYSICAL`. List earlier uploads with `GET /faculty/work/unpublished?subjectId=...` and publish one with `POST /faculty/work/publish/{id}` using `dueDate` and `mode`.
- Faculty list and create tasks with `GET /faculty/work?subjectId=...` and `POST /faculty/work`. The server checks teaching allocation and enrollment. Send review actions to `POST /faculty/work/{id}/review`. Send the latest submission ID with `BEGIN_REVIEW`, `APPROVE` or `RETURN`. Approval and return require feedback.
- Students list their work with `GET /students/work`, start with `POST /students/work/{id}/start`, and send multipart evidence to `POST /students/work/{id}/submit` using the applicable file, url or notes fields. Older exam records use `POST /students/work/hand-in-exam`.
- The student who owns the work and allocated faculty can download proof with `GET /tasks/evidence/{activityId}`. Administrators use `GET /admin/task-escalations` for follow-up.
- Hibernate schema update adds task metadata, `task_activity_logs` for the timeline and `task_attachments` for binary evidence. Include attachments in database capacity, retention and backup planning. The upload checks size and file signatures. Malware scanning is outside this implementation.

## Class insights

Open **Task Review**, select a subject and open **Class insights**. The report covers the faculty member's allocated divisions for that subject. Choose a topic to see students currently below target. Use the academic risk filter or search by name or roll number.

### Reading the report

- **Weak topics** use the latest scored result per student and topic. Two or more consecutive results below the remediation target indicate repeated difficulty. A successful reassessment clears that gap. Missing evidence never counts as zero.
- **Classroom analysis** ranks topics by the number of students below target. Each topic shows how many students were assessed, how many have repeated difficulty and the average of their latest results. Students without a score for that topic are excluded from its denominator.
- **Academic risk** combines the next exam estimate, topic gaps, missed assessments and subject attendance. High risk means a forecast below the overall passing threshold, critically low attendance or enough open gaps to reach the institution's critical count. Other concerns prompt review. Attendance flags wait for the configured minimum session count. A student without enough exam days can still have an observed warning.
- **Prediction** uses the mean of submitted percentages on each recorded exam day. At least two days are needed. The last two or three days receive increasing weights from oldest to newest, either 1 and 2 or 1, 2 and 3. With three or more days the report compares earlier predictions against actual results using only prior days and reports mean absolute error in percentage points across the roster. The estimate is a baseline for discussion. It is neither a failure probability nor a validated grading model.

Exam inputs use active components from the published scheme and match the scheme year when specified. Recorded exam dates may reflect when faculty entered marks. Reassessments contribute to topic results only. Attendance and reassessments use subject records for the current roster and may include earlier attempts for students retaking the same subject.

### Generating practice

Choose **Draft AI task** beside a weak topic. The server checks the roster and gap again, then sends sanitized subject and topic labels, latest score, consecutive low count and target to the configured provider. In [automatic mode](SETUP_AND_RUN_GUIDE.md#ai-routing), Groq handles the first attempt and Gemini can receive the same prompt if the first attempt fails. The prompt excludes student identifiers. Follow institutional data-sharing rules when enabling a provider.

The form shows whether the draft came from AI or a local template. Check the exercises, edit the instructions and select a deadline and evidence type. Only **Assign task** creates work. Closing the form discards the draft.

The authenticated endpoints are `GET /api/v1/faculty/class-insights` with a subject ID and `POST /api/v1/faculty/class-insights/draft` with subject, student and topic IDs as query parameters.
