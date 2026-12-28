# Project review fix tracker

Updated 28 December 2026. This tracks the local changes for the project review, attendance and faculty task review. Deployment and live data changes are outside this verification.

## My Assignments · 28 December

- [x] Publish general assignments to the uploader's current subject roster and allocated divisions. Let faculty publish earlier uploads with no recipients explicitly.
- [x] Add [My Assignments](TASK_REVIEW.md#publish-and-track-class-assignments) for questions, deadlines, submission evidence, feedback, revisions and history. Keep independent practice in Daily Micro-Tasks.
- [x] Track each upload separately and show recipient counts, submitted work, active reviews, completions and overdue work. Record the start of a review without bypassing submission checks.
- [x] Test recipient scope, repeat publication, file submission, stale reviews, resubmission, completion and the earlier-upload workflow.

## AI routing and failover · 28 December

- [x] Route career guidance and diagnosis to Gemini first. Use Groq first for guides, remedial drafts and quiz questions. See [AI routing](SETUP_AND_RUN_GUIDE.md#ai-routing) for settings.
- [x] Check responses before accepting them. Retry with the other configured provider in automatic mode, then use the existing local fallback if necessary.
- [x] Display the model that supplied the accepted answer and distinguish generated questions from faculty and built-in questions.
- [x] Test the routes and both failover directions with local simulators. Check live providers using fictional academic records.

## Faculty and department admin roles · 28 December

- [x] Allow faculty to enter marks only within active teaching allocations and allow department admins to enter marks across their assigned departments. Reject out-of-scope submissions and audit accepted batches.
- [x] Enable one staff login to hold both roles. Add a role selector to the profile menu and respect the selected login portal. See [Marks and dual roles](FACULTY_SUBJECT_ALLOCATION.md#marks-and-dual-roles).
- [x] Let institution administrators grant either role to existing staff, preserving the account, and display both roles in the faculty directory.
- [x] Test permissions, partial class rejection, admin entry without a faculty profile, adding roles in both directions and dashboard switching.
- [x] Return HTTP 404 with a clear message when the subject has no published assessment scheme. Keep marks entry disabled until active assessments are available.

## Faculty subject allocation · 24 December

- [x] Add [Faculty Subject Allocation](FACULTY_SUBJECT_ALLOCATION.md) to both administrator dashboards. Populate the form from curriculum, faculty, division and academic year records.
- [x] Support create, edit, reassign and confirmed removal. Check department scope, reject overlapping assignments, retain inactive records and audit changes.
- [x] Show workload by academic year and subject department, including instructors with zero assignments. Remove the fixed coverage percentage from the overview.
- [x] Remove the attendance fallback that granted department-wide access after the last allocation was removed. Match divisions for visiting faculty and transcript instructor selection.

## Career guidance for new students · 24 December

- [x] Reproduced HTTP 500 for a first-year student with no graded credits and no saved CGPA. Keep an unknown CGPA null and preserve an existing CGPA until evaluated credits are available.
- [x] Show a waiting message and a transcript link when no course results are available. Distinguish this state from a failed request or an unavailable AI provider.
- [x] Cover career guidance and academic history together with an authenticated regression test.

## Class insights and remedial practice · 24 December

- [x] Identify current and repeated topic gaps from exam results and reassessments.
- [x] Rank common gaps by student count and show assessment coverage and topic averages.
- [x] Estimate next-exam performance, show historical error where available and explain academic risk signals.
- [x] Generate editable practice drafts through the configured AI provider with a labeled offline fallback. Faculty retain assignment control.

See [Class insights](TASK_REVIEW.md#class-insights) for usage, evidence and limitations.

## Faculty task review · 24 December

- [x] Connect at-risk student interventions to individual assignments with due dates, points and evidence requirements. See the [task review guide](TASK_REVIEW.md).
- [x] Record submissions, files, links, quiz attempts, physical hand-ins, reviewer feedback, revisions and completion. Prevent direct self-completion and duplicate points.
- [x] Add in-app reminders and an overdue escalation queue scoped by department.
- [x] Cover authenticated assignment, upload, download and review in an integration test. Check authorization, retries, outdated reviews, exam hand-ins and escalation scope.

## Database-driven assessments · 24 December

- [x] Use the existing assessment_schemes and assessment_components tables. Remove the fixed exam list, automatic component creation, example score overrides and fixed per-exam API fields. Keep sample assessment fixtures in test resources.
- [x] Let administrators enter the year, method, thresholds, codes, names, maxima, weights and passing marks. Recompute the stored total on component changes.
- [x] Load active components for faculty marks, tracking, assignments, grade sheets and student results. Reject missing, inactive or unknown components and conflicting maximum marks. Leave grades pending without configuration.
- [x] Test empty schemes, inactive rows, the add and deactivate cycle, and a custom 37-mark assessment. Check the ordered frontend options with no fallback data.
- [ ] Review any existing sample rows before rollout. No live records were deleted or migrated. Older marks require matching codes in the published scheme. See [configuration and compatibility](ASSESSMENT_RULES_AND_GRADE_CALCULATION.md) and [API changes](ASSESSMENT_API_CONTRACTS.md).

## Project review fixes · 23 December

- [x] **Protect existing records.** Disable Render seeding by default. Require both the demo profile and explicit seed flag. Skip automatic seeding when users exist. Guard forced resets and keep in-progress labels out of official grades.
- [x] **Unify grading.** Share raw and weighted calculations across student history and faculty grade sheets. Count absence as zero, exclude exemptions and defer grades for pending mandatory work. Use configured component passing marks and course thresholds. Exclude unevaluated courses from class averages and evaluated credits. Show the evaluated count and export dynamic assessment components.
- [x] **Align enrollment and attendance.** Enroll active students in published required courses on profile, import and catalog writes. Preserve explicit elective enrollments. Exclude previous cohorts from active teaching and attendance rosters while keeping their history. Provide opt-in repair for existing partial rosters.
- [x] **Preserve saved state.** Submit changed marks only and retain pending, absent and exempt states. Reuse the drill keyed to the assessment when a low mark is saved again. Update dashboard tasks and metrics from the server after a successful write and report failed requests.
- [x] **Use longitudinal evidence.** Include assessed subjects through the current semester in career inputs and cache fingerprints. Preserve recorded zero and return insufficient data for missing evidence. Show all enrolled terms in the history filter.
- [x] **Repair verification.** Correct the original seven failures covering role and validation fixtures, history, enrollment, preview serialization and demo enrollment storage. Test repeated demo import, startup guards, calculations, class averages, enrollment repair, attendance, semester changes, repeat drills and career evidence. Configure CI for PostgreSQL, Java 21 and Node 24 with frontend tests, lint and build.
- [x] **Reduce repeated work.** Scope academic reads by subject, batch grade-sheet score queries, remove duplicate initial grade-sheet loads and lazy-load dashboard pages.
- [x] **Update documentation.** Correct the [README](../README.md), [setup guide](SETUP_AND_RUN_GUIDE.md), [grading rules](ASSESSMENT_RULES_AND_GRADE_CALCULATION.md) and environment example.

## Local verification

| Check | Result |
| --- | --- |
| Gradle test and bootJar with H2 | 255 passed, 0 failed, 0 skipped |
| Gradle test and bootJar with isolated PostgreSQL 18.6 (before the missing scheme and AI routing changes) | 245 passed, 0 failed, 0 skipped. Some JPA slice tests explicitly use H2 in both runs. |
| Frontend Node tests | 10 passed covering assignment totals, question sources, role selection, allocations, class insights, task filters, save failure, refresh ordering, changed marks and active assessment options |
| TypeScript and Vite production build | Passed. Main JS chunk fell from 1,551.55 to 358.75 kB minified and from 402.16 to 109.40 kB gzipped. |
| Frontend lint | 0 errors, 38 warnings, down from 57 |
| Git whitespace check | Passed for tracked changes |

In Chrome with isolated demo data, published a general assignment to 16 students, submitted a PDF, started review, returned work with feedback, resubmitted and verified completion with both attempts preserved. Also published earlier uploads and submitted HTTPS links.

In Chrome against an isolated H2 demo, verified both directions of role assignment, dashboard switching, the faculty restriction before allocation, access after allocation and the missing scheme message. With a published assessment, saved a mark from each dashboard and read both back in Faculty mode.

Automated provider tests use local stubs. In a separate live backend check with fictional coursework, Groq generated practice, a study guide and three quiz questions. Gemini handled diagnosis. Career guidance succeeded through the Groq backup.

## Remaining checks and rollout

- [ ] Review 34 React effect warnings and four Fast Refresh export warnings. No lint rules were disabled.
- [ ] Verify the remaining browser workflows, including student dashboards and physical notebook hand-ins. Frontend tests exercise helpers. Check hosted CI on the next push and measure production load separately.
- [ ] Before repairing a legacy database, confirm elective categories contain ELECTIVE and check institution-specific passing and remediation thresholds. Defaults are 40% and 70%. Follow the [one-time backfill instructions](SETUP_AND_RUN_GUIDE.md). No live data was modified.
- [x] Include the new allocation and role management source files, regression tests and setup guide in the commit.
