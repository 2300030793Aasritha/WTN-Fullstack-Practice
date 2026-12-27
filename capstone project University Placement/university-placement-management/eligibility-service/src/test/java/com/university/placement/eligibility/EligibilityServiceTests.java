package com.university.placement.eligibility;

import com.university.placement.eligibility.dto.EligibilityDtos.EligibilityCheckResponse;
import com.university.placement.eligibility.service.EligibilityService;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class EligibilityServiceTests {

    private final EligibilityService service = new EligibilityService(
            new RestTemplate(), "key", "http://localhost:19982", "http://localhost:19984");

    @Test
    void evaluatesEligibleAndIneligibleStudentsWithReasons() {
        Map<String, Object> driveResp = Map.of(
                "drive", Map.of("id", 1L, "title", "SDE Drive", "companyName", "Amazon", "jobRole", "SDE-1", "packageLpa", 28.0, "status", "PUBLISHED"),
                "criteria", Map.of("minCgpa", 8.0, "allowedBranches", "CSE,IT", "maxActiveBacklogs", 0, "maxTotalBacklogs", 0, "allowedGraduationYears", "2027", "minTenthPercentage", 80, "minTwelfthPercentage", 80)
        );

        Map<String, Object> eligibleStudent = Map.of(
                "id", 1L, "fullName", "Ananya", "rollNumber", "CS01", "branch", "CSE",
                "cgpa", 9.1, "activeBacklogs", 0, "totalBacklogs", 0, "graduationYear", 2027,
                "tenthPercentage", 92, "twelfthPercentage", 90
        );

        EligibilityCheckResponse ok = service.evaluate(eligibleStudent, driveResp);
        assertTrue(ok.isEligible());
        assertTrue(ok.getRejectionReasons().isEmpty());

        Map<String, Object> ineligibleStudent = Map.of(
                "id", 2L, "fullName", "Karan", "rollNumber", "ME01", "branch", "MECH",
                "cgpa", 6.4, "activeBacklogs", 2, "totalBacklogs", 3, "graduationYear", 2026,
                "tenthPercentage", 70, "twelfthPercentage", 72
        );

        EligibilityCheckResponse fail = service.evaluate(ineligibleStudent, driveResp);
        assertFalse(fail.isEligible());
        assertTrue(fail.getRejectionReasons().size() >= 4);
    }
}
