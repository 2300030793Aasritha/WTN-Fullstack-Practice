package com.university.placement.placement.controller;

import com.university.placement.placement.dto.PlacementDtos.*;
import com.university.placement.placement.entity.EligibilityCriteria;
import com.university.placement.placement.security.CustomUserPrincipal;
import com.university.placement.placement.service.PlacementService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/drives")
public class PlacementController {

    private final PlacementService placementService;

    public PlacementController(PlacementService placementService) {
        this.placementService = placementService;
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("service", "placement-service", "status", "UP", "port", "8084");
    }

    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> stats() {
        return ResponseEntity.ok(placementService.getStats());
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('OFFICER', 'RECRUITER', 'INTERNAL')")
    public ResponseEntity<DriveResponse> create(
            @Valid @RequestBody DriveRequest req,
            @AuthenticationPrincipal CustomUserPrincipal principal) {
        return ResponseEntity.status(HttpStatus.CREATED).body(placementService.createDrive(req, principal));
    }

    @GetMapping
    public ResponseEntity<List<DriveResponse>> list(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long companyId,
            @RequestParam(required = false) String branch,
            @RequestParam(required = false) BigDecimal minPackage,
            @RequestParam(required = false) String search) {
        return ResponseEntity.ok(placementService.listDrives(status, companyId, branch, minPackage, search));
    }

    @GetMapping("/{id}")
    public ResponseEntity<DriveResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(placementService.getDriveById(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('OFFICER', 'RECRUITER', 'INTERNAL')")
    public ResponseEntity<DriveResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody DriveRequest req,
            @AuthenticationPrincipal CustomUserPrincipal principal) {
        return ResponseEntity.ok(placementService.updateDrive(id, req, principal));
    }

    @PatchMapping("/{id}/publish")
    @PreAuthorize("hasAnyRole('OFFICER', 'RECRUITER', 'INTERNAL')")
    public ResponseEntity<DriveResponse> publish(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserPrincipal principal) {
        return ResponseEntity.ok(placementService.publishDrive(id, principal));
    }

    @PatchMapping("/{id}/close")
    @PreAuthorize("hasAnyRole('OFFICER', 'RECRUITER', 'INTERNAL')")
    public ResponseEntity<DriveResponse> close(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserPrincipal principal) {
        return ResponseEntity.ok(placementService.closeDrive(id, principal));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('OFFICER', 'RECRUITER', 'INTERNAL')")
    public ResponseEntity<Map<String, String>> delete(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserPrincipal principal) {
        placementService.deleteDrive(id, principal);
        return ResponseEntity.ok(Map.of("message", "Placement drive deleted successfully"));
    }

    @GetMapping("/{driveId}/criteria")
    public ResponseEntity<EligibilityCriteria> getCriteria(@PathVariable Long driveId) {
        return ResponseEntity.ok(placementService.getCriteria(driveId));
    }

    @PutMapping("/{driveId}/criteria")
    @PreAuthorize("hasAnyRole('OFFICER', 'RECRUITER', 'INTERNAL')")
    public ResponseEntity<EligibilityCriteria> updateCriteria(
            @PathVariable Long driveId,
            @Valid @RequestBody CriteriaRequest req,
            @AuthenticationPrincipal CustomUserPrincipal principal) {
        return ResponseEntity.ok(placementService.upsertCriteria(driveId, req, principal));
    }
}
