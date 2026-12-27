package com.university.placement.application.service;

import com.university.placement.application.dto.ApplicationDtos.*;
import com.university.placement.application.entity.*;
import com.university.placement.application.exception.Exceptions.*;
import com.university.placement.application.repository.*;
import com.university.placement.application.security.CustomUserPrincipal;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

@Service
public class ApplicationService {

    private static final Logger log = LoggerFactory.getLogger(ApplicationService.class);

    private final ApplicationRepository applicationRepo;
    private final AptitudeResultRepository aptitudeRepo;
    private final TechnicalResultRepository technicalRepo;
    private final InterviewRepository interviewRepo;
    private final PlacementResultRepository resultRepo;
    private final ApplicationStatusHistoryRepository historyRepo;
    private final RestTemplate restTemplate;

    private final String internalServiceKey;
    private final String studentServiceUrl;
    private final String companyServiceUrl;
    private final String placementServiceUrl;
    private final String eligibilityServiceUrl;
    private final String notificationServiceUrl;

    public ApplicationService(
            ApplicationRepository applicationRepo,
            AptitudeResultRepository aptitudeRepo,
            TechnicalResultRepository technicalRepo,
            InterviewRepository interviewRepo,
            PlacementResultRepository resultRepo,
            ApplicationStatusHistoryRepository historyRepo,
            RestTemplate restTemplate,
            @Value("${service.internal.key}") String internalServiceKey,
            @Value("${services.student.url}") String studentServiceUrl,
            @Value("${services.company.url}") String companyServiceUrl,
            @Value("${services.placement.url}") String placementServiceUrl,
            @Value("${services.eligibility.url}") String eligibilityServiceUrl,
            @Value("${services.notification.url}") String notificationServiceUrl) {
        this.applicationRepo = applicationRepo;
        this.aptitudeRepo = aptitudeRepo;
        this.technicalRepo = technicalRepo;
        this.interviewRepo = interviewRepo;
        this.resultRepo = resultRepo;
        this.historyRepo = historyRepo;
        this.restTemplate = restTemplate;
        this.internalServiceKey = internalServiceKey;
        this.studentServiceUrl = studentServiceUrl;
        this.companyServiceUrl = companyServiceUrl;
        this.placementServiceUrl = placementServiceUrl;
        this.eligibilityServiceUrl = eligibilityServiceUrl;
        this.notificationServiceUrl = notificationServiceUrl;
    }

    @Transactional
    public Application apply(ApplyRequest req, CustomUserPrincipal principal) {
        Map<String, Object> student = fetchStudent(req.getStudentId());
        Long studentUserId = toLong(student.get("userId"));
        if ("STUDENT".equals(principal.getRole()) && !Objects.equals(studentUserId, principal.getUserId())) {
            throw new ForbiddenException("Students can only submit applications for their own account.");
        }

        if (applicationRepo.existsByStudentIdAndDriveId(req.getStudentId(), req.getDriveId())) {
            throw new ConflictException("You have already applied for this placement drive.");
        }

        // Verify eligibility via EligibilityService
        Map<String, Object> eligibility = checkEligibility(req.getStudentId(), req.getDriveId());
        boolean eligible = Boolean.TRUE.equals(eligibility.get("eligible"));
        if (!eligible) {
            List<String> reasons = extractStringList(eligibility.get("rejectionReasons"));
            throw new IneligibleException("You do not meet the eligibility criteria for this placement drive.", reasons);
        }

        Map<String, Object> driveWrap = fetchDrive(req.getDriveId());
        Map<String, Object> drive = asMap(driveWrap.get("drive"));

        Application app = new Application();
        app.setStudentId(req.getStudentId());
        app.setStudentUserId(studentUserId);
        app.setStudentName(str(student.get("fullName")));
        app.setStudentBranch(str(student.get("branch")));
        app.setStudentCgpa(toDecimal(student.get("cgpa")));
        app.setDriveId(req.getDriveId());
        app.setDriveTitle(str(drive.get("title")));
        app.setCompanyId(toLong(drive.get("companyId")));
        app.setCompanyName(str(drive.get("companyName")));
        app.setJobRole(str(drive.get("jobRole")));
        app.setPackageLpa(toDecimal(drive.get("packageLpa")));
        app.setStatus("APPLIED");
        app.setCoverNote(req.getCoverNote());
        app.setResumeUrlSnapshot(str(student.get("resumeUrl")));
        app = applicationRepo.save(app);

        recordHistory(app.getId(), null, "APPLIED", "Application submitted after eligibility verification.",
                principal.getUserId(), principal.getRole());

        notifyUser(studentUserId,
                "Application Submitted - " + app.getCompanyName(),
                "Your application for " + app.getJobRole() + " (" + app.getDriveTitle() + ") has been submitted successfully.",
                "APPLICATION", app.getId());

        return app;
    }

    public List<Application> listApplications(Long driveId, Long companyId, String status, CustomUserPrincipal principal) {
        List<Application> apps;
        if ("STUDENT".equals(principal.getRole())) {
            apps = applicationRepo.findAll().stream()
                    .filter(a -> Objects.equals(a.getStudentUserId(), principal.getUserId()))
                    .toList();
        } else if ("RECRUITER".equals(principal.getRole())) {
            Long authCompanyId = getRecruiterCompanyId(principal.getUserId());
            apps = authCompanyId != null ? applicationRepo.findByCompanyIdOrderByAppliedAtDesc(authCompanyId) : Collections.emptyList();
        } else {
            apps = applicationRepo.findAll();
        }

        return apps.stream()
                .filter(a -> driveId == null || Objects.equals(a.getDriveId(), driveId))
                .filter(a -> companyId == null || Objects.equals(a.getCompanyId(), companyId))
                .filter(a -> status == null || status.isBlank() || a.getStatus().equalsIgnoreCase(status.trim()))
                .sorted(Comparator.comparing(Application::getAppliedAt).reversed())
                .toList();
    }

    public Application getById(Long id, CustomUserPrincipal principal) {
        Application app = applicationRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found with id: " + id));
        authorizeView(app, principal);
        return app;
    }

    public List<Application> getByStudent(Long studentId, CustomUserPrincipal principal) {
        List<Application> list = applicationRepo.findByStudentIdOrderByAppliedAtDesc(studentId);
        if ("STUDENT".equals(principal.getRole())) {
            Map<String, Object> student = fetchStudent(studentId);
            if (!Objects.equals(toLong(student.get("userId")), principal.getUserId())) {
                throw new ForbiddenException("Students can only view their own applications.");
            }
        }
        return list;
    }

    public List<Application> getByDrive(Long driveId, CustomUserPrincipal principal) {
        List<Application> list = applicationRepo.findByDriveIdOrderByAppliedAtDesc(driveId);
        if ("RECRUITER".equals(principal.getRole())) {
            Long authCompanyId = getRecruiterCompanyId(principal.getUserId());
            list = list.stream().filter(a -> Objects.equals(a.getCompanyId(), authCompanyId)).toList();
        }
        return list;
    }

    public List<ApplicationStatusHistory> getHistory(Long applicationId, CustomUserPrincipal principal) {
        getById(applicationId, principal);
        return historyRepo.findByApplicationIdOrderByChangedAtAsc(applicationId);
    }

    @Transactional
    public Application updateStatus(Long id, StatusUpdateRequest req, CustomUserPrincipal principal) {
        Application app = applicationRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found: " + id));
        authorizeManage(app, principal);

        String previous = app.getStatus();
        String next = req.getStatus().trim().toUpperCase();
        app.setStatus(next);
        app = applicationRepo.save(app);

        recordHistory(id, previous, next, req.getRemarks(), principal.getUserId(), principal.getRole());

        String notifType = switch (next) {
            case "SELECTED", "OFFER_ACCEPTED" -> "SELECTION";
            case "REJECTED" -> "REJECTION";
            case "INTERVIEW_SCHEDULED" -> "INTERVIEW";
            default -> "APPLICATION";
        };
        notifyUser(app.getStudentUserId(),
                "Application Status Updated - " + app.getCompanyName(),
                "Your application for " + app.getDriveTitle() + " is now " + next.replace('_', ' ')
                        + (req.getRemarks() != null && !req.getRemarks().isBlank() ? ". Note: " + req.getRemarks() : "."),
                notifType, app.getId());

        if ("SELECTED".equals(next)) {
            tryUpdateStudentPlacement(app.getStudentId(), true, app.getCompanyName(), app.getPackageLpa());
        }
        return app;
    }

    // ---- Aptitude Results ----
    @Transactional
    public AptitudeResult saveAptitudeResult(Long applicationId, TestResultRequest req, CustomUserPrincipal principal) {
        Application app = applicationRepo.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found: " + applicationId));
        authorizeManage(app, principal);

        AptitudeResult result = aptitudeRepo.findByApplicationId(applicationId).orElseGet(AptitudeResult::new);
        result.setApplicationId(applicationId);
        result.setScore(req.getScore());
        result.setMaxScore(req.getMaxScore());
        result.setPercentage(calcPercent(req.getScore(), req.getMaxScore()));
        result.setStatus(req.getStatus().trim().toUpperCase());
        result.setTestDate(req.getTestDate());
        result.setRemarks(req.getRemarks());
        result.setEvaluatedByUserId(principal.getUserId());
        result = aptitudeRepo.save(result);

        String prev = app.getStatus();
        String nextStatus = "PASSED".equalsIgnoreCase(result.getStatus()) ? "APTITUDE_PASSED"
                : "FAILED".equalsIgnoreCase(result.getStatus()) ? "APTITUDE_FAILED" : "APTITUDE_SCHEDULED";
        app.setStatus(nextStatus);
        applicationRepo.save(app);
        recordHistory(applicationId, prev, nextStatus,
                "Aptitude result: " + result.getScore() + "/" + result.getMaxScore() + " (" + result.getStatus() + ")",
                principal.getUserId(), principal.getRole());

        notifyUser(app.getStudentUserId(),
                "Aptitude Test Result - " + app.getCompanyName(),
                "Your aptitude score for " + app.getDriveTitle() + " is " + result.getScore() + "/" + result.getMaxScore()
                        + " (" + result.getPercentage() + "%) - " + result.getStatus() + ".",
                "TEST", applicationId);

        return result;
    }

    public Optional<AptitudeResult> getAptitudeForApplication(Long applicationId, CustomUserPrincipal principal) {
        getById(applicationId, principal);
        return aptitudeRepo.findByApplicationId(applicationId);
    }

    public List<Map<String, Object>> getAptitudeForStudent(Long studentId, CustomUserPrincipal principal) {
        List<Application> apps = getByStudent(studentId, principal);
        List<Map<String, Object>> list = new ArrayList<>();
        for (Application a : apps) {
            aptitudeRepo.findByApplicationId(a.getId()).ifPresent(r -> {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("result", r);
                m.put("companyName", a.getCompanyName());
                m.put("driveTitle", a.getDriveTitle());
                m.put("jobRole", a.getJobRole());
                list.add(m);
            });
        }
        return list;
    }

    // ---- Technical Results ----
    @Transactional
    public TechnicalResult addTechnicalResult(Long applicationId, TestResultRequest req, CustomUserPrincipal principal) {
        Application app = applicationRepo.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found: " + applicationId));
        authorizeManage(app, principal);

        TechnicalResult result = new TechnicalResult();
        result.setApplicationId(applicationId);
        result.setRoundName(req.getRoundName() != null && !req.getRoundName().isBlank() ? req.getRoundName().trim() : "Technical Assessment");
        result.setScore(req.getScore());
        result.setMaxScore(req.getMaxScore());
        result.setPercentage(calcPercent(req.getScore(), req.getMaxScore()));
        result.setStatus(req.getStatus().trim().toUpperCase());
        result.setTestDate(req.getTestDate());
        result.setRemarks(req.getRemarks());
        result.setEvaluatedByUserId(principal.getUserId());
        result = technicalRepo.save(result);

        String prev = app.getStatus();
        String nextStatus = "PASSED".equalsIgnoreCase(result.getStatus()) ? "TECHNICAL_PASSED"
                : "FAILED".equalsIgnoreCase(result.getStatus()) ? "TECHNICAL_FAILED" : "TECHNICAL_SCHEDULED";
        app.setStatus(nextStatus);
        applicationRepo.save(app);
        recordHistory(applicationId, prev, nextStatus,
                result.getRoundName() + ": " + result.getScore() + "/" + result.getMaxScore() + " (" + result.getStatus() + ")",
                principal.getUserId(), principal.getRole());

        notifyUser(app.getStudentUserId(),
                "Technical Result - " + app.getCompanyName(),
                result.getRoundName() + " for " + app.getDriveTitle() + ": " + result.getScore() + "/" + result.getMaxScore()
                        + " (" + result.getPercentage() + "%) - " + result.getStatus() + ".",
                "TEST", applicationId);

        return result;
    }

    public List<TechnicalResult> getTechnicalForApplication(Long applicationId, CustomUserPrincipal principal) {
        getById(applicationId, principal);
        return technicalRepo.findByApplicationIdOrderByCreatedAtDesc(applicationId);
    }

    public List<Map<String, Object>> getTechnicalForStudent(Long studentId, CustomUserPrincipal principal) {
        List<Application> apps = getByStudent(studentId, principal);
        List<Map<String, Object>> list = new ArrayList<>();
        for (Application a : apps) {
            for (TechnicalResult r : technicalRepo.findByApplicationIdOrderByCreatedAtDesc(a.getId())) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("result", r);
                m.put("companyName", a.getCompanyName());
                m.put("driveTitle", a.getDriveTitle());
                m.put("jobRole", a.getJobRole());
                list.add(m);
            }
        }
        return list;
    }

    // ---- Interviews ----
    @Transactional
    public Interview scheduleInterview(Long applicationId, InterviewRequest req, CustomUserPrincipal principal) {
        Application app = applicationRepo.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found: " + applicationId));
        authorizeManage(app, principal);

        Interview interview = new Interview();
        interview.setApplicationId(applicationId);
        applyInterview(interview, req);
        interview = interviewRepo.save(interview);

        String prev = app.getStatus();
        app.setStatus("INTERVIEW_SCHEDULED");
        applicationRepo.save(app);
        recordHistory(applicationId, prev, "INTERVIEW_SCHEDULED",
                interview.getRoundName() + " scheduled on " + interview.getScheduledAt(),
                principal.getUserId(), principal.getRole());

        notifyUser(app.getStudentUserId(),
                "Interview Scheduled - " + app.getCompanyName(),
                interview.getRoundName() + " (" + interview.getInterviewType() + ") for " + app.getDriveTitle()
                        + " is scheduled at " + interview.getScheduledAt() + " (" + interview.getMode()
                        + (interview.getLocationOrLink() != null ? " - " + interview.getLocationOrLink() : "") + ").",
                "INTERVIEW", applicationId);

        return interview;
    }

    @Transactional
    public Interview updateInterview(Long interviewId, InterviewRequest req, CustomUserPrincipal principal) {
        Interview interview = interviewRepo.findById(interviewId)
                .orElseThrow(() -> new ResourceNotFoundException("Interview not found: " + interviewId));
        Application app = applicationRepo.findById(interview.getApplicationId())
                .orElseThrow(() -> new ResourceNotFoundException("Application not found"));
        authorizeManage(app, principal);

        applyInterview(interview, req);
        interview = interviewRepo.save(interview);

        notifyUser(app.getStudentUserId(),
                "Interview Updated - " + app.getCompanyName(),
                interview.getRoundName() + " status is now " + interview.getStatus()
                        + " (Scheduled: " + interview.getScheduledAt() + ").",
                "INTERVIEW", app.getId());
        return interview;
    }

    public List<Interview> getInterviewsForApplication(Long applicationId, CustomUserPrincipal principal) {
        getById(applicationId, principal);
        return interviewRepo.findByApplicationIdOrderByScheduledAtAsc(applicationId);
    }

    public List<Map<String, Object>> getAllInterviews(CustomUserPrincipal principal) {
        Map<Long, Application> appMap = new HashMap<>();
        applicationRepo.findAll().forEach(a -> appMap.put(a.getId(), a));
        Long recruiterCompanyId = "RECRUITER".equals(principal.getRole()) ? getRecruiterCompanyId(principal.getUserId()) : null;

        List<Map<String, Object>> list = new ArrayList<>();
        for (Interview i : interviewRepo.findAllByOrderByScheduledAtAsc()) {
            Application a = appMap.get(i.getApplicationId());
            if (a == null) continue;
            if ("STUDENT".equals(principal.getRole()) && !Objects.equals(a.getStudentUserId(), principal.getUserId())) continue;
            if ("RECRUITER".equals(principal.getRole()) && !Objects.equals(a.getCompanyId(), recruiterCompanyId)) continue;
            list.add(enrichInterview(i, a));
        }
        return list;
    }

    public List<Map<String, Object>> getInterviewsForStudent(Long studentId, CustomUserPrincipal principal) {
        List<Application> apps = getByStudent(studentId, principal);
        List<Map<String, Object>> list = new ArrayList<>();
        for (Application a : apps) {
            for (Interview i : interviewRepo.findByApplicationIdOrderByScheduledAtAsc(a.getId())) {
                list.add(enrichInterview(i, a));
            }
        }
        return list;
    }

    // ---- Placement Results ----
    @Transactional
    public PlacementResult publishResult(Long applicationId, PlacementResultRequest req, CustomUserPrincipal principal) {
        Application app = applicationRepo.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found: " + applicationId));
        authorizeManage(app, principal);

        PlacementResult result = resultRepo.findByApplicationId(applicationId).orElseGet(PlacementResult::new);
        result.setApplicationId(applicationId);
        result.setDecision(req.getDecision().trim().toUpperCase());
        result.setOfferedPackageLpa(req.getOfferedPackageLpa() != null ? req.getOfferedPackageLpa() : app.getPackageLpa());
        result.setJoiningDate(req.getJoiningDate());
        result.setOfferLetterUrl(req.getOfferLetterUrl());
        result.setRemarks(req.getRemarks());
        result.setPublishedByUserId(principal.getUserId());
        result = resultRepo.save(result);

        String prev = app.getStatus();
        String decision = result.getDecision();
        app.setStatus(decision);
        applicationRepo.save(app);
        recordHistory(applicationId, prev, decision,
                "Final result published: " + decision + (req.getRemarks() != null ? " - " + req.getRemarks() : ""),
                principal.getUserId(), principal.getRole());

        boolean isSelected = "SELECTED".equals(decision) || "OFFER_ACCEPTED".equals(decision);
        if (isSelected) {
            tryUpdateStudentPlacement(app.getStudentId(), true, app.getCompanyName(), result.getOfferedPackageLpa());
        }

        notifyUser(app.getStudentUserId(),
                isSelected ? "Congratulations! Selected at " + app.getCompanyName()
                        : "Placement Result - " + app.getCompanyName(),
                isSelected
                        ? "You have been SELECTED for " + app.getJobRole() + " at " + app.getCompanyName()
                        + " with an offered package of " + result.getOfferedPackageLpa() + " LPA."
                        : "Your final result for " + app.getDriveTitle() + " is " + decision
                        + (req.getRemarks() != null ? ". " + req.getRemarks() : "."),
                isSelected ? "SELECTION" : "REJECTION",
                applicationId);

        return result;
    }

    public Optional<PlacementResult> getResultForApplication(Long applicationId, CustomUserPrincipal principal) {
        getById(applicationId, principal);
        return resultRepo.findByApplicationId(applicationId);
    }

    public List<Map<String, Object>> getResultsForStudent(Long studentId, CustomUserPrincipal principal) {
        List<Application> apps = getByStudent(studentId, principal);
        List<Map<String, Object>> list = new ArrayList<>();
        for (Application a : apps) {
            resultRepo.findByApplicationId(a.getId()).ifPresent(r -> list.add(enrichResult(r, a)));
        }
        return list;
    }

    public List<Map<String, Object>> getAllResults(CustomUserPrincipal principal) {
        Map<Long, Application> appMap = new HashMap<>();
        applicationRepo.findAll().forEach(a -> appMap.put(a.getId(), a));
        Long recruiterCompanyId = "RECRUITER".equals(principal.getRole()) ? getRecruiterCompanyId(principal.getUserId()) : null;

        List<Map<String, Object>> list = new ArrayList<>();
        for (PlacementResult r : resultRepo.findAll()) {
            Application a = appMap.get(r.getApplicationId());
            if (a == null) continue;
            if ("RECRUITER".equals(principal.getRole()) && !Objects.equals(a.getCompanyId(), recruiterCompanyId)) continue;
            if ("STUDENT".equals(principal.getRole()) && !Objects.equals(a.getStudentUserId(), principal.getUserId())) continue;
            list.add(enrichResult(r, a));
        }
        return list;
    }

    // ---- Placement Analytics ----
    public Map<String, Object> getAnalytics() {
        List<Application> allApps = applicationRepo.findAll();
        List<PlacementResult> allResults = resultRepo.findAll();

        Map<String, Object> studentStats = safeGetMap(studentServiceUrl + "/api/students/stats");
        Map<String, Object> companyStats = safeGetMap(companyServiceUrl + "/api/companies/stats");
        Map<String, Object> driveStats = safeGetMap(placementServiceUrl + "/api/drives/stats");
        Map<String, Object> eligStats = safeGetMap(eligibilityServiceUrl + "/api/eligibility/stats");

        long totalStudents = toLong(studentStats.get("totalStudents"));
        long placedStudents = toLong(studentStats.get("placedStudents"));
        long totalCompanies = toLong(companyStats.get("totalCompanies"));
        long totalDrives = toLong(driveStats.get("totalDrives"));
        long publishedDrives = toLong(driveStats.get("publishedDrives"));
        long eligibleStudents = toLong(eligStats.get("eligibleStudents"));

        long totalApplications = allApps.size();
        long shortlisted = allApps.stream().filter(a -> Set.of("SHORTLISTED", "INTERVIEW_SCHEDULED").contains(a.getStatus().toUpperCase())).count();
        long selected = allApps.stream().filter(a -> Set.of("SELECTED", "OFFER_ACCEPTED").contains(a.getStatus().toUpperCase())).count();
        long rejected = allApps.stream().filter(a -> Set.of("REJECTED", "APTITUDE_FAILED", "TECHNICAL_FAILED").contains(a.getStatus().toUpperCase())).count();

        if (placedStudents == 0 && selected > 0) {
            placedStudents = allApps.stream()
                    .filter(a -> Set.of("SELECTED", "OFFER_ACCEPTED").contains(a.getStatus().toUpperCase()))
                    .map(Application::getStudentId).distinct().count();
        }

        double overallPct = totalStudents > 0
                ? BigDecimal.valueOf((placedStudents * 100.0) / totalStudents).setScale(1, RoundingMode.HALF_UP).doubleValue()
                : 0.0;

        // Status distribution
        Map<String, Long> statusDist = new LinkedHashMap<>();
        for (Application a : allApps) {
            statusDist.merge(a.getStatus(), 1L, Long::sum);
        }

        // Branch-wise stats
        Map<String, Object> branchTotalMap = asMap(studentStats.get("branchTotal"));
        Map<String, Object> branchPlacedMap = asMap(studentStats.get("branchPlaced"));
        Map<String, List<BigDecimal>> branchPackages = new HashMap<>();
        for (Application a : allApps) {
            if (Set.of("SELECTED", "OFFER_ACCEPTED").contains(a.getStatus().toUpperCase())) {
                branchPackages.computeIfAbsent(a.getStudentBranch().toUpperCase(), k -> new ArrayList<>()).add(a.getPackageLpa());
            }
        }
        Set<String> branches = new TreeSet<>();
        branches.addAll(branchTotalMap.keySet());
        branches.addAll(branchPackages.keySet());
        List<Map<String, Object>> branchWiseStats = new ArrayList<>();
        for (String branch : branches) {
            long bTotal = toLong(branchTotalMap.get(branch));
            long bPlaced = toLong(branchPlacedMap.get(branch));
            double bPct = bTotal > 0 ? BigDecimal.valueOf((bPlaced * 100.0) / bTotal).setScale(1, RoundingMode.HALF_UP).doubleValue() : 0.0;
            double avgPkg = average(branchPackages.getOrDefault(branch, Collections.emptyList()));
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("branch", branch);
            row.put("totalStudents", bTotal);
            row.put("placedStudents", bPlaced);
            row.put("placementPercentage", bPct);
            row.put("averagePackageLpa", avgPkg);
            branchWiseStats.add(row);
        }

        // Company-wise stats
        Map<Long, List<Application>> byCompany = new LinkedHashMap<>();
        for (Application a : allApps) {
            byCompany.computeIfAbsent(a.getCompanyId(), k -> new ArrayList<>()).add(a);
        }
        List<Map<String, Object>> companyWiseStats = new ArrayList<>();
        for (Map.Entry<Long, List<Application>> entry : byCompany.entrySet()) {
            List<Application> cApps = entry.getValue();
            String cName = cApps.get(0).getCompanyName();
            long cDrives = cApps.stream().map(Application::getDriveId).distinct().count();
            long cSelected = cApps.stream().filter(a -> Set.of("SELECTED", "OFFER_ACCEPTED").contains(a.getStatus().toUpperCase())).count();
            long cShortlisted = cApps.stream().filter(a -> Set.of("SHORTLISTED", "INTERVIEW_SCHEDULED").contains(a.getStatus().toUpperCase())).count();
            long cRejected = cApps.stream().filter(a -> Set.of("REJECTED", "APTITUDE_FAILED", "TECHNICAL_FAILED").contains(a.getStatus().toUpperCase())).count();
            List<BigDecimal> cPkgs = cApps.stream().map(Application::getPackageLpa).toList();
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("companyId", entry.getKey());
            row.put("companyName", cName);
            row.put("drivesCount", cDrives);
            row.put("totalApplications", cApps.size());
            row.put("shortlistedCount", cShortlisted);
            row.put("selectedCount", cSelected);
            row.put("rejectedCount", cRejected);
            row.put("averagePackageLpa", average(cPkgs));
            companyWiseStats.add(row);
        }

        double highestPkg = allResults.stream()
                .filter(r -> "SELECTED".equalsIgnoreCase(r.getDecision()) && r.getOfferedPackageLpa() != null)
                .mapToDouble(r -> r.getOfferedPackageLpa().doubleValue())
                .max().orElse(0.0);

        Map<String, Object> analytics = new LinkedHashMap<>();
        analytics.put("totalStudents", totalStudents);
        analytics.put("totalCompanies", totalCompanies);
        analytics.put("totalDrives", totalDrives);
        analytics.put("publishedDrives", publishedDrives);
        analytics.put("totalApplications", totalApplications);
        analytics.put("eligibleStudents", eligibleStudents);
        analytics.put("shortlistedStudents", shortlisted);
        analytics.put("selectedStudents", selected);
        analytics.put("rejectedStudents", rejected);
        analytics.put("placedStudents", placedStudents);
        analytics.put("overallPlacementPercentage", overallPct);
        analytics.put("highestPackageLpa", highestPkg);
        analytics.put("statusDistribution", statusDist);
        analytics.put("branchWiseStats", branchWiseStats);
        analytics.put("companyWiseStats", companyWiseStats);
        return analytics;
    }

    // ---- Helper Methods ----
    private void authorizeView(Application app, CustomUserPrincipal principal) {
        if (principal.isOfficerOrInternal()) return;
        if ("STUDENT".equals(principal.getRole()) && !Objects.equals(app.getStudentUserId(), principal.getUserId())) {
            throw new ForbiddenException("Students can only access their own applications.");
        }
        if ("RECRUITER".equals(principal.getRole())) {
            Long authCompanyId = getRecruiterCompanyId(principal.getUserId());
            if (!Objects.equals(app.getCompanyId(), authCompanyId)) {
                throw new ForbiddenException("Recruiters can only access applications for their company.");
            }
        }
    }

    private void authorizeManage(Application app, CustomUserPrincipal principal) {
        if (principal.isOfficerOrInternal()) return;
        if ("RECRUITER".equals(principal.getRole())) {
            Long authCompanyId = getRecruiterCompanyId(principal.getUserId());
            if (Objects.equals(app.getCompanyId(), authCompanyId)) return;
        }
        throw new ForbiddenException("You are not authorized to modify this application.");
    }

    private void recordHistory(Long appId, String prev, String next, String remarks, Long userId, String role) {
        ApplicationStatusHistory h = new ApplicationStatusHistory();
        h.setApplicationId(appId);
        h.setPreviousStatus(prev);
        h.setNewStatus(next);
        h.setRemarks(remarks);
        h.setChangedByUserId(userId);
        h.setChangedByRole(role);
        historyRepo.save(h);
    }

    private void applyInterview(Interview i, InterviewRequest req) {
        i.setRoundName(req.getRoundName().trim());
        i.setInterviewType(req.getInterviewType().trim().toUpperCase());
        i.setScheduledAt(req.getScheduledAt());
        i.setMode(req.getMode() != null && !req.getMode().isBlank() ? req.getMode().toUpperCase() : "ONLINE");
        i.setLocationOrLink(req.getLocationOrLink());
        i.setInterviewerName(req.getInterviewerName());
        i.setStatus(req.getStatus() != null && !req.getStatus().isBlank() ? req.getStatus().toUpperCase() : "SCHEDULED");
        i.setFeedback(req.getFeedback());
    }

    private Map<String, Object> enrichInterview(Interview i, Application a) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("interview", i);
        m.put("studentName", a.getStudentName());
        m.put("studentBranch", a.getStudentBranch());
        m.put("companyName", a.getCompanyName());
        m.put("driveTitle", a.getDriveTitle());
        m.put("jobRole", a.getJobRole());
        return m;
    }

    private Map<String, Object> enrichResult(PlacementResult r, Application a) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("result", r);
        m.put("studentName", a.getStudentName());
        m.put("studentBranch", a.getStudentBranch());
        m.put("companyName", a.getCompanyName());
        m.put("driveTitle", a.getDriveTitle());
        m.put("jobRole", a.getJobRole());
        return m;
    }

    private BigDecimal calcPercent(BigDecimal score, BigDecimal maxScore) {
        if (maxScore == null || maxScore.compareTo(BigDecimal.ZERO) <= 0) return BigDecimal.ZERO;
        return score.multiply(BigDecimal.valueOf(100)).divide(maxScore, 2, RoundingMode.HALF_UP);
    }

    private double average(List<BigDecimal> values) {
        if (values == null || values.isEmpty()) return 0.0;
        double avg = values.stream().mapToDouble(BigDecimal::doubleValue).average().orElse(0.0);
        return BigDecimal.valueOf(avg).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    private HttpHeaders internalHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("X-Service-Key", internalServiceKey);
        return headers;
    }

    private Map<String, Object> fetchStudent(Long studentId) {
        ResponseEntity<Map<String, Object>> res = restTemplate.exchange(
                studentServiceUrl + "/api/students/" + studentId,
                HttpMethod.GET, new HttpEntity<>(internalHeaders()),
                new ParameterizedTypeReference<>() {});
        return res.getBody() != null ? res.getBody() : Collections.emptyMap();
    }

    private Map<String, Object> fetchDrive(Long driveId) {
        ResponseEntity<Map<String, Object>> res = restTemplate.exchange(
                placementServiceUrl + "/api/drives/" + driveId,
                HttpMethod.GET, new HttpEntity<>(internalHeaders()),
                new ParameterizedTypeReference<>() {});
        return res.getBody() != null ? res.getBody() : Collections.emptyMap();
    }

    private Map<String, Object> checkEligibility(Long studentId, Long driveId) {
        ResponseEntity<Map<String, Object>> res = restTemplate.exchange(
                eligibilityServiceUrl + "/api/eligibility/check?studentId=" + studentId + "&driveId=" + driveId,
                HttpMethod.GET, new HttpEntity<>(internalHeaders()),
                new ParameterizedTypeReference<>() {});
        return res.getBody() != null ? res.getBody() : Collections.emptyMap();
    }

    private Long getRecruiterCompanyId(Long userId) {
        try {
            ResponseEntity<Map<String, Object>> res = restTemplate.exchange(
                    companyServiceUrl + "/api/recruiters/user/" + userId,
                    HttpMethod.GET, new HttpEntity<>(internalHeaders()),
                    new ParameterizedTypeReference<>() {});
            return res.getBody() != null ? toLong(res.getBody().get("companyId")) : null;
        } catch (Exception ex) {
            return null;
        }
    }

    private void tryUpdateStudentPlacement(Long studentId, boolean placed, String companyName, BigDecimal pkg) {
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("placed", placed);
            body.put("placedCompany", companyName);
            body.put("placedPackageLpa", pkg);
            restTemplate.exchange(
                    studentServiceUrl + "/api/students/" + studentId + "/placement-status",
                    HttpMethod.PATCH, new HttpEntity<>(body, internalHeaders()),
                    Map.class);
        } catch (Exception ex) {
            log.warn("Failed to update student placement status for student {}: {}", studentId, ex.getMessage());
        }
    }

    private void notifyUser(Long userId, String title, String message, String type, Long refId) {
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("userId", userId);
            body.put("title", title);
            body.put("message", message);
            body.put("type", type);
            body.put("referenceId", refId);
            restTemplate.exchange(
                    notificationServiceUrl + "/api/notifications",
                    HttpMethod.POST, new HttpEntity<>(body, internalHeaders()),
                    Map.class);
        } catch (Exception ex) {
            log.debug("Notification skipped for user {}: {}", userId, ex.getMessage());
        }
    }

    private Map<String, Object> safeGetMap(String url) {
        try {
            ResponseEntity<Map<String, Object>> res = restTemplate.exchange(
                    url, HttpMethod.GET, new HttpEntity<>(internalHeaders()),
                    new ParameterizedTypeReference<>() {});
            return res.getBody() != null ? res.getBody() : Collections.emptyMap();
        } catch (Exception ex) {
            return Collections.emptyMap();
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> asMap(Object o) {
        return o instanceof Map<?, ?> m ? (Map<String, Object>) m : Collections.emptyMap();
    }

    private List<String> extractStringList(Object o) {
        if (o instanceof List<?> l) {
            return l.stream().map(String::valueOf).toList();
        }
        return Collections.emptyList();
    }

    private String str(Object o) { return o == null ? "" : String.valueOf(o); }
    private Long toLong(Object o) { return o instanceof Number n ? n.longValue() : 0L; }
    private BigDecimal toDecimal(Object o) {
        if (o == null) return BigDecimal.ZERO;
        try { return new BigDecimal(String.valueOf(o)); } catch (Exception e) { return BigDecimal.ZERO; }
    }
}
