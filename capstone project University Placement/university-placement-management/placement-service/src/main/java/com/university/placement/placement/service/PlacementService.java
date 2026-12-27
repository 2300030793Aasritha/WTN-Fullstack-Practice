package com.university.placement.placement.service;

import com.university.placement.placement.dto.PlacementDtos.*;
import com.university.placement.placement.entity.EligibilityCriteria;
import com.university.placement.placement.entity.PlacementDrive;
import com.university.placement.placement.exception.Exceptions.*;
import com.university.placement.placement.repository.EligibilityCriteriaRepository;
import com.university.placement.placement.repository.PlacementDriveRepository;
import com.university.placement.placement.security.CustomUserPrincipal;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.util.*;

@Service
public class PlacementService {

    private static final Logger log = LoggerFactory.getLogger(PlacementService.class);

    private final PlacementDriveRepository driveRepository;
    private final EligibilityCriteriaRepository criteriaRepository;
    private final RestTemplate restTemplate;
    private final String internalServiceKey;
    private final String companyServiceUrl;
    private final String notificationServiceUrl;

    public PlacementService(
            PlacementDriveRepository driveRepository,
            EligibilityCriteriaRepository criteriaRepository,
            RestTemplate restTemplate,
            @Value("${service.internal.key}") String internalServiceKey,
            @Value("${services.company.url}") String companyServiceUrl,
            @Value("${services.notification.url}") String notificationServiceUrl) {
        this.driveRepository = driveRepository;
        this.criteriaRepository = criteriaRepository;
        this.restTemplate = restTemplate;
        this.internalServiceKey = internalServiceKey;
        this.companyServiceUrl = companyServiceUrl;
        this.notificationServiceUrl = notificationServiceUrl;
    }

    @Transactional
    public DriveResponse createDrive(DriveRequest req, CustomUserPrincipal principal) {
        authorizeRecruiterCompany(req.getCompanyId(), principal);
        String resolvedCompanyName = resolveCompanyName(req.getCompanyId(), req.getCompanyName());

        PlacementDrive drive = new PlacementDrive();
        applyDrive(drive, req, resolvedCompanyName);
        drive.setCreatedByUserId(principal.getUserId());
        drive.setStatus(req.getStatus() != null && !req.getStatus().isBlank() ? req.getStatus().toUpperCase() : "DRAFT");
        drive = driveRepository.save(drive);

        EligibilityCriteria criteria = new EligibilityCriteria();
        criteria.setDriveId(drive.getId());
        applyCriteria(criteria, req.getCriteria() != null ? req.getCriteria() : new CriteriaRequest());
        criteria = criteriaRepository.save(criteria);

        if ("PUBLISHED".equalsIgnoreCase(drive.getStatus())) {
            tryBroadcastDriveNotification(drive, "New Placement Drive Published");
        }
        return new DriveResponse(drive, criteria);
    }

    public List<DriveResponse> listDrives(String status, Long companyId, String branch,
                                          BigDecimal minPackage, String search) {
        Map<Long, EligibilityCriteria> criteriaMap = new HashMap<>();
        criteriaRepository.findAll().forEach(c -> criteriaMap.put(c.getDriveId(), c));

        return driveRepository.findAll().stream()
                .filter(d -> status == null || status.isBlank() || d.getStatus().equalsIgnoreCase(status.trim()))
                .filter(d -> companyId == null || Objects.equals(d.getCompanyId(), companyId))
                .filter(d -> minPackage == null || d.getPackageLpa().compareTo(minPackage) >= 0)
                .filter(d -> search == null || search.isBlank()
                        || d.getTitle().toLowerCase().contains(search.toLowerCase())
                        || d.getCompanyName().toLowerCase().contains(search.toLowerCase())
                        || d.getJobRole().toLowerCase().contains(search.toLowerCase())
                        || d.getLocation().toLowerCase().contains(search.toLowerCase())
                        || (d.getRequiredSkills() != null && d.getRequiredSkills().toLowerCase().contains(search.toLowerCase())))
                .filter(d -> {
                    if (branch == null || branch.isBlank()) return true;
                    EligibilityCriteria c = criteriaMap.get(d.getId());
                    if (c == null || c.getAllowedBranches() == null || c.getAllowedBranches().equalsIgnoreCase("ALL")) return true;
                    return Arrays.stream(c.getAllowedBranches().split(","))
                            .anyMatch(b -> b.trim().equalsIgnoreCase(branch.trim()));
                })
                .sorted(Comparator.comparing(PlacementDrive::getDriveDate).reversed())
                .map(d -> new DriveResponse(d, criteriaMap.get(d.getId())))
                .toList();
    }

    public DriveResponse getDriveById(Long id) {
        PlacementDrive drive = driveRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Placement drive not found with id: " + id));
        EligibilityCriteria criteria = criteriaRepository.findByDriveId(id).orElse(null);
        return new DriveResponse(drive, criteria);
    }

    @Transactional
    public DriveResponse updateDrive(Long id, DriveRequest req, CustomUserPrincipal principal) {
        PlacementDrive drive = driveRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Placement drive not found with id: " + id));
        authorizeRecruiterCompany(drive.getCompanyId(), principal);
        authorizeRecruiterCompany(req.getCompanyId(), principal);

        String resolvedName = resolveCompanyName(req.getCompanyId(), req.getCompanyName());
        applyDrive(drive, req, resolvedName);
        if (req.getStatus() != null && !req.getStatus().isBlank()) {
            drive.setStatus(req.getStatus().toUpperCase());
        }
        drive = driveRepository.save(drive);

        EligibilityCriteria criteria = criteriaRepository.findByDriveId(id).orElseGet(() -> {
            EligibilityCriteria c = new EligibilityCriteria();
            c.setDriveId(id);
            return c;
        });
        if (req.getCriteria() != null) {
            applyCriteria(criteria, req.getCriteria());
            criteria = criteriaRepository.save(criteria);
        }
        return new DriveResponse(drive, criteria);
    }

    @Transactional
    public DriveResponse publishDrive(Long id, CustomUserPrincipal principal) {
        PlacementDrive drive = driveRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Placement drive not found with id: " + id));
        authorizeRecruiterCompany(drive.getCompanyId(), principal);
        drive.setStatus("PUBLISHED");
        drive = driveRepository.save(drive);
        tryBroadcastDriveNotification(drive, "New Placement Drive Open");
        EligibilityCriteria criteria = criteriaRepository.findByDriveId(id).orElse(null);
        return new DriveResponse(drive, criteria);
    }

    @Transactional
    public DriveResponse closeDrive(Long id, CustomUserPrincipal principal) {
        PlacementDrive drive = driveRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Placement drive not found with id: " + id));
        authorizeRecruiterCompany(drive.getCompanyId(), principal);
        drive.setStatus("CLOSED");
        drive = driveRepository.save(drive);
        EligibilityCriteria criteria = criteriaRepository.findByDriveId(id).orElse(null);
        return new DriveResponse(drive, criteria);
    }

    @Transactional
    public void deleteDrive(Long id, CustomUserPrincipal principal) {
        PlacementDrive drive = driveRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Placement drive not found with id: " + id));
        authorizeRecruiterCompany(drive.getCompanyId(), principal);
        driveRepository.delete(drive);
    }

    public EligibilityCriteria getCriteria(Long driveId) {
        return criteriaRepository.findByDriveId(driveId)
                .orElseThrow(() -> new ResourceNotFoundException("Eligibility criteria not found for drive: " + driveId));
    }

    @Transactional
    public EligibilityCriteria upsertCriteria(Long driveId, CriteriaRequest req, CustomUserPrincipal principal) {
        PlacementDrive drive = driveRepository.findById(driveId)
                .orElseThrow(() -> new ResourceNotFoundException("Placement drive not found with id: " + driveId));
        authorizeRecruiterCompany(drive.getCompanyId(), principal);
        EligibilityCriteria criteria = criteriaRepository.findByDriveId(driveId).orElseGet(() -> {
            EligibilityCriteria c = new EligibilityCriteria();
            c.setDriveId(driveId);
            return c;
        });
        applyCriteria(criteria, req);
        return criteriaRepository.save(criteria);
    }

    public Map<String, Object> getStats() {
        long total = driveRepository.count();
        long published = driveRepository.countByStatusIgnoreCase("PUBLISHED");
        long closed = driveRepository.countByStatusIgnoreCase("CLOSED");
        long draft = driveRepository.countByStatusIgnoreCase("DRAFT");
        return Map.of(
                "totalDrives", total,
                "publishedDrives", published,
                "closedDrives", closed,
                "draftDrives", draft
        );
    }

    private HttpHeaders internalHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("X-Service-Key", internalServiceKey);
        return headers;
    }

    @SuppressWarnings("unchecked")
    private void authorizeRecruiterCompany(Long companyId, CustomUserPrincipal principal) {
        if (!"RECRUITER".equals(principal.getRole())) {
            return;
        }
        try {
            ResponseEntity<Map> res = restTemplate.exchange(
                    companyServiceUrl + "/api/recruiters/user/" + principal.getUserId(),
                    HttpMethod.GET,
                    new HttpEntity<>(internalHeaders()),
                    Map.class);
            if (res.getBody() != null && res.getBody().get("companyId") != null) {
                Long authorizedCompanyId = ((Number) res.getBody().get("companyId")).longValue();
                if (!Objects.equals(authorizedCompanyId, companyId)) {
                    throw new ForbiddenException("Recruiters can only manage drives for their authorized company.");
                }
            }
        } catch (ForbiddenException ex) {
            throw ex;
        } catch (Exception ex) {
            log.warn("Could not verify recruiter company ownership: {}", ex.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    private String resolveCompanyName(Long companyId, String fallbackName) {
        try {
            ResponseEntity<Map> res = restTemplate.exchange(
                    companyServiceUrl + "/api/companies/" + companyId,
                    HttpMethod.GET,
                    new HttpEntity<>(internalHeaders()),
                    Map.class);
            if (res.getBody() != null && res.getBody().get("name") != null) {
                return String.valueOf(res.getBody().get("name"));
            }
        } catch (Exception ex) {
            log.debug("Company lookup fallback used for id {}: {}", companyId, ex.getMessage());
        }
        if (fallbackName != null && !fallbackName.isBlank()) {
            return fallbackName.trim();
        }
        throw new BadRequestException("Company with ID " + companyId + " could not be verified.");
    }

    private void tryBroadcastDriveNotification(PlacementDrive drive, String prefix) {
        try {
            Map<String, Object> payload = new HashMap<>();
            payload.put("targetRole", "STUDENT");
            payload.put("title", prefix + ": " + drive.getCompanyName());
            payload.put("message", drive.getTitle() + " (" + drive.getJobRole() + ", " + drive.getPackageLpa()
                    + " LPA, " + drive.getLocation() + ") is now open. Apply before " + drive.getApplicationDeadline() + ".");
            payload.put("type", "DRIVE");
            payload.put("referenceId", drive.getId());
            restTemplate.exchange(
                    notificationServiceUrl + "/api/notifications/broadcast",
                    HttpMethod.POST,
                    new HttpEntity<>(payload, internalHeaders()),
                    Map.class);
        } catch (Exception ex) {
            log.debug("Drive broadcast notification skipped: {}", ex.getMessage());
        }
    }

    private void applyDrive(PlacementDrive d, DriveRequest req, String companyName) {
        d.setCompanyId(req.getCompanyId());
        d.setCompanyName(companyName);
        d.setTitle(req.getTitle().trim());
        d.setJobRole(req.getJobRole().trim());
        d.setDescription(req.getDescription());
        d.setPackageLpa(req.getPackageLpa());
        d.setStipendMonthly(req.getStipendMonthly());
        d.setLocation(req.getLocation().trim());
        d.setEmploymentType(req.getEmploymentType() != null && !req.getEmploymentType().isBlank()
                ? req.getEmploymentType().toUpperCase() : "FULL_TIME");
        d.setDriveDate(req.getDriveDate());
        d.setApplicationDeadline(req.getApplicationDeadline());
        d.setRequiredSkills(req.getRequiredSkills());
        d.setSelectionProcess(req.getSelectionProcess());
        d.setOpenings(req.getOpenings() != null ? req.getOpenings() : 1);
    }

    private void applyCriteria(EligibilityCriteria c, CriteriaRequest req) {
        c.setMinCgpa(req.getMinCgpa() != null ? req.getMinCgpa() : BigDecimal.ZERO);
        c.setAllowedBranches(req.getAllowedBranches() != null && !req.getAllowedBranches().isBlank()
                ? req.getAllowedBranches().trim().toUpperCase() : "ALL");
        c.setMaxActiveBacklogs(req.getMaxActiveBacklogs() != null ? req.getMaxActiveBacklogs() : 0);
        c.setMaxTotalBacklogs(req.getMaxTotalBacklogs() != null ? req.getMaxTotalBacklogs() : 10);
        c.setAllowedGraduationYears(req.getAllowedGraduationYears() != null && !req.getAllowedGraduationYears().isBlank()
                ? req.getAllowedGraduationYears().trim() : "2026,2027");
        c.setMinTenthPercentage(req.getMinTenthPercentage() != null ? req.getMinTenthPercentage() : BigDecimal.ZERO);
        c.setMinTwelfthPercentage(req.getMinTwelfthPercentage() != null ? req.getMinTwelfthPercentage() : BigDecimal.ZERO);
        c.setAdditionalNotes(req.getAdditionalNotes());
    }
}
