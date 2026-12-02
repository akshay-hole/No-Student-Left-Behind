import re

# 1. Patch DashboardServiceImpl.java
p_dash = r"backend/src/main/java/com/no_student_left_behind/backend/service/impl/DashboardServiceImpl.java"
with open(p_dash, "r", encoding="utf-8") as f:
    c_dash = f.read().replace("\r\n", "\n")

c_dash = c_dash.replace(
    'String studentName = user != null ? (user.getFirstName() + " " + user.getLastName()) : "Ananya Sharma";',
    'String studentName = user != null ? (user.getFirstName() + " " + user.getLastName()).trim() : ("Student " + profile.getRollNumber());'
)

# Remove buildFallbackDashboardDto
fallback_method_pattern = r"private DashboardSummaryDto buildFallbackDashboardDto\(\) \{[\s\S]*?\n    \}"
c_dash = re.sub(fallback_method_pattern, "", c_dash)

with open(p_dash, "w", encoding="utf-8") as f:
    f.write(c_dash)
print("DashboardServiceImpl updated!")

# 2. Patch AuthController.java
p_auth = r"backend/src/main/java/com/no_student_left_behind/backend/controller/AuthController.java"
with open(p_auth, "r", encoding="utf-8") as f:
    c_auth = f.read().replace("\r\n", "\n")

c_auth = c_auth.replace(
    '''        if (userDetails == null) {
            return ResponseEntity.ok(Map.of(
                    "authenticated", false,
                    "defaultDemoUser", "ananya"
            ));
        }''',
    '''        if (userDetails == null) {
            return ResponseEntity.ok(Map.of(
                    "authenticated", false
            ));
        }'''
)

with open(p_auth, "w", encoding="utf-8") as f:
    f.write(c_auth)
print("AuthController updated!")

# 3. Patch FacultyController.java (remove "prof.kulkarni" fallbacks)
p_fac = r"backend/src/main/java/com/no_student_left_behind/backend/controller/FacultyController.java"
with open(p_fac, "r", encoding="utf-8") as f:
    c_fac = f.read().replace("\r\n", "\n")

c_fac = c_fac.replace(
    'String username = userDetails != null ? userDetails.getUsername() : "prof.kulkarni";',
    '''if (userDetails == null) {
            throw new org.springframework.security.access.AccessDeniedException("Authenticated faculty principal required.");
        }
        String username = userDetails.getUsername();'''
)

with open(p_fac, "w", encoding="utf-8") as f:
    f.write(c_fac)
print("FacultyController updated!")

# 4. Patch FacultyServiceImpl.java
p_fac_s = r"backend/src/main/java/com/no_student_left_behind/backend/service/impl/FacultyServiceImpl.java"
with open(p_fac_s, "r", encoding="utf-8") as f:
    c_fac_s = f.read().replace("\r\n", "\n")

c_fac_s = c_fac_s.replace(
    'Double cgpa = sp.getCurrentCgpa() != null ? sp.getCurrentCgpa() : 7.5;',
    'Double cgpa = sp.getCurrentCgpa();'
)
c_fac_s = c_fac_s.replace(
    'String riskLevel = cgpa < 6.5 ? "High" : (cgpa < 8.0 ? "Moderate" : "Low");',
    'String riskLevel = cgpa != null ? (cgpa < 6.5 ? "High" : (cgpa < 8.0 ? "Moderate" : "Low")) : "Unassessed";'
)
c_fac_s = c_fac_s.replace(
    '.division(sp.getDivision() != null ? sp.getDivision() : "A")',
    '.division(sp.getDivision())'
)

# In enrollStudent
c_fac_s = c_fac_s.replace(
    '''.division("A")
                .admissionYear(2024)
                .graduationYearExpected(2028)
                .totalAdvisoryPoints(100)
                .currentCgpa(8.00)''',
    '''.division(request.getDivision())
                .admissionYear(java.time.LocalDate.now().getYear())
                .graduationYearExpected(java.time.LocalDate.now().getYear() + 4)
                .totalAdvisoryPoints(0)
                .currentCgpa(null)'''
)

with open(p_fac_s, "w", encoding="utf-8") as f:
    f.write(c_fac_s)
print("FacultyServiceImpl updated!")

# 5. Patch AssessmentServiceImpl.java
p_asm = r"backend/src/main/java/com/no_student_left_behind/backend/service/impl/AssessmentServiceImpl.java"
with open(p_asm, "r", encoding="utf-8") as f:
    c_asm = f.read().replace("\r\n", "\n")

c_asm = c_asm.replace(
    '''        if (topic == null) {
            topic = syllabusTopicRepository.findAll().stream().findFirst().orElse(null);
        }''',
    '''        if (topic == null) {
            throw new IllegalArgumentException("Syllabus topic not found with ID: " + topicId);
        }'''
)

with open(p_asm, "w", encoding="utf-8") as f:
    f.write(c_asm)
print("AssessmentServiceImpl updated!")

