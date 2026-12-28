package com.no_student_left_behind.backend.service.impl;

import com.no_student_left_behind.backend.dto.*;
import com.no_student_left_behind.backend.entity.*;
import com.no_student_left_behind.backend.repository.*;
import com.no_student_left_behind.backend.service.AuditLogService;
import com.no_student_left_behind.backend.service.DepartmentService;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class DepartmentServiceImpl implements DepartmentService {

    private final DepartmentRepository departmentRepository;
    private final FacultyProfileRepository facultyProfileRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final UserRepository userRepository;
    private final HodAppointmentRepository hodAppointmentRepository;
    private final DepartmentAdminAssignmentRepository departmentAdminAssignmentRepository;
    private final SubjectRepository subjectRepository;
    private final com.no_student_left_behind.backend.repository.RoleRepository roleRepository;
    private final AuditLogService auditLogService;

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd MMM yyyy");

    @org.springframework.beans.factory.annotation.Value("${app.seed.enabled:false}")
    private boolean seedEnabled = false;

    @PostConstruct
    public void init() {
        if (seedEnabled) {
            seedInitialDepartmentsIfEmpty();
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<DepartmentResponse> getAllDepartments() {
        return departmentRepository.findAll().stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public DepartmentResponse createDepartment(CreateDepartmentRequest request) {
        if (departmentRepository.existsByName(request.getName())) {
            throw new IllegalArgumentException("Department with name '" + request.getName() + "' already exists!");
        }
        if (departmentRepository.existsByCode(request.getCode())) {
            throw new IllegalArgumentException("Department code '" + request.getCode() + "' is already in use!");
        }

        FacultyProfile faculty = null;
        if (request.getHodFacultyId() != null) {
            faculty = facultyProfileRepository.findById(request.getHodFacultyId())
                    .or(() -> facultyProfileRepository.findByUserId(request.getHodFacultyId()))
                    .orElse(null);
        }

        String hodFullName = request.getHodName();
        if (faculty != null && faculty.getUser() != null) {
            hodFullName = (faculty.getUser().getFirstName() + " " + faculty.getUser().getLastName()).trim();
        }

        Department department = Department.builder()
                .name(request.getName().trim())
                .code(request.getCode().trim().toUpperCase())
                .description(request.getDescription())
                .hodName(hodFullName != null && !hodFullName.isBlank() ? hodFullName : "To be appointed")
                .intakeCapacity(request.getIntakeCapacity() != null ? request.getIntakeCapacity() : 120)
                .isActive(true)
                .build();

        Department saved = departmentRepository.save(department);
        log.info("Created new department: {} ({})", saved.getName(), saved.getCode());

        auditLogService.record(
                "DEPARTMENT_CREATED",
                "Department: " + saved.getName() + " (" + saved.getCode() + ")",
                saved.getName(),
                "Provisioned new engineering department with intake capacity " + saved.getIntakeCapacity() + ".",
                "Info",
                null
        );

        if (faculty != null) {
            HodAppointment appointment = HodAppointment.builder()
                    .department(saved)
                    .faculty(faculty)
                    .startDate(LocalDate.now())
                    .status("ACTIVE")
                    .remarks("Founding Head of Department Appointment")
                    .build();
            hodAppointmentRepository.save(appointment);
            log.info("Appointed founding HOD {} for Department {}", hodFullName, saved.getName());
        }

        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public DepartmentResponse updateDepartment(Long id, UpdateDepartmentRequest request) {
        Department department = departmentRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Department not found with ID: " + id));

        if (request.getName() != null && !request.getName().isBlank() && !request.getName().equals(department.getName())) {
            if (departmentRepository.existsByName(request.getName())) {
                throw new IllegalArgumentException("Department name '" + request.getName() + "' is already in use.");
            }
            department.setName(request.getName().trim());
        }

        if (request.getCode() != null && !request.getCode().isBlank() && !request.getCode().equalsIgnoreCase(department.getCode())) {
            if (departmentRepository.existsByCode(request.getCode().trim().toUpperCase())) {
                throw new IllegalArgumentException("Department code '" + request.getCode() + "' is already in use.");
            }
            department.setCode(request.getCode().trim().toUpperCase());
        }

        if (request.getDescription() != null) {
            department.setDescription(request.getDescription());
        }

        if (request.getIntakeCapacity() != null && request.getIntakeCapacity() > 0) {
            department.setIntakeCapacity(request.getIntakeCapacity());
        }

        Department updated = departmentRepository.save(department);
        log.info("Updated department details for ID {}: {}", id, updated.getName());
        auditLogService.record(
                "DEPARTMENT_UPDATED",
                "Department: " + updated.getName() + " (" + updated.getCode() + ")",
                updated.getName(),
                "Updated department configuration (Intake: " + updated.getIntakeCapacity() + ").",
                "Info",
                null
        );
        return mapToResponse(updated);
    }

    @Override
    @Transactional
    public DepartmentResponse archiveDepartment(Long id) {
        Department department = departmentRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Department not found with ID: " + id));

        // Dependency check: warn if active subjects exist
        long activeSubjects = subjectRepository.findByDepartment(department.getName()).stream()
                .filter(Subject::getIsActive)
                .count();

        department.setIsActive(false);
        Department saved = departmentRepository.save(department);
        log.info("Soft-archived department ID {}. Active subjects under this branch: {}", id, activeSubjects);
        auditLogService.record(
                "DEPARTMENT_ARCHIVED",
                "Department: " + saved.getName() + " (" + saved.getCode() + ")",
                saved.getName(),
                "Soft-archived department. Active subjects retained: " + activeSubjects + ".",
                "Warning",
                null
        );
        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public HodAppointmentResponse appointHod(Long departmentId, AppointHodRequest request, String appointedByUsername) {
        Department department = departmentRepository.findById(departmentId)
                .orElseThrow(() -> new IllegalArgumentException("Department not found with ID: " + departmentId));

        FacultyProfile faculty = facultyProfileRepository.findById(request.getFacultyId())
                .or(() -> facultyProfileRepository.findByUserId(request.getFacultyId()))
                .orElseThrow(() -> new IllegalArgumentException("Faculty member not found with ID: " + request.getFacultyId()));

        User appointedByUser = appointedByUsername != null 
                ? userRepository.findByUsername(appointedByUsername).orElse(null) 
                : null;

        LocalDate startDate = request.getStartDate() != null ? request.getStartDate() : LocalDate.now();

        // 1. Relieve existing active HOD if present
        Optional<HodAppointment> currentActive = hodAppointmentRepository.findByDepartmentIdAndStatus(departmentId, "ACTIVE");
        currentActive.ifPresent(curr -> {
            curr.setStatus("SUPERSEDED");
            curr.setEndDate(startDate);
            hodAppointmentRepository.save(curr);
            log.info("Relieved previous HOD (Faculty ID {}) for Department {}", curr.getFaculty().getId(), department.getName());
        });

        // 2. Create new active HOD appointment
        HodAppointment newAppointment = HodAppointment.builder()
                .department(department)
                .faculty(faculty)
                .appointedBy(appointedByUser)
                .startDate(startDate)
                .status("ACTIVE")
                .remarks(request.getRemarks() != null ? request.getRemarks() : "Official departmental leadership appointment")
                .build();

        HodAppointment saved = hodAppointmentRepository.save(newAppointment);

        // 3. Update department display name cache
        String hodFullName = (faculty.getUser().getFirstName() + " " + faculty.getUser().getLastName()).trim();
        department.setHodName(hodFullName);
        departmentRepository.save(department);

        log.info("Successfully appointed {} as HOD of Department {}", hodFullName, department.getName());
        auditLogService.record(
                "HOD_APPOINTED",
                "HOD: " + hodFullName + " (" + department.getCode() + ")",
                department.getName(),
                "Appointed " + hodFullName + " as Head of Department for " + department.getName() + ".",
                "Info",
                appointedByUsername
        );

        return mapToHodResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<HodAppointmentResponse> getHodHistory(Long departmentId) {
        return hodAppointmentRepository.findByDepartmentIdOrderByStartDateDesc(departmentId).stream()
                .map(this::mapToHodResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public DepartmentAdminAssignmentResponse assignDepartmentAdmin(DepartmentAdminAssignmentRequest request, String grantedByUsername) {
        User user = userRepository.findById(request.getUserId())
                .orElseThrow(() -> new IllegalArgumentException("User not found with ID: " + request.getUserId()));

        Department department = departmentRepository.findById(request.getDepartmentId())
                .orElseThrow(() -> new IllegalArgumentException("Department not found with ID: " + request.getDepartmentId()));

        User grantedByUser = grantedByUsername != null 
                ? userRepository.findByUsername(grantedByUsername).orElse(null) 
                : null;

        if (!Boolean.TRUE.equals(user.getIsActive()) || !Boolean.TRUE.equals(department.getIsActive())
                || user.getRoles().stream().noneMatch(r -> r.getName() == RoleName.ROLE_FACULTY || r.getName() == RoleName.ROLE_DEPT_ADMIN)
                || user.getRoles().stream().anyMatch(r -> r.getName() == RoleName.ROLE_STUDENT || r.getName() == RoleName.ROLE_ADMIN)) {
            throw new IllegalArgumentException("Choose an active faculty member or department administrator and an active department.");
        }
        // Preserve teaching access when granting department authority.
        boolean hasRole = user.getRoles().stream()
                .anyMatch(r -> r.getName() == RoleName.ROLE_DEPT_ADMIN);
        if (!hasRole) {
            Role deptAdminRole = roleRepository.findByName(RoleName.ROLE_DEPT_ADMIN)
                    .orElseGet(() -> roleRepository.save(Role.builder().name(RoleName.ROLE_DEPT_ADMIN).build()));
            user.getRoles().add(deptAdminRole);
            userRepository.save(user);
        }

        // Check if already active
        Optional<DepartmentAdminAssignment> existing = departmentAdminAssignmentRepository
                .findByUserIdAndDepartmentIdAndStatus(user.getId(), department.getId(), "ACTIVE");
        if (existing.isPresent()) {
            return mapToDeptAdminResponse(existing.get());
        }

        DepartmentAdminAssignment assignment = DepartmentAdminAssignment.builder()
                .user(user)
                .department(department)
                .grantedBy(grantedByUser)
                .status("ACTIVE")
                .build();

        DepartmentAdminAssignment saved = departmentAdminAssignmentRepository.save(assignment);
        log.info("Granted Department Admin access to User {} for Department {}", user.getUsername(), department.getName());
        auditLogService.record(
                "DEPT_ADMIN_ASSIGNED",
                "Dept Admin: " + user.getUsername() + " (" + department.getCode() + ")",
                department.getName(),
                "Granted scoped Department Admin authority for " + department.getName() + ".",
                "Info",
                grantedByUsername
        );
        return mapToDeptAdminResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DepartmentAdminAssignmentResponse> getDepartmentAdmins(Long departmentId) {
        return departmentAdminAssignmentRepository.findByDepartmentIdAndStatus(departmentId, "ACTIVE").stream()
                .map(this::mapToDeptAdminResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<DepartmentAdminAssignmentResponse> getAllDepartmentAdmins() {
        return departmentAdminAssignmentRepository.findAll().stream()
                .filter(a -> "ACTIVE".equalsIgnoreCase(a.getStatus()))
                .map(this::mapToDeptAdminResponse)
                .collect(Collectors.toList());
    }

    private HodAppointmentResponse mapToHodResponse(HodAppointment a) {
        String facultyName = a.getFaculty() != null && a.getFaculty().getUser() != null
                ? (a.getFaculty().getUser().getFirstName() + " " + a.getFaculty().getUser().getLastName()).trim()
                : "Unknown Faculty";
        String empCode = a.getFaculty() != null ? a.getFaculty().getEmployeeCode() : "N/A";

        return HodAppointmentResponse.builder()
                .id(a.getId())
                .departmentId(a.getDepartment().getId())
                .departmentName(a.getDepartment().getName())
                .facultyId(a.getFaculty().getId())
                .facultyName(facultyName)
                .employeeCode(empCode)
                .startDate(a.getStartDate())
                .endDate(a.getEndDate())
                .status(a.getStatus())
                .remarks(a.getRemarks())
                .build();
    }

    private DepartmentAdminAssignmentResponse mapToDeptAdminResponse(DepartmentAdminAssignment a) {
        String fullName = a.getUser() != null
                ? (a.getUser().getFirstName() + " " + a.getUser().getLastName()).trim()
                : "Unknown User";

        return DepartmentAdminAssignmentResponse.builder()
                .id(a.getId())
                .userId(a.getUser().getId())
                .username(a.getUser().getUsername())
                .fullName(fullName)
                .departmentId(a.getDepartment().getId())
                .departmentName(a.getDepartment().getName())
                .departmentCode(a.getDepartment().getCode())
                .status(a.getStatus())
                .assignedAt(a.getAssignedAt())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public DepartmentResponse getDepartmentById(Long id) {
        Department dept = departmentRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Department not found with ID: " + id));
        return mapToResponse(dept);
    }

    @Override
    @Transactional
    public void seedInitialDepartmentsIfEmpty() {
        if (departmentRepository.count() > 0) {
            return;
        }

        log.info("Seeding initial core engineering departments...");
        List<Department> defaults = List.of(
                Department.builder()
                        .name("Computer Engineering")
                        .code("COMP")
                        .description("Department of Computer Engineering & Software Systems")
                        .hodName("Dr. Ramesh Kulkarni")
                        .intakeCapacity(180)
                        .isActive(true)
                        .build(),
                Department.builder()
                        .name("Information Technology")
                        .code("IT")
                        .description("Department of Information Technology & Cloud Infrastructure")
                        .hodName("Dr. Sunita Deshmukh")
                        .intakeCapacity(120)
                        .isActive(true)
                        .build(),
                Department.builder()
                        .name("Artificial Intelligence & Data Science")
                        .code("AIDS")
                        .description("Department of Advanced AI, ML and Big Data Analytics")
                        .hodName("Dr. Rajiv Mehta")
                        .intakeCapacity(120)
                        .isActive(true)
                        .build(),
                Department.builder()
                        .name("Electronics & Telecommunication")
                        .code("ENTC")
                        .description("Department of Embedded Systems & VLSI")
                        .hodName("Dr. Arvind Sharma")
                        .intakeCapacity(120)
                        .isActive(true)
                        .build(),
                Department.builder()
                        .name("Mechanical Engineering")
                        .code("MECH")
                        .description("Department of Thermal Engineering & Automation")
                        .hodName("Dr. Vijay Kulkarni")
                        .intakeCapacity(120)
                        .isActive(true)
                        .build()
        );

        departmentRepository.saveAll(defaults);
        log.info("Successfully seeded {} departments.", defaults.size());
    }

    private DepartmentResponse mapToResponse(Department dept) {
        long facultyCount = facultyProfileRepository.findAll().stream()
                .filter(f -> f.getDepartment() != null && f.getDepartment().equalsIgnoreCase(dept.getName()))
                .count();

        long studentCount = studentProfileRepository.findAll().stream()
                .filter(s -> s.getBranch() != null && (s.getBranch().equalsIgnoreCase(dept.getName()) || s.getBranch().equalsIgnoreCase(dept.getCode())))
                .count();

        String createdAt = dept.getCreatedAt() != null ? dept.getCreatedAt().format(DATE_FORMATTER) : "Today";

        return DepartmentResponse.builder()
                .id(dept.getId())
                .name(dept.getName())
                .code(dept.getCode())
                .description(dept.getDescription())
                .hodName(dept.getHodName() != null ? dept.getHodName() : "To be appointed")
                .intakeCapacity(dept.getIntakeCapacity())
                .facultyCount(facultyCount)
                .studentCount(studentCount)
                .isActive(dept.getIsActive() != null ? dept.getIsActive() : true)
                .createdAt(createdAt)
                .build();
    }

    @Override
    @Transactional
    public void grantFacultyRole(Long userId, FacultyRoleRequest request, String actor) {
        var user = userRepository.findById(userId).orElseThrow(() -> new IllegalArgumentException("Account not found."));
        if (!Boolean.TRUE.equals(user.getIsActive()) || user.getRoles().stream().noneMatch(r -> r.getName() == RoleName.ROLE_DEPT_ADMIN)
                || user.getRoles().stream().anyMatch(r -> r.getName() != RoleName.ROLE_DEPT_ADMIN)) {
            throw new IllegalArgumentException("Choose an active department administrator without a faculty role.");
        }
        var department = departmentRepository.findById(request.departmentId())
                .filter(d -> Boolean.TRUE.equals(d.getIsActive()))
                .orElseThrow(() -> new IllegalArgumentException("Select an active teaching department."));
        var code = request.employeeCode().trim();
        var existing = facultyProfileRepository.findByUserId(userId);
        if (existing.isPresent()) {
            if (!code.equals(existing.get().getEmployeeCode()) || !department.getName().equals(existing.get().getDepartment()))
                throw new IllegalStateException("An existing faculty profile has different employee details.");
        } else {
            if (facultyProfileRepository.findByEmployeeCode(code).isPresent())
                throw new IllegalStateException("Employee code already in use.");
            facultyProfileRepository.save(FacultyProfile.builder().user(user).employeeCode(code)
                    .department(department.getName()).designation(request.designation().trim()).build());
        }
        user.getRoles().add(roleRepository.findByName(RoleName.ROLE_FACULTY)
                .orElseGet(() -> roleRepository.save(Role.builder().name(RoleName.ROLE_FACULTY).build())));
        auditLogService.record("FACULTY_ROLE_GRANTED", user.getUsername(), department.getName(),
                "Enabled faculty access for employee " + code + ". Teaching allocations are managed separately.", "Info", actor);
    }

}
