package com.university.placement.company.controller;

import com.university.placement.company.dto.CompanyDtos.*;
import com.university.placement.company.entity.Company;
import com.university.placement.company.security.CustomUserPrincipal;
import com.university.placement.company.service.CompanyService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class CompanyController {

    private final CompanyService companyService;

    public CompanyController(CompanyService companyService) {
        this.companyService = companyService;
    }

    @GetMapping("/companies/health")
    public Map<String, String> health() {
        return Map.of("service", "company-service", "status", "UP", "port", "8083");
    }

    @GetMapping("/companies/stats")
    public ResponseEntity<Map<String, Object>> stats() {
        return ResponseEntity.ok(companyService.getStats());
    }

    @PostMapping("/companies")
    @PreAuthorize("hasAnyRole('OFFICER', 'RECRUITER', 'INTERNAL')")
    public ResponseEntity<Company> createCompany(@Valid @RequestBody CompanyRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(companyService.createCompany(req));
    }

    @GetMapping("/companies")
    public ResponseEntity<List<Company>> listCompanies(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String industry,
            @RequestParam(required = false) String status) {
        return ResponseEntity.ok(companyService.listCompanies(search, industry, status));
    }

    @GetMapping("/companies/{id}")
    public ResponseEntity<Company> getCompany(@PathVariable Long id) {
        return ResponseEntity.ok(companyService.getCompanyById(id));
    }

    @PutMapping("/companies/{id}")
    @PreAuthorize("hasAnyRole('OFFICER', 'RECRUITER', 'INTERNAL')")
    public ResponseEntity<Company> updateCompany(
            @PathVariable Long id,
            @Valid @RequestBody CompanyRequest req,
            @AuthenticationPrincipal CustomUserPrincipal principal) {
        return ResponseEntity.ok(companyService.updateCompany(id, req, principal));
    }

    @DeleteMapping("/companies/{id}")
    @PreAuthorize("hasAnyRole('OFFICER', 'INTERNAL')")
    public ResponseEntity<Map<String, String>> deleteCompany(@PathVariable Long id) {
        companyService.deleteCompany(id);
        return ResponseEntity.ok(Map.of("message", "Company deleted successfully"));
    }

    // ---- Recruiters ----
    @PostMapping("/recruiters")
    @PreAuthorize("hasAnyRole('OFFICER', 'RECRUITER', 'INTERNAL')")
    public ResponseEntity<RecruiterResponse> createRecruiter(
            @Valid @RequestBody RecruiterRequest req,
            @AuthenticationPrincipal CustomUserPrincipal principal) {
        return ResponseEntity.status(HttpStatus.CREATED).body(companyService.createRecruiter(req, principal));
    }

    @GetMapping("/recruiters")
    @PreAuthorize("hasAnyRole('OFFICER', 'INTERNAL')")
    public ResponseEntity<List<RecruiterResponse>> listRecruiters() {
        return ResponseEntity.ok(companyService.listRecruiters());
    }

    @GetMapping("/recruiters/user/{userId}")
    public ResponseEntity<RecruiterResponse> getByUserId(@PathVariable Long userId) {
        return ResponseEntity.ok(companyService.getRecruiterByUserId(userId));
    }

    @GetMapping("/recruiters/company/{companyId}")
    @PreAuthorize("hasAnyRole('OFFICER', 'RECRUITER', 'INTERNAL')")
    public ResponseEntity<List<RecruiterResponse>> getByCompany(@PathVariable Long companyId) {
        return ResponseEntity.ok(companyService.getRecruitersByCompany(companyId));
    }

    @PutMapping("/recruiters/{id}")
    @PreAuthorize("hasAnyRole('OFFICER', 'RECRUITER', 'INTERNAL')")
    public ResponseEntity<RecruiterResponse> updateRecruiter(
            @PathVariable Long id,
            @Valid @RequestBody RecruiterRequest req,
            @AuthenticationPrincipal CustomUserPrincipal principal) {
        return ResponseEntity.ok(companyService.updateRecruiter(id, req, principal));
    }

    @DeleteMapping("/recruiters/{id}")
    @PreAuthorize("hasAnyRole('OFFICER', 'INTERNAL')")
    public ResponseEntity<Map<String, String>> deleteRecruiter(@PathVariable Long id) {
        companyService.deleteRecruiter(id);
        return ResponseEntity.ok(Map.of("message", "Recruiter deleted successfully"));
    }
}
