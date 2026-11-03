# Decisions, Conflicts, Risks and Open Questions

## Current constraints
- Keep PostgreSQL + Hibernate ddl-auto=update. Do not introduce Flyway or migration scripts without explicit owner approval.
- AI recommendations/advisory points never modify official grades.
- Latest shared decision: subject-level weakness below 70%, ten-question remedial assignment, no micro-topic remediation trigger. Current source is inconsistent with that decision.
- Rotate any credential committed to the repository; do not echo values in docs or logs.

## Documentation vs source conflict matrix
| Topic | Docs/memory | Source observation | Resolution |
|---|---|---|---|
| React | README/old memory: React 18 | React 19.2.8 in package.json | Validate lock/runtime and update docs |
| React Router | docs: v6 | v7.18.4 dependency; DashboardLayout custom history; CareerGuidanceView uses Link | Describe actual hybrid or standardize |
| TanStack Query | Architecture mentions it | No package dependency | Remove claim or approve adoption |
| Flyway | README/project plan/architecture mention Flyway; Database Design title has migration section but header says no Flyway | Gradle build has no Flyway; ddl-auto update | Preserve no-Flyway requirement; remove stale sequence |
| Roles | Dashboard docs say 3 roles | Source has Student, Faculty, Admin, Dept Admin | Standardize 4-role model and mocks |
| Diagnostic granularity | Older specs use topics | latest decision is subject-level; marks pipeline still topic-centric | Decide whether topics only remain as provenance |
| Thresholds | docs and code contain 50%, 65%, 70%, 75% | quiz 70%, mark fallback 50%, mastery rules vary | Institution-approved single central rule |
| Dynamic assessment | docs require frozen published scheme | create defaults PUBLISHED; updates can mutate; marks fallback | Version and freeze schemes; require exact component |
| Syllabus version | Data model includes syllabus_versions | No SyllabusVersion entity observed | Implement version or amend design |
| AI failover | shared memory says Groq fallback | Groq only selected by config; no automatic failover | Decide provider policy |
| AI privacy | requirement says anonymize | prompt includes student name/profile | Fix before real student use |
| Audit logs | specs include audit_logs | No backend audit model/API; UI local mock | Implement persistent audit log |
| Attendance | dashboard and specs mention attendance | aggregate scalar only; no remedial attendance endpoint | Define event model/workflow |
| Transcripts | documents claim official 4-year history | synthetic CGPA-derived scores when marks absent | Only display persisted official data |
| Tests | final report says ACCEPT/all pass | CI skips backend tests; only contextLoads test; scratch assertions weak | Re-run in isolated environment |

## Security and privacy risks
1. Committed database/JWT/LLM defaults: rotate, move to required secret environment, review Git history.
2. Broad permitAll: default-deny and authorize role, identity, ownership and resource scope per route.
3. Public admin registration: remove or require already-authenticated superadmin.
4. Public reset endpoint: remove from production surface; development-only isolated profile guard.
5. BOLA across student/task/assessment/faculty ids: bind every resource lookup to JWT principal, department and assigned cohort/course.
6. Answer-key exposure: keep correctIndex server-side until grading after submission.
7. Career prompt sends personal student details: minimize/anonymize and obtain institution approval.
8. Wildcard CORS with credentials: explicit origin allow-list.
9. Shared default/demo passwords: force onboarding/reset; no reusable common password.
10. Demo values shown as live: isolate by environment and label clearly.

## Academic/data integrity risks
- No persisted quiz-attempt history: store student, quiz/question-set version, answers, score, timestamp, attempt count and remediation outcome.
- Each mark should reference exact assessment scheme/component version and academic year.
- Use BigDecimal from DTO through persistence/calculation for marks and weightage.
- Reject negative or over-max marks; do not clamp.
- Model pending, absent, exempt, not conducted distinctly; institution defines denominator rules.
- Verify student enrollment and faculty assignment for every mark change.
- Make points awards idempotent and reversal entries explicit.
- GET endpoints must not synthesize marks or create tasks.
- Never infer official marks from CGPA.
- Use relational IDs and server scope; no fuzzy names as access boundary.
- Validate HOD faculty membership in department.
- No versioned syllabus entity or history lock.

## Questions for product/institution owners
1. Is remediation threshold fixed at 70% or configurable by scheme/subject?
2. Should topic IDs be kept only for question provenance, or removed from remedial state entirely?
3. What assessment scheme and grade policy applies per curriculum year/course?
4. How should absent/exempt/pending/not-conducted assessments aggregate?
5. What does remedial attendance mean? Per session, remedial assignment, notebook review or lecture attendance?
6. Who marks attendance and what proof/correction workflow is required?
7. Is Gemini/Groq processing of identifiable student academic data approved?
8. Who creates the first system admin? Is any public signup for admin role allowed?
9. Which actions may Department Admin perform (HOD appointment, users, schemes, subject publishing)?
10. What exactly defines faculty scope: department, assigned subject, division, cohort?
11. Does Neon contain only synthetic demo records or real student data? Do not reset until confirmed.
12. What legal/institutional audit retention and tamper-resistance is required?

## Outstanding engineering tasks
- Build remedial attendance entity/service/controller/API after requirements approval.
- Add persisted diagnostic attempt history and server-scored quiz flow.
- Add audit event persistence, append-only semantics and admin-only read APIs.
- Repair RBAC/BOLA and enforce default-deny.
- Add syllabus versioning and published assessment scheme immutability.
- Remove mock success/synthetic score from real environment.
- Add meaningful backend/frontend tests to CI.

## Additional issue register
| ID | Severity | Finding |
|---|---|---|
| SEC-010 | CRITICAL | AdminServiceImpl actor null/missing-user path can bypass department scope; missing user defaults to super-admin; Department Admin is classified as Student in list mapping. |
| SEED-001 | CRITICAL | Seed-on-empty can truncate tables at startup; Render enables seed runner. |
| SEED-002 | HIGH | Seed claims 89 students/100 users but defines 127 rows and skips two duplicates; 137 unique total expected. |
| SEED-003 | HIGH | Seeded component weightage=120%, raw max=155, scheme totalMax=100, RAW_SUM and threshold=50%. |
| DATA-003 | HIGH | Generated CGPA-derived seed marks persist as normal ExamAssessmentScore records, indistinguishable from official records. |
| DATA-004 | HIGH | Seed HOD names are set as strings for all five departments but explicit HOD appointment seeding only covers COMP. |
| SEED-004 | HIGH | All default seed student/faculty accounts use a shared password; generated phone numbers are derived from usernames. |

## Seed and administrative service concerns
- `DataInitializerServiceImpl` startup runner can call truncation when no users exist; production seed flag is enabled. Disable seed runner in production and separate immutable demo data from institutional data.
- Clean seed population count is inconsistent: 127 student rows, 2 duplicate usernames skipped, actual 125 unique students. Seed log claims 89 students/100 users.
- Each seeded scheme has 120% weightage, 155 raw max marks and totalMaxMarks 100 using RAW_SUM, with 50% remediation threshold. It cannot represent a valid sum/weight scheme until corrected.
- All seeded marks are generated from CGPA ratios and stored in the normal exam-score table. Add explicit DEMO provenance/environment isolation; never mix with official marks.
- `AdminServiceImpl` must fail closed if actor missing or unknown. Never default to super-admin. Explicitly classify Dept Admin, use department IDs, and scope every operation even when principal is null (reject instead).

## Specification review status

All 17 original specification documents have been content-reviewed. The main unresolved points are explicit owner/institution decisions and runtime verification. They are not silently treated as accepted requirements or implemented functionality.


## File-content review completion

All 17 original specification documents have now been fetched and content-reviewed. Their contradictions with source are listed above. Open questions in this document are institutional/owner decisions and runtime-verification gaps, not unreviewed tracked text files.
