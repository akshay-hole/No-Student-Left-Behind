with open('backend/src/main/java/com/no_student_left_behind/backend/service/impl/DataInitializerServiceImpl.java', 'r', encoding='utf-8') as f:
    code = f.read()

code = code.replace('            seedFacultyAssignmentsIfEmpty();\n            seedHistoricalExamScoresIfEmpty();',
                    '            seedFacultyAssignmentsIfEmpty();')

with open('backend/src/main/java/com/no_student_left_behind/backend/service/impl/DataInitializerServiceImpl.java', 'w', encoding='utf-8') as f:
    f.write(code)

print("Removed seedHistoricalExamScoresIfEmpty from run() in DataInitializerServiceImpl.java!")

