export type ExamType =
  | 'UNIT_TEST_1'
  | 'IN_SEM'
  | 'UNIT_TEST_2'
  | 'TERM_WORK'
  | 'PRELIM'
  | 'PRACTICAL'
  | 'ORAL_VIVA'
  | 'CONTINUOUS_INTERNAL';

export type AssessmentCategory =
  | 'THEORY_INTERNAL'
  | 'PRACTICAL_VIVA'
  | 'TERM_WORK'
  | 'END_SEM_THEORY'
  | 'CONTINUOUS_EVALUATION';

export type CalculationMethod =
  | 'RAW_SUM'
  | 'WEIGHTED_AVERAGE'
  | 'BEST_OF_TWO'
  | 'DIRECT_PERCENTAGE';

export type SchemeStatus =
  | 'DRAFT'
  | 'UNDER_REVIEW'
  | 'PUBLISHED'
  | 'ARCHIVED'
  | 'DEPRECATED';

export type EvaluationState =
  | 'RECORDED'
  | 'PENDING'
  | 'ABSENT'
  | 'EXEMPT'
  | 'NOT_RECORDED'
  | 'NOT_CONFIGURED';

export type SemesterStatus =
  | 'CLEARED'
  | 'ATKT'
  | 'IN_PROGRESS'
  | 'UPCOMING';

export type TaskStatus =
  | 'PENDING'
  | 'SUBMITTED_FOR_REVIEW'
  | 'COMPLETED'
  | 'COMPLETED_VERIFIED'
  | 'OVERDUE';

export type AssignmentType =
  | 'TEST_LINKED'
  | 'TOPIC_DRILL'
  | 'REMEDIAL_EXAM'
  | 'FACULTY_CUSTOM';

export type PointsActivityType =
  | 'PHYSICAL_VERIFICATION'
  | 'REASSESSMENT'
  | 'MICRO_TASK_COMPLETION'
  | 'OPPORTUNITY_ENROLL'
  | 'ENROLLMENT_BONUS';

export type AcademicYearCode = 'FE' | 'SE' | 'TE' | 'BE';

