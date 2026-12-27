package com.university.placement.application;

import com.university.placement.application.dto.ApplicationDtos.*;
import com.university.placement.application.entity.*;
import com.university.placement.application.repository.ApplicationRepository;
import com.university.placement.application.security.CustomUserPrincipal;
import com.university.placement.application.service.ApplicationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class ApplicationServiceApplicationTests {

    @Autowired
    private ApplicationRepository applicationRepository;

    @Autowired
    private ApplicationService applicationService;

    @Test
    void fullPipelineAptitudeTechnicalInterviewResultAndHistory() {
        Application app = new Application();
        app.setStudentId(1L);
        app.setStudentUserId(10L);
        app.setStudentName("Aarav Sharma");
        app.setStudentBranch("CSE");
        app.setStudentCgpa(new BigDecimal("8.90"));
        app.setDriveId(1L);
        app.setDriveTitle("SDE Drive");
        app.setCompanyId(1L);
        app.setCompanyName("Amazon");
        app.setJobRole("SDE-1");
        app.setPackageLpa(new BigDecimal("28.00"));
        app.setStatus("APPLIED");
        app = applicationRepository.save(app);

        CustomUserPrincipal officer = new CustomUserPrincipal(1L, "officer@uni.edu", "Officer", "OFFICER");

        // Aptitude result
        TestResultRequest apt = new TestResultRequest();
        apt.setScore(new BigDecimal("92"));
        apt.setMaxScore(new BigDecimal("100"));
        apt.setStatus("PASSED");
        apt.setTestDate(LocalDate.now());
        AptitudeResult savedApt = applicationService.saveAptitudeResult(app.getId(), apt, officer);
        assertEquals(new BigDecimal("92.00"), savedApt.getPercentage());

        // Technical result
        TestResultRequest tech = new TestResultRequest();
        tech.setRoundName("DSA Round");
        tech.setScore(new BigDecimal("88"));
        tech.setMaxScore(new BigDecimal("100"));
        tech.setStatus("PASSED");
        TechnicalResult savedTech = applicationService.addTechnicalResult(app.getId(), tech, officer);
        assertEquals("DSA Round", savedTech.getRoundName());

        // Schedule interview
        InterviewRequest interview = new InterviewRequest();
        interview.setRoundName("Final Panel");
        interview.setInterviewType("TECHNICAL");
        interview.setScheduledAt(LocalDateTime.now().plusDays(2));
        interview.setMode("ONLINE");
        interview.setLocationOrLink("https://meet.example.com/test");
        Interview savedInterview = applicationService.scheduleInterview(app.getId(), interview, officer);
        assertEquals("SCHEDULED", savedInterview.getStatus());

        // Final selection result
        PlacementResultRequest res = new PlacementResultRequest();
        res.setDecision("SELECTED");
        res.setOfferedPackageLpa(new BigDecimal("28.00"));
        res.setRemarks("Strong hire");
        PlacementResult savedRes = applicationService.publishResult(app.getId(), res, officer);
        assertEquals("SELECTED", savedRes.getDecision());

        // History recorded for every stage
        List<ApplicationStatusHistory> history = applicationService.getHistory(app.getId(), officer);
        assertEquals(4, history.size());

        // Analytics calculation works
        Map<String, Object> analytics = applicationService.getAnalytics();
        assertEquals(1L, analytics.get("totalApplications"));
        assertEquals(1L, analytics.get("selectedStudents"));
    }
}
