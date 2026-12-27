package com.university.placement.eligibility.controller;

import com.university.placement.eligibility.dto.EligibilityDtos.EligibilityCheckResponse;
import com.university.placement.eligibility.service.EligibilityService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/eligibility")
public class EligibilityController {

    private final EligibilityService eligibilityService;

    public EligibilityController(EligibilityService eligibilityService) {
        this.eligibilityService = eligibilityService;
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("service", "eligibility-service", "status", "UP", "port", "8085");
    }

    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> stats() {
        return ResponseEntity.ok(eligibilityService.getEligibilityStats());
    }

    @GetMapping("/check")
    public ResponseEntity<EligibilityCheckResponse> check(
            @RequestParam Long studentId,
            @RequestParam Long driveId) {
        return ResponseEntity.ok(eligibilityService.checkEligibility(studentId, driveId));
    }

    @GetMapping("/student/{studentId}/drives")
    public ResponseEntity<List<EligibilityCheckResponse>> studentDrives(@PathVariable Long studentId) {
        return ResponseEntity.ok(eligibilityService.getEligibleDrivesForStudent(studentId));
    }

    @GetMapping("/drive/{driveId}/students")
    @PreAuthorize("hasAnyRole('OFFICER', 'RECRUITER', 'INTERNAL')")
    public ResponseEntity<List<EligibilityCheckResponse>> driveStudents(
            @PathVariable Long driveId,
            @RequestParam(defaultValue = "true") boolean eligibleOnly) {
        return ResponseEntity.ok(eligibilityService.getEligibleStudentsForDrive(driveId, eligibleOnly));
    }
}
