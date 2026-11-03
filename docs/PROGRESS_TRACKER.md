# Project Audit Progress Tracker

## Control record
- Canonical repo: akshay-hole/No-Student-Left-Behind
- Source: main @ ba7c450707dd73ec94f85f46c026f1b7d5d50973
- Audit branch: audit/project-brain-2026-11-03
- Date: 2026-11-03
- Status: IN PROGRESS — NOT ACCEPTED
- Scope: all 279 tracked files in the complete, non-truncated Git tree.

## File-review status
| Status | Files |
|---|---:|
| INSPECTED | 26 |
| NEEDS_REVIEW | 41 |
| NOT_STARTED | 209 |
| GENERATED_OR_VENDOR | 1 |
| BINARY_OR_UNREADABLE | 2 |
| TOTAL | 279 |

These are file inspection states, not feature completion rates. See FILE_INVENTORY.md for each exact path.

## Priority findings
| ID | Severity | Finding | Evidence paths | State |
|---|---|---|---|---|
| SEC-001 | CRITICAL | Committed database password/JWT/Gemini key defaults | application.yaml, DataSourceSanitizerConfig.java, JwtTokenProvider.java, AiServiceImpl.java | Source confirmed |
| SEC-002 | CRITICAL | Broad permitAll route groups | SecurityConfig.java | Source confirmed |
| SEC-003 | CRITICAL | Public reset route invokes TRUNCATE CASCADE | AdminController.java, DataInitializerServiceImpl.java | Source confirmed; never invoked |
| SEC-004 | CRITICAL | Public admin registration skips adminKey validation and creates ROLE_ADMIN | AuthController.java, AuthServiceImpl.java, RegisterAdminRequest.java | Source confirmed |
| SEC-005 | HIGH | BOLA risk on student/task/assessment IDs | TaskController/Service, StudentController, AssessmentController, Dashboard/Transcript services | Source confirmed |
| SEC-006 | HIGH | Faculty endpoints/default identity fallbacks need auth/assignment guards | FacultyController.java, FacultyAssignmentServiceImpl.java | Source confirmed |
| PRIV-001 | HIGH | External career prompt includes student name and academic details | AiServiceImpl.java | Source confirmed |
| DATA-001 | HIGH | Demo/fallback data can be mistaken for real performance | AuthServiceImpl, DashboardServiceImpl, TeachingAllocationServiceImpl, FacultyAssignmentServiceImpl | Source confirmed |
| ACAD-001 | HIGH | 70% subject policy conflicts with topic-based marks logic and 50% default | AssessmentServiceImpl, TeachingAllocationServiceImpl | Source confirmed |
| QA-001 | HIGH | CI skips backend tests; one JUnit context-load test observed | .github/workflows/ci.yml, backend/src/test | Source confirmed |
| QA-002 | MEDIUM | Audit harness does not aggregate all department-scope test outcomes | .system_audit_suite.py | Source confirmed |

## Work completed in this initial pass
- Canonical repository and source commit identified.
- Complete Git tree inventoried (279 paths).
- Initial frontend application/auth/navigation/API-client flow reviewed.
- Initial backend authentication/security/controller/service flows reviewed.
- Main academic diagnostic/remediation and AI paths sampled.
- README, source-of-truth, architecture, database, API, test, dashboard and UI documentation compared to source.
- Findings and task baseline saved into Antigravity shared memory.
- Separate audit branch created; main branch unchanged.

## Remaining work
- Review every file marked NEEDS_REVIEW and NOT_STARTED.
- Full line-by-line inspection of all large services (especially DataInitializerServiceImpl).
- All DTOs, entities, repositories, remaining controllers/services, React components/pages/views/types/styles/assets and config scripts.
- Reconcile every document and endpoint claim with implementation.
- Check exact remedial attendance endpoint request from shared task.
- Inspect binary assets and lockfile/dependency provenance.
- Run builds/tests only in a safe local or isolated environment; no tests executed in this pass.
- Final acceptance decision only after observed test evidence.

## Safety constraints
1. Never invoke POST /api/v1/admin/reset-and-seed; it truncates core tables.
2. Do not copy or expose secret values; rotate them and review Git history.
3. No Flyway/migration scripts under the current requirement.
4. Do not mutate real academic data during audit.
5. Tests are VERIFIED only when executed and result observed.
6. Keep audit on the review branch; no automatic merge.
