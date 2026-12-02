package com.no_student_left_behind.backend.service.impl;

import com.no_student_left_behind.backend.dto.TaskDto;
import com.no_student_left_behind.backend.dto.TaskStatusUpdateRequest;
import com.no_student_left_behind.backend.entity.AdvisoryPointsLedger;
import com.no_student_left_behind.backend.entity.AssignedMicroTask;
import com.no_student_left_behind.backend.entity.RoleName;
import com.no_student_left_behind.backend.entity.StudentProfile;
import com.no_student_left_behind.backend.entity.User;
import com.no_student_left_behind.backend.repository.AdvisoryPointsLedgerRepository;
import com.no_student_left_behind.backend.repository.AssignedMicroTaskRepository;
import com.no_student_left_behind.backend.repository.StudentProfileRepository;
import com.no_student_left_behind.backend.repository.UserRepository;
import com.no_student_left_behind.backend.service.TaskService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class TaskServiceImpl implements TaskService {

    private final AssignedMicroTaskRepository microTaskRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final AdvisoryPointsLedgerRepository pointsLedgerRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional(readOnly = true)
    public List<TaskDto> getStudentTasks(Long studentProfileId) {
        if (studentProfileId == null) {
            throw new IllegalArgumentException("studentProfileId must be specified.");
        }
        List<AssignedMicroTask> tasks = microTaskRepository.findByStudentProfileIdOrderByDueDateAsc(studentProfileId);

        return tasks.stream().map(t -> TaskDto.builder()
                .id(t.getId())
                .title(t.getTitle())
                .subject(t.getSubject() != null ? t.getSubject().getSubjectName() : "Core Subject")
                .dueTime(t.getDueTimeStr() != null ? t.getDueTimeStr() : "Today, 5:00 PM")
                .priority(t.getPriority())
                .status(t.getStatus())
                .points(t.getPointsReward())
                .build()).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public TaskDto updateTaskStatus(Long taskId, TaskStatusUpdateRequest request) {
        return updateTaskStatus(taskId, request, null);
    }

    @Override
    @Transactional
    public TaskDto updateTaskStatus(Long taskId, TaskStatusUpdateRequest request, String username) {
        AssignedMicroTask task = microTaskRepository.findById(taskId)
                .orElseThrow(() -> new IllegalArgumentException("Task not found with ID: " + taskId));

        // Ownership and authorization check
        if (username != null && task.getStudentProfile() != null && task.getStudentProfile().getUser() != null) {
            String ownerUsername = task.getStudentProfile().getUser().getUsername();
            if (!ownerUsername.equalsIgnoreCase(username)) {
                User caller = userRepository.findByUsername(username).orElse(null);
                boolean isStaff = caller != null && caller.getRoles().stream()
                        .anyMatch(r -> r.getName() == RoleName.ROLE_FACULTY ||
                                       r.getName() == RoleName.ROLE_ADMIN ||
                                       r.getName() == RoleName.ROLE_DEPT_ADMIN);
                if (!isStaff) {
                    log.warn("BOLA attempt blocked: User {} attempted to update task {} belonging to {}",
                            username, taskId, ownerUsername);
                    throw new AccessDeniedException("Access denied: You do not have permission to update this task.");
                }
            }
        }

        String oldStatus = task.getStatus();
        String newStatus = request.getResolvedStatus();
        task.setStatus(newStatus);

        StudentProfile profile = task.getStudentProfile();

        if (!oldStatus.equalsIgnoreCase("COMPLETED") && newStatus.equalsIgnoreCase("COMPLETED")) {
            task.setCompletedAt(LocalDateTime.now());
            if (profile != null) {
                int currentPoints = profile.getTotalAdvisoryPoints() != null ? profile.getTotalAdvisoryPoints() : 0;
                int pointsEarned = task.getPointsReward() != null ? task.getPointsReward() : 50;
                int newBalance = currentPoints + pointsEarned;
                profile.setTotalAdvisoryPoints(newBalance);
                studentProfileRepository.save(profile);

                AdvisoryPointsLedger ledgerEntry = AdvisoryPointsLedger.builder()
                        .studentProfile(profile)
                        .pointsDelta(pointsEarned)
                        .runningBalance(newBalance)
                        .activityType("MICRO_TASK_COMPLETION")
                        .referenceId("TASK-" + task.getId())
                        .description("Completed micro-task: " + task.getTitle())
                        .recordedAt(LocalDateTime.now())
                        .build();
                pointsLedgerRepository.save(ledgerEntry);
            }
        } else if (oldStatus.equalsIgnoreCase("COMPLETED") && !newStatus.equalsIgnoreCase("COMPLETED")) {
            task.setCompletedAt(null);
            if (profile != null) {
                int currentPoints = profile.getTotalAdvisoryPoints() != null ? profile.getTotalAdvisoryPoints() : 0;
                int pointsDeducted = task.getPointsReward() != null ? task.getPointsReward() : 50;
                int newBalance = Math.max(0, currentPoints - pointsDeducted);
                profile.setTotalAdvisoryPoints(newBalance);
                studentProfileRepository.save(profile);

                AdvisoryPointsLedger reversalEntry = AdvisoryPointsLedger.builder()
                        .studentProfile(profile)
                        .pointsDelta(-pointsDeducted)
                        .runningBalance(newBalance)
                        .activityType("MICRO_TASK_REOPENED")
                        .referenceId("TASK-" + task.getId())
                        .description("Reopened micro-task: " + task.getTitle())
                        .recordedAt(LocalDateTime.now())
                        .build();
                pointsLedgerRepository.save(reversalEntry);
            }
        }

        task = microTaskRepository.save(task);

        return TaskDto.builder()
                .id(task.getId())
                .title(task.getTitle())
                .subject(task.getSubject() != null ? task.getSubject().getSubjectName() : "Core Subject")
                .dueTime(task.getDueTimeStr() != null ? task.getDueTimeStr() : "Today, 5:00 PM")
                .priority(task.getPriority())
                .status(task.getStatus())
                .points(task.getPointsReward())
                .build();
    }
}
