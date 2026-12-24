-- Test-only configuration for seeded subjects. The application starts without default exams.
INSERT INTO assessment_schemes (subject_id, scheme_name, status, calculation_method, total_max_marks,
                                overall_passing_percentage, remediation_threshold_percentage)
SELECT s.id, 'Test scheme', 'PUBLISHED', 'RAW_SUM', 60, 40, 70 FROM subjects s
WHERE NOT EXISTS (SELECT 1 FROM assessment_schemes a WHERE a.subject_id = s.id);

INSERT INTO assessment_components (scheme_id, component_code, display_name, category, max_raw_marks,
                                    weightage_percent, passing_marks, is_mandatory, sequence_order, is_active)
SELECT s.id, c.code, c.label, 'THEORY_INTERNAL', 30, 50, 12, true, c.seq, true
FROM assessment_schemes s CROSS JOIN
    (VALUES ('UNIT_TEST_1', 'First assessment', 1), ('UNIT_TEST_2', 'Second assessment', 2)) AS c(code, label, seq)
WHERE s.scheme_name = 'Test scheme'
AND NOT EXISTS (SELECT 1 FROM assessment_components a WHERE a.scheme_id = s.id AND a.component_code = c.code);
