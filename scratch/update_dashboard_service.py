path = 'backend/src/main/java/com/no_student_left_behind/backend/service/impl/DashboardServiceImpl.java'
with open(path, 'r', encoding='utf-8') as f:
    content = f.read()

target = """.yearCode(profile.getCurrentYearCode())
                .academicYearLabel(profile.getCurrentYearCode() + " 2025-26")
                .currentDateBadge("TODAY, ACTIVE SESSION")"""

replacement = """.yearCode(profile.getCurrentYearCode())
                .academicYearLabel(profile.getCurrentYearCode() != null ? profile.getCurrentYearCode() + " AY 2025-2026" : "AY 2025-2026")
                .currentDateBadge("TODAY, ACTIVE SESSION")
                .currentSemester(profile.getCurrentSemester())
                .division(profile.getDivision())
                .admissionYear(profile.getAdmissionYear())
                .graduationYearExpected(profile.getGraduationYearExpected())
                .academicYear("AY 2025-2026")"""

content = content.replace(target, replacement)

with open(path, 'w', encoding='utf-8') as f:
    f.write(content)

print("Updated DashboardServiceImpl.java successfully!")

