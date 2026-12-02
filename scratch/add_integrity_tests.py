with open('backend/src/test/java/com/no_student_left_behind/backend/StudentAcademicFoundationAndHistoryTest.java', 'r', encoding='utf-8') as f:
    code = f.read()

# Add AssignedMicroTaskRepository import and injection
if 'AssignedMicroTaskRepository' not in code:
    code = code.replace('    @Autowired\n    private SyllabusTopicRepository syllabusTopicRepository;',
                        '    @Autowired\n    private SyllabusTopicRepository syllabusTopicRepository;\n\n    @Autowired\n    private AssignedMicroTaskRepository assignedMicroTaskRepository;')

# Add the 3 new tests before closing brace
new_tests = """
    // ==========================================
    // 7. Read-Only Integrity (No Database Mutations on GET)
    // ==========================================

    @Test
    @DisplayName("Read operation on longitudinal history does not mutate database records")
    void testReadOnlyAcademicHistoryDoesNotMutateDatabase() throws Exception {
        long enrollmentCountBefore = subjectEnrollmentRepository.count();
        long recordCountBefore = academicRecordRepository.count();

        mockMvc.perform(get("/api/v1/students/academic-history")
                        .header("Authorization", "Bearer " + student1Token))
                .andExpect(status().isOk());

        long enrollmentCountAfter = subjectEnrollmentRepository.count();
        long recordCountAfter = academicRecordRepository.count();

        assertEquals(enrollmentCountBefore, enrollmentCountAfter, "GET /academic-history must not insert new subject enrollments!");
        assertEquals(recordCountBefore, recordCountAfter, "GET /academic-history must not insert new academic records!");
    }

    @Test
    @DisplayName("Faculty exam tracker GET request is strictly read-only and does not persist phantom tasks")
    void testExamTrackerDoesNotMutateTasksOnRead() throws Exception {
        List<Subject> subjects = subjectRepository.findByDepartmentWithSemesterAndYear(student1.getBranch());
        if (subjects.isEmpty()) {
            subjects = subjectRepository.findAllWithSemesterAndYear();
        }
        assertFalse(subjects.isEmpty());
        Subject subject = subjects.get(0);

        long taskCountBefore = assignedMicroTaskRepository.count();

        mockMvc.perform(get("/api/v1/faculty/exam-tracker")
                        .param("subjectId", subject.getId().toString())
                        .param("examType", "UNIT_TEST_1")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        long taskCountAfter = assignedMicroTaskRepository.count();
        assertEquals(taskCountBefore, taskCountAfter, "GET /faculty/exam-tracker must not mutate assigned_micro_tasks!");
    }

    @Test
    @DisplayName("Student exam assessments endpoint returns dynamic assessment components for enrolled subjects")
    void testStudentExamAssessmentsDynamicComponents() throws Exception {
        mockMvc.perform(get("/api/v1/students/exam-assessments")
                        .header("Authorization", "Bearer " + student1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", not(empty())))
                .andExpect(jsonPath("$[0].subjectCode", notNullValue()))
                .andExpect(jsonPath("$[0].examType", notNullValue()))
                .andExpect(jsonPath("$[0].examDisplayName", notNullValue()));
    }
}
"""

last_brace = code.rfind('}')
if last_brace != -1:
    code = code[:last_brace] + new_tests

with open('backend/src/test/java/com/no_student_left_behind/backend/StudentAcademicFoundationAndHistoryTest.java', 'w', encoding='utf-8') as f:
    f.write(code)

print("Updated StudentAcademicFoundationAndHistoryTest.java with read-only integrity tests!")

