path = 'backend/src/main/java/com/no_student_left_behind/backend/service/impl/AuthServiceImpl.java'
with open(path, 'r', encoding='utf-8') as f:
    content = f.read()

old_login_build = """                .department(department)
                .currentYearCode(studentOpt.map(StudentProfile::getCurrentYearCode).orElse(null))
                .build();"""

new_login_build = """                .department(department)
                .currentYearCode(studentOpt.map(StudentProfile::getCurrentYearCode).orElse(null))
                .currentSemester(studentOpt.map(StudentProfile::getCurrentSemester).orElse(null))
                .division(studentOpt.map(StudentProfile::getDivision).orElse(null))
                .admissionYear(studentOpt.map(StudentProfile::getAdmissionYear).orElse(null))
                .academicYear("AY 2025-2026")
                .build();"""

content = content.replace(old_login_build, new_login_build)

old_reg_build = """                .department(profile.getBranch())
                .currentYearCode(profile.getCurrentYearCode())
                .build();"""

new_reg_build = """                .department(profile.getBranch())
                .currentYearCode(profile.getCurrentYearCode())
                .currentSemester(profile.getCurrentSemester())
                .division(profile.getDivision())
                .admissionYear(profile.getAdmissionYear())
                .academicYear("AY 2025-2026")
                .build();"""

content = content.replace(old_reg_build, new_reg_build)

with open(path, 'w', encoding='utf-8') as f:
    f.write(content)

print("Updated AuthServiceImpl.java successfully!")

