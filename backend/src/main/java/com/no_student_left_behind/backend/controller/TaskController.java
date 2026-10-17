package com.no_student_left_behind.backend.controller;

import com.no_student_left_behind.backend.dto.TaskDto;
import com.no_student_left_behind.backend.dto.TaskStatusUpdateRequest;
import com.no_student_left_behind.backend.service.TaskService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/tasks")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class TaskController {

    private final TaskService taskService;

    @GetMapping
    public ResponseEntity<List<TaskDto>> getTasks(@RequestParam(required = false) Long studentProfileId) {
        return ResponseEntity.ok(taskService.getStudentTasks(studentProfileId));
    }

    @PatchMapping("/{taskId}/status")
    public ResponseEntity<TaskDto> updateTaskStatus(
            @PathVariable Long taskId,
            @Valid @RequestBody TaskStatusUpdateRequest request) {
        return ResponseEntity.ok(taskService.updateTaskStatus(taskId, request));
    }
}
