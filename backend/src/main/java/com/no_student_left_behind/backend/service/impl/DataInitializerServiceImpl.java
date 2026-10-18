package com.no_student_left_behind.backend.service.impl;

import com.no_student_left_behind.backend.entity.*;
import com.no_student_left_behind.backend.repository.*;
import com.no_student_left_behind.backend.service.DataInitializerService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Slf4j
public class DataInitializerServiceImpl implements DataInitializerService, CommandLineRunner {

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final FacultyProfileRepository facultyProfileRepository;
    private final AcademicYearRepository academicYearRepository;
    private final SemesterRepository semesterRepository;
    private final SubjectRepository subjectRepository;
    private final SyllabusTopicRepository syllabusTopicRepository;
    private final StudentWeakTopicRepository weakTopicRepository;
    private final AssignedMicroTaskRepository microTaskRepository;
    private final LearningOpportunityRepository opportunityRepository;
    private final StudentOpportunityRecommendationRepository recommendationRepository;
    private final AdvisoryPointsLedgerRepository pointsLedgerRepository;
    private final CareerGuidanceRecordRepository careerRepository;
    private final DiagnosticQuizRepository quizRepository;
    private final DiagnosticQuestionRepository questionRepository;
    private final DepartmentRepository departmentRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void initializeData() {
        run();
    }

    @Override
    @Transactional
    public void run(String... args) {
        log.info("Starting JIT Academic System Data Initialization...");

        // 1. Roles
        Role studentRole = roleRepository.findByName(RoleName.ROLE_STUDENT)
                .orElseGet(() -> roleRepository.save(Role.builder().name(RoleName.ROLE_STUDENT).build()));
        Role facultyRole = roleRepository.findByName(RoleName.ROLE_FACULTY)
                .orElseGet(() -> roleRepository.save(Role.builder().name(RoleName.ROLE_FACULTY).build()));
        Role adminRole = roleRepository.findByName(RoleName.ROLE_ADMIN)
                .orElseGet(() -> roleRepository.save(Role.builder().name(RoleName.ROLE_ADMIN).build()));

        // Guarantee requested 1 Admin, 5 Faculties, 10 Students, and 5 Departments are provisioned
        seedInstitutionStructure(studentRole, facultyRole, adminRole);

        // Check if syllabus already seeded
        if (subjectRepository.count() > 0) {
            log.info("Academic syllabus already seeded. Core initialization complete.");
            return;
        }

        // 2. Academic Year & Semester
        AcademicYear academicYear = academicYearRepository.save(
                AcademicYear.builder()
                        .code("TE")
                        .name("Third Year B.Tech (2025-26)")
                        .build()
        );

        Semester sem5 = semesterRepository.save(
                Semester.builder()
                        .academicYear(academicYear)
                        .semesterNumber(5)
                        .termType("ODD")
                        .build()
        );

        // 3. Faculty User & Profile
        User facultyUser = userRepository.save(
                User.builder()
                        .username("prof.kulkarni")
                        .email("dr.kulkarni@jit.edu.in")
                        .passwordHash(passwordEncoder.encode("password123"))
                        .firstName("Dr. Ramesh")
                        .lastName("Kulkarni")
                        .phoneNumber("+91 9823011223")
                        .isActive(true)
                        .roles(Set.of(facultyRole))
                        .build()
        );

        FacultyProfile facultyProfile = facultyProfileRepository.save(
                FacultyProfile.builder()
                        .user(facultyUser)
                        .employeeCode("JIT-FAC-042")
                        .department("Computer Engineering")
                        .designation("Associate Professor & Head of Systems")
                        .build()
        );

        // 4. Student User & Profile (Ananya Sharma)
        User ananyaUser = userRepository.save(
                User.builder()
                        .username("ananya")
                        .email("ananya.sharma@jit.edu.in")
                        .passwordHash(passwordEncoder.encode("password123"))
                        .firstName("Ananya")
                        .lastName("Sharma")
                        .phoneNumber("+91 9876543210")
                        .isActive(true)
                        .roles(Set.of(studentRole))
                        .build()
        );

        StudentProfile ananyaProfile = studentProfileRepository.save(
                StudentProfile.builder()
                        .user(ananyaUser)
                        .rollNumber("23CS1042")
                        .branch("Computer Science & Engineering")
                        .currentYearCode("TE")
                        .currentSemester(5)
                        .division("A")
                        .admissionYear(2023)
                        .graduationYearExpected(2027)
                        .totalAdvisoryPoints(680)
                        .currentCgpa(8.42)
                        .build()
        );

        // 5. Admin User
        userRepository.save(
                User.builder()
                        .username("admin")
                        .email("admin@jit.edu.in")
                        .passwordHash(passwordEncoder.encode("password123"))
                        .firstName("JIT")
                        .lastName("Administrator")
                        .isActive(true)
                        .roles(Set.of(adminRole))
                        .build()
        );

        // 6. Subjects for TE Sem 5
        Subject osSubject = subjectRepository.save(
                Subject.builder()
                        .code("CS501")
                        .name("Operating Systems")
                        .semester(sem5)
                        .department("Computer Science & Engineering")
                        .credits(4)
                        .build()
        );

        Subject dsaSubject = subjectRepository.save(
                Subject.builder()
                        .code("CS502")
                        .name("Data Structures & Algorithms")
                        .semester(sem5)
                        .department("Computer Science & Engineering")
                        .credits(4)
                        .build()
        );

        Subject dbmsSubject = subjectRepository.save(
                Subject.builder()
                        .code("CS503")
                        .name("Database Management Systems")
                        .semester(sem5)
                        .department("Computer Science & Engineering")
                        .credits(4)
                        .build()
        );

        Subject cnSubject = subjectRepository.save(
                Subject.builder()
                        .code("CS504")
                        .name("Computer Networks")
                        .semester(sem5)
                        .department("Computer Science & Engineering")
                        .credits(3)
                        .build()
        );

        Subject mathSubject = subjectRepository.save(
                Subject.builder()
                        .code("CS505")
                        .name("Discrete Mathematics")
                        .semester(sem5)
                        .department("Computer Science & Engineering")
                        .credits(3)
                        .build()
        );

        Subject psSubject = subjectRepository.save(
                Subject.builder()
                        .code("CS506")
                        .name("Problem Solving & Competitive Programming")
                        .semester(sem5)
                        .department("Computer Science & Engineering")
                        .credits(2)
                        .build()
        );

        // 7. Topics and Prerequisite Linkage (SE -> TE thread!)
        SyllabusTopic sePointersTopic = syllabusTopicRepository.save(
                SyllabusTopic.builder()
                        .subject(dsaSubject)
                        .title("Pointers & Dynamic Memory Allocation")
                        .unitNumber(2)
                        .difficultyLevel("MEDIUM")
                        .prerequisiteTopic(null)
                        .build()
        );

        SyllabusTopic teVirtualMemory = syllabusTopicRepository.save(
                SyllabusTopic.builder()
                        .subject(osSubject)
                        .title("Virtual Memory & Paging")
                        .unitNumber(3)
                        .difficultyLevel("HARD")
                        .prerequisiteTopic(sePointersTopic) // Longitudinal linkage!
                        .build()
        );

        SyllabusTopic teDeadlock = syllabusTopicRepository.save(
                SyllabusTopic.builder()
                        .subject(osSubject)
                        .title("Deadlock Avoidance & Banker's Algorithm")
                        .unitNumber(2)
                        .difficultyLevel("MEDIUM")
                        .build()
        );

        SyllabusTopic teCacheLocality = syllabusTopicRepository.save(
                SyllabusTopic.builder()
                        .subject(osSubject)
                        .title("Cache Locality & Hierarchy")
                        .unitNumber(4)
                        .difficultyLevel("MEDIUM")
                        .build()
        );

        // 8. Diagnosed Student Weak Topics for Ananya
        weakTopicRepository.save(
                StudentWeakTopic.builder()
                        .studentProfile(ananyaProfile)
                        .subject(osSubject)
                        .topic(teVirtualMemory)
                        .masteryScore(42.0)
                        .severity("HIGH")
                        .rootCauseSummary("Pointer offset calculation gaps from SE Data Structures")
                        .isResolved(false)
                        .identifiedDate(LocalDate.now().minusDays(3))
                        .build()
        );

        weakTopicRepository.save(
                StudentWeakTopic.builder()
                        .studentProfile(ananyaProfile)
                        .subject(dsaSubject)
                        .topic(sePointersTopic)
                        .masteryScore(48.0)
                        .severity("HIGH")
                        .rootCauseSummary("Heap fragmentation & realloc mechanics")
                        .isResolved(false)
                        .identifiedDate(LocalDate.now().minusDays(5))
                        .build()
        );

        weakTopicRepository.save(
                StudentWeakTopic.builder()
                        .studentProfile(ananyaProfile)
                        .subject(osSubject)
                        .topic(teDeadlock)
                        .masteryScore(52.0)
                        .severity("MEDIUM")
                        .rootCauseSummary("Resource-allocation matrix analysis")
                        .isResolved(false)
                        .identifiedDate(LocalDate.now().minusDays(7))
                        .build()
        );

        weakTopicRepository.save(
                StudentWeakTopic.builder()
                        .studentProfile(ananyaProfile)
                        .subject(osSubject)
                        .topic(teCacheLocality)
                        .masteryScore(58.0)
                        .severity("MEDIUM")
                        .rootCauseSummary("Matrix stride order cache miss effects")
                        .isResolved(false)
                        .identifiedDate(LocalDate.now().minusDays(10))
                        .build()
        );

        // 9. Assigned Micro-Tasks
        microTaskRepository.save(
                AssignedMicroTask.builder()
                        .studentProfile(ananyaProfile)
                        .subject(osSubject)
                        .topic(teVirtualMemory)
                        .title("Complete Virtual Memory diagnostic quiz")
                        .description("Test conceptual understanding of page table walks, TLBs, and multi-level paging.")
                        .category("QUIZ")
                        .priority("HIGH")
                        .dueDate(LocalDate.now())
                        .dueTimeStr("Today, 5:00 PM")
                        .pointsReward(50)
                        .status("PENDING")
                        .build()
        );

        microTaskRepository.save(
                AssignedMicroTask.builder()
                        .studentProfile(ananyaProfile)
                        .subject(dbmsSubject)
                        .title("Review B-Tree indexing in DBMS Module 3")
                        .description("Understand fan-out ratio, disk seek minimization, and range search mechanics.")
                        .category("READING")
                        .priority("MEDIUM")
                        .dueDate(LocalDate.now().plusDays(1))
                        .dueTimeStr("Tomorrow, 11:59 PM")
                        .pointsReward(35)
                        .status("PENDING")
                        .build()
        );

        microTaskRepository.save(
                AssignedMicroTask.builder()
                        .studentProfile(ananyaProfile)
                        .subject(psSubject)
                        .title("Solve 3 LeetCode problems on Dynamic Programming")
                        .description("Master tabulation and space-optimization for 1D and 2D grid DP problems.")
                        .category("CODING")
                        .priority("MEDIUM")
                        .dueDate(LocalDate.now().plusDays(3))
                        .dueTimeStr("15 Nov, 8:00 PM")
                        .pointsReward(45)
                        .status("PENDING")
                        .build()
        );

        microTaskRepository.save(
                AssignedMicroTask.builder()
                        .studentProfile(ananyaProfile)
                        .subject(cnSubject)
                        .title("Submit Computer Networks TCP/IP handshake lab")
                        .description("Wireshark capture analysis of 3-way handshake and packet retransmissions.")
                        .category("LAB")
                        .priority("LOW")
                        .dueDate(LocalDate.now().plusDays(4))
                        .dueTimeStr("16 Nov, 5:00 PM")
                        .pointsReward(30)
                        .status("PENDING")
                        .build()
        );

        // 10. Learning Opportunities
        LearningOpportunity nptelOp = opportunityRepository.save(
                LearningOpportunity.builder()
                        .title("NPTEL: Advanced Operating Systems & Kernel Design")
                        .provider("NPTEL (IIT Madras)")
                        .category("CERTIFICATION")
                        .domain("Systems & Infrastructure")
                        .description("Comprehensive 12-week government-certified course on modern Linux kernels, scheduling, and memory management.")
                        .badgeText("FREE ENROLLMENT")
                        .externalUrl("https://nptel.ac.in")
                        .deadlineDate(LocalDate.now().plusDays(16))
                        .deadlineStr("Closes Nov 28, 2025")
                        .advisoryPointsReward(100)
                        .isActive(true)
                        .build()
        );

        LearningOpportunity msftOp = opportunityRepository.save(
                LearningOpportunity.builder()
                        .title("Microsoft Certified: Azure Fundamentals (AZ-900)")
                        .provider("Microsoft")
                        .category("CERTIFICATION")
                        .domain("Cloud Architecture")
                        .description("Industry-standard cloud certification covering IaaS, PaaS, SaaS, security, and global infrastructure.")
                        .badgeText("50% STUDENT VOUCHER")
                        .externalUrl("https://learn.microsoft.com")
                        .deadlineDate(LocalDate.now().plusDays(28))
                        .deadlineStr("Closes Dec 10, 2025")
                        .advisoryPointsReward(120)
                        .isActive(true)
                        .build()
        );

        LearningOpportunity gcpOp = opportunityRepository.save(
                LearningOpportunity.builder()
                        .title("Google Cloud Career Practitioner Track 2025")
                        .provider("Google Cloud")
                        .category("CERTIFICATION")
                        .domain("Distributed Systems")
                        .description("Hands-on labs on Google Cloud compute engines, Kubernetes orchestration, and BigQuery data pipelines.")
                        .badgeText("FACULTY SPONSORED")
                        .externalUrl("https://cloud.google.com")
                        .deadlineDate(LocalDate.now().plusDays(33))
                        .deadlineStr("Closes Dec 15, 2025")
                        .advisoryPointsReward(150)
                        .isActive(true)
                        .build()
        );

        // Recommendations
        recommendationRepository.save(
                StudentOpportunityRecommendation.builder()
                        .studentProfile(ananyaProfile)
                        .opportunity(nptelOp)
                        .matchScore(96.0)
                        .matchRationale("Directly strengthens your Operating Systems and Virtual Memory core concepts.")
                        .status("RECOMMENDED")
                        .build()
        );

        recommendationRepository.save(
                StudentOpportunityRecommendation.builder()
                        .studentProfile(ananyaProfile)
                        .opportunity(msftOp)
                        .matchScore(92.0)
                        .matchRationale("Complements your high Problem Solving score with production cloud architecture skills.")
                        .status("RECOMMENDED")
                        .build()
        );

        recommendationRepository.save(
                StudentOpportunityRecommendation.builder()
                        .studentProfile(ananyaProfile)
                        .opportunity(gcpOp)
                        .matchScore(89.0)
                        .matchRationale("Provides applied systems and containerization practice.")
                        .status("RECOMMENDED")
                        .build()
        );

        // 11. Advisory Points Ledger
        pointsLedgerRepository.save(
                AdvisoryPointsLedger.builder()
                        .studentProfile(ananyaProfile)
                        .pointsDelta(50)
                        .runningBalance(505)
                        .activityType("MICRO_TASK_COMPLETION")
                        .referenceId("TASK-HIST-1")
                        .description("Solved 'Page Replacement Algorithms Simulation' (+50 points)")
                        .recordedAt(LocalDateTime.now().minusHours(2))
                        .build()
        );

        pointsLedgerRepository.save(
                AdvisoryPointsLedger.builder()
                        .studentProfile(ananyaProfile)
                        .pointsDelta(75)
                        .runningBalance(580)
                        .activityType("REASSESSMENT_IMPROVEMENT")
                        .referenceId("REASSESS-HIST-1")
                        .description("Retook Pointers & References diagnostic (+75 points)")
                        .recordedAt(LocalDateTime.now().minusDays(1))
                        .build()
        );

        pointsLedgerRepository.save(
                AdvisoryPointsLedger.builder()
                        .studentProfile(ananyaProfile)
                        .pointsDelta(100)
                        .runningBalance(680)
                        .activityType("OPPORTUNITY_ENROLL")
                        .referenceId("OPP-HIST-1")
                        .description("Enrolled in NPTEL Advanced Operating Systems (+100 points)")
                        .recordedAt(LocalDateTime.now().minusDays(3))
                        .build()
        );

        // 12. Career Guidance
        careerRepository.save(
                CareerGuidanceRecord.builder()
                        .studentProfile(ananyaProfile)
                        .targetRole("Systems Software Engineer & Cloud Architect")
                        .readinessScore(72.5)
                        .primaryStrengths("Data Structures & Algorithms, Operating Systems Concepts, Problem Solving (82%)")
                        .criticalGaps("Computer Networks Sockets, Advanced DBMS Indexing")
                        .longitudinalSummary("Outstanding progression from FE Engineering through SE Data Structures. Ananya shows exceptional aptitude in systems architecture and algorithmic reasoning.")
                        .recommendedNextMilestone("Target 800 advisory points by clearing the Virtual Memory reassessment and completing AZ-900 cloud practice labs.")
                        .build()
        );

        // 13. Diagnostic Quiz & Questions for OS
        DiagnosticQuiz osQuiz = quizRepository.save(
                DiagnosticQuiz.builder()
                        .title("Operating Systems: Virtual Memory & Paging Diagnostic")
                        .subject(osSubject)
                        .targetYearCode("TE")
                        .description("Diagnostic assessment evaluating translation lookaside buffers, multi-level paging, and address calculation.")
                        .durationMinutes(20)
                        .totalQuestions(3)
                        .isActive(true)
                        .build()
        );

        questionRepository.save(
                DiagnosticQuestion.builder()
                        .quiz(osQuiz)
                        .topic(teVirtualMemory)
                        .questionText("In a 32-bit virtual address space with 4 KB page sizes, how many bits are used for the page offset?")
                        .optionA("10 bits")
                        .optionB("12 bits")
                        .optionC("16 bits")
                        .optionD("20 bits")
                        .correctOption("B")
                        .explanation("4 KB = 2^12 bytes, so exactly 12 bits are needed for the page offset. The remaining 20 bits determine the page number.")
                        .difficultyLevel("MEDIUM")
                        .build()
        );

        questionRepository.save(
                DiagnosticQuestion.builder()
                        .quiz(osQuiz)
                        .topic(teVirtualMemory)
                        .questionText("What problem occurs when the CPU spends more time paging than executing processes?")
                        .optionA("Deadlock")
                        .optionB("Starvation")
                        .optionC("Thrashing")
                        .optionD("Belady's Anomaly")
                        .correctOption("C")
                        .explanation("Thrashing happens when the total working sets of active processes exceed available physical frames, causing continuous page faults.")
                        .difficultyLevel("EASY")
                        .build()
        );

        questionRepository.save(
                DiagnosticQuestion.builder()
                        .quiz(osQuiz)
                        .topic(sePointersTopic)
                        .questionText("Which mechanism directly translates virtual page numbers to physical frame numbers in hardware?")
                        .optionA("Translation Lookaside Buffer (TLB)")
                        .optionB("Memory Management Unit (MMU) Register")
                        .optionC("Disk Controller Buffer")
                        .optionD("L3 CPU Cache")
                        .correctOption("A")
                        .explanation("The TLB is a high-speed associative hardware cache specifically designed to store recent virtual-to-physical address mappings.")
                        .difficultyLevel("MEDIUM")
                        .build()
        );

        log.info("JIT Academic System Data Initialization Complete! Ready for demo.");
    }

    private void seedInstitutionStructure(Role studentRole, Role facultyRole, Role adminRole) {
        // 1. Seed 5 Departments
        seedDepartment("Computer Engineering", "COMP", "Dr. Ramesh Kulkarni", 120);
        seedDepartment("Information Technology", "IT", "Dr. Neha Sharma", 120);
        seedDepartment("Artificial Intelligence & Data Science", "AIDS", "Prof. Rajesh Patil", 60);
        seedDepartment("Electronics & Telecommunication", "ENTC", "Dr. Sunita Deshmukh", 120);
        seedDepartment("Robotics and Automation", "ROBO", "Dr. Vivek Joshi", 60);

        // 2. Seed 1 Super Admin
        if (userRepository.findByUsername("admin").isEmpty()) {
            userRepository.save(User.builder()
                    .username("admin")
                    .email("admin@jit.edu.in")
                    .passwordHash(passwordEncoder.encode("password123"))
                    .firstName("JIT")
                    .lastName("Administrator")
                    .phoneNumber("+91 9800000001")
                    .isActive(true)
                    .roles(Set.of(adminRole))
                    .build());
            log.info("Seeded Admin: admin / password123");
        }

        // 3. Seed 5 Faculties across departments
        seedFaculty("prof.kulkarni", "dr.kulkarni@jit.edu.in", "Dr. Ramesh", "Kulkarni", "Computer Engineering", "JIT-FAC-001", "Professor & Head of Systems", facultyRole);
        seedFaculty("prof.sharma", "dr.sharma@jit.edu.in", "Dr. Neha", "Sharma", "Information Technology", "JIT-FAC-002", "Associate Professor & HOD", facultyRole);
        seedFaculty("prof.patil", "prof.patil@jit.edu.in", "Prof. Rajesh", "Patil", "Artificial Intelligence & Data Science", "JIT-FAC-003", "Assistant Professor & Mentorship Lead", facultyRole);
        seedFaculty("prof.deshmukh", "dr.deshmukh@jit.edu.in", "Dr. Sunita", "Deshmukh", "Electronics & Telecommunication", "JIT-FAC-004", "Professor & Academic Dean", facultyRole);
        seedFaculty("prof.joshi", "dr.joshi@jit.edu.in", "Dr. Vivek", "Joshi", "Robotics and Automation", "JIT-FAC-005", "Associate Professor & Robotics Lab Lead", facultyRole);

        // 4. Seed 10 Students across departments
        seedStudent("ananya", "ananya.sharma@jit.edu.in", "Ananya", "Sharma", "23CS1042", "Computer Engineering", "TE", 5, 680, 8.42, studentRole);
        seedStudent("rohit_v", "rohit.verma@jit.edu.in", "Rohit", "Verma", "24CS1015", "Computer Engineering", "SE", 3, 280, 7.85, studentRole);
        seedStudent("aarav_p", "aarav.patel@jit.edu.in", "Aarav", "Patel", "25CS1001", "Computer Engineering", "FE", 1, 100, 8.10, studentRole);
        seedStudent("sneha_k", "sneha.kulkarni@jit.edu.in", "Sneha", "Kulkarni", "23IT1020", "Information Technology", "TE", 5, 590, 8.55, studentRole);
        seedStudent("priya_s", "priya.singh@jit.edu.in", "Priya", "Singh", "24IT1008", "Information Technology", "SE", 3, 210, 6.40, studentRole);
        seedStudent("aditya_m", "aditya.more@jit.edu.in", "Aditya", "More", "23AI1005", "Artificial Intelligence & Data Science", "TE", 5, 520, 7.90, studentRole);
        seedStudent("isha_g", "isha.gupta@jit.edu.in", "Isha", "Gupta", "24AI1012", "Artificial Intelligence & Data Science", "SE", 3, 180, 6.20, studentRole);
        seedStudent("vikram_r", "vikram.rao@jit.edu.in", "Vikram", "Rao", "23ET1011", "Electronics & Telecommunication", "TE", 5, 610, 8.30, studentRole);
        seedStudent("tanmay_j", "tanmay.joshi@jit.edu.in", "Tanmay", "Joshi", "25RO1002", "Robotics and Automation", "FE", 1, 100, 8.00, studentRole);
        seedStudent("akshay_h", "akshay.hole@jit.edu.in", "Akshay", "Hole", "25RO1001", "Robotics and Automation", "FE", 1, 100, 8.60, studentRole);
    }

    private void seedDepartment(String name, String code, String hodName, int intake) {
        if (!departmentRepository.existsByCode(code) && !departmentRepository.existsByName(name)) {
            departmentRepository.save(Department.builder()
                    .name(name)
                    .code(code)
                    .hodName(hodName)
                    .description("Department of " + name + " at Jawahar Institute of Technology")
                    .intakeCapacity(intake)
                    .isActive(true)
                    .build());
            log.info("Seeded Department: {} ({})", name, code);
        }
    }

    private void seedFaculty(String username, String email, String first, String last, String dept, String empCode, String designation, Role facultyRole) {
        if (userRepository.findByUsername(username).isEmpty()) {
            User u = userRepository.save(User.builder()
                    .username(username)
                    .email(email)
                    .passwordHash(passwordEncoder.encode("password123"))
                    .firstName(first)
                    .lastName(last)
                    .phoneNumber("+91 98200" + String.format("%05d", Math.abs(username.hashCode() % 100000)))
                    .isActive(true)
                    .roles(Set.of(facultyRole))
                    .build());

            facultyProfileRepository.save(FacultyProfile.builder()
                    .user(u)
                    .employeeCode(empCode)
                    .department(dept)
                    .designation(designation)
                    .build());
            log.info("Seeded Faculty: {} ({}) - {}", username, empCode, dept);
        }
    }

    private void seedStudent(String username, String email, String first, String last, String rollNumber, String branch, String yearCode, int sem, int points, double cgpa, Role studentRole) {
        if (userRepository.findByUsername(username).isEmpty()) {
            User u = userRepository.save(User.builder()
                    .username(username)
                    .email(email)
                    .passwordHash(passwordEncoder.encode("password123"))
                    .firstName(first)
                    .lastName(last)
                    .phoneNumber("+91 97200" + String.format("%05d", Math.abs(username.hashCode() % 100000)))
                    .isActive(true)
                    .roles(Set.of(studentRole))
                    .build());

            studentProfileRepository.save(StudentProfile.builder()
                    .user(u)
                    .rollNumber(rollNumber)
                    .branch(branch)
                    .currentYearCode(yearCode)
                    .currentSemester(sem)
                    .division("A")
                    .admissionYear(2025 - (sem / 2))
                    .graduationYearExpected(2025 + (8 - sem) / 2)
                    .totalAdvisoryPoints(points)
                    .currentCgpa(cgpa)
                    .build());
            log.info("Seeded Student: {} ({}) - {}", username, rollNumber, branch);
        }
    }
}
