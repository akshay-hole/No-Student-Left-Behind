package com.no_student_left_behind.backend.service.impl;

import com.no_student_left_behind.backend.dto.TaskDto;
import com.no_student_left_behind.backend.dto.TaskStatusUpdateRequest;
import com.no_student_left_behind.backend.entity.AdvisoryPointsLedger;
import com.no_student_left_behind.backend.entity.AssignedMicroTask;
import com.no_student_left_behind.backend.entity.StudentProfile;
import com.no_student_left_behind.backend.repository.AdvisoryPointsLedgerRepository;
import com.no_student_left_behind.backend.repository.AssignedMicroTaskRepository;
import com.no_student_left_behind.backend.repository.StudentProfileRepository;
import com.no_student_left_behind.backend.service.TaskService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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

    @Override
    @Transactional(readOnly = true)
    public List<TaskDto> getStudentTasks(Long studentProfileId) {
        List<AssignedMicroTask> tasks;
        if (studentProfileId != null) {
            tasks = microTaskRepository.findByStudentProfileIdOrderByDueDateAsc(studentProfileId);
        } else {
            tasks = microTaskRepository.findAll();
        }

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
        AssignedMicroTask task = microTaskRepository.findById(taskId)
                .orElseThrow(() -> new IllegalArgumentException("Task not found with ID: " + taskId));

        String oldStatus = task.getStatus();
        String newStatus = request.getStatus().toUpperCase();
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
