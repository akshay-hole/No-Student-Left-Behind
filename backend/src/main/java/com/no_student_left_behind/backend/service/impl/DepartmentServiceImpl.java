package com.no_student_left_behind.backend.service.impl;

import com.no_student_left_behind.backend.dto.CreateDepartmentRequest;
import com.no_student_left_behind.backend.dto.DepartmentResponse;
import com.no_student_left_behind.backend.entity.Department;
import com.no_student_left_behind.backend.repository.DepartmentRepository;
import com.no_student_left_behind.backend.repository.FacultyProfileRepository;
import com.no_student_left_behind.backend.repository.StudentProfileRepository;
import com.no_student_left_behind.backend.service.DepartmentService;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class DepartmentServiceImpl implements DepartmentService {

    private final DepartmentRepository departmentRepository;
    private final FacultyProfileRepository facultyProfileRepository;
    private final StudentProfileRepository studentProfileRepository;

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd MMM yyyy");

    @PostConstruct
    public void init() {
        seedInitialDepartmentsIfEmpty();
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

        Department department = Department.builder()
                .name(request.getName().trim())
                .code(request.getCode().trim().toUpperCase())
                .description(request.getDescription())
                .hodName(request.getHodName())
                .intakeCapacity(request.getIntakeCapacity() != null ? request.getIntakeCapacity() : 120)
                .isActive(true)
                .build();

        Department saved = departmentRepository.save(department);
        log.info("Created new department: {} ({})", saved.getName(), saved.getCode());
        return mapToResponse(saved);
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
}
