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
import java.util.*;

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
    private final FacultySubjectAssignmentRepository facultySubjectAssignmentRepository;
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

        // 2. Guarantee 1 Admin, 5 Faculties, 10 Students, and 5 Departments
        seedInstitutionStructure(studentRole, facultyRole, adminRole);

        // 3. Guarantee Comprehensive 4-Year College Curriculum & Multi-Semester Faculty Allocations
        seedAllSemestersAndAllocations();

        // 4. Guarantee Diagnostic Baseline for Student Dashboard
        seedAnanyaDashboardDiagnostics();

        log.info("JIT Academic System Initialization Complete! All 4 Academic Years, 8 Semesters, Subjects, and Faculty Teaching Allocations Ready.");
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

        // 4. Seed 10 Students across departments (FE to BE)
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

    private void seedAllSemestersAndAllocations() {
        // 1. Seed Academic Years FE, SE, TE, BE
        AcademicYear fe = getOrCreateAcademicYear("FE", "First Year B.Tech");
        AcademicYear se = getOrCreateAcademicYear("SE", "Second Year B.Tech");
        AcademicYear te = getOrCreateAcademicYear("TE", "Third Year B.Tech");
        AcademicYear be = getOrCreateAcademicYear("BE", "Final Year B.Tech");

        // 2. Seed 8 Semesters
        Semester sem1 = getOrCreateSemester(fe, 1, "ODD");
        Semester sem2 = getOrCreateSemester(fe, 2, "EVEN");
        Semester sem3 = getOrCreateSemester(se, 3, "ODD");
        Semester sem4 = getOrCreateSemester(se, 4, "EVEN");
        Semester sem5 = getOrCreateSemester(te, 5, "ODD");
        Semester sem6 = getOrCreateSemester(te, 6, "EVEN");
        Semester sem7 = getOrCreateSemester(be, 7, "ODD");
        Semester sem8 = getOrCreateSemester(be, 8, "EVEN");

        // 3. Seed Realistic Degree Subjects across Semesters
        // FE (Sem 1 & 2)
        Subject pps = getOrCreateSubject("CS101", "Programming & Problem Solving (Python)", "Computer Engineering", sem1, 4);
        Subject math1 = getOrCreateSubject("MA101", "Engineering Mathematics I", "Computer Engineering", sem1, 4);
        Subject roboIntro = getOrCreateSubject("RO101", "Introduction to Robotics & Automation", "Robotics and Automation", sem1, 3);

        // SE (Sem 3 & 4 - 2nd Year)
        Subject dsa = getOrCreateSubject("CS301", "Data Structures & Algorithms", "Computer Engineering", sem3, 4);
        Subject coa = getOrCreateSubject("CS302", "Computer Organization & Architecture", "Computer Engineering", sem3, 4);
        Subject dbms = getOrCreateSubject("IT302", "Database Management Systems", "Information Technology", sem3, 4);
        Subject oopJava = getOrCreateSubject("AI301", "Object-Oriented Programming with Java", "Artificial Intelligence & Data Science", sem3, 4);
        Subject deld = getOrCreateSubject("ET301", "Digital Electronics & Logic Design", "Electronics & Telecommunication", sem3, 4);
        Subject sensors = getOrCreateSubject("RO301", "Sensors, Actuators & Signal Conditioning", "Robotics and Automation", sem3, 4);

        // TE (Sem 5 & 6 - 3rd Year)
        Subject os = getOrCreateSubject("CS501", "Operating Systems", "Computer Engineering", sem5, 4);
        Subject devops = getOrCreateSubject("CS502", "DevOps & Cloud Infrastructure", "Computer Engineering", sem5, 4);
        Subject cn = getOrCreateSubject("IT503", "Computer Networks & Security", "Information Technology", sem5, 4);
        Subject ml = getOrCreateSubject("AI501", "Machine Learning & Statistical Modeling", "Artificial Intelligence & Data Science", sem5, 4);
        Subject iot = getOrCreateSubject("ET502", "Embedded Systems & IoT Architectures", "Electronics & Telecommunication", sem5, 4);
        Subject kinematics = getOrCreateSubject("RO501", "Robot Kinematics & Dynamics", "Robotics and Automation", sem5, 4);

        // BE (Sem 7 & 8 - 4th Year)
        Subject distSys = getOrCreateSubject("CS701", "Distributed Systems & Cloud Computing", "Computer Engineering", sem7, 4);
        Subject deepLearning = getOrCreateSubject("AI701", "Deep Learning & Natural Language Processing", "Artificial Intelligence & Data Science", sem7, 4);
        Subject cyberSec = getOrCreateSubject("IT702", "Information & Cyber Security", "Information Technology", sem7, 4);
        Subject autoRobots = getOrCreateSubject("RO701", "Autonomous Mobile Robotics & Computer Vision", "Robotics and Automation", sem7, 4);

        // 4. Seed Detailed Syllabus Topics for Key Subjects
        // For CS301 (DSA)
        getOrCreateTopic(dsa, 1, "Arrays, Structures & Pointer Arithmetic", "MEDIUM");
        getOrCreateTopic(dsa, 2, "Stacks, Queues & Circular Buffers", "MEDIUM");
        getOrCreateTopic(dsa, 3, "Trees, Binary Search Trees & AVL Balancing", "HARD");
        getOrCreateTopic(dsa, 4, "Graphs, BFS/DFS & Shortest Path Algorithms", "HARD");
        getOrCreateTopic(dsa, 5, "Dynamic Programming & Greedy Strategies", "HARD");

        // For CS502 (DevOps)
        getOrCreateTopic(devops, 1, "Docker Containerization & Multi-Stage Builds", "MEDIUM");
        getOrCreateTopic(devops, 2, "CI/CD Automation Pipelines with GitHub Actions", "MEDIUM");
        getOrCreateTopic(devops, 3, "Kubernetes Architecture, Pods & Deployments", "HARD");
        getOrCreateTopic(devops, 4, "Infrastructure as Code with Terraform", "HARD");
        getOrCreateTopic(devops, 5, "Cloud Monitoring with Prometheus & Grafana", "MEDIUM");

        // For IT302 (DBMS)
        getOrCreateTopic(dbms, 1, "Relational Data Model & ER Diagrams", "EASY");
        getOrCreateTopic(dbms, 2, "Complex SQL Queries, Subqueries & Joins", "MEDIUM");
        getOrCreateTopic(dbms, 3, "Relational Normalization (1NF, 2NF, 3NF, BCNF)", "HARD");
        getOrCreateTopic(dbms, 4, "Transaction ACID Properties & Concurrency Control", "HARD");
        getOrCreateTopic(dbms, 5, "B-Trees & Hash Indexing Internals", "HARD");

        // For CS501 (OS)
        getOrCreateTopic(os, 1, "Process Synchronization, Mutex & Semaphores", "MEDIUM");
        getOrCreateTopic(os, 2, "CPU Scheduling & Banker's Deadlock Avoidance", "MEDIUM");
        SyllabusTopic teVirtualMemory = getOrCreateTopic(os, 3, "Virtual Memory, Paging & Page Replacement", "HARD");
        getOrCreateTopic(os, 4, "File Systems & Disk I/O Architecture", "MEDIUM");

        // 5. Seed Multi-Semester Teaching Allocations for the 5 Faculties
        // prof.kulkarni (COMP): SE Sem 3 (DSA) + TE Sem 5 (DevOps) + BE Sem 7 (Distributed Systems)
        assignFacultyToSubject("prof.kulkarni", dsa, "Div A", "AY 2025-2026");
        assignFacultyToSubject("prof.kulkarni", devops, "Div A", "AY 2025-2026");
        assignFacultyToSubject("prof.kulkarni", distSys, "Div A", "AY 2025-2026");

        // prof.sharma (IT): SE Sem 3 (DBMS) + TE Sem 5 (Computer Networks) + BE Sem 7 (Cyber Security)
        assignFacultyToSubject("prof.sharma", dbms, "Div A", "AY 2025-2026");
        assignFacultyToSubject("prof.sharma", cn, "Div A", "AY 2025-2026");
        assignFacultyToSubject("prof.sharma", cyberSec, "Div A", "AY 2025-2026");

        // prof.patil (AIDS): SE Sem 3 (OOP Java) + TE Sem 5 (Machine Learning) + BE Sem 7 (Deep Learning)
        assignFacultyToSubject("prof.patil", oopJava, "Div A", "AY 2025-2026");
        assignFacultyToSubject("prof.patil", ml, "Div A", "AY 2025-2026");
        assignFacultyToSubject("prof.patil", deepLearning, "Div A", "AY 2025-2026");

        // prof.deshmukh (ENTC): SE Sem 3 (Digital Electronics) + TE Sem 5 (Embedded Systems IoT)
        assignFacultyToSubject("prof.deshmukh", deld, "Div A", "AY 2025-2026");
        assignFacultyToSubject("prof.deshmukh", iot, "Div A", "AY 2025-2026");

        // prof.joshi (ROBO): FE Sem 1 (Robotics Intro) + SE Sem 3 (Sensors & Actuators) + TE Sem 5 (Kinematics) + BE Sem 7 (Autonomous Mobile Robotics)
        assignFacultyToSubject("prof.joshi", roboIntro, "Div A", "AY 2025-2026");
        assignFacultyToSubject("prof.joshi", sensors, "Div A", "AY 2025-2026");
        assignFacultyToSubject("prof.joshi", kinematics, "Div A", "AY 2025-2026");
        assignFacultyToSubject("prof.joshi", autoRobots, "Div A", "AY 2025-2026");

        log.info("Seeded comprehensive college semester structure, subjects, topics, and multi-semester faculty teaching allocations.");
    }

    private void seedAnanyaDashboardDiagnostics() {
        Optional<StudentProfile> ananyaOpt = studentProfileRepository.findByUserUsername("ananya");
        Optional<Subject> osOpt = subjectRepository.findByCode("CS501");

        if (ananyaOpt.isPresent() && osOpt.isPresent()) {
            StudentProfile ananya = ananyaOpt.get();
            Subject os = osOpt.get();

            List<SyllabusTopic> osTopics = syllabusTopicRepository.findBySubjectId(os.getId());
            SyllabusTopic vmTopic = osTopics.stream()
                    .filter(t -> t.getTitle().contains("Virtual Memory"))
                    .findFirst()
                    .orElse(osTopics.isEmpty() ? null : osTopics.get(0));

            if (vmTopic != null && weakTopicRepository.findByStudentProfileId(ananya.getId()).isEmpty()) {
                weakTopicRepository.save(StudentWeakTopic.builder()
                        .studentProfile(ananya)
                        .subject(os)
                        .topic(vmTopic)
                        .masteryScore(42.0)
                        .severity("HIGH")
                        .rootCauseSummary("Scored 11/25 in In-Sem Exam on Virtual Memory & Paging calculation")
                        .isResolved(false)
                        .identifiedDate(LocalDate.now().minusDays(2))
                        .build());

                microTaskRepository.save(AssignedMicroTask.builder()
                        .studentProfile(ananya)
                        .subject(os)
                        .topic(vmTopic)
                        .title("Remedial Drill: Page Replacement & Virtual Memory")
                        .description("Targeted interactive drill to strengthen page offset calculations and LRU algorithms.")
                        .category("QUIZ")
                        .priority("HIGH")
                        .dueDate(LocalDate.now().plusDays(2))
                        .dueTimeStr("Tomorrow, 5:00 PM")
                        .pointsReward(50)
                        .status("PENDING")
                        .build());

                if (quizRepository.findByTargetYearCode("TE").isEmpty()) {
                    DiagnosticQuiz quiz = quizRepository.save(DiagnosticQuiz.builder()
                            .title("Operating Systems: Virtual Memory & Paging Diagnostic")
                            .subject(os)
                            .targetYearCode("TE")
                            .description("Evaluates TLB translation, page fault handling, and offset calculation.")
                            .durationMinutes(20)
                            .totalQuestions(3)
                            .isActive(true)
                            .build());

                    questionRepository.save(DiagnosticQuestion.builder()
                            .quiz(quiz)
                            .topic(vmTopic)
                            .questionText("In a 32-bit virtual address space with 4 KB page sizes, how many bits are used for the page offset?")
                            .optionA("10 bits")
                            .optionB("12 bits")
                            .optionC("16 bits")
                            .optionD("20 bits")
                            .correctOption("B")
                            .explanation("4 KB = 2^12 bytes, so exactly 12 bits are needed for the page offset. The remaining 20 bits determine the page number.")
                            .difficultyLevel("MEDIUM")
                            .build());

                    questionRepository.save(DiagnosticQuestion.builder()
                            .quiz(quiz)
                            .topic(vmTopic)
                            .questionText("What phenomenon occurs when the CPU spends significantly more time swapping pages than executing instructions?")
                            .optionA("Deadlock")
                            .optionB("Starvation")
                            .optionC("Thrashing")
                            .optionD("Belady's Anomaly")
                            .correctOption("C")
                            .explanation("Thrashing happens when the total working sets of active processes exceed available physical memory frames.")
                            .difficultyLevel("EASY")
                            .build());

                    questionRepository.save(DiagnosticQuestion.builder()
                            .quiz(quiz)
                            .topic(vmTopic)
                            .questionText("Which hardware mechanism provides high-speed caching for virtual-to-physical address mappings?")
                            .optionA("Translation Lookaside Buffer (TLB)")
                            .optionB("Disk Controller Cache")
                            .optionC("Instruction Pipeline Register")
                            .optionD("Bus Interface Unit")
                            .correctOption("A")
                            .explanation("The TLB is an associative hardware cache specifically designed to accelerate virtual-to-physical address translations.")
                            .difficultyLevel("MEDIUM")
                            .build());
                }
            }
        }
    }

    private AcademicYear getOrCreateAcademicYear(String code, String name) {
        return academicYearRepository.findByCode(code)
                .orElseGet(() -> academicYearRepository.save(AcademicYear.builder().code(code).name(name).build()));
    }

    private Semester getOrCreateSemester(AcademicYear year, int semNumber, String termType) {
        return semesterRepository.findBySemesterNumber(semNumber)
                .orElseGet(() -> semesterRepository.save(Semester.builder()
                        .academicYear(year)
                        .semesterNumber(semNumber)
                        .termType(termType)
                        .build()));
    }

    private Subject getOrCreateSubject(String code, String name, String dept, Semester sem, int credits) {
        return subjectRepository.findByCode(code)
                .map(s -> {
                    s.setName(name);
                    s.setDepartment(dept);
                    s.setCredits(credits);
                    if (s.getSemester() == null) s.setSemester(sem);
                    return subjectRepository.save(s);
                })
                .orElseGet(() -> subjectRepository.save(Subject.builder()
                        .code(code)
                        .name(name)
                        .department(dept)
                        .semester(sem)
                        .credits(credits)
                        .isActive(true)
                        .build()));
    }

    private SyllabusTopic getOrCreateTopic(Subject subject, int unit, String title, String diff) {
        return syllabusTopicRepository.findBySubjectId(subject.getId()).stream()
                .filter(t -> t.getTitle().equalsIgnoreCase(title.trim()))
                .findFirst()
                .orElseGet(() -> syllabusTopicRepository.save(SyllabusTopic.builder()
                        .subject(subject)
                        .unitNumber(unit)
                        .title(title.trim())
                        .difficultyLevel(diff)
                        .build()));
    }

    private void assignFacultyToSubject(String username, Subject subject, String div, String ay) {
        Optional<FacultyProfile> facultyOpt = facultyProfileRepository.findByUserUsername(username);
        if (facultyOpt.isPresent()) {
            FacultyProfile faculty = facultyOpt.get();
            Optional<FacultySubjectAssignment> existing = facultySubjectAssignmentRepository
                    .findByFacultyProfileIdAndSubjectIdAndAcademicYearAndDivision(faculty.getId(), subject.getId(), ay, div);

            if (existing.isEmpty()) {
                facultySubjectAssignmentRepository.save(FacultySubjectAssignment.builder()
                        .facultyProfile(faculty)
                        .subject(subject)
                        .division(div)
                        .academicYear(ay)
                        .isPrimaryInstructor(true)
                        .isActive(true)
                        .build());
                log.info("Allocated {} ({}) to faculty {}", subject.getName(), subject.getCode(), username);
            }
        }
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
