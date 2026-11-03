# Decisions, Conflicts, Risks and Open Questions

## Existing constraints
- Hibernate ddl-auto=update is the current DB strategy. Do not add Flyway or migration scripts.
- Advisory points and AI guidance must never change official faculty-controlled grades.
- Latest shared decision says subject-level gap below 70%, no micro-topic tracking, ten-question remediation per exam.
- Institutional assessment rules must be confirmed before grade logic is considered production-safe.

## Conflicts to resolve with evidence
| Topic | Older docs / memory | Source observation | Status |
|---|---|---|---|
| React | README and shared memory say React 18 | package metadata says React 19.2.8 | Verify with lock/install/runtime |
| Flyway | README/older project plan describe Flyway | Gradle build has no Flyway; database spec says no Flyway | Preserve no-Flyway decision |
| Roles | README lists 3 primary roles | source includes DEPT_ADMIN | Update canonical role model after approval |
| Routing | docs say React Router v6 | custom pushState navigation; no dependency seen | Docs stale |
| Data fetching | docs mention TanStack Query | package metadata lacks it | Docs stale |
| Diagnostic granularity | source-of-truth emphasizes topic weaknesses | latest decision removes micro-topic tracking; marks pipeline retains it | Owner decision required |
| Remediation threshold | docs and code have 50% and 70% | quiz 70%; marks fallback 50% | One approved rule required |
| AI fallback | shared memory says Groq fallback | Groq is selected only when provider=groq; no automatic fallback observed | Decide provider order |
| PII | README claims identifiers removed | career prompt includes student name/profile | Privacy correction required |
| Student data | docs imply actual academic metrics | source has demo/default CGPA/points/scores | Need production/demo boundary |

## Critical risks
- Secrets in Git history may be exposed.
- Unauthenticated database reset and public admin provisioning.
- Broken object-level authorization across student/task/assessment/faculty endpoints.
- Student identity and academic information can reach external LLM prompts.
- Mock fallbacks hide backend failures.
- Backend test suite is not run by CI.
- Grade calculations use double and inconsistent statuses/thresholds.
- Advisory points ledger reversal/audit behavior needs review.
- AI cache is in-memory and may become stale or inconsistent across instances.

## Questions for product/institution owners
1. Is 70% the universal remediation threshold or scheme-configurable?
2. Are topic identifiers retained only as question provenance, or is all topic remediation removed?
3. What exact assessment schemes apply per semester/course?
4. How must absent, exempt, pending, and not-conducted assessments be aggregated?
5. What personal/academic information may be sent to Gemini/Groq? Is external processing approved?
6. Who may provision the first institutional admin?
7. Is the Neon DB used with live student records or only synthetic demo records?
8. What can Department Admin do: HOD appointments, assessment schemes, user administration?
9. Does faculty authorization derive from department, course assignment, cohort, or all?
10. What is the required student remedial attendance endpoint/data model?

No conflict is resolved merely by selecting the newest-looking file or memory entry. Record the decision owner, date and supporting approval.
