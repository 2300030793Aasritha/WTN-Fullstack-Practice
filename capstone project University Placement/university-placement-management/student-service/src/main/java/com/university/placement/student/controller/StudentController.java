package com.university.placement.student.controller;

import com.university.placement.student.dto.StudentDtos.*;
import com.university.placement.student.entity.AcademicDetail;
import com.university.placement.student.entity.Student;
import com.university.placement.student.security.CustomUserPrincipal;
import com.university.placement.student.service.StudentService;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/students")
public class StudentController {

    private final StudentService studentService;

    public StudentController(StudentService studentService) {
        this.studentService = studentService;
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("service", "student-service", "status", "UP", "port", "8082");
    }

    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> stats() {
        return ResponseEntity.ok(studentService.getStats());
    }

    @PostMapping
    public ResponseEntity<Student> create(
            @Valid @RequestBody StudentRequest req,
            @AuthenticationPrincipal CustomUserPrincipal principal) {
        return ResponseEntity.status(HttpStatus.CREATED).body(studentService.createStudent(req, principal));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('OFFICER', 'RECRUITER', 'INTERNAL')")
    public ResponseEntity<List<Student>> list(
            @RequestParam(required = false) String branch,
            @RequestParam(required = false) BigDecimal minCgpa,
            @RequestParam(required = false) Integer maxBacklogs,
            @RequestParam(required = false) Integer graduationYear,
            @RequestParam(required = false) Boolean placed,
            @RequestParam(required = false) String search) {
        return ResponseEntity.ok(studentService.searchStudents(branch, minCgpa, maxBacklogs, graduationYear, placed, search));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Student> getById(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserPrincipal principal) {
        return ResponseEntity.ok(studentService.getById(id, principal));
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<Student> getByUserId(
            @PathVariable Long userId,
            @AuthenticationPrincipal CustomUserPrincipal principal) {
        return ResponseEntity.ok(studentService.getByUserId(userId, principal));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Student> update(
            @PathVariable Long id,
            @Valid @RequestBody StudentRequest req,
            @AuthenticationPrincipal CustomUserPrincipal principal) {
        return ResponseEntity.ok(studentService.updateStudent(id, req, principal));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('OFFICER', 'INTERNAL')")
    public ResponseEntity<Map<String, String>> delete(@PathVariable Long id) {
        studentService.deleteStudent(id);
        return ResponseEntity.ok(Map.of("message", "Student deleted successfully"));
    }

    @PutMapping("/{id}/resume-url")
    public ResponseEntity<Student> updateResumeUrl(
            @PathVariable Long id,
            @Valid @RequestBody ResumeUrlRequest req,
            @AuthenticationPrincipal CustomUserPrincipal principal) {
        return ResponseEntity.ok(studentService.updateResumeUrl(id, req.getResumeUrl(), principal));
    }

    @PostMapping(value = "/{id}/resume", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Student> uploadResume(
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal CustomUserPrincipal principal) {
        return ResponseEntity.ok(studentService.uploadResume(id, file, principal));
    }

    @GetMapping("/{id}/resume/download")
    public ResponseEntity<Resource> downloadResume(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserPrincipal principal) {
        Resource resource = studentService.downloadResume(id, principal);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + resource.getFilename() + "\"")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(resource);
    }

    @PatchMapping("/{id}/placement-status")
    @PreAuthorize("hasAnyRole('OFFICER', 'RECRUITER', 'INTERNAL')")
    public ResponseEntity<Student> updatePlacementStatus(
            @PathVariable Long id,
            @RequestBody PlacementStatusRequest req) {
        return ResponseEntity.ok(studentService.updatePlacementStatus(id, req));
    }

    // ---- Academic History ----
    @GetMapping("/{studentId}/academics")
    public ResponseEntity<List<AcademicDetail>> getAcademics(
            @PathVariable Long studentId,
            @AuthenticationPrincipal CustomUserPrincipal principal) {
        return ResponseEntity.ok(studentService.getAcademics(studentId, principal));
    }

    @PostMapping("/{studentId}/academics")
    public ResponseEntity<AcademicDetail> addAcademic(
            @PathVariable Long studentId,
            @Valid @RequestBody AcademicRequest req,
            @AuthenticationPrincipal CustomUserPrincipal principal) {
        return ResponseEntity.status(HttpStatus.CREATED).body(studentService.addAcademic(studentId, req, principal));
    }

    @PutMapping("/{studentId}/academics/{academicId}")
    public ResponseEntity<AcademicDetail> updateAcademic(
            @PathVariable Long studentId,
            @PathVariable Long academicId,
            @Valid @RequestBody AcademicRequest req,
            @AuthenticationPrincipal CustomUserPrincipal principal) {
        return ResponseEntity.ok(studentService.updateAcademic(studentId, academicId, req, principal));
    }

    @DeleteMapping("/{studentId}/academics/{academicId}")
    public ResponseEntity<Map<String, String>> deleteAcademic(
            @PathVariable Long studentId,
            @PathVariable Long academicId,
            @AuthenticationPrincipal CustomUserPrincipal principal) {
        studentService.deleteAcademic(studentId, academicId, principal);
        return ResponseEntity.ok(Map.of("message", "Academic record deleted"));
    }
}
