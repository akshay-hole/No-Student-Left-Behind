path = 'backend/src/main/java/com/no_student_left_behind/backend/service/impl/StudentAcademicServiceImpl.java'
with open(path, 'r', encoding='utf-8') as f:
    content = f.read()

target = """.currentYearCode(student.getCurrentYearCode())
                .currentSemester(student.getCurrentSemester())
                .currentCgpa(finalCgpa)"""

replacement = """.currentYearCode(student.getCurrentYearCode())
                .currentSemester(student.getCurrentSemester())
                .division(student.getDivision())
                .academicYear("AY 2025-2026")
                .currentCgpa(finalCgpa)"""

content = content.replace(target, replacement)

with open(path, 'w', encoding='utf-8') as f:
    f.write(content)

print("Updated StudentAcademicServiceImpl.java successfully!")

