package com.no_student_left_behind.backend.controller;

import com.no_student_left_behind.backend.dto.AssignSubjectRequest;
import com.no_student_left_behind.backend.service.AllocationManagement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/allocations")
@RequiredArgsConstructor
public class AllocationController {
    private final AllocationManagement allocations;

    @GetMapping
    public AllocationManagement.Board board(@AuthenticationPrincipal UserDetails user) {
        return allocations.board(user);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Long create(@Valid @RequestBody AssignSubjectRequest body, @AuthenticationPrincipal UserDetails user) {
        return allocations.save(null, body, user).getId();
    }

    @PutMapping("/{id}")
    public Long update(@PathVariable Long id, @Valid @RequestBody AssignSubjectRequest body,
                       @AuthenticationPrincipal UserDetails user) {
        return allocations.save(id, body, user).getId();
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@PathVariable Long id, @AuthenticationPrincipal UserDetails user) {
        allocations.remove(id, user);
    }
}
