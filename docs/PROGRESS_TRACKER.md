# Project Progress Tracker — Evidence-Based

## Audit control
- Repository: akshay-hole/No-Student-Left-Behind
- Source baseline: main @ ba7c450707dd73ec94f85f46c026f1b7d5d50973
- Working branch: audit/project-brain-2026-11-03
- Date: 2026-11-03
- Audit status: IN PROGRESS — NOT ACCEPTED.
- Evidence type: source-level GitHub review only. No live execution by ChatGPT.

## File coverage
| Status | Files |
|---|---:|
| INSPECTED | 80 |
| NEEDS_REVIEW | 198 |
| NOT_STARTED | 0 |
| GENERATED_OR_VENDOR | 3 |
| BINARY_OR_UNREADABLE | 2 |
| TOTAL | 283 |

These counts describe file review, not feature completion. Exact paths and blob SHAs are in FILE_INVENTORY.md.

## Feature status
| Workstream | Status | Source evidence / reason | Acceptance |
|---|---|---|---|
| Frontend SPA/Option B UI | PARTIALLY IMPLEMENTED | React 19.2.8/Vite/TS/Tailwind; mixed live and static state | NOT RUNTIME VERIFIED |
| Student dashboard/workflows | PARTIALLY IMPLEMENTED | Several views exist; demo/mock fallbacks and local-only behavior | NOT ACCEPTED |
| Faculty workspace | PARTIALLY IMPLEMENTED | Subject, cohort, grades, marks and verification UI exist; authorization/mocks remain | NOT ACCEPTED |
| Admin workspace | PARTIALLY IMPLEMENTED | Governance/curriculum/assessment tabs; public APIs and mock audit drawer | NOT ACCEPTED |
| Department Admin | PARTIALLY IMPLEMENTED / SECURITY BLOCKER | Role, assignment entity and scope helper exist; not consistently enforced | NOT ACCEPTED |
| JWT authentication | SECURITY BLOCKER | Login exists; public paths/admin elevation undermine RBAC | FAILED SOURCE REVIEW |
| Public admin registration | CRITICAL DEFECT | adminKey ignored before ROLE_ADMIN is assigned | FAILED SOURCE REVIEW |
| HOD governance | PARTIAL | History entity/workflow exists; same-department faculty membership needs validation | NOT ACCEPTED |
| Subject/syllabus | PARTIAL | CRUD/topic units; no SyllabusVersion entity/history lock | NOT ACCEPTED |
| Assessment schemes | PARTIAL / DATA DEFECT | BigDecimal config exists; published defaults mutable; marks fallback | NOT ACCEPTED |
| Official marks/transcript | DATA-INTEGRITY BLOCKER | double, client max, topicId, clamping, fake scores and fixed columns | FAILED SOURCE REVIEW |
| Diagnostic assessment | PARTIAL | Below-70 task creation; no persistent attempt record; fake frontend fallback | NOT ACCEPTED |
| Remedial question privacy | CRITICAL DEFECT | correctIndex returned to client from public GET API | FAILED SOURCE REVIEW |
| Remedial attendance | NOT IMPLEMENTED | No entity/controller/endpoint found | NOT STARTED |
| Advisory points | PARTIAL | Ledger exists; idempotency, ownership and reversal policy need controls | NOT ACCEPTED |
| Career AI | PARTIAL / PRIVACY BLOCKER | Gemini/Groq code/cache exists; student identity in prompt, no automatic provider failover | NOT ACCEPTED |
| Audit logs | NOT IMPLEMENTED IN BACKEND | No persisted audit entity/repository/API found; mock drawer only | NOT STARTED |
| Attendance | PARTIAL DATA MODEL | Scalar percentages only; no event-level attendance API | NOT ACCEPTED |
| Database config | CONFIGURED | Hibernate update, no Flyway; not tested against clone DB | NOT RUNTIME VERIFIED |
| CI and test suite | INADEQUATE | Backend test skipped in CI; one contextLoads test; scripts weak | FAILED ACCEPTANCE |
| Deployment | PARTIALLY CONFIGURED | Docker/Render/Vercel; wildcard CORS and seeding config | NOT ACCEPTED |
| Documentation | INCONSISTENT | Conflicts in version, routes, scheme, privacy, audit and threshold claims | FAILED DOC REVIEW |

## Critical issue register
| ID | Severity | Finding | Evidence files | Status |
|---|---|---|---|---|
| SEC-001 | CRITICAL | Committed DB/JWT/Gemini secrets/defaults | application.yaml, DataSourceSanitizerConfig, JwtTokenProvider, AiServiceImpl | SOURCE CONFIRMED |
| SEC-002 | CRITICAL | Broad permitAll API route groups | SecurityConfig and controllers | SOURCE CONFIRMED |
| SEC-003 | CRITICAL | Public reset-and-seed invokes TRUNCATE CASCADE | AdminController, DataInitializerServiceImpl | SOURCE CONFIRMED; NOT INVOKED |
| SEC-004 | CRITICAL | Public admin registration ignores adminKey | AuthController, AuthServiceImpl, RegisterAdminRequest | SOURCE CONFIRMED |
| SEC-005 | CRITICAL | BOLA/null identity fallback across student/task/marks | TaskServiceImpl, DashboardServiceImpl, TeachingAllocationServiceImpl, controllers | SOURCE CONFIRMED |
| SEC-006 | HIGH | Remedial answer key returned as correctIndex | AssessmentServiceImpl, AssessmentController, RemedialQuizModal | SOURCE CONFIRMED |
| SEC-007 | HIGH | Student PII sent to external AI | AiServiceImpl | SOURCE CONFIRMED |
| SEC-008 | HIGH | Wildcard CORS with credentials | SecurityConfig, render.yaml | SOURCE CONFIRMED |
| DATA-001 | HIGH | Synthetic marks/CGPA used as academic values | DashboardServiceImpl, TeachingAllocationServiceImpl, FacultyAssignmentServiceImpl, AuthServiceImpl | SOURCE CONFIRMED |
| DATA-002 | HIGH | Published schemes mutable/no strict fallback | AssessmentSchemeServiceImpl, TeachingAllocationServiceImpl | SOURCE CONFIRMED |
| ACAD-001 | HIGH | 70% subject rule conflicts with topic-based/50% mark flow | AssessmentServiceImpl, TeachingAllocationServiceImpl | SOURCE CONFIRMED |
| AUD-001 | HIGH | No backend audit log persistence | entity/repository/service/controller tree; admin UI mocks | SOURCE GAP |
| ATT-001 | MEDIUM | No remedial attendance feature | tracked source search | SOURCE GAP |
| QA-001 | HIGH | CI skips backend tests | .github/workflows/ci.yml, BackendApplicationTests | SOURCE CONFIRMED |
| QA-002 | MEDIUM | Scratch test suite assertions/mutation issues | .system_audit_suite.py and scratch/* | SOURCE CONFIRMED |

## Verification performed
- Retrieved canonical repo, main commit and complete recursive Git tree.
- Reviewed core application/auth/navigation/API client, all controllers, DTO/entity/repository/interface groups, security and selected service implementation paths.
- Queried source for remedial attendance endpoint names; no matches.
- Verified attendance percentage fields occur in AcademicRecord and SubjectEnrollment only.
- No local build, Gradle test, npm build, live API request, database test or browser test executed by ChatGPT.
- Existing audit report and test scripts are source artifacts, not independent proof.

## Remaining work
1. Complete line-by-line review for every 198 NEEDS_REVIEW file.
2. Inspect binary hero image and Gradle wrapper JAR locally.
3. Run local recursive filesystem inventory in Antigravity; include ignored/untracked/IDE/env/build artifacts (never print secret values).
4. Complete DTO/entity/repository/service/controller and frontend component cross-reference review.
5. Confirm academic policy and data/privacy requirements with owner/client.
6. Run isolated local builds and tests; do not use live Neon database or public reset.
7. Implement security/data integrity blockers and update feature status only with evidence.

## Safety
- Never call POST /api/v1/admin/reset-and-seed.
- Never run scratch scripts against production/real student records.
- Rotate secrets; do not print them.
- No Flyway or migration scripts under current constraint.
- Runtime tests only become VERIFIED after actual execution and retained output.
