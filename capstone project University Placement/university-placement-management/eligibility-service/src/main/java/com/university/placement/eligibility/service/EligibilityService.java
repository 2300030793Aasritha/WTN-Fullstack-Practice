package com.university.placement.eligibility.service;

import com.university.placement.eligibility.dto.EligibilityDtos.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.util.*;

@Service
public class EligibilityService {

    private final RestTemplate restTemplate;
    private final String internalServiceKey;
    private final String studentServiceUrl;
    private final String placementServiceUrl;

    public EligibilityService(
            RestTemplate restTemplate,
            @Value("${service.internal.key}") String internalServiceKey,
            @Value("${services.student.url}") String studentServiceUrl,
            @Value("${services.placement.url}") String placementServiceUrl) {
        this.restTemplate = restTemplate;
        this.internalServiceKey = internalServiceKey;
        this.studentServiceUrl = studentServiceUrl;
        this.placementServiceUrl = placementServiceUrl;
    }

    public EligibilityCheckResponse checkEligibility(Long studentId, Long driveId) {
        Map<String, Object> student = fetchStudent(studentId);
        Map<String, Object> driveResponse = fetchDrive(driveId);
        return evaluate(student, driveResponse);
    }

    public List<EligibilityCheckResponse> getEligibleDrivesForStudent(Long studentId) {
        Map<String, Object> student = fetchStudent(studentId);
        List<Map<String, Object>> drives = fetchAllDrives();
        List<EligibilityCheckResponse> results = new ArrayList<>();
        for (Map<String, Object> driveResp : drives) {
            EligibilityCheckResponse res = evaluate(student, driveResp);
            results.add(res);
        }
        return results;
    }

    public List<EligibilityCheckResponse> getEligibleStudentsForDrive(Long driveId, boolean eligibleOnly) {
        Map<String, Object> driveResponse = fetchDrive(driveId);
        List<Map<String, Object>> students = fetchAllStudents();
        List<EligibilityCheckResponse> results = new ArrayList<>();
        for (Map<String, Object> student : students) {
            EligibilityCheckResponse res = evaluate(student, driveResponse);
            if (!eligibleOnly || res.isEligible()) {
                results.add(res);
            }
        }
        return results;
    }

    public Map<String, Object> getEligibilityStats() {
        try {
            List<Map<String, Object>> students = fetchAllStudents();
            List<Map<String, Object>> drives = fetchAllDrives().stream()
                    .filter(d -> {
                        Map<String, Object> drive = asMap(d.get("drive"));
                        return "PUBLISHED".equalsIgnoreCase(String.valueOf(drive.get("status")));
                    }).toList();

            Set<Long> eligibleStudentIds = new HashSet<>();
            for (Map<String, Object> student : students) {
                for (Map<String, Object> driveResp : drives) {
                    if (evaluate(student, driveResp).isEligible()) {
                        eligibleStudentIds.add(toLong(student.get("id")));
                        break;
                    }
                }
            }
            return Map.of(
                    "totalStudents", students.size(),
                    "publishedDrives", drives.size(),
                    "eligibleStudents", eligibleStudentIds.size()
            );
        } catch (Exception ex) {
            return Map.of("totalStudents", 0, "publishedDrives", 0, "eligibleStudents", 0);
        }
    }

    public EligibilityCheckResponse evaluate(Map<String, Object> student, Map<String, Object> driveResponse) {
        Map<String, Object> drive = asMap(driveResponse.get("drive"));
        Map<String, Object> criteria = asMap(driveResponse.get("criteria"));

        EligibilityCheckResponse resp = new EligibilityCheckResponse();
        resp.setStudentId(toLong(student.get("id")));
        resp.setStudentName(str(student.get("fullName")));
        resp.setStudentBranch(str(student.get("branch")));
        resp.setStudentCgpa(toDecimal(student.get("cgpa")));
        resp.setRollNumber(str(student.get("rollNumber")));
        resp.setDriveId(toLong(drive.get("id")));
        resp.setDriveTitle(str(drive.get("title")));
        resp.setCompanyName(str(drive.get("companyName")));
        resp.setJobRole(str(drive.get("jobRole")));
        resp.setPackageLpa(toDecimal(drive.get("packageLpa")));

        List<CriterionCheck> checks = new ArrayList<>();
        List<String> reasons = new ArrayList<>();

        // 1. Drive status check
        String driveStatus = str(drive.get("status"));
        boolean statusOk = "PUBLISHED".equalsIgnoreCase(driveStatus);
        checks.add(new CriterionCheck("Drive Status", "PUBLISHED", driveStatus, statusOk));
        if (!statusOk) {
            reasons.add("Placement drive is currently " + driveStatus + " and not accepting applications.");
        }

        // 2. Minimum CGPA
        BigDecimal minCgpa = criteria.isEmpty() ? BigDecimal.ZERO : toDecimal(criteria.get("minCgpa"));
        BigDecimal studentCgpa = toDecimal(student.get("cgpa"));
        boolean cgpaOk = studentCgpa.compareTo(minCgpa) >= 0;
        checks.add(new CriterionCheck("Minimum CGPA", ">= " + minCgpa, studentCgpa.toString(), cgpaOk));
        if (!cgpaOk) {
            reasons.add("CGPA " + studentCgpa + " is below minimum required " + minCgpa + ".");
        }

        // 3. Branch eligibility
        String allowedBranches = criteria.isEmpty() ? "ALL" : str(criteria.getOrDefault("allowedBranches", "ALL"));
        String studentBranch = str(student.get("branch")).toUpperCase();
        boolean branchOk = isValueAllowed(allowedBranches, studentBranch);
        checks.add(new CriterionCheck("Allowed Branches", allowedBranches, studentBranch, branchOk));
        if (!branchOk) {
            reasons.add("Branch " + studentBranch + " is not eligible. Allowed branches: " + allowedBranches + ".");
        }

        // 4. Active backlogs
        int maxActive = criteria.isEmpty() ? 0 : toInt(criteria.get("maxActiveBacklogs"));
        int studentActive = toInt(student.get("activeBacklogs"));
        boolean activeOk = studentActive <= maxActive;
        checks.add(new CriterionCheck("Max Active Backlogs", "<= " + maxActive, String.valueOf(studentActive), activeOk));
        if (!activeOk) {
            reasons.add("Active backlogs (" + studentActive + ") exceed maximum allowed (" + maxActive + ").");
        }

        // 5. Total backlogs
        int maxTotal = criteria.isEmpty() ? 10 : toInt(criteria.getOrDefault("maxTotalBacklogs", 10));
        int studentTotal = toInt(student.get("totalBacklogs"));
        boolean totalOk = studentTotal <= maxTotal;
        checks.add(new CriterionCheck("Max Total Backlogs", "<= " + maxTotal, String.valueOf(studentTotal), totalOk));
        if (!totalOk) {
            reasons.add("Total backlog history (" + studentTotal + ") exceeds maximum allowed (" + maxTotal + ").");
        }

        // 6. Graduation year
        String allowedYears = criteria.isEmpty() ? "ALL" : str(criteria.getOrDefault("allowedGraduationYears", "ALL"));
        String studentYear = String.valueOf(toInt(student.get("graduationYear")));
        boolean yearOk = isValueAllowed(allowedYears, studentYear);
        checks.add(new CriterionCheck("Graduation Year", allowedYears, studentYear, yearOk));
        if (!yearOk) {
            reasons.add("Graduation year " + studentYear + " is not eligible. Allowed years: " + allowedYears + ".");
        }

        // 7. 10th & 12th optional minimum percentages
        BigDecimal min10 = criteria.isEmpty() ? BigDecimal.ZERO : toDecimal(criteria.get("minTenthPercentage"));
        BigDecimal student10 = toDecimal(student.get("tenthPercentage"));
        if (min10.compareTo(BigDecimal.ZERO) > 0) {
            boolean ok10 = student10.compareTo(min10) >= 0;
            checks.add(new CriterionCheck("10th Percentage", ">= " + min10 + "%", student10 + "%", ok10));
            if (!ok10) {
                reasons.add("10th percentage (" + student10 + "%) is below minimum required (" + min10 + "%).");
            }
        }

        BigDecimal min12 = criteria.isEmpty() ? BigDecimal.ZERO : toDecimal(criteria.get("minTwelfthPercentage"));
        BigDecimal student12 = toDecimal(student.get("twelfthPercentage"));
        if (min12.compareTo(BigDecimal.ZERO) > 0) {
            boolean ok12 = student12.compareTo(min12) >= 0;
            checks.add(new CriterionCheck("12th Percentage", ">= " + min12 + "%", student12 + "%", ok12));
            if (!ok12) {
                reasons.add("12th percentage (" + student12 + "%) is below minimum required (" + min12 + "%).");
            }
        }

        resp.setChecks(checks);
        resp.setRejectionReasons(reasons);
        resp.setEligible(reasons.isEmpty());
        return resp;
    }

    private boolean isValueAllowed(String csv, String actual) {
        if (csv == null || csv.isBlank() || csv.equalsIgnoreCase("ALL")) {
            return true;
        }
        return Arrays.stream(csv.split(","))
                .map(String::trim)
                .anyMatch(v -> v.equalsIgnoreCase("ALL") || v.equalsIgnoreCase(actual));
    }

    private HttpHeaders internalHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.set("X-Service-Key", internalServiceKey);
        return headers;
    }

    private Map<String, Object> fetchStudent(Long studentId) {
        ResponseEntity<Map<String, Object>> res = restTemplate.exchange(
                studentServiceUrl + "/api/students/" + studentId,
                HttpMethod.GET,
                new HttpEntity<>(internalHeaders()),
                new ParameterizedTypeReference<>() {});
        return res.getBody() != null ? res.getBody() : Collections.emptyMap();
    }

    private List<Map<String, Object>> fetchAllStudents() {
        ResponseEntity<List<Map<String, Object>>> res = restTemplate.exchange(
                studentServiceUrl + "/api/students",
                HttpMethod.GET,
                new HttpEntity<>(internalHeaders()),
                new ParameterizedTypeReference<>() {});
        return res.getBody() != null ? res.getBody() : Collections.emptyList();
    }

    private Map<String, Object> fetchDrive(Long driveId) {
        ResponseEntity<Map<String, Object>> res = restTemplate.exchange(
                placementServiceUrl + "/api/drives/" + driveId,
                HttpMethod.GET,
                new HttpEntity<>(internalHeaders()),
                new ParameterizedTypeReference<>() {});
        return res.getBody() != null ? res.getBody() : Collections.emptyMap();
    }

    private List<Map<String, Object>> fetchAllDrives() {
        ResponseEntity<List<Map<String, Object>>> res = restTemplate.exchange(
                placementServiceUrl + "/api/drives",
                HttpMethod.GET,
                new HttpEntity<>(internalHeaders()),
                new ParameterizedTypeReference<>() {});
        return res.getBody() != null ? res.getBody() : Collections.emptyList();
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> asMap(Object o) {
        return (o instanceof Map<?, ?> m) ? (Map<String, Object>) m : Collections.emptyMap();
    }

    private String str(Object o) { return o == null ? "" : String.valueOf(o); }
    private Long toLong(Object o) { return o instanceof Number n ? n.longValue() : 0L; }
    private int toInt(Object o) { return o instanceof Number n ? n.intValue() : 0; }
    private BigDecimal toDecimal(Object o) {
        if (o == null) return BigDecimal.ZERO;
        try { return new BigDecimal(String.valueOf(o)); } catch (Exception e) { return BigDecimal.ZERO; }
    }
}
