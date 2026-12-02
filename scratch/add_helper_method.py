with open('backend/src/main/java/com/no_student_left_behind/backend/service/impl/TeachingAllocationServiceImpl.java', 'r', encoding='utf-8') as f:
    code = f.read()

helper = """
    private String getYearCodeForSemester(int sem) {
        if (sem <= 2) return "FE";
        if (sem <= 4) return "SE";
        if (sem <= 6) return "TE";
        return "BE";
    }
}
"""

last_brace = code.rfind('}')
if last_brace != -1:
    code = code[:last_brace] + helper

with open('backend/src/main/java/com/no_student_left_behind/backend/service/impl/TeachingAllocationServiceImpl.java', 'w', encoding='utf-8') as f:
    f.write(code)

print("Added getYearCodeForSemester to TeachingAllocationServiceImpl!")

