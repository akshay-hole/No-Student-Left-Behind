import re

path = 'backend/src/main/java/com/no_student_left_behind/backend/service/impl/DataInitializerServiceImpl.java'
with open(path, 'r', encoding='utf-8') as f:
    code = f.read()

# Add seedHistoricalExamScoresIfEmpty call in run()
old_run_check = """            seedFacultyQuestionBankIfEmpty();
            seedFacultyAssignmentsIfEmpty();
            return;"""

new_run_check = """            seedFacultyQuestionBankIfEmpty();
            seedFacultyAssignmentsIfEmpty();
            seedHistoricalExamScoresIfEmpty();
            return;"""

code = code.replace(old_run_check, new_run_check)

# Define the comprehensive 16-subject seeding for Ananya
ananya_block = """                // Authentic comprehensive 4-year case for Ananya (TE COMP, Roll 23CS1009)
                if ("ananya".equals(username)) {
                    seedAnanya4YearScores(student, subject, defaultTopic, topics, evaluator);
                    continue;
                }"""

# Helper methods for Ananya 4-year scores and idempotent score seeding
helper_methods = """
    @Override
    @Transactional
    public void seedStudentExamScores(String username) {
        StudentProfile student = studentProfileRepository.findByUserUsername(username).orElse(null);
        if (student == null) {
            log.warn("Student not found for username: {}", username);
            return;
        }

        List<Subject> branchSubjects = subjectRepository.findByDepartment(student.getBranch());
        for (Subject subject : branchSubjects) {
            List<SyllabusTopic> topics = syllabusTopicRepository.findBySubjectId(subject.getId());
            SyllabusTopic defaultTopic = topics.isEmpty()
                    ? getOrCreateTopic(subject, 1, subject.getName() + " Fundamentals", "MEDIUM")
                    : topics.get(0);
            FacultyProfile evaluator = facultySubjectAssignmentRepository.findBySubjectId(subject.getId()).stream()
                    .findFirst()
                    .map(FacultySubjectAssignment::getFacultyProfile)
                    .orElse(null);

            if ("ananya".equals(username)) {
                seedAnanya4YearScores(student, subject, defaultTopic, topics, evaluator);
            }
        }
        log.info("Finished seeding 4-year marks for student: {}", username);
    }

    @Override
    @Transactional
    public void seedHistoricalExamScoresIfEmpty() {
        if (examAssessmentScoreRepository.count() >= 50) {
            log.info("Historical exam assessment scores already seeded ({} scores found).", examAssessmentScoreRepository.count());
            return;
        }
        seedHistoricalExamScores();
    }

    private void seedAnanya4YearScores(StudentProfile student, Subject subject, SyllabusTopic defaultTopic, List<SyllabusTopic> topics, FacultyProfile evaluator) {
        String code = subject.getCode();
        if ("CS101".equals(code)) {
            seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_1", 30.0, 27.0, LocalDate.now().minusMonths(18), "Strong problem-solving logic");
            seedExamScore(student, subject, defaultTopic, evaluator, "IN_SEM", 30.0, 26.0, LocalDate.now().minusMonths(16), "Good python fundamentals");
            seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_2", 30.0, 28.0, LocalDate.now().minusMonths(14), "Excellent loops and conditionals");
            seedExamScore(student, subject, defaultTopic, evaluator, "TERM_WORK", 25.0, 24.0, LocalDate.now().minusMonths(13), "All lab assignments completed on time");
            seedExamScore(student, subject, defaultTopic, evaluator, "PRELIM", 70.0, 64.0, LocalDate.now().minusMonths(12), "Consistent performance in prelims");
        } else if ("MA101".equals(code)) {
            seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_1", 30.0, 24.0, LocalDate.now().minusMonths(18), "Good calculus methods");
            seedExamScore(student, subject, defaultTopic, evaluator, "IN_SEM", 30.0, 23.0, LocalDate.now().minusMonths(16), "Clear linear algebra calculations");
            seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_2", 30.0, 25.0, LocalDate.now().minusMonths(14), "Matrix operations cleared");
            seedExamScore(student, subject, defaultTopic, evaluator, "TERM_WORK", 25.0, 22.0, LocalDate.now().minusMonths(13), "Regular tutorial submissions");
            seedExamScore(student, subject, defaultTopic, evaluator, "PRELIM", 70.0, 57.0, LocalDate.now().minusMonths(12), "Passed with first class");
        } else if ("CS102".equals(code)) {
            seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_1", 30.0, 26.0, LocalDate.now().minusMonths(15), "OOP classes and inheritance clear");
            seedExamScore(student, subject, defaultTopic, evaluator, "IN_SEM", 30.0, 25.0, LocalDate.now().minusMonths(14), "Polymorphism and operator overloading");
            seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_2", 30.0, 27.0, LocalDate.now().minusMonths(13), "Templates and STL containers sound");
            seedExamScore(student, subject, defaultTopic, evaluator, "TERM_WORK", 25.0, 23.0, LocalDate.now().minusMonths(12), "Lab programs submitted on time");
            seedExamScore(student, subject, defaultTopic, evaluator, "PRELIM", 70.0, 61.0, LocalDate.now().minusMonths(11), "Cleared with distinction");
        } else if ("CS103".equals(code)) {
            seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_1", 30.0, 25.0, LocalDate.now().minusMonths(15), "Logic gates and K-maps simplified");
            seedExamScore(student, subject, defaultTopic, evaluator, "IN_SEM", 30.0, 24.0, LocalDate.now().minusMonths(14), "Combinational circuit design clear");
            seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_2", 30.0, 26.0, LocalDate.now().minusMonths(13), "Flip-flops and sequential circuits");
            seedExamScore(student, subject, defaultTopic, evaluator, "TERM_WORK", 25.0, 22.0, LocalDate.now().minusMonths(12), "Digital hardware simulations checked");
            seedExamScore(student, subject, defaultTopic, evaluator, "PRELIM", 70.0, 58.0, LocalDate.now().minusMonths(11), "Solid foundation in hardware");
        } else if ("CS301".equals(code)) {
            seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_1", 30.0, 25.0, LocalDate.now().minusMonths(10), "Solid linked lists and stack logic");
            seedExamScore(student, subject, defaultTopic, evaluator, "IN_SEM", 30.0, 26.0, LocalDate.now().minusMonths(8), "Clear binary tree traversal solutions");
            seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_2", 30.0, 24.0, LocalDate.now().minusMonths(6), "Graph traversal and queue structures good");
            seedExamScore(student, subject, defaultTopic, evaluator, "TERM_WORK", 25.0, 23.0, LocalDate.now().minusMonths(5), "Completed all lab test cases");
            seedExamScore(student, subject, defaultTopic, evaluator, "PRELIM", 70.0, 60.0, LocalDate.now().minusMonths(4), "Very good performance");
        } else if ("CS303".equals(code)) {
            seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_1", 30.0, 24.0, LocalDate.now().minusMonths(10), "Set theory and relations mastered");
            seedExamScore(student, subject, defaultTopic, evaluator, "IN_SEM", 30.0, 23.0, LocalDate.now().minusMonths(8), "Propositional logic and proofs sound");
            seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_2", 30.0, 25.0, LocalDate.now().minusMonths(6), "Trees and Eulerian graphs clear");
            seedExamScore(student, subject, defaultTopic, evaluator, "TERM_WORK", 25.0, 22.0, LocalDate.now().minusMonths(5), "All assignments verified");
            seedExamScore(student, subject, defaultTopic, evaluator, "PRELIM", 70.0, 57.0, LocalDate.now().minusMonths(4), "Strong analytical foundations");
        } else if ("CS302".equals(code)) {
            seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_1", 30.0, 24.0, LocalDate.now().minusMonths(10), "ALU design and instruction sets clear");
            seedExamScore(student, subject, defaultTopic, evaluator, "IN_SEM", 30.0, 22.0, LocalDate.now().minusMonths(8), "Pipelining hazards understanding adequate");
            seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_2", 30.0, 23.0, LocalDate.now().minusMonths(6), "Cache mapping techniques well presented");
            seedExamScore(student, subject, defaultTopic, evaluator, "TERM_WORK", 25.0, 21.0, LocalDate.now().minusMonths(5), "Micro-architecture simulations checked");
            seedExamScore(student, subject, defaultTopic, evaluator, "PRELIM", 70.0, 55.0, LocalDate.now().minusMonths(4), "Cleared CIE successfully");
        } else if ("CS401".equals(code)) {
            seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_1", 30.0, 25.0, LocalDate.now().minusMonths(9), "8086 architecture and registers");
            seedExamScore(student, subject, defaultTopic, evaluator, "IN_SEM", 30.0, 24.0, LocalDate.now().minusMonths(8), "Assembly language programming accurate");
            seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_2", 30.0, 25.0, LocalDate.now().minusMonths(6), "Interfacing 8255 and timers clear");
            seedExamScore(student, subject, defaultTopic, evaluator, "TERM_WORK", 25.0, 23.0, LocalDate.now().minusMonths(5), "Microprocessor lab kit verified");
            seedExamScore(student, subject, defaultTopic, evaluator, "PRELIM", 70.0, 59.0, LocalDate.now().minusMonths(4), "Good hardware-software interfacing");
        } else if ("CS501".equals(code)) {
            SyllabusTopic vmTopic = topics.stream()
                    .filter(t -> t.getTitle().contains("Virtual Memory"))
                    .findFirst()
                    .orElse(defaultTopic);

            seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_1", 30.0, 23.0, LocalDate.now().minusMonths(2), "Good process lifecycle understanding");
            // Remedial Gap: 11 / 30 In-Sem! Triggers the remedial drill workflow (< 70%)
            seedExamScore(student, subject, vmTopic, evaluator, "IN_SEM", 30.0, 11.0, LocalDate.now().minusWeeks(2), "Gap identified in Virtual Memory & Paging calculation");
            seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_2", 30.0, 21.0, LocalDate.now().minusWeeks(1), "CPU scheduling and deadlocks satisfactory");
            seedExamScore(student, subject, defaultTopic, evaluator, "TERM_WORK", 25.0, 20.0, LocalDate.now().minusDays(5), "Lab journals submitted");
            seedExamScore(student, subject, defaultTopic, evaluator, "PRELIM", 70.0, 51.0, LocalDate.now().minusDays(2), "Borderline prelim performance");
        } else if ("CS502".equals(code)) {
            seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_1", 30.0, 27.0, LocalDate.now().minusMonths(2), "Docker containerization practicals excellent");
            seedExamScore(student, subject, defaultTopic, evaluator, "IN_SEM", 30.0, 26.0, LocalDate.now().minusWeeks(2), "CI/CD pipeline configuration verified");
            seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_2", 30.0, 28.0, LocalDate.now().minusWeeks(1), "Kubernetes cluster setups flawless");
            seedExamScore(student, subject, defaultTopic, evaluator, "TERM_WORK", 25.0, 24.0, LocalDate.now().minusDays(5), "All cloud infrastructure exercises verified");
            seedExamScore(student, subject, defaultTopic, evaluator, "PRELIM", 70.0, 64.0, LocalDate.now().minusDays(2), "Top marks in DevOps cohort");
        } else if ("CS601".equals(code)) {
            seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_1", 30.0, 25.0, LocalDate.now().minusMonths(1), "Agile Scrum sprints and user stories");
            seedExamScore(student, subject, defaultTopic, evaluator, "IN_SEM", 30.0, 24.0, LocalDate.now().minusWeeks(3), "Software design patterns & UML diagrams");
            seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_2", 30.0, 26.0, LocalDate.now().minusWeeks(2), "Test-driven development & CI automation");
            seedExamScore(student, subject, defaultTopic, evaluator, "TERM_WORK", 25.0, 23.0, LocalDate.now().minusWeeks(1), "Capstone project documentation");
            seedExamScore(student, subject, defaultTopic, evaluator, "PRELIM", 70.0, 60.0, LocalDate.now().minusDays(3), "Strong software engineering fundamentals");
        } else if ("CS602".equals(code)) {
            seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_1", 30.0, 24.0, LocalDate.now().minusMonths(1), "Lexical analysis and Lex/Flex tools");
            seedExamScore(student, subject, defaultTopic, evaluator, "IN_SEM", 30.0, 23.0, LocalDate.now().minusWeeks(3), "Top-down and bottom-up parsing LL(1)/LR(1)");
            seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_2", 30.0, 25.0, LocalDate.now().minusWeeks(2), "Intermediate code generation & syntax trees");
            seedExamScore(student, subject, defaultTopic, evaluator, "TERM_WORK", 25.0, 22.0, LocalDate.now().minusWeeks(1), "Parser generator lab assignments");
            seedExamScore(student, subject, defaultTopic, evaluator, "PRELIM", 70.0, 58.0, LocalDate.now().minusDays(3), "Cleared compiler theory");
        } else if ("CS701".equals(code)) {
            seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_1", 30.0, 25.0, LocalDate.now().minusDays(10), "Distributed systems RPC architecture clear");
            seedExamScore(student, subject, defaultTopic, evaluator, "IN_SEM", 30.0, 24.0, LocalDate.now().minusDays(5), "Consensus algorithms evaluation");
            seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_2", 30.0, 26.0, LocalDate.now().minusDays(2), "MapReduce and Hadoop components");
            seedExamScore(student, subject, defaultTopic, evaluator, "TERM_WORK", 25.0, 22.0, LocalDate.now().minusDays(1), "Ongoing cloud lab evaluations");
            seedExamScore(student, subject, defaultTopic, evaluator, "PRELIM", 70.0, 58.0, LocalDate.now(), "Projected prelim benchmark");
        } else if ("CS702".equals(code)) {
            seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_1", 30.0, 26.0, LocalDate.now().minusDays(10), "Heuristic search A* and Minimax clear");
            seedExamScore(student, subject, defaultTopic, evaluator, "IN_SEM", 30.0, 25.0, LocalDate.now().minusDays(5), "Knowledge representation and expert systems");
            seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_2", 30.0, 27.0, LocalDate.now().minusDays(2), "Machine learning foundations and neural nets");
            seedExamScore(student, subject, defaultTopic, evaluator, "TERM_WORK", 25.0, 24.0, LocalDate.now().minusDays(1), "AI agent model lab verified");
            seedExamScore(student, subject, defaultTopic, evaluator, "PRELIM", 70.0, 62.0, LocalDate.now(), "High score in AI theory");
        } else if ("CS801".equals(code)) {
            seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_1", 30.0, 25.0, LocalDate.now().minusDays(10), "CUDA parallel threads and memory grids");
            seedExamScore(student, subject, defaultTopic, evaluator, "IN_SEM", 30.0, 24.0, LocalDate.now().minusDays(5), "MPI cluster message passing algorithms");
            seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_2", 30.0, 26.0, LocalDate.now().minusDays(2), "GPU kernel optimizations and benchmarking");
            seedExamScore(student, subject, defaultTopic, evaluator, "TERM_WORK", 25.0, 23.0, LocalDate.now().minusDays(1), "Parallel computing lab benchmarks");
            seedExamScore(student, subject, defaultTopic, evaluator, "PRELIM", 70.0, 60.0, LocalDate.now(), "Solid HPC knowledge");
        } else if ("CS802".equals(code)) {
            seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_1", 30.0, 26.0, LocalDate.now().minusDays(10), "Microservice domain-driven design");
            seedExamScore(student, subject, defaultTopic, evaluator, "IN_SEM", 30.0, 25.0, LocalDate.now().minusDays(5), "Service mesh, Istio and circuit breakers");
            seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_2", 30.0, 27.0, LocalDate.now().minusDays(2), "Serverless functions and event-driven queues");
            seedExamScore(student, subject, defaultTopic, evaluator, "TERM_WORK", 25.0, 24.0, LocalDate.now().minusDays(1), "Cloud-native capstone architecture verified");
            seedExamScore(student, subject, defaultTopic, evaluator, "PRELIM", 70.0, 63.0, LocalDate.now(), "Outstanding cloud architecture competency");
        }
    }

    private void seedExamScore(StudentProfile student, Subject subject, SyllabusTopic topic, FacultyProfile evaluator, String examType, double maxMarks, double obtMarks, LocalDate date, String remarks) {
        if (topic == null) return;
        List<ExamAssessmentScore> existing = examAssessmentScoreRepository
                .findByStudentProfileIdAndSubjectIdAndExamType(student.getId(), subject.getId(), examType);
        ExamAssessmentScore score = existing.isEmpty()
                ? ExamAssessmentScore.builder()
                        .studentProfile(student)
                        .subject(subject)
                        .examType(examType)
                        .build()
                : existing.get(0);

        score.setTopic(topic);
        score.setEvaluator(evaluator);
        score.setMaxMarks(maxMarks);
        score.setObtainedMarks(obtMarks);
        score.setPercentage(Math.round(((obtMarks / maxMarks) * 100.0) * 10.0) / 10.0);
        score.setStatus("SUBMITTED");
        score.setIsAbsent(false);
        score.setIsExempt(false);
        score.setExamDate(date);
        score.setAcademicYear("AY 2025-2026");
        score.setRemarks(remarks);

        examAssessmentScoreRepository.save(score);
    }
"""

# Replace the old ananya if-block with ananya_block
pattern_old_ananya = r'                // Authentic case for Ananya \(TE COMP, Roll 23CS1009\)\s+if \("ananya"\.equals\(username\)\) \{[\s\S]*?continue;\s+\}'
code = re.sub(pattern_old_ananya, ananya_block, code)

# Replace old seedExamScore method with helper_methods
pattern_old_seedExamScore = r'    private void seedExamScore\(StudentProfile student, Subject subject, SyllabusTopic topic, FacultyProfile evaluator, String examType, double maxMarks, double obtMarks, LocalDate date, String remarks\) \{[\s\S]*?examAssessmentScoreRepository\.save\(ExamAssessmentScore\.builder\(\)[\s\S]*?\.build\(\)\);\s+\}'
code = re.sub(pattern_old_seedExamScore, helper_methods, code)

with open(path, 'w', encoding='utf-8') as f:
    f.write(code)

print("Updated DataInitializerServiceImpl.java with full 4-year Ananya seeder!")

