path = 'backend/src/main/java/com/no_student_left_behind/backend/service/impl/DemoDataSeederServiceImpl.java'
with open(path, 'r', encoding='utf-8') as f:
    content = f.read()

# 1. Fix sem in semester loop
old_sem_loop = """        for (int sem = 1; sem <= 8; sem++) {
            Semester s = semesterRepository.findBySemesterNumber(sem)
                    .orElseThrow(() -> new IllegalStateException("Required Semester record not found for semester " + sem));
            semesterMap.put(sem, s);
        }"""

new_sem_loop = """        for (int sem = 1; sem <= 8; sem++) {
            final int semNum = sem;
            Semester s = semesterRepository.findBySemesterNumber(semNum)
                    .orElseThrow(() -> new IllegalStateException("Required Semester record not found for semester " + semNum));
            semesterMap.put(sem, s);
        }"""
content = content.replace(old_sem_loop, new_sem_loop)

# 2. Fix currentSem & profile inside loop
old_profile_init = """                // 2. Create or update StudentProfile
                final User finalUser = user;
                StudentProfile profile = studentProfileRepository.findByUserUsername(username).orElseGet(() -> StudentProfile.builder()
                        .user(finalUser)
                        .rollNumber(rollNumber)
                        .branch(DEFAULT_DEPARTMENT)
                        .currentYearCode(yearCode)
                        .currentSemester(currentSem)
                        .division(division)
                        .admissionYear(admissionYear)
                        .graduationYearExpected(gradYear)
                        .totalAdvisoryPoints(0)
                        .build());
                profile.setRollNumber(rollNumber);
                profile.setBranch(DEFAULT_DEPARTMENT);
                profile.setCurrentYearCode(yearCode);
                profile.setCurrentSemester(currentSem);
                profile.setDivision(division);
                profile.setAdmissionYear(admissionYear);
                profile.setGraduationYearExpected(gradYear);
                profile = studentProfileRepository.save(profile);"""

new_profile_init = """                // 2. Create or update StudentProfile
                final User finalUser = user;
                final int semVal = currentSem;
                StudentProfile profile = studentProfileRepository.findByUserUsername(username).orElseGet(() -> StudentProfile.builder()
                        .user(finalUser)
                        .rollNumber(rollNumber)
                        .branch(DEFAULT_DEPARTMENT)
                        .currentYearCode(yearCode)
                        .currentSemester(semVal)
                        .division(division)
                        .admissionYear(admissionYear)
                        .graduationYearExpected(gradYear)
                        .totalAdvisoryPoints(0)
                        .build());
                profile.setRollNumber(rollNumber);
                profile.setBranch(DEFAULT_DEPARTMENT);
                profile.setCurrentYearCode(yearCode);
                profile.setCurrentSemester(currentSem);
                profile.setDivision(division);
                profile.setAdmissionYear(admissionYear);
                profile.setGraduationYearExpected(gradYear);
                final StudentProfile finalProfile = studentProfileRepository.save(profile);"""
content = content.replace(old_profile_init, new_profile_init)

# Now replace uses of profile.getId() with finalProfile.getId() and .studentProfile(profile) with .studentProfile(finalProfile) in the rest of the loop
# We can do this safely:
content = content.replace(".findByStudentProfileIdAndSubjectId(profile.getId(), sub.getId())",
                          ".findByStudentProfileIdAndSubjectId(finalProfile.getId(), sub.getId())")
content = content.replace(".studentProfile(profile)",
                          ".studentProfile(finalProfile)")
content = content.replace(".findByStudentProfileId(profile.getId())",
                          ".findByStudentProfileId(finalProfile.getId())")
content = content.replace(".findByStudentProfileIdAndSemesterId(profile.getId(), sem.getId())",
                          ".findByStudentProfileIdAndSemesterId(finalProfile.getId(), sem.getId())")
content = content.replace(".findByStudentProfileIdAndSemesterId(profile.getId(), currentSemesterEntity.getId())",
                          ".findByStudentProfileIdAndSemesterId(finalProfile.getId(), currentSemesterEntity.getId())")
content = content.replace("createOrSyncRemedialTask(profile, sub, code, pct, evaluator, idx);",
                          "createOrSyncRemedialTask(finalProfile, sub, code, pct, evaluator, idx);")
content = content.replace("finalProfile.setCurrentCgpa(finalCgpa);\n                studentProfileRepository.save(finalProfile);",
                          "finalProfile.setCurrentCgpa(finalCgpa);\n                studentProfileRepository.save(finalProfile);")
content = content.replace("profile.setCurrentCgpa(finalCgpa);\n                studentProfileRepository.save(profile);",
                          "finalProfile.setCurrentCgpa(finalCgpa);\n                studentProfileRepository.save(finalProfile);")

with open(path, 'w', encoding='utf-8') as f:
    f.write(content)

print("Fixed lambda final variable constraints in DemoDataSeederServiceImpl.java")

