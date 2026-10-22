package com.no_student_left_behind.backend.service.impl;

import com.no_student_left_behind.backend.entity.*;
import com.no_student_left_behind.backend.repository.*;
import com.no_student_left_behind.backend.service.DataInitializerService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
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
    private final DepartmentRepository departmentRepository;
    private final FacultySubjectAssignmentRepository facultySubjectAssignmentRepository;
    private final ExamAssessmentScoreRepository examAssessmentScoreRepository;
    private final PasswordEncoder passwordEncoder;

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public void initializeData() {
        resetAndSeedAllData();
    }

    @Override
    @Transactional
    public void resetAndSeedAllData() {
        log.info("Erasing all existing data from database...");
        try {
            entityManager.createNativeQuery(
                    "TRUNCATE TABLE " +
                    "exam_assessment_scores, " +
                    "assigned_micro_tasks, " +
                    "student_weak_topics, " +
                    "reassessment_records, " +
                    "diagnostic_questions, " +
                    "diagnostic_quizzes, " +
                    "advisory_points_ledger, " +
                    "student_opportunity_recommendations, " +
                    "career_guidance_records, " +
                    "learning_opportunities, " +
                    "faculty_subject_assignments, " +
                    "subject_enrollments, " +
                    "syllabus_topics, " +
                    "subjects, " +
                    "semesters, " +
                    "academic_years, " +
                    "student_profiles, " +
                    "faculty_profiles, " +
                    "user_roles, " +
                    "users, " +
                    "roles, " +
                    "departments, " +
                    "academic_records " +
                    "CASCADE"
            ).executeUpdate();
            entityManager.flush();
            log.info("All existing tables truncated successfully.");
        } catch (Exception e) {
            log.warn("Truncate error or tables did not exist yet: {}", e.getMessage());
        }

        seedAllData();
    }

    @Override
    @Transactional
    public void run(String... args) {
        log.info("Starting JIT Academic System Clean Data Reset & Initialization...");
        resetAndSeedAllData();
    }

    private void seedAllData() {
        log.info("Seeding full clean dataset with 100 users...");

        // 1. Roles
        Role studentRole = roleRepository.save(Role.builder().name(RoleName.ROLE_STUDENT).build());
        Role facultyRole = roleRepository.save(Role.builder().name(RoleName.ROLE_FACULTY).build());
        Role adminRole = roleRepository.save(Role.builder().name(RoleName.ROLE_ADMIN).build());

        // 2. 5 Departments
        seedDepartments();

        // 3. 4 Academic Years & 8 Semesters
        seedAcademicYearsAndSemesters();

        // 4. Subjects & Syllabus Units
        seedCurriculumAndTopics();

        // 5. Seed 1 Super Admin
        seedAdmin(adminRole);

        // 6. Seed 10 Faculty Members across 5 departments
        seedFaculties(facultyRole);

        // 7. Seed 89 Students across 5 departments, 4 academic years, and 8 semesters
        seedStudents(studentRole);

        // 8. Multi-Semester Teaching Allocations for the 10 Faculties
        seedFacultyTeachingAllocations();

        // 9. Baseline Diagnostic & Micro-Task for Student Demonstration
        seedBaselineDiagnostics();

        // 10. Real Historical Exam Assessment Scores (CIE Marks Ledger)
        seedHistoricalExamScores();

        log.info("JIT Academic System Initialization Complete! 100 Total Users (1 Admin, 10 Faculties, 89 Students) Ready.");
    }

    private void seedDepartments() {
        seedDept("Computer Engineering", "COMP", "Dr. Ramesh Kulkarni", 120);
        seedDept("Information Technology", "IT", "Dr. Neha Sharma", 120);
        seedDept("Artificial Intelligence & Data Science", "AIDS", "Prof. Rajesh Patil", 60);
        seedDept("Electronics & Telecommunication", "ENTC", "Dr. Sunita Deshmukh", 120);
        seedDept("Robotics and Automation", "ROBO", "Dr. Vivek Joshi", 60);
    }

    private void seedDept(String name, String code, String hodName, int intake) {
        if (!departmentRepository.existsByCode(code) && !departmentRepository.existsByName(name)) {
            departmentRepository.save(Department.builder()
                    .name(name)
                    .code(code)
                    .hodName(hodName)
                    .description("Department of " + name + " at Jawahar Institute of Technology")
                    .intakeCapacity(intake)
                    .isActive(true)
                    .build());
        }
    }

    private void seedAcademicYearsAndSemesters() {
        AcademicYear fe = getOrCreateAcademicYear("FE", "First Year B.Tech");
        AcademicYear se = getOrCreateAcademicYear("SE", "Second Year B.Tech");
        AcademicYear te = getOrCreateAcademicYear("TE", "Third Year B.Tech");
        AcademicYear be = getOrCreateAcademicYear("BE", "Final Year B.Tech");

        getOrCreateSemester(fe, 1, "ODD");
        getOrCreateSemester(fe, 2, "EVEN");
        getOrCreateSemester(se, 3, "ODD");
        getOrCreateSemester(se, 4, "EVEN");
        getOrCreateSemester(te, 5, "ODD");
        getOrCreateSemester(te, 6, "EVEN");
        getOrCreateSemester(be, 7, "ODD");
        getOrCreateSemester(be, 8, "EVEN");
    }

    private void seedCurriculumAndTopics() {
        Semester sem1 = semesterRepository.findBySemesterNumber(1).orElseThrow();
        Semester sem2 = semesterRepository.findBySemesterNumber(2).orElseThrow();
        Semester sem3 = semesterRepository.findBySemesterNumber(3).orElseThrow();
        Semester sem4 = semesterRepository.findBySemesterNumber(4).orElseThrow();
        Semester sem5 = semesterRepository.findBySemesterNumber(5).orElseThrow();
        Semester sem6 = semesterRepository.findBySemesterNumber(6).orElseThrow();
        Semester sem7 = semesterRepository.findBySemesterNumber(7).orElseThrow();
        Semester sem8 = semesterRepository.findBySemesterNumber(8).orElseThrow();

        // FE Subjects
        Subject pps = getOrCreateSubject("CS101", "Programming & Problem Solving (Python)", "Computer Engineering", sem1, 4);
        Subject math1 = getOrCreateSubject("MA101", "Engineering Mathematics I", "Computer Engineering", sem1, 4);
        Subject roboIntro = getOrCreateSubject("RO101", "Introduction to Robotics & Automation", "Robotics and Automation", sem1, 3);
        Subject edc = getOrCreateSubject("ET102", "Basic Electrical & Electronics", "Electronics & Telecommunication", sem2, 4);

        // SE Subjects
        Subject dsa = getOrCreateSubject("CS301", "Data Structures & Algorithms", "Computer Engineering", sem3, 4);
        Subject coa = getOrCreateSubject("CS302", "Computer Organization & Architecture", "Computer Engineering", sem4, 4);
        Subject dbms = getOrCreateSubject("IT302", "Database Management Systems", "Information Technology", sem3, 4);
        Subject oopJava = getOrCreateSubject("AI301", "Object-Oriented Programming with Java", "Artificial Intelligence & Data Science", sem3, 4);
        Subject deld = getOrCreateSubject("ET301", "Digital Electronics & Logic Design", "Electronics & Telecommunication", sem3, 4);
        Subject sensors = getOrCreateSubject("RO301", "Sensors, Actuators & Signal Conditioning", "Robotics and Automation", sem3, 4);

        // TE Subjects
        Subject os = getOrCreateSubject("CS501", "Operating Systems", "Computer Engineering", sem5, 4);
        Subject devops = getOrCreateSubject("CS502", "DevOps & Cloud Infrastructure", "Computer Engineering", sem5, 4);
        Subject cn = getOrCreateSubject("IT503", "Computer Networks & Security", "Information Technology", sem5, 4);
        Subject ml = getOrCreateSubject("AI501", "Machine Learning & Statistical Modeling", "Artificial Intelligence & Data Science", sem5, 4);
        Subject iot = getOrCreateSubject("ET502", "Embedded Systems & IoT Architectures", "Electronics & Telecommunication", sem5, 4);
        Subject kinematics = getOrCreateSubject("RO501", "Robot Kinematics & Dynamics", "Robotics and Automation", sem5, 4);

        // BE Subjects
        Subject distSys = getOrCreateSubject("CS701", "Distributed Systems & Cloud Computing", "Computer Engineering", sem7, 4);
        Subject deepLearning = getOrCreateSubject("AI701", "Deep Learning & Natural Language Processing", "Artificial Intelligence & Data Science", sem7, 4);
        Subject cyberSec = getOrCreateSubject("IT702", "Information & Cyber Security", "Information Technology", sem7, 4);
        Subject autoRobots = getOrCreateSubject("RO701", "Autonomous Mobile Robotics & Computer Vision", "Robotics and Automation", sem7, 4);

        // Syllabus Units for Key Subjects
        // CS301 (DSA)
        getOrCreateTopic(dsa, 1, "Arrays, Structures & Pointer Arithmetic", "MEDIUM");
        getOrCreateTopic(dsa, 2, "Stacks, Queues & Circular Buffers", "MEDIUM");
        getOrCreateTopic(dsa, 3, "Trees, Binary Search Trees & AVL Balancing", "HARD");
        getOrCreateTopic(dsa, 4, "Graphs, BFS/DFS & Shortest Path Algorithms", "HARD");
        getOrCreateTopic(dsa, 5, "Dynamic Programming & Greedy Strategies", "HARD");

        // CS501 (OS)
        getOrCreateTopic(os, 1, "Process Synchronization, Mutex & Semaphores", "MEDIUM");
        getOrCreateTopic(os, 2, "CPU Scheduling & Banker's Deadlock Avoidance", "MEDIUM");
        getOrCreateTopic(os, 3, "Virtual Memory, Paging & Page Replacement", "HARD");
        getOrCreateTopic(os, 4, "File Systems & Disk I/O Architecture", "MEDIUM");
        getOrCreateTopic(os, 5, "Device Management & System Security", "MEDIUM");

        // CS502 (DevOps)
        getOrCreateTopic(devops, 1, "Docker Containerization & Multi-Stage Builds", "MEDIUM");
        getOrCreateTopic(devops, 2, "CI/CD Automation Pipelines with GitHub Actions", "MEDIUM");
        getOrCreateTopic(devops, 3, "Kubernetes Architecture, Pods & Deployments", "HARD");
        getOrCreateTopic(devops, 4, "Infrastructure as Code with Terraform", "HARD");
        getOrCreateTopic(devops, 5, "Cloud Monitoring with Prometheus & Grafana", "MEDIUM");

        // IT302 (DBMS)
        getOrCreateTopic(dbms, 1, "Relational Data Model & ER Diagrams", "EASY");
        getOrCreateTopic(dbms, 2, "Complex SQL Queries, Subqueries & Joins", "MEDIUM");
        getOrCreateTopic(dbms, 3, "Relational Normalization (1NF, 2NF, 3NF, BCNF)", "HARD");
        getOrCreateTopic(dbms, 4, "Transaction ACID Properties & Concurrency Control", "HARD");
        getOrCreateTopic(dbms, 5, "B-Trees & Hash Indexing Internals", "HARD");

        // AI501 (Machine Learning)
        getOrCreateTopic(ml, 1, "Supervised Learning, Linear & Logistic Regression", "MEDIUM");
        getOrCreateTopic(ml, 2, "Decision Trees, Random Forests & Ensemble Methods", "MEDIUM");
        getOrCreateTopic(ml, 3, "Support Vector Machines & Kernel Methods", "HARD");
        getOrCreateTopic(ml, 4, "Unsupervised Clustering & PCA Dimensionality Reduction", "MEDIUM");
        getOrCreateTopic(ml, 5, "Model Evaluation Metrics, Cross-Validation & Overfitting", "HARD");

        // CS101 (Python)
        getOrCreateTopic(pps, 1, "Python Syntax, Data Types & Control Structures", "EASY");
        getOrCreateTopic(pps, 2, "Functions, Recursion & Modular Programming", "MEDIUM");
        getOrCreateTopic(pps, 3, "Object-Oriented Programming & File I/O", "MEDIUM");

        // MA101 (Engineering Mathematics I)
        getOrCreateTopic(math1, 1, "Differential Calculus & Partial Derivatives", "MEDIUM");
        getOrCreateTopic(math1, 2, "Matrices, Linear Systems & Eigenvalues", "HARD");
        getOrCreateTopic(math1, 3, "Multiple Integrals & Vector Calculus", "HARD");

        // CS302 (COA)
        getOrCreateTopic(coa, 1, "Processor Architecture, ALU & Instruction Sets", "MEDIUM");
        getOrCreateTopic(coa, 2, "Pipelining Hazards & Micro-Architecture", "HARD");
        getOrCreateTopic(coa, 3, "Memory Hierarchy, Cache Mapping & Virtual Memory", "HARD");

        // CS701 (Distributed Systems)
        getOrCreateTopic(distSys, 1, "Distributed Systems Architecture & RPC", "MEDIUM");
        getOrCreateTopic(distSys, 2, "Consensus Algorithms & Fault Tolerance", "HARD");
        getOrCreateTopic(distSys, 3, "MapReduce, Distributed Storage & Cloud Computing", "HARD");

        // RO501 (Robotics Kinematics)
        getOrCreateTopic(kinematics, 1, "Spatial Transformations & Homogeneous Coordinates", "MEDIUM");
        getOrCreateTopic(kinematics, 2, "Denavit-Hartenberg (D-H) Parameter Modeling", "HARD");
        getOrCreateTopic(kinematics, 3, "Forward and Inverse Kinematics Solutions", "HARD");
        getOrCreateTopic(kinematics, 4, "Jacobian Matrices & Singularity Analysis", "HARD");
        getOrCreateTopic(kinematics, 5, "Trajectory Generation & Motion Planning", "MEDIUM");
    }

    private void seedAdmin(Role adminRole) {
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
    }

    private void seedFaculties(Role facultyRole) {
        // 10 Faculties across the 5 departments (2 per department)
        seedFaculty("prof.kulkarni", "dr.kulkarni@jit.edu.in", "Dr. Ramesh", "Kulkarni", "Computer Engineering", "JIT-FAC-001", "Professor & Head of Systems", facultyRole);
        seedFaculty("prof.mehta", "dr.mehta@jit.edu.in", "Dr. Pooja", "Mehta", "Computer Engineering", "JIT-FAC-002", "Associate Professor & Systems Architect", facultyRole);
        
        seedFaculty("prof.sharma", "dr.sharma@jit.edu.in", "Dr. Neha", "Sharma", "Information Technology", "JIT-FAC-003", "Professor & Head of IT", facultyRole);
        seedFaculty("prof.desai", "prof.desai@jit.edu.in", "Prof. Amit", "Desai", "Information Technology", "JIT-FAC-004", "Assistant Professor & Database Lead", facultyRole);

        seedFaculty("prof.patil", "prof.patil@jit.edu.in", "Prof. Rajesh", "Patil", "Artificial Intelligence & Data Science", "JIT-FAC-005", "Assistant Professor & Mentorship Lead", facultyRole);
        seedFaculty("prof.verma", "dr.verma@jit.edu.in", "Dr. Sunita", "Verma", "Artificial Intelligence & Data Science", "JIT-FAC-006", "Associate Professor & AI Lab Director", facultyRole);

        seedFaculty("prof.deshmukh", "dr.deshmukh@jit.edu.in", "Dr. Sunita", "Deshmukh", "Electronics & Telecommunication", "JIT-FAC-007", "Professor & Academic Dean", facultyRole);
        seedFaculty("prof.bapat", "prof.bapat@jit.edu.in", "Prof. Sandeep", "Bapat", "Electronics & Telecommunication", "JIT-FAC-008", "Assistant Professor & Embedded Systems Lead", facultyRole);

        seedFaculty("prof.joshi", "dr.joshi@jit.edu.in", "Dr. Vivek", "Joshi", "Robotics and Automation", "JIT-FAC-009", "Associate Professor & Robotics Lab Lead", facultyRole);
        seedFaculty("prof.chavan", "prof.chavan@jit.edu.in", "Prof. Priya", "Chavan", "Robotics and Automation", "JIT-FAC-010", "Assistant Professor & Automation Lead", facultyRole);
    }

    private void seedStudents(Role studentRole) {
        // 89 Students total + 10 Faculties + 1 Admin = 100 Users total!
        String[][] studentsData = {
            // Computer Engineering - Comprehensive Cohorts across all Years and Divisions (Div A & Div B)
            // FE Comp - Div A & Div B
            {"aarav_p", "aarav.patel@jit.edu.in", "Aarav", "Patel", "25CS1001", "Computer Engineering", "FE", "1", "Div A", "100", "8.10"},
            {"shreya_d", "shreya.deshmukh@jit.edu.in", "Shreya", "Deshmukh", "25CS1002", "Computer Engineering", "FE", "1", "Div A", "120", "7.40"},
            {"atharva_k", "atharva.k@jit.edu.in", "Atharva", "Kulkarni", "25CS1005", "Computer Engineering", "FE", "1", "Div A", "90", "6.80"},
            {"anvi_s", "anvi.s@jit.edu.in", "Anvi", "Sharma", "25CS1006", "Computer Engineering", "FE", "1", "Div A", "140", "8.90"},
            {"rahul_k", "rahul.kulkarni@jit.edu.in", "Rahul", "Kulkarni", "25CS1003", "Computer Engineering", "FE", "2", "Div B", "110", "6.90"},
            {"tanvi_m", "tanvi.more@jit.edu.in", "Tanvi", "More", "25CS1004", "Computer Engineering", "FE", "2", "Div B", "140", "8.80"},
            {"ishan_g", "ishan.g@jit.edu.in", "Ishan", "Gore", "25CS1007", "Computer Engineering", "FE", "2", "Div B", "85", "6.30"},
            {"samiksha_p", "samiksha.p@jit.edu.in", "Samiksha", "Patil", "25CS1008", "Computer Engineering", "FE", "2", "Div B", "130", "8.50"},

            // SE Comp - Div A (8 students)
            {"rohit_v", "rohit.verma@jit.edu.in", "Rohit", "Verma", "24CS1005", "Computer Engineering", "SE", "3", "Div A", "280", "7.85"},
            {"kunal_j", "kunal.joshi@jit.edu.in", "Kunal", "Joshi", "24CS1006", "Computer Engineering", "SE", "3", "Div A", "260", "8.15"},
            {"aakash_s", "aakash.shah@jit.edu.in", "Aakash", "Shah", "24CS1038", "Computer Engineering", "SE", "3", "Div A", "320", "8.70"},
            {"diya_b", "diya.b@jit.edu.in", "Diya", "Bhatt", "24CS1039", "Computer Engineering", "SE", "3", "Div A", "190", "6.25"},
            {"sameer_k", "sameer.kulkarni@jit.edu.in", "Sameer", "Kulkarni", "24CS1040", "Computer Engineering", "SE", "3", "Div A", "250", "7.30"},
            {"natasha_r", "natasha.rao@jit.edu.in", "Natasha", "Rao", "24CS1041", "Computer Engineering", "SE", "3", "Div A", "270", "7.80"},
            {"prathamesh_s", "prathamesh.s@jit.edu.in", "Prathamesh", "Sawant", "24CS1042", "Computer Engineering", "SE", "3", "Div A", "175", "5.90"},
            {"ananya_d", "ananya.dixit@jit.edu.in", "Ananya", "Dixit", "24CS1043", "Computer Engineering", "SE", "3", "Div A", "310", "8.50"},

            // SE Comp - Div B (8 students)
            {"riya_s", "riya.sen@jit.edu.in", "Riya", "Sen", "24CS1007", "Computer Engineering", "SE", "4", "Div B", "210", "6.20"},
            {"varun_p", "varun.pillai@jit.edu.in", "Varun", "Pillai", "24CS1008", "Computer Engineering", "SE", "4", "Div B", "240", "7.50"},
            {"manasi_c", "manasi.chitale@jit.edu.in", "Manasi", "Chitale", "24CS1032", "Computer Engineering", "SE", "4", "Div B", "310", "8.40"},
            {"tejas_g", "tejas.g@jit.edu.in", "Tejas", "Gokhale", "24CS1033", "Computer Engineering", "SE", "4", "Div B", "180", "5.85"},
            {"vaishnavi_g", "vaishnavi.g@jit.edu.in", "Vaishnavi", "Gore", "24CS1034", "Computer Engineering", "SE", "4", "Div B", "260", "7.90"},
            {"chinmay_k", "chinmay.k@jit.edu.in", "Chinmay", "Kulkarni", "24CS1035", "Computer Engineering", "SE", "4", "Div B", "290", "8.15"},
            {"bhakti_d", "bhakti.d@jit.edu.in", "Bhakti", "Deshpande", "24CS1036", "Computer Engineering", "SE", "4", "Div B", "220", "6.70"},
            {"kartik_n", "kartik.nadar@jit.edu.in", "Kartik", "Nadar", "24CS1037", "Computer Engineering", "SE", "4", "Div B", "275", "7.60"},

            // TE Comp - Div A (8 students)
            {"ananya", "ananya.sharma@jit.edu.in", "Ananya", "Sharma", "23CS1009", "Computer Engineering", "TE", "5", "Div A", "680", "8.42"},
            {"nikhil_b", "nikhil.bapat@jit.edu.in", "Nikhil", "Bapat", "23CS1010", "Computer Engineering", "TE", "5", "Div A", "540", "8.90"},
            {"pooja_h", "pooja.hegde@jit.edu.in", "Pooja", "Hegde", "23CS1011", "Computer Engineering", "TE", "5", "Div A", "390", "7.10"},
            {"aditya_j", "aditya.joshi@jit.edu.in", "Aditya", "Joshi", "23CS1027", "Computer Engineering", "TE", "5", "Div A", "610", "8.15"},
            {"ritu_k", "ritu.k@jit.edu.in", "Ritu", "Kothari", "23CS1028", "Computer Engineering", "TE", "5", "Div A", "470", "6.80"},
            {"devendra_m", "devendra.more@jit.edu.in", "Devendra", "More", "23CS1029", "Computer Engineering", "TE", "5", "Div A", "340", "5.95"},
            {"pallavi_s", "pallavi.s@jit.edu.in", "Pallavi", "Sarin", "23CS1030", "Computer Engineering", "TE", "5", "Div A", "740", "9.10"},
            {"yashwant_p", "yashwant.p@jit.edu.in", "Yashwant", "Pawar", "23CS1031", "Computer Engineering", "TE", "5", "Div A", "560", "7.70"},

            // TE Comp - Div B (8 students)
            {"siddharth_m", "siddharth.malhotra@jit.edu.in", "Siddharth", "Malhotra", "23CS1012", "Computer Engineering", "TE", "5", "Div B", "310", "6.45"},
            {"meera_r", "meera.rao@jit.edu.in", "Meera", "Rao", "23CS1013", "Computer Engineering", "TE", "5", "Div B", "580", "8.30"},
            {"rohan_k", "rohan.kulkarni@jit.edu.in", "Rohan", "Kulkarni", "23CS1021", "Computer Engineering", "TE", "5", "Div B", "420", "6.10"},
            {"tanmay_b", "tanmay.b@jit.edu.in", "Tanmay", "Bhat", "23CS1022", "Computer Engineering", "TE", "5", "Div B", "610", "7.90"},
            {"snehal_p", "snehal.patil@jit.edu.in", "Snehal", "Patil", "23CS1023", "Computer Engineering", "TE", "5", "Div B", "720", "8.65"},
            {"omkar_s", "omkar.shinde@jit.edu.in", "Omkar", "Shinde", "23CS1024", "Computer Engineering", "TE", "5", "Div B", "390", "6.35"},
            {"shruti_k", "shruti.kadam@jit.edu.in", "Shruti", "Kadam", "23CS1025", "Computer Engineering", "TE", "5", "Div B", "530", "7.55"},
            {"vikas_j", "vikas.jain@jit.edu.in", "Vikas", "Jain", "23CS1026", "Computer Engineering", "TE", "5", "Div B", "490", "7.20"},

            // BE Comp - Div A (8 students)
            {"gaurav_t", "gaurav.tiwari@jit.edu.in", "Gaurav", "Tiwari", "22CS1014", "Computer Engineering", "BE", "7", "Div A", "690", "8.75"},
            {"anjali_n", "anjali.nair@jit.edu.in", "Anjali", "Nair", "22CS1015", "Computer Engineering", "BE", "7", "Div A", "620", "7.60"},
            {"harsh_s", "harsh.shah@jit.edu.in", "Harsh", "Shah", "22CS1016", "Computer Engineering", "BE", "7", "Div A", "480", "6.10"},
            {"saurabh_k", "saurabh.kadam@jit.edu.in", "Saurabh", "Kadam", "22CS1050", "Computer Engineering", "BE", "7", "Div A", "740", "9.05"},
            {"shweta_k", "shweta.kulkarni@jit.edu.in", "Shweta", "Kulkarni", "22CS1051", "Computer Engineering", "BE", "7", "Div A", "590", "7.50"},
            {"mayur_d", "mayur.dixit@jit.edu.in", "Mayur", "Dixit", "22CS1052", "Computer Engineering", "BE", "7", "Div A", "430", "5.95"},
            {"kalyani_j", "kalyani.joshi@jit.edu.in", "Kalyani", "Joshi", "22CS1053", "Computer Engineering", "BE", "7", "Div A", "670", "8.40"},
            {"abhishek_b", "abhishek.b@jit.edu.in", "Abhishek", "Bhosale", "22CS1054", "Computer Engineering", "BE", "7", "Div A", "520", "7.15"},

            // BE Comp - Div B (8 students)
            {"kavya_g", "kavya.gupta@jit.edu.in", "Kavya", "Gupta", "22CS1017", "Computer Engineering", "BE", "8", "Div B", "750", "9.20"},
            {"chirag_p", "chirag.patel@jit.edu.in", "Chirag", "Patel", "22CS1018", "Computer Engineering", "BE", "8", "Div B", "610", "7.80"},
            {"deepali_j", "deepali.j@jit.edu.in", "Deepali", "Jagtap", "22CS1044", "Computer Engineering", "BE", "8", "Div B", "580", "7.40"},
            {"sumit_k", "sumit.kamble@jit.edu.in", "Sumit", "Kamble", "22CS1045", "Computer Engineering", "BE", "8", "Div B", "460", "6.30"},
            {"priyanka_m", "priyanka.more@jit.edu.in", "Priyanka", "More", "22CS1046", "Computer Engineering", "BE", "8", "Div B", "710", "8.85"},
            {"ashish_m", "ashish.mahajan@jit.edu.in", "Ashish", "Mahajan", "22CS1047", "Computer Engineering", "BE", "8", "Div B", "520", "6.95"},
            {"sneha_d", "sneha.deshpande@jit.edu.in", "Sneha", "Deshpande", "22CS1048", "Computer Engineering", "BE", "8", "Div B", "640", "8.10"},
            {"vinayak_t", "vinayak.tambat@jit.edu.in", "Vinayak", "Tambat", "22CS1049", "Computer Engineering", "BE", "8", "Div B", "490", "6.60"},

            // Information Technology (18 students: 4 FE, 4 SE, 5 TE, 5 BE)
            {"amit_c", "amit.chauhan@jit.edu.in", "Amit", "Chauhan", "25IT1001", "Information Technology", "FE", "1", "A", "105", "7.80"},
            {"deepa_v", "deepa.verma@jit.edu.in", "Deepa", "Verma", "25IT1002", "Information Technology", "FE", "1", "A", "130", "8.20"},
            {"karan_t", "karan.thakur@jit.edu.in", "Karan", "Thakur", "25IT1003", "Information Technology", "FE", "2", "B", "95", "6.50"},
            {"simran_k", "simran.kaur@jit.edu.in", "Simran", "Kaur", "25IT1004", "Information Technology", "FE", "2", "B", "150", "8.90"},
            {"priya_s", "priya.singh@jit.edu.in", "Priya", "Singh", "24IT1005", "Information Technology", "SE", "3", "A", "210", "6.40"},
            {"rohan_d", "rohan.das@jit.edu.in", "Rohan", "Das", "24IT1006", "Information Technology", "SE", "3", "A", "270", "7.10"},
            {"isha_n", "isha.nadkarni@jit.edu.in", "Isha", "Nadkarni", "24IT1007", "Information Technology", "SE", "4", "B", "290", "8.35"},
            {"dev_s", "dev.sharma@jit.edu.in", "Dev", "Sharma", "24IT1008", "Information Technology", "SE", "4", "B", "230", "6.80"},
            {"sneha_k", "sneha.kulkarni@jit.edu.in", "Sneha", "Kulkarni", "23IT1009", "Information Technology", "TE", "5", "A", "590", "8.55"},
            {"manish_g", "manish.goel@jit.edu.in", "Manish", "Goel", "23IT1010", "Information Technology", "TE", "5", "A", "450", "7.95"},
            {"rashmi_r", "rashmi.reddy@jit.edu.in", "Rashmi", "Reddy", "23IT1011", "Information Technology", "TE", "5", "A", "560", "8.70"},
            {"alok_m", "alok.mishra@jit.edu.in", "Alok", "Mishra", "23IT1012", "Information Technology", "TE", "6", "B", "340", "6.30"},
            {"tanya_b", "tanya.bhatia@jit.edu.in", "Tanya", "Bhatia", "23IT1013", "Information Technology", "TE", "6", "B", "480", "8.15"},
            {"mayank_a", "mayank.agarwal@jit.edu.in", "Mayank", "Agarwal", "22IT1014", "Information Technology", "BE", "7", "A", "670", "8.60"},
            {"sakshi_p", "sakshi.patil@jit.edu.in", "Sakshi", "Patil", "22IT1015", "Information Technology", "BE", "7", "A", "530", "7.45"},
            {"pranav_k", "pranav.kale@jit.edu.in", "Pranav", "Kale", "22IT1016", "Information Technology", "BE", "7", "A", "460", "6.85"},
            {"swati_j", "swati.jain@jit.edu.in", "Swati", "Jain", "22IT1017", "Information Technology", "BE", "8", "B", "740", "9.10"},
            {"tarun_s", "tarun.saxena@jit.edu.in", "Tarun", "Saxena", "22IT1018", "Information Technology", "BE", "8", "B", "580", "7.70"},

            // AI & Data Science (18 students: 4 FE, 4 SE, 5 TE, 5 BE)
            {"sameer_k", "sameer.khan@jit.edu.in", "Sameer", "Khan", "25AI1001", "Artificial Intelligence & Data Science", "FE", "1", "A", "115", "8.30"},
            {"neha_p", "neha.pandey@jit.edu.in", "Neha", "Pandey", "25AI1002", "Artificial Intelligence & Data Science", "FE", "1", "A", "125", "7.60"},
            {"vivek_r", "vivek.raman@jit.edu.in", "Vivek", "Raman", "25AI1003", "Artificial Intelligence & Data Science", "FE", "2", "B", "135", "8.70"},
            {"anushka_m", "anushka.mohite@jit.edu.in", "Anushka", "Mohite", "25AI1004", "Artificial Intelligence & Data Science", "FE", "2", "B", "90", "6.95"},
            {"isha_g", "isha.gupta@jit.edu.in", "Isha", "Gupta", "24AI1005", "Artificial Intelligence & Data Science", "SE", "3", "A", "180", "6.20"},
            {"kartik_s", "kartik.s@jit.edu.in", "Kartik", "Subramanian", "24AI1006", "Artificial Intelligence & Data Science", "SE", "3", "A", "250", "7.80"},
            {"preeti_d", "preeti.dubey@jit.edu.in", "Preeti", "Dubey", "24AI1007", "Artificial Intelligence & Data Science", "SE", "4", "B", "310", "8.50"},
            {"yash_v", "yash.vardhan@jit.edu.in", "Yash", "Vardhan", "24AI1008", "Artificial Intelligence & Data Science", "SE", "4", "B", "190", "6.15"},
            {"aditya_m", "aditya.more@jit.edu.in", "Aditya", "More", "23AI1009", "Artificial Intelligence & Data Science", "TE", "5", "A", "520", "7.90"},
            {"divya_m", "divya.menon@jit.edu.in", "Divya", "Menon", "23AI1010", "Artificial Intelligence & Data Science", "TE", "5", "A", "640", "8.85"},
            {"saurabh_p", "saurabh.patil@jit.edu.in", "Saurabh", "Patil", "23AI1011", "Artificial Intelligence & Data Science", "TE", "5", "A", "420", "7.25"},
            {"kriti_s", "kriti.sanon@jit.edu.in", "Kriti", "Sanon", "23AI1012", "Artificial Intelligence & Data Science", "TE", "6", "B", "360", "6.55"},
            {"arjun_n", "arjun.nair@jit.edu.in", "Arjun", "Nair", "23AI1013", "Artificial Intelligence & Data Science", "TE", "6", "B", "550", "8.40"},
            {"rajat_k", "rajat.kapoor@jit.edu.in", "Rajat", "Kapoor", "22AI1014", "Artificial Intelligence & Data Science", "BE", "7", "A", "710", "8.95"},
            {"pallavi_s", "pallavi.shinde@jit.edu.in", "Pallavi", "Shinde", "22AI1015", "Artificial Intelligence & Data Science", "BE", "7", "A", "510", "7.30"},
            {"mohit_j", "mohit.joshi@jit.edu.in", "Mohit", "Joshi", "22AI1016", "Artificial Intelligence & Data Science", "BE", "7", "A", "430", "6.70"},
            {"anita_r", "anita.roy@jit.edu.in", "Anita", "Roy", "22AI1017", "Artificial Intelligence & Data Science", "BE", "8", "B", "760", "9.35"},
            {"chetan_m", "chetan.mehta@jit.edu.in", "Chetan", "Mehta", "22AI1018", "Artificial Intelligence & Data Science", "BE", "8", "B", "590", "7.90"},

            // Electronics & Telecommunication (18 students: 4 FE, 4 SE, 5 TE, 5 BE)
            {"nitin_k", "nitin.kadam@jit.edu.in", "Nitin", "Kadam", "25ET1001", "Electronics & Telecommunication", "FE", "1", "A", "110", "8.00"},
            {"sonal_p", "sonal.pawar@jit.edu.in", "Sonal", "Pawar", "25ET1002", "Electronics & Telecommunication", "FE", "1", "A", "100", "7.20"},
            {"ashish_t", "ashish.tiwari@jit.edu.in", "Ashish", "Tiwari", "25ET1003", "Electronics & Telecommunication", "FE", "2", "B", "85", "6.70"},
            {"geeta_m", "geeta.mahajan@jit.edu.in", "Geeta", "Mahajan", "25ET1004", "Electronics & Telecommunication", "FE", "2", "B", "130", "8.60"},
            {"monika_s", "monika.sharma@jit.edu.in", "Monika", "Sharma", "24ET1005", "Electronics & Telecommunication", "SE", "3", "A", "240", "7.40"},
            {"rahul_g", "rahul.gaikwad@jit.edu.in", "Rahul", "Gaikwad", "24ET1006", "Electronics & Telecommunication", "SE", "3", "A", "290", "8.10"},
            {"namrata_j", "namrata.jagtap@jit.edu.in", "Namrata", "Jagtap", "24ET1007", "Electronics & Telecommunication", "SE", "4", "B", "175", "6.30"},
            {"omkar_d", "omkar.d@jit.edu.in", "Omkar", "Deshpande", "24ET1008", "Electronics & Telecommunication", "SE", "4", "B", "260", "7.75"},
            {"vikram_r", "vikram.rao@jit.edu.in", "Vikram", "Rao", "23ET1009", "Electronics & Telecommunication", "TE", "5", "A", "610", "8.30"},
            {"tejas_b", "tejas.bhosale@jit.edu.in", "Tejas", "Bhosale", "23ET1010", "Electronics & Telecommunication", "TE", "5", "A", "580", "8.65"},
            {"urvashi_v", "urvashi.varma@jit.edu.in", "Urvashi", "Varma", "23ET1011", "Electronics & Telecommunication", "TE", "5", "A", "430", "7.15"},
            {"manoj_s", "manoj.sawant@jit.edu.in", "Manoj", "Sawant", "23ET1012", "Electronics & Telecommunication", "TE", "6", "B", "320", "6.40"},
            {"radhika_k", "radhika.koli@jit.edu.in", "Radhika", "Koli", "23ET1013", "Electronics & Telecommunication", "TE", "6", "B", "510", "8.25"},
            {"sanket_m", "sanket.mane@jit.edu.in", "Sanket", "Mane", "22ET1014", "Electronics & Telecommunication", "BE", "7", "A", "680", "8.80"},
            {"sheetal_r", "sheetal.rane@jit.edu.in", "Sheetal", "Rane", "22ET1015", "Electronics & Telecommunication", "BE", "7", "A", "540", "7.50"},
            {"vinay_c", "vinay.chitnis@jit.edu.in", "Vinay", "Chitnis", "22ET1016", "Electronics & Telecommunication", "BE", "7", "A", "450", "6.60"},
            {"shraddha_k", "shraddha.k@jit.edu.in", "Shraddha", "Kulkarni", "22ET1017", "Electronics & Telecommunication", "BE", "8", "B", "730", "9.15"},
            {"abhishek_p", "abhishek.p@jit.edu.in", "Abhishek", "Parab", "22ET1018", "Electronics & Telecommunication", "BE", "8", "B", "600", "7.85"},

            // Robotics and Automation (17 students: 4 FE, 4 SE, 4 TE, 5 BE)
            {"tanmay_j", "tanmay.joshi@jit.edu.in", "Tanmay", "Joshi", "25RO1001", "Robotics and Automation", "FE", "1", "A", "100", "8.00"},
            {"aditi_k", "aditi.kulkarni@jit.edu.in", "Aditi", "Kulkarni", "25RO1002", "Robotics and Automation", "FE", "1", "A", "110", "7.50"},
            {"bhushan_p", "bhushan.patil@jit.edu.in", "Bhushan", "Patil", "25RO1003", "Robotics and Automation", "FE", "2", "B", "80", "6.80"},
            {"chitra_s", "chitra.soman@jit.edu.in", "Chitra", "Soman", "25RO1004", "Robotics and Automation", "FE", "2", "B", "125", "8.40"},
            {"dhruv_m", "dhruv.mathur@jit.edu.in", "Dhruv", "Mathur", "24RO1005", "Robotics and Automation", "SE", "3", "A", "270", "8.20"},
            {"ekta_b", "ekta.banerjee@jit.edu.in", "Ekta", "Banerjee", "24RO1006", "Robotics and Automation", "SE", "3", "A", "190", "6.45"},
            {"farhan_a", "farhan.ansari@jit.edu.in", "Farhan", "Ansari", "24RO1007", "Robotics and Automation", "SE", "4", "B", "250", "7.60"},
            {"girish_n", "girish.nadkarni@jit.edu.in", "Girish", "Nadkarni", "24RO1008", "Robotics and Automation", "SE", "4", "B", "300", "8.75"},
            {"akshay_h", "akshay.hole@jit.edu.in", "Akshay", "Hole", "23RO1009", "Robotics and Automation", "TE", "5", "A", "680", "8.60"},
            {"hitesh_l", "hitesh.lodha@jit.edu.in", "Hitesh", "Lodha", "23RO1010", "Robotics and Automation", "TE", "5", "A", "460", "7.30"},
            {"indira_r", "indira.raman@jit.edu.in", "Indira", "Raman", "23RO1011", "Robotics and Automation", "TE", "6", "B", "610", "8.90"},
            {"jagdish_k", "jagdish.kamat@jit.edu.in", "Jagdish", "Kamat", "23RO1012", "Robotics and Automation", "TE", "6", "B", "330", "6.25"},
            {"lalit_d", "lalit.dave@jit.edu.in", "Lalit", "Dave", "22RO1013", "Robotics and Automation", "BE", "7", "A", "670", "8.70"},
            {"madhuri_g", "madhuri.gokhale@jit.edu.in", "Madhuri", "Gokhale", "22RO1014", "Robotics and Automation", "BE", "7", "A", "520", "7.40"},
            {"naresh_t", "naresh.tambe@jit.edu.in", "Naresh", "Tambe", "22RO1015", "Robotics and Automation", "BE", "7", "A", "470", "6.90"},
            {"ojas_w", "ojas.wagle@jit.edu.in", "Ojas", "Wagle", "22RO1016", "Robotics and Automation", "BE", "8", "B", "750", "9.25"},
            {"pramod_y", "pramod.yadav@jit.edu.in", "Pramod", "Yadav", "22RO1017", "Robotics and Automation", "BE", "8", "B", "600", "7.80"}
        };

        for (String[] s : studentsData) {
            seedStudent(
                s[0], // username
                s[1], // email
                s[2], // firstName
                s[3], // lastName
                s[4], // rollNumber
                s[5], // branch
                s[6], // yearCode
                Integer.parseInt(s[7]), // sem
                s[8], // division
                Integer.parseInt(s[9]), // points
                Double.parseDouble(s[10]), // cgpa
                studentRole
            );
        }
    }

    private void seedFacultyTeachingAllocations() {
        Subject pps = subjectRepository.findByCode("CS101").orElse(null);
        Subject math1 = subjectRepository.findByCode("MA101").orElse(null);
        Subject roboIntro = subjectRepository.findByCode("RO101").orElse(null);
        Subject edc = subjectRepository.findByCode("ET102").orElse(null);
        Subject dsa = subjectRepository.findByCode("CS301").orElse(null);
        Subject coa = subjectRepository.findByCode("CS302").orElse(null);
        Subject dbms = subjectRepository.findByCode("IT302").orElse(null);
        Subject oopJava = subjectRepository.findByCode("AI301").orElse(null);
        Subject deld = subjectRepository.findByCode("ET301").orElse(null);
        Subject sensors = subjectRepository.findByCode("RO301").orElse(null);
        Subject os = subjectRepository.findByCode("CS501").orElse(null);
        Subject devops = subjectRepository.findByCode("CS502").orElse(null);
        Subject cn = subjectRepository.findByCode("IT503").orElse(null);
        Subject ml = subjectRepository.findByCode("AI501").orElse(null);
        Subject iot = subjectRepository.findByCode("ET502").orElse(null);
        Subject kinematics = subjectRepository.findByCode("RO501").orElse(null);
        Subject distSys = subjectRepository.findByCode("CS701").orElse(null);
        Subject deepLearning = subjectRepository.findByCode("AI701").orElse(null);
        Subject cyberSec = subjectRepository.findByCode("IT702").orElse(null);
        Subject autoRobots = subjectRepository.findByCode("RO701").orElse(null);

        // 1. prof.kulkarni (COMP): SE Sem 3 (DSA) + TE Sem 5 (OS) + BE Sem 7 (Distributed Systems) across Div A and Div B
        if (dsa != null) assignFacultyToSubject("prof.kulkarni", dsa, "Div A", "AY 2025-2026");
        if (dsa != null) assignFacultyToSubject("prof.kulkarni", dsa, "Div B", "AY 2025-2026");
        if (os != null) assignFacultyToSubject("prof.kulkarni", os, "Div A", "AY 2025-2026");
        if (os != null) assignFacultyToSubject("prof.kulkarni", os, "Div B", "AY 2025-2026");
        if (distSys != null) assignFacultyToSubject("prof.kulkarni", distSys, "Div A", "AY 2025-2026");
        if (distSys != null) assignFacultyToSubject("prof.kulkarni", distSys, "Div B", "AY 2025-2026");

        // 2. prof.mehta (COMP): FE Sem 1 (PPS Python) + SE Sem 4 (COA) + TE Sem 5 (DevOps)
        if (pps != null) assignFacultyToSubject("prof.mehta", pps, "Div A", "AY 2025-2026");
        if (coa != null) assignFacultyToSubject("prof.mehta", coa, "Div A", "AY 2025-2026");
        if (devops != null) assignFacultyToSubject("prof.mehta", devops, "Div A", "AY 2025-2026");

        // 3. prof.sharma (IT): SE Sem 3 (DBMS) + TE Sem 5 (Computer Networks) + BE Sem 7 (Cyber Security)
        if (dbms != null) assignFacultyToSubject("prof.sharma", dbms, "Div A", "AY 2025-2026");
        if (cn != null) assignFacultyToSubject("prof.sharma", cn, "Div A", "AY 2025-2026");
        if (cyberSec != null) assignFacultyToSubject("prof.sharma", cyberSec, "Div A", "AY 2025-2026");

        // 4. prof.desai (IT): FE Sem 1 (Engineering Math) + SE Sem 3 (DBMS Div B)
        if (math1 != null) assignFacultyToSubject("prof.desai", math1, "Div A", "AY 2025-2026");
        if (dbms != null) assignFacultyToSubject("prof.desai", dbms, "Div B", "AY 2025-2026");

        // 5. prof.patil (AIDS): SE Sem 3 (OOP Java) + TE Sem 5 (Machine Learning) + BE Sem 7 (Deep Learning)
        if (oopJava != null) assignFacultyToSubject("prof.patil", oopJava, "Div A", "AY 2025-2026");
        if (ml != null) assignFacultyToSubject("prof.patil", ml, "Div A", "AY 2025-2026");
        if (deepLearning != null) assignFacultyToSubject("prof.patil", deepLearning, "Div A", "AY 2025-2026");

        // 6. prof.verma (AIDS): FE Sem 1 (PPS Python) + TE Sem 5 (Machine Learning Div B)
        if (pps != null) assignFacultyToSubject("prof.verma", pps, "Div B", "AY 2025-2026");
        if (ml != null) assignFacultyToSubject("prof.verma", ml, "Div B", "AY 2025-2026");

        // 7. prof.deshmukh (ENTC): SE Sem 3 (Digital Electronics) + TE Sem 5 (Embedded Systems IoT)
        if (deld != null) assignFacultyToSubject("prof.deshmukh", deld, "Div A", "AY 2025-2026");
        if (iot != null) assignFacultyToSubject("prof.deshmukh", iot, "Div A", "AY 2025-2026");

        // 8. prof.bapat (ENTC): FE Sem 2 (Basic Electrical) + SE Sem 3 (Digital Electronics Div B)
        if (edc != null) assignFacultyToSubject("prof.bapat", edc, "Div A", "AY 2025-2026");
        if (deld != null) assignFacultyToSubject("prof.bapat", deld, "Div B", "AY 2025-2026");

        // 9. prof.joshi (ROBO): FE Sem 1 (Robotics Intro) + SE Sem 3 (Sensors & Actuators) + TE Sem 5 (Kinematics) + BE Sem 7 (Autonomous Mobile Robotics)
        if (roboIntro != null) assignFacultyToSubject("prof.joshi", roboIntro, "Div A", "AY 2025-2026");
        if (sensors != null) assignFacultyToSubject("prof.joshi", sensors, "Div A", "AY 2025-2026");
        if (kinematics != null) assignFacultyToSubject("prof.joshi", kinematics, "Div A", "AY 2025-2026");
        if (autoRobots != null) assignFacultyToSubject("prof.joshi", autoRobots, "Div A", "AY 2025-2026");

        // 10. prof.chavan (ROBO): SE Sem 3 (Sensors Div B) + TE Sem 5 (Kinematics Div B)
        if (sensors != null) assignFacultyToSubject("prof.chavan", sensors, "Div B", "AY 2025-2026");
        if (kinematics != null) assignFacultyToSubject("prof.chavan", kinematics, "Div B", "AY 2025-2026");
    }

    private void seedBaselineDiagnostics() {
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
                        .dueTimeStr("Due in 2 days")
                        .pointsReward(50)
                        .status("PENDING")
                        .build());
            }
        }
    }

    private AcademicYear getOrCreateAcademicYear(String code, String name) {
        return academicYearRepository.findByCode(code)
                .orElseGet(() -> academicYearRepository.save(AcademicYear.builder()
                        .code(code)
                        .name(name)
                        .build()));
    }

    private Semester getOrCreateSemester(AcademicYear year, int semNum, String termType) {
        return semesterRepository.findBySemesterNumber(semNum)
                .orElseGet(() -> semesterRepository.save(Semester.builder()
                        .academicYear(year)
                        .semesterNumber(semNum)
                        .termType(termType)
                        .build()));
    }

    private Subject getOrCreateSubject(String code, String name, String dept, Semester sem, int credits) {
        return subjectRepository.findByCode(code)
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
                .filter(t -> t.getUnitNumber() == unit)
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
            }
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
        }
    }

    private void seedStudent(String username, String email, String first, String last, String rollNumber, String branch, String yearCode, int sem, String division, int points, double cgpa, Role studentRole) {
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
                    .division(division != null ? division : "A")
                    .admissionYear(2025 - (sem / 2))
                    .graduationYearExpected(2025 + (8 - sem) / 2)
                    .totalAdvisoryPoints(points)
                    .currentCgpa(cgpa)
                    .build());
        }
    }

    private void seedHistoricalExamScores() {
        log.info("Seeding realistic historical exam assessment scores into database...");
        List<StudentProfile> students = studentProfileRepository.findAll();

        for (StudentProfile student : students) {
            String username = student.getUser() != null ? student.getUser().getUsername() : "";
            List<Subject> branchSubjects = subjectRepository.findByDepartment(student.getBranch());
            double cgpa = student.getCurrentCgpa() != null ? student.getCurrentCgpa() : 7.5;
            double baseRatio = Math.max(0.48, Math.min(0.94, cgpa / 10.0));

            for (Subject subject : branchSubjects) {
                List<SyllabusTopic> topics = syllabusTopicRepository.findBySubjectId(subject.getId());
                SyllabusTopic defaultTopic = topics.isEmpty()
                        ? getOrCreateTopic(subject, 1, subject.getName() + " Fundamentals", "MEDIUM")
                        : topics.get(0);
                FacultyProfile evaluator = facultySubjectAssignmentRepository.findBySubjectId(subject.getId()).stream()
                        .findFirst()
                        .map(FacultySubjectAssignment::getFacultyProfile)
                        .orElse(null);

                // Authentic case for Ananya (TE COMP, Roll 23CS1009)
                if ("ananya".equals(username)) {
                    if ("CS101".equals(subject.getCode())) {
                        seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_1", 30.0, 27.0, LocalDate.now().minusMonths(18), "Strong problem-solving logic");
                        seedExamScore(student, subject, defaultTopic, evaluator, "IN_SEM", 30.0, 26.0, LocalDate.now().minusMonths(16), "Good python fundamentals");
                        seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_2", 30.0, 28.0, LocalDate.now().minusMonths(14), "Excellent loops and conditionals");
                        seedExamScore(student, subject, defaultTopic, evaluator, "TERM_WORK", 25.0, 24.0, LocalDate.now().minusMonths(13), "All lab assignments completed on time");
                        seedExamScore(student, subject, defaultTopic, evaluator, "PRELIM", 70.0, 64.0, LocalDate.now().minusMonths(12), "Consistent performance in prelims");
                    } else if ("MA101".equals(subject.getCode())) {
                        seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_1", 30.0, 24.0, LocalDate.now().minusMonths(18), "Good calculus methods");
                        seedExamScore(student, subject, defaultTopic, evaluator, "IN_SEM", 30.0, 23.0, LocalDate.now().minusMonths(16), "Clear linear algebra calculations");
                        seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_2", 30.0, 25.0, LocalDate.now().minusMonths(14), "Matrix operations cleared");
                        seedExamScore(student, subject, defaultTopic, evaluator, "TERM_WORK", 25.0, 22.0, LocalDate.now().minusMonths(13), "Regular tutorial submissions");
                        seedExamScore(student, subject, defaultTopic, evaluator, "PRELIM", 70.0, 57.0, LocalDate.now().minusMonths(12), "Passed with first class");
                    } else if ("CS301".equals(subject.getCode())) {
                        seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_1", 30.0, 25.0, LocalDate.now().minusMonths(10), "Solid linked lists and stack logic");
                        seedExamScore(student, subject, defaultTopic, evaluator, "IN_SEM", 30.0, 26.0, LocalDate.now().minusMonths(8), "Clear binary tree traversal solutions");
                        seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_2", 30.0, 24.0, LocalDate.now().minusMonths(6), "Graph traversal and queue structures good");
                        seedExamScore(student, subject, defaultTopic, evaluator, "TERM_WORK", 25.0, 23.0, LocalDate.now().minusMonths(5), "Completed all lab test cases");
                        seedExamScore(student, subject, defaultTopic, evaluator, "PRELIM", 70.0, 60.0, LocalDate.now().minusMonths(4), "Very good performance");
                    } else if ("CS302".equals(subject.getCode())) {
                        seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_1", 30.0, 24.0, LocalDate.now().minusMonths(10), "ALU design and instruction sets clear");
                        seedExamScore(student, subject, defaultTopic, evaluator, "IN_SEM", 30.0, 22.0, LocalDate.now().minusMonths(8), "Pipelining hazards understanding adequate");
                        seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_2", 30.0, 23.0, LocalDate.now().minusMonths(6), "Cache mapping techniques well presented");
                        seedExamScore(student, subject, defaultTopic, evaluator, "TERM_WORK", 25.0, 21.0, LocalDate.now().minusMonths(5), "Micro-architecture simulations checked");
                        seedExamScore(student, subject, defaultTopic, evaluator, "PRELIM", 70.0, 55.0, LocalDate.now().minusMonths(4), "Cleared CIE successfully");
                    } else if ("CS501".equals(subject.getCode())) {
                        // CS501 Operating Systems - Ananya's identified learning gap in Unit 3 Virtual Memory
                        SyllabusTopic vmTopic = topics.stream()
                                .filter(t -> t.getTitle().contains("Virtual Memory"))
                                .findFirst()
                                .orElse(defaultTopic);

                        seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_1", 30.0, 23.0, LocalDate.now().minusMonths(2), "Good process lifecycle understanding");
                        // Diagnostic Gap: 11 / 30 In-Sem! Triggers the remedial drill workflow
                        seedExamScore(student, subject, vmTopic, evaluator, "IN_SEM", 30.0, 11.0, LocalDate.now().minusWeeks(2), "Gap identified in Virtual Memory & Paging calculation");
                        seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_2", 30.0, 21.0, LocalDate.now().minusWeeks(1), "CPU scheduling and deadlocks satisfactory");
                        seedExamScore(student, subject, defaultTopic, evaluator, "TERM_WORK", 25.0, 20.0, LocalDate.now().minusDays(5), "Lab journals submitted");
                        seedExamScore(student, subject, defaultTopic, evaluator, "PRELIM", 70.0, 51.0, LocalDate.now().minusDays(2), "Borderline prelim performance");
                    } else if ("CS502".equals(subject.getCode())) {
                        seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_1", 30.0, 27.0, LocalDate.now().minusMonths(2), "Docker containerization practicals excellent");
                        seedExamScore(student, subject, defaultTopic, evaluator, "IN_SEM", 30.0, 26.0, LocalDate.now().minusWeeks(2), "CI/CD pipeline configuration verified");
                        seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_2", 30.0, 28.0, LocalDate.now().minusWeeks(1), "Kubernetes cluster setups flawless");
                        seedExamScore(student, subject, defaultTopic, evaluator, "TERM_WORK", 25.0, 24.0, LocalDate.now().minusDays(5), "All cloud infrastructure exercises verified");
                        seedExamScore(student, subject, defaultTopic, evaluator, "PRELIM", 70.0, 64.0, LocalDate.now().minusDays(2), "Top marks in DevOps cohort");
                    } else if ("CS701".equals(subject.getCode())) {
                        seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_1", 30.0, 25.0, LocalDate.now().minusDays(10), "Distributed systems RPC architecture clear");
                        seedExamScore(student, subject, defaultTopic, evaluator, "IN_SEM", 30.0, 24.0, LocalDate.now().minusDays(5), "Consensus algorithms evaluation");
                        seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_2", 30.0, 26.0, LocalDate.now().minusDays(2), "MapReduce and Hadoop components");
                        seedExamScore(student, subject, defaultTopic, evaluator, "TERM_WORK", 25.0, 22.0, LocalDate.now().minusDays(1), "Ongoing cloud lab evaluations");
                        seedExamScore(student, subject, defaultTopic, evaluator, "PRELIM", 70.0, 58.0, LocalDate.now(), "Projected prelim benchmark");
                    }
                    continue;
                }

                // Dynamic realistic distribution for other students
                if (defaultTopic != null) {
                    int seed = Math.abs((username.hashCode() * 31 + subject.getCode().hashCode() * 17));
                    double delta1 = ((seed % 7) - 3) * 0.025;
                    double delta2 = (((seed / 7) % 7) - 3) * 0.025;
                    double delta3 = (((seed / 49) % 7) - 3) * 0.025;

                    double rUT1 = Math.min(0.95, Math.max(0.42, baseRatio + delta1));
                    double rInSem = Math.min(0.95, Math.max(0.40, baseRatio + delta2));
                    double rUT2 = Math.min(0.95, Math.max(0.42, baseRatio + delta3));
                    double rTW = Math.min(0.96, Math.max(0.50, baseRatio + 0.04));
                    double rPrelim = Math.min(0.95, Math.max(0.42, baseRatio - 0.02));

                    seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_1", 30.0, Math.round(30.0 * rUT1 * 10.0) / 10.0, LocalDate.now().minusMonths(4), "Unit test 1 evaluation");
                    seedExamScore(student, subject, defaultTopic, evaluator, "IN_SEM", 30.0, Math.round(30.0 * rInSem * 10.0) / 10.0, LocalDate.now().minusMonths(3), "In-semester evaluation");
                    seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_2", 30.0, Math.round(30.0 * rUT2 * 10.0) / 10.0, LocalDate.now().minusMonths(2), "Unit test 2 evaluation");
                    seedExamScore(student, subject, defaultTopic, evaluator, "TERM_WORK", 25.0, Math.round(25.0 * rTW * 10.0) / 10.0, LocalDate.now().minusMonths(1), "Continuous term work assessment");
                    seedExamScore(student, subject, defaultTopic, evaluator, "PRELIM", 70.0, Math.round(70.0 * rPrelim * 10.0) / 10.0, LocalDate.now().minusWeeks(2), "Preliminary examination evaluation");
                }
            }
        }
        log.info("Historical exam assessment scores seeded successfully.");
    }

    private void seedExamScore(StudentProfile student, Subject subject, SyllabusTopic topic, FacultyProfile evaluator, String examType, double maxMarks, double obtMarks, LocalDate date, String remarks) {
        if (topic == null) return;
        examAssessmentScoreRepository.save(ExamAssessmentScore.builder()
                .studentProfile(student)
                .subject(subject)
                .topic(topic)
                .evaluator(evaluator)
                .examType(examType)
                .maxMarks(maxMarks)
                .obtainedMarks(obtMarks)
                .examDate(date)
                .academicYear("AY 2025-2026")
                .remarks(remarks)
                .build());
    }
}
