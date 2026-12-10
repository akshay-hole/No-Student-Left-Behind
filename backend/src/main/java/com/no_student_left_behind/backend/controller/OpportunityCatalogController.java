package com.no_student_left_behind.backend.controller;

import com.no_student_left_behind.backend.dto.OpportunityAdminDto;
import com.no_student_left_behind.backend.dto.OpportunityClaimDto;
import com.no_student_left_behind.backend.dto.OpportunityRequest;
import com.no_student_left_behind.backend.service.OpportunityCatalogService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** Staff management of the learning-opportunity catalogue and of students' completion claims. */
@RestController
@RequestMapping("/api/v1/opportunities/manage")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('FACULTY', 'ADMIN', 'DEPT_ADMIN')")
public class OpportunityCatalogController {

    private final OpportunityCatalogService catalogService;

    @GetMapping("/options")
    public ResponseEntity<Map<String, Object>> options(@AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(catalogService.options(userDetails));
    }

    @GetMapping
    public ResponseEntity<List<OpportunityAdminDto>> list(@AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(catalogService.list(userDetails));
    }

    @PostMapping
    public ResponseEntity<OpportunityAdminDto> create(@RequestBody OpportunityRequest request,
                                                      @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(catalogService.create(userDetails, request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<OpportunityAdminDto> update(@PathVariable Long id,
                                                      @RequestBody OpportunityRequest request,
                                                      @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(catalogService.update(userDetails, id, request));
    }

    @PostMapping("/{id}/archive")
    public ResponseEntity<OpportunityAdminDto> archive(@PathVariable Long id,
                                                       @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(catalogService.setActive(userDetails, id, false));
    }

    @PostMapping("/{id}/restore")
    public ResponseEntity<OpportunityAdminDto> restore(@PathVariable Long id,
                                                       @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(catalogService.setActive(userDetails, id, true));
    }

    @GetMapping("/claims")
    public ResponseEntity<List<OpportunityClaimDto>> claims(@AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(catalogService.pendingClaims(userDetails));
    }

    @PostMapping("/claims/{progressId}/verify")
    public ResponseEntity<OpportunityClaimDto> verify(@PathVariable Long progressId,
                                                      @RequestBody(required = false) Map<String, String> body,
                                                      @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(catalogService.verify(userDetails, progressId, body == null ? null : body.get("note")));
    }

    @PostMapping("/claims/{progressId}/reject")
    public ResponseEntity<OpportunityClaimDto> reject(@PathVariable Long progressId,
                                                      @RequestBody(required = false) Map<String, String> body,
                                                      @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(catalogService.reject(userDetails, progressId, body == null ? null : body.get("reason")));
    }
}
