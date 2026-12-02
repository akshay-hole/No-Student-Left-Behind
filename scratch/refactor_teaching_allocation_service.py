path = 'backend/src/main/java/com/no_student_left_behind/backend/service/impl/TeachingAllocationServiceImpl.java'
with open(path, 'r', encoding='utf-8') as f:
    content = f.read()

# 1. Add import
if 'import com.no_student_left_behind.backend.config.InstitutionalPolicyProperties;' not in content:
    content = content.replace("import com.no_student_left_behind.backend.service.TeachingAllocationService;",
                              "import com.no_student_left_behind.backend.service.TeachingAllocationService;\nimport com.no_student_left_behind.backend.config.InstitutionalPolicyProperties;")

# 2. Add field
if 'policyProperties' not in content:
    content = content.replace("private final com.no_student_left_behind.backend.service.StudentAcademicService studentAcademicService;",
                              "private final com.no_student_left_behind.backend.service.StudentAcademicService studentAcademicService;\n    private final InstitutionalPolicyProperties policyProperties;")

# 3. remThreshold
old_rem = """        double remThreshold = (scheme != null && scheme.getRemediationThresholdPercentage() != null)
                ? scheme.getRemediationThresholdPercentage().doubleValue()
                : 50.0;"""
new_rem = """        double remThreshold = (scheme != null && scheme.getRemediationThresholdPercentage() != null)
                ? scheme.getRemediationThresholdPercentage().doubleValue()
                : policyProperties.getGapRemediationThresholdPercentage();"""
content = content.replace(old_rem, new_rem)

# 4. maxMarks calculation
old_max = """            double max = request.getMaxMarks() > 0 
                    ? request.getMaxMarks() 
                    : (comp != null ? comp.getMaxRawMarks().doubleValue() : 25.0);"""
new_max = """            double max;
            if (request.getMaxMarks() > 0) {
                max = request.getMaxMarks();
            } else if (comp != null && comp.getMaxRawMarks() != null) {
                max = comp.getMaxRawMarks().doubleValue();
            } else {
                throw new IllegalArgumentException("Maximum marks not configured for assessment component: " + request.getExamType());
            }"""
content = content.replace(old_max, new_max)

# 5. division & academic year defaults
old_div = """                .division(a != null ? a.getDivision() : "Div A")
                .academicYear(a != null ? a.getAcademicYear() : "AY 2025-2026")"""
new_div = """                .division(a != null ? a.getDivision() : null)
                .academicYear(a != null ? a.getAcademicYear() : null)"""
content = content.replace(old_div, new_div)

with open(path, 'w', encoding='utf-8') as f:
    f.write(content)

print("Successfully refactored TeachingAllocationServiceImpl.java!")

