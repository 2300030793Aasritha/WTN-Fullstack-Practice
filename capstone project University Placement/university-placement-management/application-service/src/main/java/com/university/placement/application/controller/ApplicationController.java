package com.university.placement.application.controller;

import com.university.placement.application.dto.ApplicationDtos.*;
import com.university.placement.application.entity.*;
import com.university.placement.application.security.CustomUserPrincipal;
import com.university.placement.application.service.ApplicationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/applications")
public class ApplicationController {

    private final ApplicationService service;

    public ApplicationController(ApplicationService service) {
        this.service = service;
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("service", "application-service", "status", "UP", "port", "8086");
    }

    @GetMapping("/analytics")
    public ResponseEntity<Map<String, Object>> analytics() {
        return ResponseEntity.ok(service.getAnalytics());
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('STUDENT', 'OFFICER', 'INTERNAL')")
    public ResponseEntity<Application> apply(
            @Valid @RequestBody ApplyRequest req,
            @AuthenticationPrincipal CustomUserPrincipal principal) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.apply(req, principal));
    }

    @GetMapping
    public ResponseEntity<List<Application>> list(
            @RequestParam(required = false) Long driveId,
            @RequestParam(required = false) Long companyId,
            @RequestParam(required = false) String status,
            @AuthenticationPrincipal CustomUserPrincipal principal) {
        return ResponseEntity.ok(service.listApplications(driveId, companyId, status, principal));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Application> getById(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserPrincipal principal) {
        return ResponseEntity.ok(service.getById(id, principal));
    }

    @GetMapping("/student/{studentId}")
    public ResponseEntity<List<Application>> getByStudent(
            @PathVariable Long studentId,
            @AuthenticationPrincipal CustomUserPrincipal principal) {
        return ResponseEntity.ok(service.getByStudent(studentId, principal));
    }

    @GetMapping("/drive/{driveId}")
    @PreAuthorize("hasAnyRole('OFFICER', 'RECRUITER', 'INTERNAL')")
    public ResponseEntity<List<Application>> getByDrive(
            @PathVariable Long driveId,
            @AuthenticationPrincipal CustomUserPrincipal principal) {
        return ResponseEntity.ok(service.getByDrive(driveId, principal));
    }

    @GetMapping("/{id}/history")
    public ResponseEntity<List<ApplicationStatusHistory>> history(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserPrincipal principal) {
        return ResponseEntity.ok(service.getHistory(id, principal));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('OFFICER', 'RECRUITER', 'INTERNAL')")
    public ResponseEntity<Application> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody StatusUpdateRequest req,
            @AuthenticationPrincipal CustomUserPrincipal principal) {
        return ResponseEntity.ok(service.updateStatus(id, req, principal));
    }

    // ---- Aptitude Results ----
    @PostMapping("/{id}/aptitude")
    @PreAuthorize("hasAnyRole('OFFICER', 'RECRUITER', 'INTERNAL')")
    public ResponseEntity<AptitudeResult> saveAptitude(
            @PathVariable Long id,
            @Valid @RequestBody TestResultRequest req,
            @AuthenticationPrincipal CustomUserPrincipal principal) {
        return ResponseEntity.ok(service.saveAptitudeResult(id, req, principal));
    }

    @GetMapping("/{id}/aptitude")
    public ResponseEntity<?> getAptitude(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserPrincipal principal) {
        return service.getAptitudeForApplication(id, principal)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.ok(Map.of()));
    }

    @GetMapping("/aptitude/student/{studentId}")
    public ResponseEntity<List<Map<String, Object>>> getAptitudeByStudent(
            @PathVariable Long studentId,
            @AuthenticationPrincipal CustomUserPrincipal principal) {
        return ResponseEntity.ok(service.getAptitudeForStudent(studentId, principal));
    }

    // ---- Technical Results ----
    @PostMapping("/{id}/technical")
    @PreAuthorize("hasAnyRole('OFFICER', 'RECRUITER', 'INTERNAL')")
    public ResponseEntity<TechnicalResult> addTechnical(
            @PathVariable Long id,
            @Valid @RequestBody TestResultRequest req,
            @AuthenticationPrincipal CustomUserPrincipal principal) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.addTechnicalResult(id, req, principal));
    }

    @GetMapping("/{id}/technical")
    public ResponseEntity<List<TechnicalResult>> getTechnical(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserPrincipal principal) {
        return ResponseEntity.ok(service.getTechnicalForApplication(id, principal));
    }

    @GetMapping("/technical/student/{studentId}")
    public ResponseEntity<List<Map<String, Object>>> getTechnicalByStudent(
            @PathVariable Long studentId,
            @AuthenticationPrincipal CustomUserPrincipal principal) {
        return ResponseEntity.ok(service.getTechnicalForStudent(studentId, principal));
    }

    // ---- Interviews ----
    @PostMapping("/{id}/interviews")
    @PreAuthorize("hasAnyRole('OFFICER', 'RECRUITER', 'INTERNAL')")
    public ResponseEntity<Interview> scheduleInterview(
            @PathVariable Long id,
            @Valid @RequestBody InterviewRequest req,
            @AuthenticationPrincipal CustomUserPrincipal principal) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.scheduleInterview(id, req, principal));
    }

    @PutMapping("/interviews/{interviewId}")
    @PreAuthorize("hasAnyRole('OFFICER', 'RECRUITER', 'INTERNAL')")
    public ResponseEntity<Interview> updateInterview(
            @PathVariable Long interviewId,
            @Valid @RequestBody InterviewRequest req,
            @AuthenticationPrincipal CustomUserPrincipal principal) {
        return ResponseEntity.ok(service.updateInterview(interviewId, req, principal));
    }

    @GetMapping("/{id}/interviews")
    public ResponseEntity<List<Interview>> getInterviewsForApp(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserPrincipal principal) {
        return ResponseEntity.ok(service.getInterviewsForApplication(id, principal));
    }

    @GetMapping("/interviews")
    public ResponseEntity<List<Map<String, Object>>> getAllInterviews(
            @AuthenticationPrincipal CustomUserPrincipal principal) {
        return ResponseEntity.ok(service.getAllInterviews(principal));
    }

    @GetMapping("/interviews/student/{studentId}")
    public ResponseEntity<List<Map<String, Object>>> getInterviewsByStudent(
            @PathVariable Long studentId,
            @AuthenticationPrincipal CustomUserPrincipal principal) {
        return ResponseEntity.ok(service.getInterviewsForStudent(studentId, principal));
    }

    // ---- Placement Results ----
    @PostMapping("/{id}/result")
    @PreAuthorize("hasAnyRole('OFFICER', 'RECRUITER', 'INTERNAL')")
    public ResponseEntity<PlacementResult> publishResult(
            @PathVariable Long id,
            @Valid @RequestBody PlacementResultRequest req,
            @AuthenticationPrincipal CustomUserPrincipal principal) {
        return ResponseEntity.ok(service.publishResult(id, req, principal));
    }

    @GetMapping("/{id}/result")
    public ResponseEntity<?> getResult(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserPrincipal principal) {
        return service.getResultForApplication(id, principal)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.ok(Map.of()));
    }

    @GetMapping("/results")
    public ResponseEntity<List<Map<String, Object>>> getAllResults(
            @AuthenticationPrincipal CustomUserPrincipal principal) {
        return ResponseEntity.ok(service.getAllResults(principal));
    }

    @GetMapping("/results/student/{studentId}")
    public ResponseEntity<List<Map<String, Object>>> getResultsByStudent(
            @PathVariable Long studentId,
            @AuthenticationPrincipal CustomUserPrincipal principal) {
        return ResponseEntity.ok(service.getResultsForStudent(studentId, principal));
    }
}
