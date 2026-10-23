# Assessment Rules & Grade Calculation Engine Specification
## Project: No Student Left Behind
**Document Version:** 1.0.0  
**Domain Standard:** Continuous Internal Evaluation (CIE) & End-Semester Summative Grading  
**Audience:** Academic ERP Architects, Faculty Evaluators, System Administrators

---

## 1. Assessment Scheme Calculation Methods

The engine supports three calculation modes configured at the course or scheme level by the Administrator:

### 1.1 Method 1: `RAW_SUM` (Direct Points Summation)
Used when components are scored directly out of their final credit marks.
$$\text{Total Score} = \sum_{i=1}^{n} \text{Obtained Marks}_i$$
$$\text{Total Percentage} = \frac{\sum_{i=1}^{n} \text{Obtained Marks}_i}{\sum_{i=1}^{n} \text{Max Marks}_i} \times 100$$

### 1.2 Method 2: `WEIGHTED_PERCENTAGE` (Normalized Weightage)
Used when tests of varying scales contribute a defined percentage to the final internal grade.
$$\text{Contribution}_i = \left( \frac{\text{Obtained Marks}_i}{\text{Max Marks}_i} \right) \times \text{Weightage Percent}_i$$
$$\text{Final Internal Score} = \sum_{i=1}^{n} \text{Contribution}_i$$
*Constraint: $\sum \text{Weightage Percent}_i = 100.0\%$ (validated at scheme publishing).*

### 1.3 Method 3: `BEST_OF_N` (Best-of-N Unit Tests)
Frequently used for continuous written tests (e.g., Best 2 out of 3 Unit Tests):
$$\text{UT Score} = \text{Average of Top } k \text{ out of } n \text{ Unit Tests}$$

---

## 2. Assessment Component Classification

| Category | Typical Components | Default Max Marks | Passing Condition | Mandatory |
| :--- | :--- | :---: | :---: | :---: |
| **Written Internal** | Unit Test 1 (`UNIT_TEST_1`), UT-2 (`UNIT_TEST_2`), UT-3 (`UNIT_TEST_3`) | 25 | Optional per test; Aggregate $\ge 40\%$ | Yes |
| **Mid-Term Examination** | In-Semester Examination (`IN_SEM`) | 30 | $\ge 40\%$ (12 / 30) | Yes |
| **Lab & Practical** | Practical Exam (`PRACTICAL`) | 25 or 50 | $\ge 50\%$ (12.5 / 25) | Yes |
| **Viva Voce** | Oral / Viva Exam (`ORAL_VIVA`) | 25 | $\ge 50\%$ (12.5 / 25) | Yes |
| **Continuous Work** | Term Work (`TERM_WORK`) | 25 | $\ge 50\%$ (12.5 / 25) | Yes |
| **Summative Prelim** | End-Sem Prelim (`PRELIM` / `END_SEM`) | 70 or 100 | $\ge 40\%$ (28 / 70) | Yes |

---

## 3. Student Assessment State Machine

Marks entry distinguishes five distinct states. Missing marks are **never** silently converted to zero:

```mermaid
stateDiagram-v2
    [*] --> PENDING: Course Enrollment
    PENDING --> SCORED: Faculty Evaluates & Enters Marks
    PENDING --> ABSENT: Student Did Not Appear
    PENDING --> EXEMPT: Authorized Medical / Sports Exemption
    
    SCORED --> UNDER_REMEDIATION: Obtained Marks < 50%
    SCORED --> PASSED_COMPONENT: Obtained Marks >= Passing Threshold
    
    UNDER_REMEDIATION --> REASSESSED: Completed Remedial Drill
    REASSESSED --> PASSED_COMPONENT: Reassessment Score >= Passing Threshold
```

- **`SCORED`**: Raw marks entered within range `0 <= obtained <= maxMarks`.
- **`ABSENT`**: Student did not attend. Counts as 0 in grade aggregation, marked as Absent on transcripts.
- **`EXEMPT`**: Authorized exemption. Component is removed from the denominator in weighted calculations.
- **`PENDING`**: Assessment has not yet taken place or marks are not yet submitted. Result is marked "Incomplete".

---

## 4. Remediation Triggering & Decoupling Rule

1. **Threshold Rule**: Any verified assessment score with:
   $$\text{Score Percentage} < 50.0\%$$
   is flagged as an **Academic Risk Event**.
2. **Unit-Level Attribution**:
   - If the assessment was conducted for a specific syllabus unit (e.g., `syllabus_topic_id = 51`), the AI Remediation Pipeline flags that specific topic.
   - If the assessment was course-wide (e.g., In-Sem covering Units 1 to 3), the system distributes diagnostic quizzes across all covered units to pinpoint the exact gap.
3. **Decoupling Guarantee**:
   - Remediation tasks, drills, and AI diagnostic quizzes yield **Advisory Performance Points**.
   - Under no circumstances does AI output alter official course grades or University transcript records.
