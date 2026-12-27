package com.university.placement.placement;

import com.university.placement.placement.dto.PlacementDtos.CriteriaRequest;
import com.university.placement.placement.dto.PlacementDtos.DriveRequest;
import com.university.placement.placement.dto.PlacementDtos.DriveResponse;
import com.university.placement.placement.security.CustomUserPrincipal;
import com.university.placement.placement.service.PlacementService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class PlacementServiceApplicationTests {

    @Autowired
    private PlacementService placementService;

    @Test
    void createPublishAndCloseDrive() {
        CustomUserPrincipal officer = new CustomUserPrincipal(1L, "officer@uni.edu", "Officer", "OFFICER");

        DriveRequest req = new DriveRequest();
        req.setCompanyId(1L);
        req.setCompanyName("TCS Digital");
        req.setTitle("Graduate Engineer Drive");
        req.setJobRole("Software Engineer");
        req.setPackageLpa(new BigDecimal("8.50"));
        req.setLocation("Hyderabad");
        req.setDriveDate(LocalDate.now().plusDays(15));
        req.setApplicationDeadline(LocalDate.now().plusDays(10));
        req.setStatus("DRAFT");

        CriteriaRequest crit = new CriteriaRequest();
        crit.setMinCgpa(new BigDecimal("7.00"));
        crit.setAllowedBranches("CSE,IT");
        crit.setMaxActiveBacklogs(0);
        crit.setAllowedGraduationYears("2027");
        req.setCriteria(crit);

        DriveResponse created = placementService.createDrive(req, officer);
        assertEquals("DRAFT", created.getDrive().getStatus());
        assertEquals("CSE,IT", created.getCriteria().getAllowedBranches());

        DriveResponse published = placementService.publishDrive(created.getDrive().getId(), officer);
        assertEquals("PUBLISHED", published.getDrive().getStatus());

        DriveResponse closed = placementService.closeDrive(created.getDrive().getId(), officer);
        assertEquals("CLOSED", closed.getDrive().getStatus());
    }
}
