path = r"backend/src/main/java/com/no_student_left_behind/backend/service/impl/DataInitializerServiceImpl.java"
with open(path, "r", encoding="utf-8") as f:
    content = f.read()

content = content.replace("\r\n", "\n")

target1 = """        if (userRepository.count() > 0) {
            log.info("Database already contains existing records ({} users found). Preserving data on startup.", userRepository.count());
            seedFacultyQuestionBankIfEmpty();
            seedFacultyAssignmentsIfEmpty();
            return;
        }"""

replacement1 = """        if (userRepository.count() > 0) {
            log.info("Database already contains existing records ({} users found). Preserving data on startup.", userRepository.count());
            seedFacultyQuestionBankIfEmpty();
            seedFacultyAssignmentsIfEmpty();
            seedHistoricalExamScoresIfEmpty();
            return;
        }"""

if target1 in content:
    content = content.replace(target1, replacement1)
    print("Replaced target1 successfully!")
else:
    print("target1 NOT FOUND!")

target2 = """    @Override
    @Transactional
    public void seedHistoricalExamScoresIfEmpty() {
        if (examAssessmentScoreRepository.count() >= 50) {
            log.info("Historical exam assessment scores already seeded ({} scores found).", examAssessmentScoreRepository.count());
            return;
        }
        seedHistoricalExamScores();
    }"""

replacement2 = """    @Override
    @Transactional
    public void seedHistoricalExamScoresIfEmpty() {
        StudentProfile ananya = studentProfileRepository.findByUserUsername("ananya").orElse(null);
        if (ananya != null) {
            long ananyaScoreCount = examAssessmentScoreRepository.findByStudentProfileId(ananya.getId()).size();
            if (ananyaScoreCount < 10) {
                log.info("Seeding authentic 4-year marks for student ananya (currently has {} scores)...", ananyaScoreCount);
                seedStudentExamScores("ananya");
            }
        }

        if (examAssessmentScoreRepository.count() >= 50) {
            log.info("Historical exam assessment scores already seeded ({} scores found).", examAssessmentScoreRepository.count());
            return;
        }
        seedHistoricalExamScores();
    }"""

if target2 in content:
    content = content.replace(target2, replacement2)
    print("Replaced target2 successfully!")
else:
    print("target2 NOT FOUND!")

with open(path, "w", encoding="utf-8") as f:
    f.write(content)
print("DataInitializerServiceImpl patched!")

