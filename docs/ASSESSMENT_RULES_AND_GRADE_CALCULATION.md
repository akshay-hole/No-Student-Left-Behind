# Course grading rules

Student history and the faculty grade sheet share [CourseGrading](../backend/src/main/java/com/no_student_left_behind/backend/service/impl/CourseGrading.java). The subject’s published scheme and active rows in `assessment_components` supply the code, display name, order, maximum, passing marks, weight and mandatory flag. No components means an empty assessment list and a pending grade. No default exams are generated.

## Configure a subject

1. Open **Assessment Schemes** as an administrator or department administrator. Choose a subject.
2. If it has no published scheme, enter the academic year, calculation method, passing percentage and remediation threshold. Choose **Create assessment scheme**.
3. Select **Add Component** for each actual assessment. Use a unique code within the scheme. Faculty select the component by name and the maximum is read-only. For weighted courses, configure weights totaling 100%.
4. Verify the grade sheet and student exam list. An assessment without a recorded result appears as pending.

## Existing data

This change does not delete or migrate previously stored marks or sample rows. Check existing schemes before entering new results. Deactivating a component excludes it from calculations and selectors. Historical scores are matched by subject and component code. To display older scores on a subject without a published scheme, configure the matching codes and original maxima. Avoid reusing an old code for a different assessment.

## Calculations

- `RAW_SUM` divides the sum of obtained marks by the sum of applicable maxima.
- `WEIGHTED_PERCENTAGE` divides the sum of each score fraction times its weight by the sum of applicable weights. Scores of 20/20 and 10/20 at weights 20 and 80 yield 60%, compared with 75% under raw summation.
- A historical score recorded against a different maximum is scaled to the component maximum. The final percentage is rounded to one decimal place.

## States and grades

Missing or pending mandatory work keeps the course pending. Exempt components contribute neither marks nor weight. A fully exempt course receives EX. Absence contributes zero and an entirely absent set of evaluated components receives AB. A recorded zero counts as evidence. Pending and exempt courses have no numeric percentage and do not lower the class average.

Students must meet the overall pass threshold and pass each mandatory component. The default overall pass threshold is 40%. A failed course receives F and zero grade points.

| Minimum percentage after passing | Grade | Points |
| --- | --- | --- |
| 85 | O | 10 |
| 75 | A+ | 9 |
| 65 | A | 8 |
| 55 | B+ | 7 |
| 50 | B | 6 |
| Below 50 | C | 5 |

The published scheme can override the institutional passing and remediation thresholds. The default remediation benchmark is 70%. Recording a low or absent assessment can assign advisory practice. Repeated low scores on the same assessment reuse its drill. Advisory points do not change official marks.
