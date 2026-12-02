import re

# 1. Update DataInitializerService interface
dis_path = 'backend/src/main/java/com/no_student_left_behind/backend/service/DataInitializerService.java'
with open(dis_path, 'r', encoding='utf-8') as f:
    dis_code = f.read()

if 'seedStudentExamScores' not in dis_code:
    dis_code = dis_code.replace(
        '    void resetAndSeedAllData();',
        '    void resetAndSeedAllData();\n    void seedStudentExamScores(String username);\n    void seedHistoricalExamScoresIfEmpty();'
    )
    with open(dis_path, 'w', encoding='utf-8') as f:
        f.write(dis_code)
    print("Updated DataInitializerService.java")

# 2. Update AdminController to add the endpoint
admin_path = 'backend/src/main/java/com/no_student_left_behind/backend/controller/AdminController.java'
with open(admin_path, 'r', encoding='utf-8') as f:
    admin_code = f.read()

endpoint_code = """    @PostMapping("/seed-student-scores/{username}")
    public ResponseEntity<Map<String, Object>> seedStudentScores(@PathVariable String username) {
        dataInitializerService.seedStudentExamScores(username);
        return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Historical exam marks seeded across all 4 years for student: " + username
        ));
    }
"""

if 'seed-student-scores' not in admin_code:
    admin_code = admin_code.replace(
        '    @PostMapping("/reset-and-seed")',
        endpoint_code + "\n    @PostMapping(\"/reset-and-seed\")"
    )
    with open(admin_path, 'w', encoding='utf-8') as f:
        f.write(admin_code)
    print("Updated AdminController.java")

print("Seeder interfaces prepared.")

