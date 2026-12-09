package com.no_student_left_behind.backend.service.impl;

import com.no_student_left_behind.backend.entity.*;
import com.no_student_left_behind.backend.entity.FacultyAssignment;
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
    private final AssessmentSchemeRepository assessmentSchemeRepository;
    private final AssessmentComponentRepository assessmentComponentRepository;
    private final HodAppointmentRepository hodAppointmentRepository;
    private final DepartmentAdminAssignmentRepository departmentAdminAssignmentRepository;
    private final DiagnosticQuizRepository diagnosticQuizRepository;
    private final DiagnosticQuestionRepository diagnosticQuestionRepository;
    private final FacultyAssignmentRepository facultyAssignmentRepository;
    private final PasswordEncoder passwordEncoder;

    @PersistenceContext
    private EntityManager entityManager;

    @org.springframework.beans.factory.annotation.Value("${app.seed.enabled:true}")
    private boolean seedEnabled;

    @org.springframework.beans.factory.annotation.Value("${app.seed.force-reset:false}")
    private boolean forceReset;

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
                    "assessment_components, " +
                    "assessment_schemes, " +
                    "department_admin_assignments, " +
                    "hod_appointments, " +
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
        if (!seedEnabled) {
            log.info("Data initialization is disabled (app.seed.enabled=false).");
            return;
        }
        if (forceReset) {
            log.info("Forced data reset enabled (app.seed.force-reset=true). Re-seeding clean dataset...");
            resetAndSeedAllData();
            return;
        }
        if (userRepository.count() > 0) {
            log.info("Database already contains existing records ({} users found). Preserving data on startup.", userRepository.count());
            seedFacultyQuestionBankIfEmpty();
            seedFacultyAssignmentsIfEmpty();
            seedHistoricalExamScoresIfEmpty();
            return;
        }
        log.info("Starting JIT Academic System Clean Data Reset & Initialization for initial setup...");
        resetAndSeedAllData();
    }

    private void seedAllData() {
        log.info("Seeding full clean dataset with 100 users...");

        // 1. Roles
        try {
            entityManager.createNativeQuery("ALTER TABLE roles DROP CONSTRAINT IF EXISTS roles_name_check").executeUpdate();
        } catch (Exception ignored) {}

        Role studentRole = roleRepository.save(Role.builder().name(RoleName.ROLE_STUDENT).build());
        Role facultyRole = roleRepository.save(Role.builder().name(RoleName.ROLE_FACULTY).build());
        Role adminRole = roleRepository.save(Role.builder().name(RoleName.ROLE_ADMIN).build());
        Role deptAdminRole = roleRepository.save(Role.builder().name(RoleName.ROLE_DEPT_ADMIN).build());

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

        // 7. Seed HOD Appointments and Department Admin
        seedHodAppointments();
        seedDepartmentAdmin(deptAdminRole);

        // 8. Seed 89 Students across 5 departments, 4 academic years, and 8 semesters
        seedStudents(studentRole);

        // 9. Multi-Semester Teaching Allocations for the 10 Faculties
        seedFacultyTeachingAllocations();

        // 10. Baseline Diagnostic & Micro-Task for Student Demonstration
        seedBaselineDiagnostics();

        // 11. Real Historical Exam Assessment Scores (CIE Marks Ledger)
        seedHistoricalExamScores();

        log.info("JIT Academic System Initialization Complete! 100 Total Users (1 Admin, 1 Dept Admin, 10 Faculties, 89 Students) Ready.");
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

        // ==========================================
        // 1. COMPUTER ENGINEERING (COMP)
        // ==========================================
        Subject pps = getOrCreateSubject("CS101", "Programming & Problem Solving (Python)", "Computer Engineering", sem1, 4);
        seedSubjectWithUnits(pps, new String[][]{
            {"Python Syntax, Data Types & Control Structures", "EASY"},
            {"Functions, Recursion & Modular Programming", "MEDIUM"},
            {"Object-Oriented Programming & File I/O", "MEDIUM"},
            {"Exception Handling, Iterators & Generators", "MEDIUM"},
            {"NumPy Arrays, Data Analysis & Visualization", "HARD"}
        });

        Subject math1 = getOrCreateSubject("MA101", "Engineering Mathematics I", "Computer Engineering", sem1, 4);
        seedSubjectWithUnits(math1, new String[][]{
            {"Differential Calculus & Partial Derivatives", "MEDIUM"},
            {"Matrices, Linear Systems & Eigenvalues", "HARD"},
            {"Multiple Integrals & Vector Calculus", "HARD"},
            {"Infinite Series, Taylor & Fourier Expansions", "HARD"},
            {"First Order Differential Equations & Physical Modeling", "MEDIUM"}
        });

        Subject oopCpp = getOrCreateSubject("CS102", "Object-Oriented Programming with C++", "Computer Engineering", sem2, 4);
        seedSubjectWithUnits(oopCpp, new String[][]{
            {"OOP Concepts, Classes, Objects & Constructors", "EASY"},
            {"Operator Overloading & Custom Type Conversions", "MEDIUM"},
            {"Inheritance, Dynamic Binding & Polymorphism", "MEDIUM"},
            {"Templates, Generic Programming & STL Algorithms", "HARD"},
            {"Exception Handling, Modern C++17/20 & Smart Pointers", "HARD"}
        });

        Subject dld = getOrCreateSubject("CS103", "Digital Logic & Computer Design", "Computer Engineering", sem2, 4);
        seedSubjectWithUnits(dld, new String[][]{
            {"Boolean Algebra, Logic Gates & Karnaugh Maps", "EASY"},
            {"Combinational Logic (Adders, Multiplexers, Decoders)", "MEDIUM"},
            {"Sequential Circuits, Flip-Flops & Latches", "MEDIUM"},
            {"Synchronous Counters & Shift Registers Design", "HARD"},
            {"Semiconductor Memory, ROM, RAM & PLDs", "MEDIUM"}
        });

        Subject dsa = getOrCreateSubject("CS301", "Data Structures & Algorithms", "Computer Engineering", sem3, 4);
        seedSubjectWithUnits(dsa, new String[][]{
            {"Arrays, Structures & Pointer Arithmetic", "MEDIUM"},
            {"Stacks, Queues & Circular Buffers", "MEDIUM"},
            {"Trees, Binary Search Trees & AVL Balancing", "HARD"},
            {"Graphs, BFS/DFS & Shortest Path Algorithms", "HARD"},
            {"Dynamic Programming & Greedy Strategies", "HARD"}
        });

        Subject dmgt = getOrCreateSubject("CS303", "Discrete Mathematics & Graph Theory", "Computer Engineering", sem3, 4);
        seedSubjectWithUnits(dmgt, new String[][]{
            {"Set Theory, Relations & Equivalence Classes", "EASY"},
            {"Propositional Logic & Proof Techniques", "MEDIUM"},
            {"Combinatorics, Recurrence & Generating Functions", "HARD"},
            {"Graph Theory, Trees & Minimum Spanning Trees", "HARD"},
            {"Algebraic Structures, Groups, Rings & Monoids", "HARD"}
        });

        Subject coa = getOrCreateSubject("CS302", "Computer Organization & Architecture", "Computer Engineering", sem4, 4);
        seedSubjectWithUnits(coa, new String[][]{
            {"Processor Architecture, ALU & Instruction Sets", "MEDIUM"},
            {"Pipelining Hazards & Micro-Architecture", "HARD"},
            {"Memory Hierarchy, Cache Mapping & Virtual Memory", "HARD"},
            {"I/O Organization, Interrupts & DMA Controllers", "MEDIUM"},
            {"Multiprocessors, Cache Coherence & Parallelism", "HARD"}
        });

        Subject micro = getOrCreateSubject("CS401", "Microprocessors & Interfacing", "Computer Engineering", sem4, 4);
        seedSubjectWithUnits(micro, new String[][]{
            {"8086 Microprocessor Architecture & Registers", "MEDIUM"},
            {"Assembly Language Programming & Addressing Modes", "HARD"},
            {"Memory & I/O Port Interfacing", "HARD"},
            {"Programmable Peripheral Interface (8255, 8254, 8259)", "HARD"},
            {"ARM Architecture & Modern Embedded Controllers", "MEDIUM"}
        });

        Subject os = getOrCreateSubject("CS501", "Operating Systems", "Computer Engineering", sem5, 4);
        seedSubjectWithUnits(os, new String[][]{
            {"Process Synchronization, Mutex & Semaphores", "MEDIUM"},
            {"CPU Scheduling & Banker's Deadlock Avoidance", "MEDIUM"},
            {"Virtual Memory, Paging & Page Replacement", "HARD"},
            {"File Systems & Disk I/O Architecture", "MEDIUM"},
            {"Device Management & System Security", "MEDIUM"}
        });

        Subject devops = getOrCreateSubject("CS502", "DevOps & Cloud Infrastructure", "Computer Engineering", sem5, 4);
        seedSubjectWithUnits(devops, new String[][]{
            {"Docker Containerization & Multi-Stage Builds", "MEDIUM"},
            {"CI/CD Automation Pipelines with GitHub Actions", "MEDIUM"},
            {"Kubernetes Architecture, Pods & Deployments", "HARD"},
            {"Infrastructure as Code with Terraform", "HARD"},
            {"Cloud Monitoring with Prometheus & Grafana", "MEDIUM"}
        });

        Subject se = getOrCreateSubject("CS601", "Software Engineering & Agile Methodologies", "Computer Engineering", sem6, 4);
        seedSubjectWithUnits(se, new String[][]{
            {"Software Process Models & Agile Frameworks (Scrum/Kanban)", "EASY"},
            {"Requirements Engineering, Use Cases & UML Modeling", "MEDIUM"},
            {"Design Patterns, SOLID Principles & Clean Code", "MEDIUM"},
            {"Automated Testing, Test-Driven Development & CI Integration", "HARD"},
            {"Software Quality Metrics, Estimation & Project Management", "MEDIUM"}
        });

        Subject cd = getOrCreateSubject("CS602", "Compiler Design & Automata Theory", "Computer Engineering", sem6, 4);
        seedSubjectWithUnits(cd, new String[][]{
            {"Finite Automata, Regular Expressions & Lexical Analysis (Lex)", "MEDIUM"},
            {"Context-Free Grammars, LL(1) & LR Parsers (Yacc)", "HARD"},
            {"Syntax Directed Translation & Intermediate Code Generation", "HARD"},
            {"Symbol Table Management & Type Checking Systems", "MEDIUM"},
            {"Code Optimization Techniques & Target Code Generation", "HARD"}
        });

        Subject distSys = getOrCreateSubject("CS701", "Distributed Systems & Cloud Computing", "Computer Engineering", sem7, 4);
        seedSubjectWithUnits(distSys, new String[][]{
            {"Distributed Systems Architecture & RPC", "MEDIUM"},
            {"Consensus Algorithms & Fault Tolerance", "HARD"},
            {"MapReduce, Distributed Storage & Cloud Computing", "HARD"},
            {"Distributed Key-Value Stores & Consistency Models", "HARD"},
            {"Cloud Virtualization, Hypervisors & Serverless", "MEDIUM"}
        });

        Subject aiExp = getOrCreateSubject("CS702", "Artificial Intelligence & Expert Systems", "Computer Engineering", sem7, 4);
        seedSubjectWithUnits(aiExp, new String[][]{
            {"Heuristic Search Strategies (A*, IDA*, Alpha-Beta Pruning)", "MEDIUM"},
            {"Knowledge Representation & First-Order Predicate Logic", "MEDIUM"},
            {"Uncertainty Reasoning & Bayesian Networks", "HARD"},
            {"Automated Planning & Markov Decision Processes", "HARD"},
            {"Rule-Based Expert Systems & Inference Engines", "MEDIUM"}
        });

        Subject hpc = getOrCreateSubject("CS801", "High Performance Computing & GPU Architecture", "Computer Engineering", sem8, 4);
        seedSubjectWithUnits(hpc, new String[][]{
            {"Parallel Computing Models, Amdahl's Law & Flynn's Taxonomy", "MEDIUM"},
            {"Shared-Memory Programming with OpenMP", "HARD"},
            {"Distributed-Memory Parallelism with MPI", "HARD"},
            {"GPU Architecture & CUDA Kernel Programming", "HARD"},
            {"Parallel Algorithms for Linear Algebra & Graph Analytics", "HARD"}
        });

        Subject cloudNative = getOrCreateSubject("CS802", "Cloud Native Architectures & Microservices", "Computer Engineering", sem8, 4);
        seedSubjectWithUnits(cloudNative, new String[][]{
            {"Domain-Driven Design & Microservice Decomposition", "MEDIUM"},
            {"Service Mesh, Envoy Proxy & Istio Traffic Control", "HARD"},
            {"Event-Driven Messaging with Apache Kafka", "HARD"},
            {"Distributed Tracing with OpenTelemetry & Jaeger", "MEDIUM"},
            {"Chaos Engineering, Resiliency & Zero Trust Security", "HARD"}
        });

        // ==========================================
        // 2. INFORMATION TECHNOLOGY (IT)
        // ==========================================
        Subject itIntro = getOrCreateSubject("IT101", "Fundamentals of Information Technology", "Information Technology", sem1, 4);
        seedSubjectWithUnits(itIntro, new String[][]{
            {"IT Infrastructure, Computer Systems & Peripherals", "EASY"},
            {"Number Systems, Information Encoding & ASCII/Unicode", "EASY"},
            {"Internet Protocols, DNS, HTTP/HTTPS & Routing Basics", "MEDIUM"},
            {"Database Foundations & Relational Data Concepts", "MEDIUM"},
            {"Information Security Principles & Cloud Fundamentals", "EASY"}
        });

        Subject itDs = getOrCreateSubject("IT201", "Data Structures using Java", "Information Technology", sem2, 4);
        seedSubjectWithUnits(itDs, new String[][]{
            {"Java Collections, Abstract Data Types & Dynamic Arrays", "EASY"},
            {"Linked Lists, Stacks & Queues Implementations", "MEDIUM"},
            {"Binary Trees, Binary Search Trees & Tree Traversals", "HARD"},
            {"Hashing, Hash Tables & Hash Collision Resolution", "MEDIUM"},
            {"Sorting, Searching & Graph Traversal Algorithms", "HARD"}
        });

        Subject dbms = getOrCreateSubject("IT302", "Database Management Systems", "Information Technology", sem3, 4);
        seedSubjectWithUnits(dbms, new String[][]{
            {"Relational Data Model & ER Diagrams", "EASY"},
            {"Complex SQL Queries, Subqueries & Joins", "MEDIUM"},
            {"Relational Normalization (1NF, 2NF, 3NF, BCNF)", "HARD"},
            {"Transaction ACID Properties & Concurrency Control", "HARD"},
            {"B-Trees & Hash Indexing Internals", "HARD"}
        });

        Subject itOop = getOrCreateSubject("IT303", "Object-Oriented Software Development", "Information Technology", sem3, 4);
        seedSubjectWithUnits(itOop, new String[][]{
            {"Advanced Java, Generics & Streams API", "MEDIUM"},
            {"Multithreading, Concurrency Utilities & Locks", "HARD"},
            {"I/O Streams, Serialization & Socket Programming", "MEDIUM"},
            {"Design Patterns (Singleton, Factory, Observer)", "MEDIUM"},
            {"Automated Unit Testing with JUnit & Mockito", "MEDIUM"}
        });

        Subject itDaa = getOrCreateSubject("IT401", "Design & Analysis of Algorithms", "Information Technology", sem4, 4);
        seedSubjectWithUnits(itDaa, new String[][]{
            {"Asymptotic Analysis, Big-O & Divide and Conquer", "MEDIUM"},
            {"Greedy Algorithms & Dynamic Programming", "HARD"},
            {"Backtracking & Branch-and-Bound Techniques", "HARD"},
            {"String Matching (KMP, Rabin-Karp Algorithms)", "HARD"},
            {"NP-Completeness & Approximation Algorithms", "HARD"}
        });

        Subject itSys = getOrCreateSubject("IT402", "Operating Systems & Systems Programming", "Information Technology", sem4, 4);
        seedSubjectWithUnits(itSys, new String[][]{
            {"Kernel Architecture, System Calls & Process Lifecycle", "MEDIUM"},
            {"Inter-Process Communication (Pipes, Sockets, Shared Memory)", "HARD"},
            {"Memory Management, Paging & Virtual Memory in Linux", "HARD"},
            {"Bash Shell Scripting & POSIX C Programming", "MEDIUM"},
            {"File System Architecture & Inode Operations", "MEDIUM"}
        });

        Subject cn = getOrCreateSubject("IT503", "Computer Networks & Security", "Information Technology", sem5, 4);
        seedSubjectWithUnits(cn, new String[][]{
            {"OSI & TCP/IP Layer Architectures, Framing & CRC", "MEDIUM"},
            {"Medium Access Control, CSMA/CD & Ethernet Switching", "MEDIUM"},
            {"IP Addressing (IPv4/IPv6), Subnetting & Routing (OSPF/BGP)", "HARD"},
            {"Transport Layer Protocols (TCP Flow/Congestion Control & UDP)", "HARD"},
            {"Network Security Protocols (SSL/TLS, IPSec & Firewalls)", "HARD"}
        });

        Subject fullStack = getOrCreateSubject("IT504", "Full Stack Web Technologies", "Information Technology", sem5, 4);
        seedSubjectWithUnits(fullStack, new String[][]{
            {"Modern JavaScript (ES6+), Async/Await & Fetch API", "EASY"},
            {"Component-Based UI with React.js & State Management", "MEDIUM"},
            {"RESTful Web APIs with Node.js & Express.js", "MEDIUM"},
            {"MongoDB Schema Design & Mongoose ODM", "MEDIUM"},
            {"Web Security, JWT Authentication & CORS Policies", "HARD"}
        });

        Subject cloudBigData = getOrCreateSubject("IT601", "Cloud Computing & Big Data Technologies", "Information Technology", sem6, 4);
        seedSubjectWithUnits(cloudBigData, new String[][]{
            {"Cloud Service Models (IaaS, PaaS, SaaS) & AWS Services", "MEDIUM"},
            {"Hadoop Distributed File System (HDFS) & MapReduce", "MEDIUM"},
            {"Apache Spark, Spark SQL & Distributed DataFrames", "HARD"},
            {"Stream Processing with Apache Kafka & Flink", "HARD"},
            {"NoSQL Architectures (Cassandra, HBase) & Data Lakes", "HARD"}
        });

        Subject mobileDev = getOrCreateSubject("IT602", "Mobile Application Development", "Information Technology", sem6, 4);
        seedSubjectWithUnits(mobileDev, new String[][]{
            {"Android Platform Architecture & Lifecycle Management", "EASY"},
            {"UI Layouts, Material Design & Fragment Navigation", "MEDIUM"},
            {"Local Data Persistence with Room SQLite", "MEDIUM"},
            {"Background Services & WorkManager Scheduling", "HARD"},
            {"REST API Integration with Retrofit & Play Store Deployment", "MEDIUM"}
        });

        Subject cyberSec = getOrCreateSubject("IT702", "Information & Cyber Security", "Information Technology", sem7, 4);
        seedSubjectWithUnits(cyberSec, new String[][]{
            {"Classical & Modern Symmetric Cryptography (AES, DES)", "MEDIUM"},
            {"Asymmetric Cryptography (RSA, Elliptic Curves) & PKI", "HARD"},
            {"Cryptographic Hashes (SHA-256), HMAC & Digital Signatures", "MEDIUM"},
            {"Vulnerability Assessment & Web Application Penetration Testing", "HARD"},
            {"Security Operations (SOC), SIEM Monitoring & Incident Handling", "MEDIUM"}
        });

        Subject enterpriseSys = getOrCreateSubject("IT703", "Enterprise Systems & Application Architecture", "Information Technology", sem7, 4);
        seedSubjectWithUnits(enterpriseSys, new String[][]{
            {"Enterprise Architecture Patterns & Service-Oriented Architecture", "MEDIUM"},
            {"Enterprise Integration Patterns & Message Brokers", "HARD"},
            {"Distributed Caching Strategies with Redis", "MEDIUM"},
            {"API Gateway Patterns, Throttling & Rate Limiting", "HARD"},
            {"High Availability, Disaster Recovery & Cloud Resilience", "HARD"}
        });

        Subject blockchain = getOrCreateSubject("IT801", "Blockchain Technology & Smart Contracts", "Information Technology", sem8, 4);
        seedSubjectWithUnits(blockchain, new String[][]{
            {"Distributed Ledger Principles, Cryptographic Links & Merkle Trees", "MEDIUM"},
            {"Consensus Protocols (Proof of Work, Proof of Stake, PBFT)", "HARD"},
            {"Ethereum Virtual Machine & Solidity Smart Contract Development", "HARD"},
            {"Decentralized Applications (DApps) & Web3 Interaction", "HARD"},
            {"Enterprise Blockchains (Hyperledger Fabric) & DeFi Concepts", "MEDIUM"}
        });

        Subject storageDataCenter = getOrCreateSubject("IT802", "Information Storage & Data Center Management", "Information Technology", sem8, 4);
        seedSubjectWithUnits(storageDataCenter, new String[][]{
            {"Storage Architectures (DAS, NAS, SAN) & Fibre Channel", "MEDIUM"},
            {"RAID Configurations, Storage Virtualization & Thin Provisioning", "MEDIUM"},
            {"Software-Defined Storage (SDS) & Object Stores (S3)", "HARD"},
            {"Data Center Topologies, Spine-Leaf & Software-Defined Networking", "HARD"},
            {"Disaster Recovery, Snapshotting & Data Deduplication", "MEDIUM"}
        });

        // ==========================================
        // 3. ARTIFICIAL INTELLIGENCE & DATA SCIENCE (AIDS)
        // ==========================================
        Subject aiIntro = getOrCreateSubject("AI101", "Computational Thinking & Python for Data Science", "Artificial Intelligence & Data Science", sem1, 4);
        seedSubjectWithUnits(aiIntro, new String[][]{
            {"Python Core Syntax, Data Structures & Control Flow", "EASY"},
            {"Functional Programming, Comprehensions & Lambdas", "MEDIUM"},
            {"Numerical Computing with NumPy Multi-Dimensional Arrays", "MEDIUM"},
            {"Data Analysis & Manipulation with Pandas DataFrames", "HARD"},
            {"Exploratory Data Visualization with Matplotlib & Seaborn", "MEDIUM"}
        });

        Subject aiStats = getOrCreateSubject("AI201", "Probability & Applied Statistics for Data Science", "Artificial Intelligence & Data Science", sem2, 4);
        seedSubjectWithUnits(aiStats, new String[][]{
            {"Probability Rules, Conditional Probability & Bayes' Theorem", "MEDIUM"},
            {"Random Variables & Probability Distributions (Normal, Binomial)", "MEDIUM"},
            {"Central Limit Theorem, Sampling & Hypothesis Testing", "HARD"},
            {"Confidence Intervals & Maximum Likelihood Estimation", "HARD"},
            {"Linear Regression Analysis, ANOVA & Correlation Metrics", "HARD"}
        });

        Subject oopJava = getOrCreateSubject("AI301", "Object-Oriented Programming with Java", "Artificial Intelligence & Data Science", sem3, 4);
        seedSubjectWithUnits(oopJava, new String[][]{
            {"Java Syntax, Class Design, Encapsulation & Polymorphism", "EASY"},
            {"Inheritance, Abstract Classes & Interface Contracts", "MEDIUM"},
            {"Java Collections Framework & Generic Data Structures", "MEDIUM"},
            {"Exception Handling, Checked/Unchecked & Custom Errors", "MEDIUM"},
            {"Java Stream API, Lambda Expressions & Parallel Streams", "HARD"}
        });

        Subject dataWrangling = getOrCreateSubject("AI302", "Data Wrangling & Feature Engineering", "Artificial Intelligence & Data Science", sem3, 4);
        seedSubjectWithUnits(dataWrangling, new String[][]{
            {"Data Quality Auditing, Missing Value & Outlier Imputation", "MEDIUM"},
            {"Feature Transformations (Standardization, MinMax, Log)", "MEDIUM"},
            {"Categorical Encoding Techniques & Target Encoding", "MEDIUM"},
            {"Dimensionality Reduction with PCA & t-SNE", "HARD"},
            {"Feature Selection Algorithms (Filter, Wrapper, Embedded)", "HARD"}
        });

        Subject aiSearch = getOrCreateSubject("AI401", "Artificial Intelligence & State Space Search", "Artificial Intelligence & Data Science", sem4, 4);
        seedSubjectWithUnits(aiSearch, new String[][]{
            {"Intelligent Agents & Problem Formulation", "EASY"},
            {"Uninformed Search (BFS, DFS, Uniform Cost Search)", "MEDIUM"},
            {"Heuristic Search Strategies (A*, Greedy Best-First)", "HARD"},
            {"Game Playing, Minimax Algorithm & Alpha-Beta Pruning", "HARD"},
            {"Constraint Satisfaction Problems & Forward Checking", "HARD"}
        });

        Subject analyticsDb = getOrCreateSubject("AI402", "Modern Database Systems for Analytics", "Artificial Intelligence & Data Science", sem4, 4);
        seedSubjectWithUnits(analyticsDb, new String[][]{
            {"Analytical SQL, Window Functions & CTEs", "MEDIUM"},
            {"Columnar Storage Formats & OLAP Architectures", "HARD"},
            {"Document Stores (MongoDB) & Aggregation Pipelines", "MEDIUM"},
            {"Graph Databases (Neo4j) & Cypher Query Modeling", "HARD"},
            {"Vector Databases & Similarity Search Indexing (HNSW)", "HARD"}
        });

        Subject ml = getOrCreateSubject("AI501", "Machine Learning & Statistical Modeling", "Artificial Intelligence & Data Science", sem5, 4);
        seedSubjectWithUnits(ml, new String[][]{
            {"Supervised Learning, Linear & Logistic Regression", "MEDIUM"},
            {"Decision Trees, Random Forests & Ensemble Methods", "MEDIUM"},
            {"Support Vector Machines & Kernel Methods", "HARD"},
            {"Unsupervised Clustering & PCA Dimensionality Reduction", "MEDIUM"},
            {"Model Evaluation Metrics, Cross-Validation & Overfitting", "HARD"}
        });

        Subject dataMining = getOrCreateSubject("AI502", "Data Mining & Business Analytics", "Artificial Intelligence & Data Science", sem5, 4);
        seedSubjectWithUnits(dataMining, new String[][]{
            {"Data Warehouse Schemas (Star, Snowflake) & ETL Pipelines", "MEDIUM"},
            {"Association Rule Mining (Apriori & FP-Growth Algorithms)", "HARD"},
            {"Density-Based Clustering (DBSCAN) & Hierarchical Methods", "HARD"},
            {"Anomaly Detection Algorithms & Isolation Forests", "HARD"},
            {"Predictive Analytics Dashboards & Model Scoring", "MEDIUM"}
        });

        Subject nlp = getOrCreateSubject("AI601", "Natural Language Processing & Text Mining", "Artificial Intelligence & Data Science", sem6, 4);
        seedSubjectWithUnits(nlp, new String[][]{
            {"Text Normalization, Tokenization & Morphological Analysis", "EASY"},
            {"N-gram Language Models & Part-of-Speech Tagging", "MEDIUM"},
            {"Word Embeddings (Word2Vec, GloVe, FastText)", "HARD"},
            {"Sequential Models with Recurrent Neural Networks & LSTMs", "HARD"},
            {"Transformer Architecture & Self-Attention Mechanisms", "HARD"}
        });

        Subject cv = getOrCreateSubject("AI602", "Computer Vision & Image Analytics", "Artificial Intelligence & Data Science", sem6, 4);
        seedSubjectWithUnits(cv, new String[][]{
            {"Image Processing Basics, Spatial Filtering & Edge Detectors", "MEDIUM"},
            {"Feature Descriptors (SIFT, SURF, ORB) & Image Matching", "HARD"},
            {"Convolutional Neural Networks & Transfer Learning (ResNet)", "HARD"},
            {"Object Detection Architectures (YOLO, Faster R-CNN)", "HARD"},
            {"Semantic Segmentation (U-Net) & Vision Transformers", "HARD"}
        });

        Subject deepLearning = getOrCreateSubject("AI701", "Deep Learning & Natural Language Processing", "Artificial Intelligence & Data Science", sem7, 4);
        seedSubjectWithUnits(deepLearning, new String[][]{
            {"Multi-Layer Perceptrons, Activation Functions & Backpropagation", "MEDIUM"},
            {"Deep Network Regularization (Dropout, BatchNorm, LayerNorm)", "MEDIUM"},
            {"Advanced Optimization Algorithms (AdamW, RMSprop)", "HARD"},
            {"Deep Generative Models, Autoencoders & GANs", "HARD"},
            {"Pre-trained Large Language Models (BERT, GPT Architecture)", "HARD"}
        });

        Subject rl = getOrCreateSubject("AI702", "Reinforcement Learning & Decision Making", "Artificial Intelligence & Data Science", sem7, 4);
        seedSubjectWithUnits(rl, new String[][]{
            {"Markov Decision Processes & Bellman Optimality Equations", "MEDIUM"},
            {"Dynamic Programming, Policy Iteration & Value Iteration", "HARD"},
            {"Model-Free Prediction & Control (Q-Learning, SARSA)", "HARD"},
            {"Deep Q-Networks (DQN) & Experience Replay", "HARD"},
            {"Policy Gradient Algorithms (REINFORCE, PPO, TRPO)", "HARD"}
        });

        Subject genAi = getOrCreateSubject("AI801", "Generative AI & Foundation Models", "Artificial Intelligence & Data Science", sem8, 4);
        seedSubjectWithUnits(genAi, new String[][]{
            {"Transformer Decoder Architectures & Causal Language Modeling", "MEDIUM"},
            {"Prompt Engineering, Chain-of-Thought & Few-Shot Learning", "MEDIUM"},
            {"Parameter-Efficient Fine-Tuning (LoRA, QLoRA, Prefix Tuning)", "HARD"},
            {"Retrieval-Augmented Generation (RAG) Systems & Vector Search", "HARD"},
            {"Latent Diffusion Models & Multimodal Generative Systems", "HARD"}
        });

        Subject aiEthics = getOrCreateSubject("AI802", "AI Ethics, Governance & Explainability", "Artificial Intelligence & Data Science", sem8, 4);
        seedSubjectWithUnits(aiEthics, new String[][]{
            {"Algorithmic Bias, Fairness Metrics & Disparate Impact", "EASY"},
            {"Explainable AI (SHAP Values, LIME & Integrated Gradients)", "HARD"},
            {"AI Safety, Hallucination Mitigation & Output Alignment", "MEDIUM"},
            {"Data Privacy Standards, Differential Privacy & Federated Learning", "HARD"},
            {"Global AI Governance Frameworks, EU AI Act & Compliance", "MEDIUM"}
        });

        // ==========================================
        // 4. ELECTRONICS & TELECOMMUNICATION (ENTC)
        // ==========================================
        Subject basicElec = getOrCreateSubject("ET101", "Basic Electrical Engineering", "Electronics & Telecommunication", sem1, 4);
        seedSubjectWithUnits(basicElec, new String[][]{
            {"DC Circuit Laws, Mesh & Nodal Analysis", "EASY"},
            {"Network Theorems (Thevenin, Norton, Maximum Power)", "MEDIUM"},
            {"Single-Phase AC Circuits & Resonance Phenomena", "MEDIUM"},
            {"Three-Phase AC Balanced & Unbalanced Systems", "HARD"},
            {"Magnetic Circuits, Inductance & Single-Phase Transformers", "MEDIUM"}
        });

        Subject edc = getOrCreateSubject("ET102", "Basic Electrical & Electronics", "Electronics & Telecommunication", sem2, 4);
        seedSubjectWithUnits(edc, new String[][]{
            {"PN Junction Diode Applications, Rectifiers & Filters", "EASY"},
            {"Zener Diode Regulators & Special Diodes", "EASY"},
            {"BJT Characteristics, Biasing Circuits & Amplification", "MEDIUM"},
            {"JFET & MOSFET Operation & Switching Characteristics", "MEDIUM"},
            {"Op-Amp Characteristics & Linear/Nonlinear Applications", "HARD"}
        });

        Subject deld = getOrCreateSubject("ET301", "Digital Electronics & Logic Design", "Electronics & Telecommunication", sem3, 4);
        seedSubjectWithUnits(deld, new String[][]{
            {"Karnaugh Maps Minimization & Quine-McCluskey Method", "MEDIUM"},
            {"Combinational Design (Adders, Multiplexers, Decoders)", "MEDIUM"},
            {"Sequential Logic, Flip-Flops & State Machine Design", "HARD"},
            {"Registers, Synchronous Counters & Clocked Circuits", "HARD"},
            {"Logic Families (TTL, CMOS) & Programmable Devices", "MEDIUM"}
        });

        Subject sigSys = getOrCreateSubject("ET303", "Signals & Systems", "Electronics & Telecommunication", sem3, 4);
        seedSubjectWithUnits(sigSys, new String[][]{
            {"Signal Classifications, Continuous & Discrete Time Operations", "EASY"},
            {"Linear Time-Invariant (LTI) Systems & Convolution Integral", "MEDIUM"},
            {"Continuous-Time Fourier Series & Fourier Transform", "HARD"},
            {"Laplace Transform & System Transfer Function Analysis", "HARD"},
            {"Z-Transform & Discrete-Time System Stability", "HARD"}
        });

        Subject analogComm = getOrCreateSubject("ET401", "Analog Communication & Modulation", "Electronics & Telecommunication", sem4, 4);
        seedSubjectWithUnits(analogComm, new String[][]{
            {"Amplitude Modulation (AM, DSB-SC, SSB, VSB) & Demodulators", "MEDIUM"},
            {"Angle Modulation (FM, PM) & Carson's Rule", "MEDIUM"},
            {"Noise in Analog Modulation & SNR Calculations", "HARD"},
            {"Superheterodyne Receiver Architecture & AGC", "MEDIUM"},
            {"Pulse Analog Modulation (PAM, PWM, PPM)", "MEDIUM"}
        });

        Subject emFields = getOrCreateSubject("ET402", "Electromagnetic Fields & Wave Theory", "Electronics & Telecommunication", sem4, 4);
        seedSubjectWithUnits(emFields, new String[][]{
            {"Vector Calculus & Electrostatic Fields (Gauss's Law)", "MEDIUM"},
            {"Magnetostatic Fields & Ampere's Circuital Law", "MEDIUM"},
            {"Maxwell's Equations in Differential & Integral Forms", "HARD"},
            {"Uniform Plane Waves in Lossless & Lossy Media", "HARD"},
            {"Transmission Line Theory, Impedance Matching & Smith Chart", "HARD"}
        });

        Subject iot = getOrCreateSubject("ET502", "Embedded Systems & IoT Architectures", "Electronics & Telecommunication", sem5, 4);
        seedSubjectWithUnits(iot, new String[][]{
            {"Embedded Microcontrollers & RISC/CISC Architectural Concepts", "EASY"},
            {"ARM Cortex-M Programming & Peripheral Interfacing", "MEDIUM"},
            {"IoT Protocols (MQTT, CoAP, HTTP REST)", "MEDIUM"},
            {"Wireless Sensor Networks, BLE & LoRaWAN Technologies", "HARD"},
            {"IoT Edge Gateways, Cloud Data Ingestion & Security", "HARD"}
        });

        Subject dsp = getOrCreateSubject("ET503", "Digital Signal Processing", "Electronics & Telecommunication", sem5, 4);
        seedSubjectWithUnits(dsp, new String[][]{
            {"Discrete Fourier Transform (DFT) & FFT Algorithms", "MEDIUM"},
            {"IIR Digital Filter Design (Butterworth, Chebyshev)", "HARD"},
            {"FIR Filter Design using Windowing Techniques", "HARD"},
            {"Finite Word Length Effects & Filter Quantization Noise", "HARD"},
            {"DSP Architecture & Real-Time Processing Implementations", "MEDIUM"}
        });

        Subject digitalComm = getOrCreateSubject("ET601", "Digital Communication & Coding Theory", "Electronics & Telecommunication", sem6, 4);
        seedSubjectWithUnits(digitalComm, new String[][]{
            {"Pulse Code Modulation (PCM), DPCM & Delta Modulation", "MEDIUM"},
            {"Digital Modulation Formats (BPSK, QPSK, 16-QAM)", "HARD"},
            {"Optimum Receivers, Matched Filters & Bit Error Rate", "HARD"},
            {"Information Entropy & Shannon's Channel Capacity", "MEDIUM"},
            {"Error Control Coding (Linear Block, Cyclic & Convolutional)", "HARD"}
        });

        Subject vlsi = getOrCreateSubject("ET602", "VLSI Design & Hardware Description Languages", "Electronics & Telecommunication", sem6, 4);
        seedSubjectWithUnits(vlsi, new String[][]{
            {"CMOS Inverter DC Transfer & Dynamic Switching Metrics", "MEDIUM"},
            {"Static & Dynamic CMOS Logic Circuit Design", "HARD"},
            {"Verilog HDL Syntax, Behavioral & Structural Modeling", "MEDIUM"},
            {"FPGA Architecture, Look-Up Tables & Logic Blocks", "HARD"},
            {"Design for Testability (DFT), Scan Chains & BIST", "HARD"}
        });

        Subject wsn = getOrCreateSubject("ET701", "Wireless Sensor Networks & Mobile Communication", "Electronics & Telecommunication", sem7, 4);
        seedSubjectWithUnits(wsn, new String[][]{
            {"Cellular Architecture, Frequency Reuse & Handover Strategies", "MEDIUM"},
            {"4G LTE Radio Access Network & OFDMA Fundamentals", "HARD"},
            {"5G NR Architecture, Massive MIMO & Beamforming", "HARD"},
            {"Sensor Network Routing (LEACH, Directed Diffusion)", "HARD"},
            {"Mobile Network Security & SIM/AKA Protocols", "MEDIUM"}
        });

        Subject microwave = getOrCreateSubject("ET702", "Microwave & Radar Engineering", "Electronics & Telecommunication", sem7, 4);
        seedSubjectWithUnits(microwave, new String[][]{
            {"Microwave Waveguides & Cavity Resonators", "HARD"},
            {"Microwave Passive Components (Couplers, Circulators)", "MEDIUM"},
            {"Solid State Microwave Devices (Gunn, IMPATT)", "HARD"},
            {"Radar Equation, Continuous Wave & Pulsed Radar", "MEDIUM"},
            {"Moving Target Indicator (MTI) Radar & Phased Arrays", "HARD"}
        });

        Subject satelliteComm = getOrCreateSubject("ET801", "Satellite Communication & Navigation Systems", "Electronics & Telecommunication", sem8, 4);
        seedSubjectWithUnits(satelliteComm, new String[][]{
            {"Orbital Mechanics, Look Angles & Satellite Trajectories", "MEDIUM"},
            {"Satellite Transponder Subsystems & Earth Station Design", "MEDIUM"},
            {"Satellite Link Budget Calculation & G/T Ratio", "HARD"},
            {"Multiple Access Schemes (FDMA, TDMA, CDMA)", "HARD"},
            {"GNSS Navigation (GPS, GLONASS, NavIC Architecture)", "MEDIUM"}
        });

        Subject opticalFiber = getOrCreateSubject("ET802", "Optical Fiber Communication Networks", "Electronics & Telecommunication", sem8, 4);
        seedSubjectWithUnits(opticalFiber, new String[][]{
            {"Optical Fiber Waveguides, Ray Theory & Acceptance Angle", "EASY"},
            {"Attenuation Mechanisms & Chromatic/Polarization Dispersion", "MEDIUM"},
            {"Optical Sources (Laser Diodes, LEDs) & Photodetectors (PIN, APD)", "HARD"},
            {"Wavelength Division Multiplexing (WDM) & Optical Amplifiers", "HARD"},
            {"Optical Network Topologies, SONET/SDH & Passive Optical Networks", "HARD"}
        });

        // ==========================================
        // 5. ROBOTICS AND AUTOMATION (ROBO)
        // ==========================================
        Subject roboIntro = getOrCreateSubject("RO101", "Introduction to Robotics & Automation", "Robotics and Automation", sem1, 3);
        seedSubjectWithUnits(roboIntro, new String[][]{
            {"History, Laws of Robotics & Anatomical Structures", "EASY"},
            {"Coordinate Systems, Work Envelopes & Degrees of Freedom", "EASY"},
            {"End Effectors, Mechanical Grippers & Tooling Interfaces", "MEDIUM"},
            {"Robotic Actuators (DC Servos, Stepper Motors, BLDC)", "MEDIUM"},
            {"Industrial Safety Standards & Collaborative Workspaces", "EASY"}
        });

        Subject hydraulics = getOrCreateSubject("RO201", "Pneumatic & Hydraulic Automation Systems", "Robotics and Automation", sem2, 4);
        seedSubjectWithUnits(hydraulics, new String[][]{
            {"Fluid Power Fundamentals & Hydraulic Fluid Dynamics", "EASY"},
            {"Hydraulic Pumps, Pressure Valves & Cylinders", "MEDIUM"},
            {"Pneumatic Circuit Components, Compressors & FRL Units", "MEDIUM"},
            {"Electro-Pneumatic & Electro-Hydraulic Sequence Circuits", "HARD"},
            {"Proportional & Servo Valve Motion Control", "HARD"}
        });

        Subject sensors = getOrCreateSubject("RO301", "Sensors, Actuators & Signal Conditioning", "Robotics and Automation", sem3, 4);
        seedSubjectWithUnits(sensors, new String[][]{
            {"Sensor Characteristics, Linearity, Hysteresis & Sensitivity", "EASY"},
            {"Position & Velocity Sensors (Optical Encoders, Resolvers, IMU)", "MEDIUM"},
            {"Force, Torque & Tactile Sensors for Robotic Manipulation", "HARD"},
            {"Signal Conditioning Op-Amps, Filters & ADC Conversion", "MEDIUM"},
            {"Industrial Communication Busses (CAN, RS-485, IO-Link)", "MEDIUM"}
        });

        Subject controlSys = getOrCreateSubject("RO401", "Control Systems for Robotic Automation", "Robotics and Automation", sem4, 4);
        seedSubjectWithUnits(controlSys, new String[][]{
            {"Mathematical Modeling of Physical Systems & Block Diagrams", "MEDIUM"},
            {"Time-Domain Transient Response & Steady-State Errors", "MEDIUM"},
            {"Stability Criteria (Routh-Hurwitz, Nyquist & Bode Plots)", "HARD"},
            {"PID Controller Design & Ziegler-Nichols Tuning", "HARD"},
            {"State-Space Modeling, Controllability & Observability", "HARD"}
        });

        Subject embeddedRobo = getOrCreateSubject("RO402", "Microcontrollers & Real-Time Embedded Systems", "Robotics and Automation", sem4, 4);
        seedSubjectWithUnits(embeddedRobo, new String[][]{
            {"Embedded Controller Cores & Real-Time Scheduling (RTOS)", "MEDIUM"},
            {"Timer Channels, PWM Waveform Generation & Motor Drivers", "MEDIUM"},
            {"Encoder Counter Interfacing & Closed-Loop Motion Firmware", "HARD"},
            {"Serial Bus Communication (SPI, I2C, Modbus Protocol)", "MEDIUM"},
            {"Embedded C Motion Firmware & Fault Monitoring", "HARD"}
        });

        Subject kinematics = getOrCreateSubject("RO501", "Robot Kinematics & Dynamics", "Robotics and Automation", sem5, 4);
        seedSubjectWithUnits(kinematics, new String[][]{
            {"Spatial Transformations & Homogeneous Coordinates", "MEDIUM"},
            {"Denavit-Hartenberg (D-H) Parameter Modeling", "HARD"},
            {"Forward and Inverse Kinematics Solutions", "HARD"},
            {"Jacobian Matrices & Singularity Analysis", "HARD"},
            {"Trajectory Generation & Motion Planning", "MEDIUM"}
        });

        Subject plcScada = getOrCreateSubject("RO502", "Industrial Automation & PLC/SCADA Systems", "Robotics and Automation", sem5, 4);
        seedSubjectWithUnits(plcScada, new String[][]{
            {"PLC Hardware Architecture, CPU & I/O Modules", "EASY"},
            {"Ladder Logic Programming & Structured Text (IEC 61131-3)", "MEDIUM"},
            {"SCADA Architecture, Real-Time Tag Management & Alarms", "MEDIUM"},
            {"HMI Interface Development & Operator Controls", "MEDIUM"},
            {"Industrial Networking, Ethernet/IP, Modbus TCP & OPC-UA", "HARD"}
        });

        Subject machineVision = getOrCreateSubject("RO601", "Machine Vision & Industrial Robotic Inspection", "Robotics and Automation", sem6, 4);
        seedSubjectWithUnits(machineVision, new String[][]{
            {"Machine Vision Lighting Techniques, Lenses & Sensor Optics", "MEDIUM"},
            {"Camera Calibration, Intrinsic/Extrinsic Parameters & Rectification", "HARD"},
            {"2D Feature Extraction, Blob Analysis & Dimensional Metrology", "MEDIUM"},
            {"Visual Servoing (Position-Based & Image-Based Robot Guidance)", "HARD"},
            {"3D Laser Triangulation & Structured Light Scanners", "HARD"}
        });

        Subject rpaIndustry = getOrCreateSubject("RO602", "Robotic Process Automation & Industry 4.0", "Robotics and Automation", sem6, 4);
        seedSubjectWithUnits(rpaIndustry, new String[][]{
            {"Cyber-Physical Systems & RAMI 4.0 Architecture", "EASY"},
            {"Digital Twins for Workcell Simulation (RoboDK / Gazebo)", "MEDIUM"},
            {"Robotic Assembly, Material Handling & Automated Part Feeding", "MEDIUM"},
            {"Predictive Health Monitoring with Vibration & Thermal Sensors", "HARD"},
            {"Fleet Management for Autonomous Mobile Robots (AMRs)", "HARD"}
        });

        Subject autoRobots = getOrCreateSubject("RO701", "Autonomous Mobile Robotics & Computer Vision", "Robotics and Automation", sem7, 4);
        seedSubjectWithUnits(autoRobots, new String[][]{
            {"Differential Drive, Omnidirectional & Ackermann Kinematics", "MEDIUM"},
            {"Sensor Fusion with Extended Kalman Filter (EKF)", "HARD"},
            {"Simultaneous Localization and Mapping (2D/3D SLAM)", "HARD"},
            {"Local Obstacle Avoidance & Dynamic Window Approach", "HARD"},
            {"ROS 2 Architecture, Nodes, Topics & Navigation2 Stack", "HARD"}
        });

        Subject pathPlanning = getOrCreateSubject("RO702", "Path Planning & Motion Optimization", "Robotics and Automation", sem7, 4);
        seedSubjectWithUnits(pathPlanning, new String[][]{
            {"Configuration Space, C-Obstacles & Distance Metrics", "MEDIUM"},
            {"Graph-Based Search Planners (Dijkstra, A*, Lifelong Planning)", "MEDIUM"},
            {"Sampling-Based Planners (RRT, RRT-Connect, Informed RRT*)", "HARD"},
            {"Trajectory Optimization & Spline Interpolation under Constraints", "HARD"},
            {"Multi-Robot Path Finding & Deadlock Prevention", "HARD"}
        });

        Subject cobotics = getOrCreateSubject("RO801", "Human-Robot Collaboration & Cobotics", "Robotics and Automation", sem8, 4);
        seedSubjectWithUnits(cobotics, new String[][]{
            {"Collaborative Safety Standards (ISO 10218, ISO/TS 15066)", "EASY"},
            {"Power & Force Limiting Joint Sensors & Compliance Control", "HARD"},
            {"Lead-Through Programming & Kinesthetic Teaching Modes", "MEDIUM"},
            {"Speed and Separation Monitoring with Safety LiDARs", "HARD"},
            {"Industrial Cobot Workstation Design & Ergonomics", "MEDIUM"}
        });

        Subject bioRobo = getOrCreateSubject("RO802", "Bio-Inspired Robotics & Swarm Intelligence", "Robotics and Automation", sem8, 4);
        seedSubjectWithUnits(bioRobo, new String[][]{
            {"Legged Locomotion, Central Pattern Generators & Gait Analysis", "HARD"},
            {"Soft Robotics, Pneumatic Artificial Muscles & Elastic Actuators", "HARD"},
            {"Swarm Robotics Collective Behaviors & Flocking Algorithms", "MEDIUM"},
            {"Bio-Inspired Sensors (Whisker Sensors, Compound Eyes)", "MEDIUM"},
            {"Aerial Micro-Robots, Flapping-Wing Drone Mechanics", "HARD"}
        });
    }

    private void seedSubjectWithUnits(Subject subject, String[][] units) {
        for (int i = 0; i < units.length; i++) {
            int unitNum = i + 1;
            String title = units[i][0];
            String diff = units[i].length > 1 ? units[i][1] : "MEDIUM";
            getOrCreateTopic(subject, unitNum, title, diff);
        }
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

    private void seedDepartmentAdmin(Role deptAdminRole) {
        Department compDept = departmentRepository.findByCode("COMP").orElse(null);
        if (compDept == null) return;

        User deptAdminUser = userRepository.findByUsername("deptadmin_comp")
                .orElseGet(() -> userRepository.save(User.builder()
                        .username("deptadmin_comp")
                        .email("deptadmin.comp@jit.edu.in")
                        .passwordHash(passwordEncoder.encode("password123"))
                        .firstName("Dr. Ramesh")
                        .lastName("Kulkarni")
                        .phoneNumber("+91 9800000042")
                        .isActive(true)
                        .roles(Set.of(deptAdminRole))
                        .build()));

        if (!departmentAdminAssignmentRepository.existsByUserIdAndDepartmentIdAndStatus(deptAdminUser.getId(), compDept.getId(), "ACTIVE")) {
            departmentAdminAssignmentRepository.save(DepartmentAdminAssignment.builder()
                    .user(deptAdminUser)
                    .department(compDept)
                    .status("ACTIVE")
                    .build());
            log.info("Seeded Department Admin: deptadmin_comp / password123 for Computer Engineering");
        }
    }

    private void seedHodAppointments() {
        Department compDept = departmentRepository.findByCode("COMP").orElse(null);
        FacultyProfile faculty = facultyProfileRepository.findByEmployeeCode("JIT-FAC-001").orElse(null);
        if (compDept != null && faculty != null) {
            if (hodAppointmentRepository.findByDepartmentIdAndStatus(compDept.getId(), "ACTIVE").isEmpty()) {
                hodAppointmentRepository.save(HodAppointment.builder()
                        .department(compDept)
                        .faculty(faculty)
                        .startDate(LocalDate.of(2024, 7, 1))
                        .status("ACTIVE")
                        .remarks("Appointed as Head of Computer Engineering for 2024-2027 tenure")
                        .build());
                log.info("Appointed Dr. Ramesh Kulkarni as HOD of Computer Engineering");
            }
        }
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
        Subject subject = subjectRepository.findByCode(code)
                .orElseGet(() -> subjectRepository.save(Subject.builder()
                        .code(code)
                        .name(name)
                        .department(dept)
                        .semester(sem)
                        .credits(credits)
                        .isActive(true)
                        .build()));
        ensurePublishedAssessmentScheme(subject);
        return subject;
    }

    private void ensurePublishedAssessmentScheme(Subject subject) {
        if (assessmentSchemeRepository.findFirstBySubjectIdAndStatus(subject.getId(), "PUBLISHED").isPresent()) {
            return;
        }

        AssessmentScheme scheme = assessmentSchemeRepository.save(AssessmentScheme.builder()
                .subject(subject)
                .schemeName("Autonomous Academic Assessment Scheme 2024-25")
                .academicYear("AY 2025-2026")
                .calculationMethod("RAW_SUM")
                .totalMaxMarks(java.math.BigDecimal.valueOf(100.00))
                .overallPassingPercentage(java.math.BigDecimal.valueOf(40.00))
                .remediationThresholdPercentage(java.math.BigDecimal.valueOf(70.00))
                .status("PUBLISHED")
                .publishedAt(java.time.LocalDateTime.now())
                .build());

        assessmentComponentRepository.save(AssessmentComponent.builder()
                .scheme(scheme)
                .componentCode("UNIT_TEST_1")
                .displayName("Unit Test 1 (UT-1)")
                .category("THEORY_INTERNAL")
                .maxRawMarks(java.math.BigDecimal.valueOf(25.00))
                .weightagePercent(java.math.BigDecimal.valueOf(15.00))
                .passingMarks(java.math.BigDecimal.valueOf(10.00))
                .sequenceOrder(1)
                .isMandatory(true)
                .isActive(true)
                .build());

        assessmentComponentRepository.save(AssessmentComponent.builder()
                .scheme(scheme)
                .componentCode("IN_SEM")
                .displayName("In-Semester Examination (In-Sem)")
                .category("THEORY_INTERNAL")
                .maxRawMarks(java.math.BigDecimal.valueOf(30.00))
                .weightagePercent(java.math.BigDecimal.valueOf(30.00))
                .passingMarks(java.math.BigDecimal.valueOf(12.00))
                .sequenceOrder(2)
                .isMandatory(true)
                .isActive(true)
                .build());

        assessmentComponentRepository.save(AssessmentComponent.builder()
                .scheme(scheme)
                .componentCode("UNIT_TEST_2")
                .displayName("Unit Test 2 (UT-2)")
                .category("THEORY_INTERNAL")
                .maxRawMarks(java.math.BigDecimal.valueOf(25.00))
                .weightagePercent(java.math.BigDecimal.valueOf(15.00))
                .passingMarks(java.math.BigDecimal.valueOf(10.00))
                .sequenceOrder(3)
                .isMandatory(true)
                .isActive(true)
                .build());

        assessmentComponentRepository.save(AssessmentComponent.builder()
                .scheme(scheme)
                .componentCode("PRACTICAL")
                .displayName("Practical Lab Examination")
                .category("PRACTICAL_VIVA")
                .maxRawMarks(java.math.BigDecimal.valueOf(25.00))
                .weightagePercent(java.math.BigDecimal.valueOf(20.00))
                .passingMarks(java.math.BigDecimal.valueOf(10.00))
                .sequenceOrder(4)
                .isMandatory(true)
                .isActive(true)
                .build());

        assessmentComponentRepository.save(AssessmentComponent.builder()
                .scheme(scheme)
                .componentCode("ORAL_VIVA")
                .displayName("Oral / Viva Voce Examination")
                .category("PRACTICAL_VIVA")
                .maxRawMarks(java.math.BigDecimal.valueOf(25.00))
                .weightagePercent(java.math.BigDecimal.valueOf(20.00))
                .passingMarks(java.math.BigDecimal.valueOf(10.00))
                .sequenceOrder(5)
                .isMandatory(true)
                .isActive(true)
                .build());

        assessmentComponentRepository.save(AssessmentComponent.builder()
                .scheme(scheme)
                .componentCode("TERM_WORK")
                .displayName("Term Work (TW)")
                .category("TERM_WORK")
                .maxRawMarks(java.math.BigDecimal.valueOf(25.00))
                .weightagePercent(java.math.BigDecimal.valueOf(20.00))
                .passingMarks(java.math.BigDecimal.valueOf(10.00))
                .sequenceOrder(6)
                .isMandatory(true)
                .isActive(true)
                .build());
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

                // Authentic comprehensive 4-year case for Ananya (TE COMP, Roll 23CS1009)
                if ("ananya".equals(username)) {
                    seedAnanya4YearScores(student, subject, defaultTopic, topics, evaluator);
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


    @Override
    @Transactional
    public void seedStudentExamScores(String username) {
        StudentProfile student = studentProfileRepository.findByUserUsername(username).orElse(null);
        if (student == null) {
            log.warn("Student not found for username: {}", username);
            return;
        }

        List<Subject> branchSubjects = subjectRepository.findByDepartment(student.getBranch());
        for (Subject subject : branchSubjects) {
            List<SyllabusTopic> topics = syllabusTopicRepository.findBySubjectId(subject.getId());
            SyllabusTopic defaultTopic = topics.isEmpty()
                    ? getOrCreateTopic(subject, 1, subject.getName() + " Fundamentals", "MEDIUM")
                    : topics.get(0);
            FacultyProfile evaluator = facultySubjectAssignmentRepository.findBySubjectId(subject.getId()).stream()
                    .findFirst()
                    .map(FacultySubjectAssignment::getFacultyProfile)
                    .orElse(null);

            if ("ananya".equals(username)) {
                seedAnanya4YearScores(student, subject, defaultTopic, topics, evaluator);
            }
        }
        log.info("Finished seeding 4-year marks for student: {}", username);
    }

    @Override
    @Transactional
    public void seedHistoricalExamScoresIfEmpty() {
        StudentProfile ananya = studentProfileRepository.findByUserUsername("ananya").orElse(null);
        if (ananya != null) {
            long ananyaScoreCount = examAssessmentScoreRepository.findByStudentProfileId(ananya.getId()).size();
            if (ananyaScoreCount < 10) {
                log.info("Seeding authentic 4-year marks for student ananya (currently has {} scores)...", ananyaScoreCount);
                seedStudentExamScores("ananya");
            }
        }

        if (examAssessmentScoreRepository.count() >= 50) {
            log.info("Historical exam assessment scores already seeded ({} scores found).", examAssessmentScoreRepository.count());
            return;
        }
        seedHistoricalExamScores();
    }

    private void seedAnanya4YearScores(StudentProfile student, Subject subject, SyllabusTopic defaultTopic, List<SyllabusTopic> topics, FacultyProfile evaluator) {
        String code = subject.getCode();
        if ("CS101".equals(code)) {
            seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_1", 30.0, 27.0, LocalDate.now().minusMonths(18), "Strong problem-solving logic");
            seedExamScore(student, subject, defaultTopic, evaluator, "IN_SEM", 30.0, 26.0, LocalDate.now().minusMonths(16), "Good python fundamentals");
            seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_2", 30.0, 28.0, LocalDate.now().minusMonths(14), "Excellent loops and conditionals");
            seedExamScore(student, subject, defaultTopic, evaluator, "TERM_WORK", 25.0, 24.0, LocalDate.now().minusMonths(13), "All lab assignments completed on time");
            seedExamScore(student, subject, defaultTopic, evaluator, "PRELIM", 70.0, 64.0, LocalDate.now().minusMonths(12), "Consistent performance in prelims");
        } else if ("MA101".equals(code)) {
            seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_1", 30.0, 24.0, LocalDate.now().minusMonths(18), "Good calculus methods");
            seedExamScore(student, subject, defaultTopic, evaluator, "IN_SEM", 30.0, 23.0, LocalDate.now().minusMonths(16), "Clear linear algebra calculations");
            seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_2", 30.0, 25.0, LocalDate.now().minusMonths(14), "Matrix operations cleared");
            seedExamScore(student, subject, defaultTopic, evaluator, "TERM_WORK", 25.0, 22.0, LocalDate.now().minusMonths(13), "Regular tutorial submissions");
            seedExamScore(student, subject, defaultTopic, evaluator, "PRELIM", 70.0, 57.0, LocalDate.now().minusMonths(12), "Passed with first class");
        } else if ("CS102".equals(code)) {
            seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_1", 30.0, 26.0, LocalDate.now().minusMonths(15), "OOP classes and inheritance clear");
            seedExamScore(student, subject, defaultTopic, evaluator, "IN_SEM", 30.0, 25.0, LocalDate.now().minusMonths(14), "Polymorphism and operator overloading");
            seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_2", 30.0, 27.0, LocalDate.now().minusMonths(13), "Templates and STL containers sound");
            seedExamScore(student, subject, defaultTopic, evaluator, "TERM_WORK", 25.0, 23.0, LocalDate.now().minusMonths(12), "Lab programs submitted on time");
            seedExamScore(student, subject, defaultTopic, evaluator, "PRELIM", 70.0, 61.0, LocalDate.now().minusMonths(11), "Cleared with distinction");
        } else if ("CS103".equals(code)) {
            seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_1", 30.0, 25.0, LocalDate.now().minusMonths(15), "Logic gates and K-maps simplified");
            seedExamScore(student, subject, defaultTopic, evaluator, "IN_SEM", 30.0, 24.0, LocalDate.now().minusMonths(14), "Combinational circuit design clear");
            seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_2", 30.0, 26.0, LocalDate.now().minusMonths(13), "Flip-flops and sequential circuits");
            seedExamScore(student, subject, defaultTopic, evaluator, "TERM_WORK", 25.0, 22.0, LocalDate.now().minusMonths(12), "Digital hardware simulations checked");
            seedExamScore(student, subject, defaultTopic, evaluator, "PRELIM", 70.0, 58.0, LocalDate.now().minusMonths(11), "Solid foundation in hardware");
        } else if ("CS301".equals(code)) {
            seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_1", 30.0, 25.0, LocalDate.now().minusMonths(10), "Solid linked lists and stack logic");
            seedExamScore(student, subject, defaultTopic, evaluator, "IN_SEM", 30.0, 26.0, LocalDate.now().minusMonths(8), "Clear binary tree traversal solutions");
            seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_2", 30.0, 24.0, LocalDate.now().minusMonths(6), "Graph traversal and queue structures good");
            seedExamScore(student, subject, defaultTopic, evaluator, "TERM_WORK", 25.0, 23.0, LocalDate.now().minusMonths(5), "Completed all lab test cases");
            seedExamScore(student, subject, defaultTopic, evaluator, "PRELIM", 70.0, 60.0, LocalDate.now().minusMonths(4), "Very good performance");
        } else if ("CS303".equals(code)) {
            seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_1", 30.0, 24.0, LocalDate.now().minusMonths(10), "Set theory and relations mastered");
            seedExamScore(student, subject, defaultTopic, evaluator, "IN_SEM", 30.0, 23.0, LocalDate.now().minusMonths(8), "Propositional logic and proofs sound");
            seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_2", 30.0, 25.0, LocalDate.now().minusMonths(6), "Trees and Eulerian graphs clear");
            seedExamScore(student, subject, defaultTopic, evaluator, "TERM_WORK", 25.0, 22.0, LocalDate.now().minusMonths(5), "All assignments verified");
            seedExamScore(student, subject, defaultTopic, evaluator, "PRELIM", 70.0, 57.0, LocalDate.now().minusMonths(4), "Strong analytical foundations");
        } else if ("CS302".equals(code)) {
            seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_1", 30.0, 24.0, LocalDate.now().minusMonths(10), "ALU design and instruction sets clear");
            seedExamScore(student, subject, defaultTopic, evaluator, "IN_SEM", 30.0, 22.0, LocalDate.now().minusMonths(8), "Pipelining hazards understanding adequate");
            seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_2", 30.0, 23.0, LocalDate.now().minusMonths(6), "Cache mapping techniques well presented");
            seedExamScore(student, subject, defaultTopic, evaluator, "TERM_WORK", 25.0, 21.0, LocalDate.now().minusMonths(5), "Micro-architecture simulations checked");
            seedExamScore(student, subject, defaultTopic, evaluator, "PRELIM", 70.0, 55.0, LocalDate.now().minusMonths(4), "Cleared CIE successfully");
        } else if ("CS401".equals(code)) {
            seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_1", 30.0, 25.0, LocalDate.now().minusMonths(9), "8086 architecture and registers");
            seedExamScore(student, subject, defaultTopic, evaluator, "IN_SEM", 30.0, 24.0, LocalDate.now().minusMonths(8), "Assembly language programming accurate");
            seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_2", 30.0, 25.0, LocalDate.now().minusMonths(6), "Interfacing 8255 and timers clear");
            seedExamScore(student, subject, defaultTopic, evaluator, "TERM_WORK", 25.0, 23.0, LocalDate.now().minusMonths(5), "Microprocessor lab kit verified");
            seedExamScore(student, subject, defaultTopic, evaluator, "PRELIM", 70.0, 59.0, LocalDate.now().minusMonths(4), "Good hardware-software interfacing");
        } else if ("CS501".equals(code)) {
            SyllabusTopic vmTopic = topics.stream()
                    .filter(t -> t.getTitle().contains("Virtual Memory"))
                    .findFirst()
                    .orElse(defaultTopic);

            seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_1", 30.0, 23.0, LocalDate.now().minusMonths(2), "Good process lifecycle understanding");
            // Remedial Gap: 11 / 30 In-Sem! Triggers the remedial drill workflow (< 70%)
            seedExamScore(student, subject, vmTopic, evaluator, "IN_SEM", 30.0, 11.0, LocalDate.now().minusWeeks(2), "Gap identified in Virtual Memory & Paging calculation");
            seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_2", 30.0, 21.0, LocalDate.now().minusWeeks(1), "CPU scheduling and deadlocks satisfactory");
            seedExamScore(student, subject, defaultTopic, evaluator, "TERM_WORK", 25.0, 20.0, LocalDate.now().minusDays(5), "Lab journals submitted");
            seedExamScore(student, subject, defaultTopic, evaluator, "PRELIM", 70.0, 51.0, LocalDate.now().minusDays(2), "Borderline prelim performance");
        } else if ("CS502".equals(code)) {
            seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_1", 30.0, 27.0, LocalDate.now().minusMonths(2), "Docker containerization practicals excellent");
            seedExamScore(student, subject, defaultTopic, evaluator, "IN_SEM", 30.0, 26.0, LocalDate.now().minusWeeks(2), "CI/CD pipeline configuration verified");
            seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_2", 30.0, 28.0, LocalDate.now().minusWeeks(1), "Kubernetes cluster setups flawless");
            seedExamScore(student, subject, defaultTopic, evaluator, "TERM_WORK", 25.0, 24.0, LocalDate.now().minusDays(5), "All cloud infrastructure exercises verified");
            seedExamScore(student, subject, defaultTopic, evaluator, "PRELIM", 70.0, 64.0, LocalDate.now().minusDays(2), "Top marks in DevOps cohort");
        } else if ("CS601".equals(code)) {
            seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_1", 30.0, 25.0, LocalDate.now().minusMonths(1), "Agile Scrum sprints and user stories");
            seedExamScore(student, subject, defaultTopic, evaluator, "IN_SEM", 30.0, 24.0, LocalDate.now().minusWeeks(3), "Software design patterns & UML diagrams");
            seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_2", 30.0, 26.0, LocalDate.now().minusWeeks(2), "Test-driven development & CI automation");
            seedExamScore(student, subject, defaultTopic, evaluator, "TERM_WORK", 25.0, 23.0, LocalDate.now().minusWeeks(1), "Capstone project documentation");
            seedExamScore(student, subject, defaultTopic, evaluator, "PRELIM", 70.0, 60.0, LocalDate.now().minusDays(3), "Strong software engineering fundamentals");
        } else if ("CS602".equals(code)) {
            seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_1", 30.0, 24.0, LocalDate.now().minusMonths(1), "Lexical analysis and Lex/Flex tools");
            seedExamScore(student, subject, defaultTopic, evaluator, "IN_SEM", 30.0, 23.0, LocalDate.now().minusWeeks(3), "Top-down and bottom-up parsing LL(1)/LR(1)");
            seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_2", 30.0, 25.0, LocalDate.now().minusWeeks(2), "Intermediate code generation & syntax trees");
            seedExamScore(student, subject, defaultTopic, evaluator, "TERM_WORK", 25.0, 22.0, LocalDate.now().minusWeeks(1), "Parser generator lab assignments");
            seedExamScore(student, subject, defaultTopic, evaluator, "PRELIM", 70.0, 58.0, LocalDate.now().minusDays(3), "Cleared compiler theory");
        } else if ("CS701".equals(code)) {
            seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_1", 30.0, 25.0, LocalDate.now().minusDays(10), "Distributed systems RPC architecture clear");
            seedExamScore(student, subject, defaultTopic, evaluator, "IN_SEM", 30.0, 24.0, LocalDate.now().minusDays(5), "Consensus algorithms evaluation");
            seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_2", 30.0, 26.0, LocalDate.now().minusDays(2), "MapReduce and Hadoop components");
            seedExamScore(student, subject, defaultTopic, evaluator, "TERM_WORK", 25.0, 22.0, LocalDate.now().minusDays(1), "Ongoing cloud lab evaluations");
            seedExamScore(student, subject, defaultTopic, evaluator, "PRELIM", 70.0, 58.0, LocalDate.now(), "Projected prelim benchmark");
        } else if ("CS702".equals(code)) {
            seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_1", 30.0, 26.0, LocalDate.now().minusDays(10), "Heuristic search A* and Minimax clear");
            seedExamScore(student, subject, defaultTopic, evaluator, "IN_SEM", 30.0, 25.0, LocalDate.now().minusDays(5), "Knowledge representation and expert systems");
            seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_2", 30.0, 27.0, LocalDate.now().minusDays(2), "Machine learning foundations and neural nets");
            seedExamScore(student, subject, defaultTopic, evaluator, "TERM_WORK", 25.0, 24.0, LocalDate.now().minusDays(1), "AI agent model lab verified");
            seedExamScore(student, subject, defaultTopic, evaluator, "PRELIM", 70.0, 62.0, LocalDate.now(), "High score in AI theory");
        } else if ("CS801".equals(code)) {
            seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_1", 30.0, 25.0, LocalDate.now().minusDays(10), "CUDA parallel threads and memory grids");
            seedExamScore(student, subject, defaultTopic, evaluator, "IN_SEM", 30.0, 24.0, LocalDate.now().minusDays(5), "MPI cluster message passing algorithms");
            seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_2", 30.0, 26.0, LocalDate.now().minusDays(2), "GPU kernel optimizations and benchmarking");
            seedExamScore(student, subject, defaultTopic, evaluator, "TERM_WORK", 25.0, 23.0, LocalDate.now().minusDays(1), "Parallel computing lab benchmarks");
            seedExamScore(student, subject, defaultTopic, evaluator, "PRELIM", 70.0, 60.0, LocalDate.now(), "Solid HPC knowledge");
        } else if ("CS802".equals(code)) {
            seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_1", 30.0, 26.0, LocalDate.now().minusDays(10), "Microservice domain-driven design");
            seedExamScore(student, subject, defaultTopic, evaluator, "IN_SEM", 30.0, 25.0, LocalDate.now().minusDays(5), "Service mesh, Istio and circuit breakers");
            seedExamScore(student, subject, defaultTopic, evaluator, "UNIT_TEST_2", 30.0, 27.0, LocalDate.now().minusDays(2), "Serverless functions and event-driven queues");
            seedExamScore(student, subject, defaultTopic, evaluator, "TERM_WORK", 25.0, 24.0, LocalDate.now().minusDays(1), "Cloud-native capstone architecture verified");
            seedExamScore(student, subject, defaultTopic, evaluator, "PRELIM", 70.0, 63.0, LocalDate.now(), "Outstanding cloud architecture competency");
        }
    }

    private void seedExamScore(StudentProfile student, Subject subject, SyllabusTopic topic, FacultyProfile evaluator, String examType, double maxMarks, double obtMarks, LocalDate date, String remarks) {
        if (topic == null) return;
        List<ExamAssessmentScore> existing = examAssessmentScoreRepository
                .findByStudentProfileIdAndSubjectIdAndExamType(student.getId(), subject.getId(), examType);
        ExamAssessmentScore score = existing.isEmpty()
                ? ExamAssessmentScore.builder()
                        .studentProfile(student)
                        .subject(subject)
                        .examType(examType)
                        .build()
                : existing.get(0);

        score.setTopic(topic);
        score.setEvaluator(evaluator);
        score.setMaxMarks(maxMarks);
        score.setObtainedMarks(obtMarks);
        score.setPercentage(Math.round(((obtMarks / maxMarks) * 100.0) * 10.0) / 10.0);
        score.setStatus("SUBMITTED");
        score.setIsAbsent(false);
        score.setIsExempt(false);
        score.setExamDate(date);
        score.setAcademicYear("AY 2025-2026");
        score.setRemarks(remarks);

        examAssessmentScoreRepository.save(score);
    }


    public void seedFacultyQuestionBankIfEmpty() {
        if (diagnosticQuestionRepository.count() >= 10) {
            log.info("Faculty diagnostic question bank already seeded ({} questions found).", diagnosticQuestionRepository.count());
            return;
        }

        log.info("Seeding faculty-uploaded diagnostic question banks for core subjects...");
        List<Subject> allSubjects = subjectRepository.findAll();

        for (Subject subject : allSubjects) {
            String sName = subject.getName() != null ? subject.getName().toLowerCase() : "";
            if (sName.contains("operating systems")) {
                seedOsFacultyQuestions(subject);
            } else if (sName.contains("computer network") || sName.contains("networks")) {
                seedNetworksFacultyQuestions(subject);
            } else if (sName.contains("database") || sName.contains("dbms")) {
                seedDbmsFacultyQuestions(subject);
            } else if (sName.contains("data structure") || sName.contains("algorithm")) {
                seedDsaFacultyQuestions(subject);
            }
        }
        log.info("Faculty diagnostic question banks seeded successfully.");
    }

    private void seedOsFacultyQuestions(Subject subject) {
        DiagnosticQuiz quiz = diagnosticQuizRepository.save(DiagnosticQuiz.builder()
                .title("Faculty CIE Diagnostic Bank: Operating Systems")
                .subject(subject)
                .targetYearCode("TE")
                .description("Official faculty assessment question bank covering Kernel Architecture, Scheduling, Synchronization, and Memory Management.")
                .durationMinutes(30)
                .totalQuestions(10)
                .isActive(true)
                .build());

        List<SyllabusTopic> topics = syllabusTopicRepository.findBySubjectId(subject.getId());
        SyllabusTopic topic = !topics.isEmpty() ? topics.get(0) : null;

        String[][] osQ = new String[][]{
            {"What is the primary role of a Translation Lookaside Buffer (TLB)?", "To store page frames", "A hardware cache that speeds up virtual-to-physical address translation", "To allocate swap space on NVMe storage", "To coordinate interrupt request queues", "B", "The TLB caches recent virtual-to-physical translations, bypassing page table lookups."},
            {"Which condition is NOT strictly required for a deadlock to occur (Coffman conditions)?", "Mutual Exclusion", "Hold and Wait", "Preemption of resources", "Circular Wait", "C", "Deadlocks require NO preemption. If resources can be preempted, circular wait can be broken."},
            {"What problem does Belady's Anomaly describe?", "CPU registers starvation", "Page fault rate increases as physical page frames increase under FIFO", "A thread starvation state in priority inheritance", "Disk head trashing during elevator algorithm", "B", "Belady's anomaly shows that FIFO page replacement can counter-intuitively trigger more page faults with more frames."},
            {"How does the Operating System switch execution context from User Mode to Kernel Mode?", "Via an ordinary subroutine call", "Through a hardware interrupt, trap instruction, or system call", "By overwriting the program counter with zero", "By resetting the MMU cache register", "B", "Traps and hardware interrupts generate a CPU trap that transitions privilege level to kernel ring 0."},
            {"In the Banker's Algorithm, what characterizes a 'Safe State'?", "Deadlocks are impossible for the entire system uptime", "There exists at least one sequence of resource allocations where all processes can finish without deadlock", "All resource requests are granted immediately", "CPU utilization is above 90%", "B", "A safe state guarantees that a sequence exists that satisfies every process's maximum claim."},
            {"What is the main drawback of round-robin scheduling when time quantum is set too small?", "Starvation of interactive processes", "Excessive context-switch overhead degrading throughput", "Convoy effect on I/O bound tasks", "Inability to support multithreading", "B", "A tiny time quantum causes the CPU to spend excessive clock cycles saving/restoring register state rather than executing code."},
            {"Which memory allocation strategy suffers from external fragmentation?", "Paging with fixed-size frames", "Contiguous dynamic memory partitioning", "Demand segmentation with zero-offset indexing", "Virtual memory swap file expansion", "B", "Variable-sized partition allocation leaves unallocated slivers of memory between allocated blocks (external fragmentation)."},
            {"What is a Race Condition in concurrent systems?", "When a process finishes before its parent terminates", "When the outcome depends on non-deterministic order of execution across concurrent threads", "When threads block permanently waiting for a mutex", "When two processes compete for the CPU clock", "B", "Race conditions occur when shared mutable state is accessed without proper synchronization semantics."},
            {"What does the 'Dirty Bit' (Modified Bit) in a page table entry indicate?", "The page has been corrupted by a hardware fault", "The page has been written to and must be written back to swap disk before replacement", "The page is marked read-only", "The page belongs to kernel space", "B", "The dirty bit prevents redundant disk writes if the page in memory was never modified since being fetched."},
            {"What is the primary objective of the Completely Fair Scheduler (CFS) in Linux?", "Strict first-come-first-served batch execution", "Proportional CPU time distribution using virtual runtime (vruntime) red-black trees", "Hardware round-robin ring buffer processing", "Static priority-based time-slice allocation", "B", "Linux CFS models an 'ideal multi-tasking CPU' by allocating time proportional to priority weight via vruntime tracked in a red-black tree."}
        };

        for (String[] q : osQ) {
            diagnosticQuestionRepository.save(DiagnosticQuestion.builder()
                    .quiz(quiz)
                    .topic(topic)
                    .questionText(q[0])
                    .optionA(q[1])
                    .optionB(q[2])
                    .optionC(q[3])
                    .optionD(q[4])
                    .correctOption(q[5])
                    .explanation(q[6])
                    .difficultyLevel("MEDIUM")
                    .build());
        }
    }

    private void seedNetworksFacultyQuestions(Subject subject) {
        DiagnosticQuiz quiz = diagnosticQuizRepository.save(DiagnosticQuiz.builder()
                .title("Faculty CIE Diagnostic Bank: Computer Networks")
                .subject(subject)
                .targetYearCode("SE")
                .description("Faculty curated question bank covering TCP/IP Protocol Suite, Congestion Control, Subnetting, and Routing.")
                .durationMinutes(30)
                .totalQuestions(10)
                .isActive(true)
                .build());

        List<SyllabusTopic> topics = syllabusTopicRepository.findBySubjectId(subject.getId());
        SyllabusTopic topic = !topics.isEmpty() ? topics.get(0) : null;

        String[][] netQ = new String[][]{
            {"What is the primary function of the TCP Three-Way Handshake?", "To encrypt payload packets with symmetric keys", "To synchronize sequence numbers and establish full-duplex connection parameters", "To allocate router buffer queues along the transmission path", "To verify client DNS records", "B", "SYN, SYN-ACK, ACK establishes initial sequence numbers and validates bidirectional reachability."},
            {"Which header field in an IPv4 packet prevents packets from looping infinitely in routing cycles?", "Fragment Offset", "Time to Live (TTL)", "Header Checksum", "Differentiated Services (DiffServ)", "B", "Every hop decrements the TTL field; when it reaches 0, the packet is discarded and an ICMP Time Exceeded is returned."},
            {"How does TCP Congestion Avoidance respond upon detecting packet loss via 3 Duplicate ACKs?", "Resets congestion window (cwnd) to 1 MSS (Slow Start)", "Multiplicative decrease: halves cwnd and performs Fast Recovery", "Doubles retransmission timeout (RTO)", "Drops all unacknowledged packets immediately", "B", "Fast Retransmit/Fast Recovery assumes the network is still transferring packets, so cwnd is halved rather than dropped to 1."},
            {"In CIDR notation, how many usable host IP addresses are provided by a /26 IPv4 subnet?", "64", "62", "30", "126", "B", "2^(32-26) = 64 total addresses; subtracting network and broadcast addresses leaves 62 usable host IPs."},
            {"Which transport protocol does DNS primarily use for standard client name resolution queries?", "TCP port 80", "UDP port 53", "ICMP port 7", "TCP port 443", "B", "DNS uses lightweight UDP port 53 for low-latency queries and answers, falling back to TCP for zone transfers or responses > 512 bytes."},
            {"What is the primary purpose of the Address Resolution Protocol (ARP)?", "Resolve domain names to IPv4 addresses", "Map an IP network-layer address to a physical MAC link-layer address", "Assign dynamic IP addresses automatically to newly connected hosts", "Route packets across autonomous systems", "B", "ARP broadcasts an IP query over the Ethernet broadcast domain to discover the recipient's 48-bit MAC address."},
            {"Which routing protocol is an exterior gateway protocol (EGP) used to route between Autonomous Systems across the global Internet?", "OSPF", "BGP (Border Gateway Protocol)", "RIP v2", "IS-IS", "B", "BGP is the path-vector protocol that manages routing tables between separate autonomous networks and ISPs across the Internet."},
            {"What does the TCP Sliding Window mechanism primarily control?", "Network router buffer saturation", "Flow control to prevent a fast sender from overwhelming a slow receiver", "Symmetric encryption key rotation", "DNS cache poisoning prevention", "B", "TCP flow control is governed by the Receiver Advertised Window (rwnd), throttling transmission to the receiver's available buffer capacity."},
            {"Which layer of the OSI model does a standard Network Layer 3 Switch primarily operate at?", "Data Link Layer (Layer 2)", "Network Layer (Layer 3)", "Transport Layer (Layer 4)", "Application Layer (Layer 7)", "B", "Layer 3 switches inspect IP headers to make hardware-accelerated routing decisions alongside Layer 2 switching."},
            {"What security mechanism does HTTPS introduce over standard HTTP?", "UDP Datagram Congestion Control", "TLS (Transport Layer Security) asymmetric authentication and symmetric encryption", "Automatic BGP path failover", "Zero-trust packet fragmentation", "B", "HTTPS wraps HTTP inside TLS/SSL, providing end-to-end privacy, data integrity, and server authentication."}
        };

        for (String[] q : netQ) {
            diagnosticQuestionRepository.save(DiagnosticQuestion.builder()
                    .quiz(quiz)
                    .topic(topic)
                    .questionText(q[0])
                    .optionA(q[1])
                    .optionB(q[2])
                    .optionC(q[3])
                    .optionD(q[4])
                    .correctOption(q[5])
                    .explanation(q[6])
                    .difficultyLevel("MEDIUM")
                    .build());
        }
    }

    private void seedDbmsFacultyQuestions(Subject subject) {
        DiagnosticQuiz quiz = diagnosticQuizRepository.save(DiagnosticQuiz.builder()
                .title("Faculty CIE Diagnostic Bank: Database Management Systems")
                .subject(subject)
                .targetYearCode("SE")
                .description("Faculty assessment bank covering Normalization, ACID Transactions, B+ Trees, and SQL Optimization.")
                .durationMinutes(30)
                .totalQuestions(10)
                .isActive(true)
                .build());

        List<SyllabusTopic> topics = syllabusTopicRepository.findBySubjectId(subject.getId());
        SyllabusTopic topic = !topics.isEmpty() ? topics.get(0) : null;

        String[][] dbmsQ = new String[][]{
            {"In Boyce-Codd Normal Form (BCNF), for any non-trivial functional dependency X -> Y, what must X strictly be?", "A candidate key attribute", "A superkey of the relation", "A prime attribute", "A foreign key", "B", "BCNF eliminates all redundancy from functional dependencies: every determinant must be a superkey."},
            {"Which ACID property guarantees that committed transaction changes survive system crashes or power failures?", "Atomicity", "Durability", "Isolation", "Consistency", "B", "Durability guarantees that once a transaction commits, its writes are persisted permanently in write-ahead logs (WAL)."},
            {"Why are B+ Trees preferred over Binary Search Trees (BST) for relational database disk indexing?", "B+ trees require no sorting", "B+ trees have a high branching factor, minimizing costly disk block I/O operations", "B+ trees consume zero memory", "BST trees do not support range queries", "B", "High fanout keeps tree depth shallow (3-4 levels), allowing lookups with very few random disk I/Os."},
            {"What anomaly does the SQL Isolation Level 'REPEATABLE READ' prevent?", "Dirty Reads and Non-Repeatable Reads", "Phantom Reads in standard 2PL", "Deadlocks", "Write skew across decoupled tables", "A", "Repeatable Read ensures that re-reading a row within a transaction returns the same value, preventing non-repeatable reads."},
            {"What is the primary trade-off when decomposing a table into BCNF instead of 3NF?", "Risk of lossy join", "Possible loss of functional dependency preservation", "Loss of atomic scalar values", "Inability to use foreign keys", "B", "3NF preserves all functional dependencies; BCNF achieves zero redundancy but may not preserve some dependencies."},
            {"In Write-Ahead Logging (WAL), when must log records be flushed to disk relative to dirty data pages?", "Log records must be written to disk BEFORE the dirty data page is written to disk", "Log records are written only after all dirty pages are flushed", "Log records and dirty pages are written simultaneously without ordering", "Log records are kept purely in volatile RAM", "A", "WAL rule ensures uncommitted transactions can be rolled back and committed transactions can be redone upon recovery."},
            {"What is the time complexity of searching an index key in a balanced B+ Tree of order m containing N records?", "O(N)", "O(log_m N)", "O(1)", "O(N log N)", "B", "Searching a B+ tree takes logarithmic time proportional to the branching factor m."},
            {"What does a Clustered Index determine in a relational database table?", "The secondary alphabetical order of non-key columns", "The physical storage order of table data rows on disk", "The foreign key constraint validation queue", "The hash distribution partition bucket", "B", "A table can have only one clustered index because leaf nodes store the actual physical data rows in sorted order."},
            {"Which transaction lock type allows concurrent readers but blocks all writers?", "Exclusive Lock (X-Lock)", "Shared Lock (S-Lock)", "Intent Exclusive Lock (IX-Lock)", "Update Lock (U-Lock)", "B", "Multiple transactions can concurrently acquire Shared (S) locks to read, but an Exclusive (X) lock is required to write."},
            {"What is the purpose of the SQL EXPLAIN command in query performance tuning?", "To execute the query and format output into JSON", "To display the query execution plan (index scans, hash joins, cost estimates) chosen by the optimizer", "To enforce strict query timeout limits", "To compile stored procedures into bytecode", "B", "EXPLAIN outputs the cost-based query execution plan, showing whether full table scans or index scans are utilized."}
        };

        for (String[] q : dbmsQ) {
            diagnosticQuestionRepository.save(DiagnosticQuestion.builder()
                    .quiz(quiz)
                    .topic(topic)
                    .questionText(q[0])
                    .optionA(q[1])
                    .optionB(q[2])
                    .optionC(q[3])
                    .optionD(q[4])
                    .correctOption(q[5])
                    .explanation(q[6])
                    .difficultyLevel("MEDIUM")
                    .build());
        }
    }

    private void seedDsaFacultyQuestions(Subject subject) {
        DiagnosticQuiz quiz = diagnosticQuizRepository.save(DiagnosticQuiz.builder()
                .title("Faculty CIE Diagnostic Bank: Data Structures & Algorithms")
                .subject(subject)
                .targetYearCode("SE")
                .description("Faculty question bank covering Trees, Graphs, Sorting, Dynamic Programming, and Complexity Analysis.")
                .durationMinutes(30)
                .totalQuestions(10)
                .isActive(true)
                .build());

        List<SyllabusTopic> topics = syllabusTopicRepository.findBySubjectId(subject.getId());
        SyllabusTopic topic = !topics.isEmpty() ? topics.get(0) : null;

        String[][] dsaQ = new String[][]{
            {"What is the worst-case time complexity of QuickSort?", "O(n log n)", "O(n^2)", "O(n)", "O(log n)", "B", "QuickSort degrades to O(n^2) when poor pivots are chosen (e.g., partitioning an already sorted array with extreme elements)."},
            {"Which data structure is primarily used to implement Breadth-First Search (BFS) traversal on a graph?", "Stack", "Queue (FIFO)", "Priority Queue", "Disjoint Set", "B", "BFS explores vertices level by level using a FIFO Queue."},
            {"What are the two essential conditions required for a problem to be solved using Dynamic Programming?", "Greedy choice property and linear time", "Optimal substructure and overlapping subproblems", "Independent subproblems and divide-and-conquer", "Constant memory and sorted inputs", "B", "Dynamic programming memoizes or tabulates overlapping subproblems whose optimal solutions compose the global optimum."},
            {"What is the amortized insertion time complexity in a Dynamic Array (e.g., Java ArrayList / C++ vector)?", "O(n)", "O(1)", "O(log n)", "O(n^2)", "B", "Doubling array capacity when full yields an amortized O(1) cost per insertion."},
            {"Which graph algorithm is suitable for finding single-source shortest paths in a graph with non-negative edge weights?", "Bellman-Ford Algorithm", "Dijkstra's Algorithm", "Floyd-Warshall Algorithm", "Kruskal's Algorithm", "B", "Dijkstra's algorithm greedily extracts the minimum-distance vertex using a priority queue in O((V + E) log V)."},
            {"What rotation is required to re-balance an AVL tree node exhibiting a Left-Right (LR) imbalance?", "Single Left Rotation", "Left Rotation on left child, then Right Rotation on node", "Single Right Rotation", "Double Right Rotation", "B", "An LR imbalance is balanced by first performing a left rotation on the left child, followed by a right rotation on the parent."},
            {"What is the space complexity of Depth-First Search (DFS) on a tree of height h using recursion?", "O(n)", "O(h)", "O(1)", "O(n log n)", "B", "DFS memory usage is proportional to the maximum recursion depth, which is the height of the tree h."},
            {"Which sorting algorithm is guaranteed to be stable and achieve O(n log n) worst-case time complexity?", "HeapSort", "MergeSort", "QuickSort", "SelectionSort", "B", "MergeSort divides arrays into halves and merges in-order, preserving equal elements' relative order in O(n log n)."},
            {"What is the worst-case search complexity in an unbalanced Binary Search Tree (BST)?", "O(log n)", "O(n)", "O(1)", "O(n log n)", "B", "When a BST degenerates into a linear linked list (skewed tree), search time degrades to O(n)."},
            {"Which data structure is used by Kruskal's algorithm to detect cycles efficiently when constructing a Minimum Spanning Tree (MST)?", "Adjacency Matrix", "Disjoint Set Union (Union-Find)", "Min-Heap", "Segment Tree", "B", "Union-Find with path compression and union by rank detects cycles in nearly O(1) amortized time."}
        };

        for (String[] q : dsaQ) {
            diagnosticQuestionRepository.save(DiagnosticQuestion.builder()
                    .quiz(quiz)
                    .topic(topic)
                    .questionText(q[0])
                    .optionA(q[1])
                    .optionB(q[2])
                    .optionC(q[3])
                    .optionD(q[4])
                    .correctOption(q[5])
                    .explanation(q[6])
                    .difficultyLevel("MEDIUM")
                    .build());
        }
    }

    public void seedFacultyAssignmentsIfEmpty() {
        if (facultyAssignmentRepository.count() > 0) {
            log.info("Faculty assignments already seeded ({} found).", facultyAssignmentRepository.count());
            return;
        }

        log.info("Seeding faculty-uploaded test assignments and general assignments...");
        List<Subject> allSubjects = subjectRepository.findAll();
        FacultyProfile faculty = facultyProfileRepository.findAll().stream().findFirst().orElse(null);

        for (Subject subject : allSubjects) {
            String sName = subject.getName() != null ? subject.getName().toLowerCase() : "";
            if (sName.contains("operating systems") || sName.contains("computer network") || sName.contains("database") || sName.contains("data structure")) {
                List<String> questions = new ArrayList<>();
                if (sName.contains("operating systems")) {
                    questions.add("1. Explain preemptive vs non-preemptive CPU scheduling with Gantt charts.");
                    questions.add("2. What is the Translation Lookaside Buffer (TLB) and how does it speed up address translation?");
                    questions.add("3. State and explain all four Coffman conditions necessary for deadlock occurrence.");
                    questions.add("4. Walk through Banker's algorithm for deadlock avoidance with a 3-resource example.");
                    questions.add("5. Explain demand paging, page faults, and the page fault handling sequence.");
                    questions.add("6. Compare FIFO, LRU, and Optimal page replacement algorithms with an 8-page reference string.");
                    questions.add("7. What causes thrashing in an operating system, and how does the working set model prevent it?");
                    questions.add("8. Differentiate between user-level threads and kernel-level threads with architectural diagrams.");
                    questions.add("9. Explain Peterson's solution for two-process mutual exclusion and prove its correctness.");
                    questions.add("10. Describe Linux Virtual File System (VFS) architecture and inode structures.");
                } else if (sName.contains("computer network") || sName.contains("networks")) {
                    questions.add("1. Explain the complete TCP 3-way handshake and 4-way termination with packet flags.");
                    questions.add("2. How does TCP sliding window flow control prevent receiver buffer overflows?");
                    questions.add("3. Explain TCP Reno/Cubic: Slow Start, Congestion Avoidance, and Fast Recovery.");
                    questions.add("4. Differentiate between Distance Vector (Bellman-Ford) and Link State (Dijkstra) routing.");
                    questions.add("5. What is the count-to-infinity problem in RIP, and how does split horizon resolve it?");
                    questions.add("6. Calculate subnets and broadcast addresses for CIDR block 192.168.10.0/26 across 4 subnets.");
                    questions.add("7. Explain DNS resolution hierarchy: Root, TLD, Authoritative, and Recursive resolvers.");
                    questions.add("8. How does Address Resolution Protocol (ARP) map IP addresses to MAC addresses?");
                    questions.add("9. Compare IPv4 and IPv6 packet headers and explain IPv6 SLAAC auto-configuration.");
                    questions.add("10. Explain TLS 1.3 cryptographic handshake and how forward secrecy is maintained.");
                } else {
                    questions.add("1. Analyze time and space complexity of Merge Sort vs Quick Sort with recurrence trees.");
                    questions.add("2. Implement Dijkstra's Single Source Shortest Path algorithm using a min-heap.");
                    questions.add("3. Explain the 0/1 Knapsack problem using Dynamic Programming tabulation.");
                    questions.add("4. Compare Breadth-First Search (BFS) and Depth-First Search (DFS) traversals.");
                    questions.add("5. Explain AVL Tree self-balancing rotations: LL, RR, LR, and RL with node balance factors.");
                    questions.add("6. How does a Hash Table resolve collisions using Chaining versus Open Addressing?");
                    questions.add("7. Explain Kruskal's and Prim's algorithms for Minimum Spanning Trees using DSU.");
                    questions.add("8. Solve the Longest Common Subsequence (LCS) problem using Dynamic Programming.");
                    questions.add("9. Explain Binary Search Tree (BST) deletion cases: leaf, one child, and two children.");
                    questions.add("10. Analyze Amortized Time Complexity using the Aggregate method for dynamic arrays.");
                }

                String qJson = "[]";
                try {
                    qJson = new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(questions);
                } catch (Exception ignored) {}

                FacultyAssignment ut1Assign = facultyAssignmentRepository.save(FacultyAssignment.builder()
                        .title("Unit Test 1 Remedial Assignment: " + subject.getName())
                        .subject(subject)
                        .facultyProfile(faculty)
                        .assignmentType("TEST_LINKED")
                        .examType("UNIT_TEST_1")
                        .description("Official remedial assignment for students scoring below 70% in Unit Test 1. Solve all 10 problem statements in your notebook and submit physically for faculty verification.")
                        .questionsJson(qJson)
                        .totalQuestions(10)
                        .pointsReward(100)
                        .dueDate(LocalDate.now().plusDays(5))
                        .dueTimeStr("Within 5 days")
                        .isActive(true)
                        .build());

                facultyAssignmentRepository.save(FacultyAssignment.builder()
                        .title("In-Sem Remedial Assignment: " + subject.getName())
                        .subject(subject)
                        .facultyProfile(faculty)
                        .assignmentType("TEST_LINKED")
                        .examType("IN_SEM")
                        .description("Remedial assignment for In-Semester Examination. Mandatory physical verification required.")
                        .questionsJson(qJson)
                        .totalQuestions(10)
                        .pointsReward(100)
                        .dueDate(LocalDate.now().plusDays(7))
                        .dueTimeStr("Within 7 days")
                        .isActive(true)
                        .build());

                facultyAssignmentRepository.save(FacultyAssignment.builder()
                        .title("General Practice Assignment: " + subject.getName())
                        .subject(subject)
                        .facultyProfile(faculty)
                        .assignmentType("GENERAL")
                        .examType(null)
                        .description("General coursework assignment covering core fundamental problems.")
                        .questionsJson(qJson)
                        .totalQuestions(10)
                        .pointsReward(100)
                        .dueDate(LocalDate.now().plusDays(10))
                        .dueTimeStr("Within 10 days")
                        .isActive(true)
                        .build());

                List<ExamAssessmentScore> ut1Scores = examAssessmentScoreRepository.findBySubjectIdAndExamType(subject.getId(), "UNIT_TEST_1");
                for (ExamAssessmentScore score : ut1Scores) {
                    if (score.getPercentage() != null && score.getPercentage() < 70.0) {
                        StudentProfile st = score.getStudentProfile();
                        if (st == null) continue;
                        microTaskRepository.save(AssignedMicroTask.builder()
                                .studentProfile(st)
                                .subject(subject)
                                .title(ut1Assign.getTitle())
                                .description(ut1Assign.getDescription())
                                .category("EXAM_REMEDIAL")
                                .priority("HIGH")
                                .dueDate(ut1Assign.getDueDate())
                                .dueTimeStr(ut1Assign.getDueTimeStr())
                                .pointsReward(100)
                                .status("PENDING")
                                .examType("UNIT_TEST_1")
                                .examScorePercentage(score.getPercentage())
                                .facultyAssignment(ut1Assign)
                                .isPhysicallyVerified(false)
                                .build());
                    }
                }
            }
        }
        log.info("Faculty assignments seeded successfully.");
    }

}
