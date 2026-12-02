path = r"backend/src/main/java/com/no_student_left_behind/backend/service/impl/TeachingAllocationServiceImpl.java"
with open(path, "r", encoding="utf-8") as f:
    content = f.read().replace("\r\n", "\n")

target = """        List<StudentGradeRowDto> rows = new ArrayList<>();
        double totalClassPercent = 0.0;
        int atRiskCount = 0;

        for (StudentProfile student : students) {
            List<ExamAssessmentScore> scores = examAssessmentScoreRepository.findByStudentProfileIdAndSubjectId(student.getId(), subject.getId());
            
            Double ut1 = null, ut1Max = 30.0;
            Double inSem = null, inSemMax = 30.0;
            Double ut2 = null, ut2Max = 30.0;
            Double tw = null, twMax = 25.0;
            Double prelim = null, prelimMax = 70.0;

            for (ExamAssessmentScore s : scores) {
                if ("UNIT_TEST_1".equalsIgnoreCase(s.getExamType())) {
                    ut1 = s.getObtainedMarks();
                    ut1Max = s.getMaxMarks();
                } else if ("IN_SEM".equalsIgnoreCase(s.getExamType())) {
                    inSem = s.getObtainedMarks();
                    inSemMax = s.getMaxMarks();
                } else if ("UNIT_TEST_2".equalsIgnoreCase(s.getExamType())) {
                    ut2 = s.getObtainedMarks();
                    ut2Max = s.getMaxMarks();
                } else if ("TERM_WORK".equalsIgnoreCase(s.getExamType())) {
                    tw = s.getObtainedMarks();
                    twMax = s.getMaxMarks();
                } else if ("PRELIM".equalsIgnoreCase(s.getExamType())) {
                    prelim = s.getObtainedMarks();
                    prelimMax = s.getMaxMarks();
                }
            }

            double recordedObtained = 0.0;
            double recordedMax = 0.0;
            boolean hasAnyScore = false;

            if (ut1 != null) { recordedObtained += ut1; recordedMax += ut1Max; hasAnyScore = true; }
            if (inSem != null) { recordedObtained += inSem; recordedMax += inSemMax; hasAnyScore = true; }
            if (ut2 != null) { recordedObtained += ut2; recordedMax += ut2Max; hasAnyScore = true; }
            if (tw != null) { recordedObtained += tw; recordedMax += twMax; hasAnyScore = true; }
            if (prelim != null) { recordedObtained += prelim; recordedMax += prelimMax; hasAnyScore = true; }"""

replacement = """        // Retrieve dynamic assessment component max marks from subject's published AssessmentScheme
        Optional<AssessmentScheme> publishedScheme = assessmentSchemeRepository
                .findFirstBySubjectIdAndStatus(subject.getId(), "PUBLISHED");
        Map<String, Double> compMaxMap = new HashMap<>();
        if (publishedScheme.isPresent() && publishedScheme.get().getComponents() != null) {
            for (AssessmentComponent c : publishedScheme.get().getComponents()) {
                if (c.getMaxRawMarks() != null) {
                    compMaxMap.put(c.getComponentCode().toUpperCase(), c.getMaxRawMarks().doubleValue());
                }
            }
        }

        List<StudentGradeRowDto> rows = new ArrayList<>();
        double totalClassPercent = 0.0;
        int atRiskCount = 0;

        for (StudentProfile student : students) {
            List<ExamAssessmentScore> scores = examAssessmentScoreRepository.findByStudentProfileIdAndSubjectId(student.getId(), subject.getId());
            
            Double ut1 = null, ut1Max = compMaxMap.get("UNIT_TEST_1");
            Double inSem = null, inSemMax = compMaxMap.get("IN_SEM");
            Double ut2 = null, ut2Max = compMaxMap.get("UNIT_TEST_2");
            Double tw = null, twMax = compMaxMap.get("TERM_WORK");
            Double prelim = null, prelimMax = compMaxMap.get("PRELIM");

            for (ExamAssessmentScore s : scores) {
                if ("UNIT_TEST_1".equalsIgnoreCase(s.getExamType())) {
                    ut1 = s.getObtainedMarks();
                    if (s.getMaxMarks() != null) ut1Max = s.getMaxMarks();
                } else if ("IN_SEM".equalsIgnoreCase(s.getExamType())) {
                    inSem = s.getObtainedMarks();
                    if (s.getMaxMarks() != null) inSemMax = s.getMaxMarks();
                } else if ("UNIT_TEST_2".equalsIgnoreCase(s.getExamType())) {
                    ut2 = s.getObtainedMarks();
                    if (s.getMaxMarks() != null) ut2Max = s.getMaxMarks();
                } else if ("TERM_WORK".equalsIgnoreCase(s.getExamType())) {
                    tw = s.getObtainedMarks();
                    if (s.getMaxMarks() != null) twMax = s.getMaxMarks();
                } else if ("PRELIM".equalsIgnoreCase(s.getExamType())) {
                    prelim = s.getObtainedMarks();
                    if (s.getMaxMarks() != null) prelimMax = s.getMaxMarks();
                }
            }

            double recordedObtained = 0.0;
            double recordedMax = 0.0;
            boolean hasAnyScore = false;

            if (ut1 != null) { recordedObtained += ut1; if (ut1Max != null) recordedMax += ut1Max; hasAnyScore = true; }
            if (inSem != null) { recordedObtained += inSem; if (inSemMax != null) recordedMax += inSemMax; hasAnyScore = true; }
            if (ut2 != null) { recordedObtained += ut2; if (ut2Max != null) recordedMax += ut2Max; hasAnyScore = true; }
            if (tw != null) { recordedObtained += tw; if (twMax != null) recordedMax += twMax; hasAnyScore = true; }
            if (prelim != null) { recordedObtained += prelim; if (prelimMax != null) recordedMax += prelimMax; hasAnyScore = true; }"""

if target in content:
    content = content.replace(target, replacement)
    print("Replaced target in TeachingAllocationServiceImpl successfully!")
else:
    print("Target NOT FOUND in TeachingAllocationServiceImpl!")

with open(path, "w", encoding="utf-8") as f:
    f.write(content)

