package com.no_student_left_behind.backend.service;

import com.no_student_left_behind.backend.dto.TaskDto;
import com.no_student_left_behind.backend.dto.TaskStatusUpdateRequest;

import java.util.List;

public interface TaskService {
    List<TaskDto> getStudentTasks(Long studentProfileId);
    TaskDto updateTaskStatus(Long taskId, TaskStatusUpdateRequest request);
    TaskDto updateTaskStatus(Long taskId, TaskStatusUpdateRequest request, String username);
}
