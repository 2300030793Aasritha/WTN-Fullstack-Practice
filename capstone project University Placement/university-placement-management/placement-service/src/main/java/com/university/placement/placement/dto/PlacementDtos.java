package com.university.placement.placement.dto;

import com.university.placement.placement.entity.EligibilityCriteria;
import com.university.placement.placement.entity.PlacementDrive;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

public class PlacementDtos {

    public static class CriteriaRequest {
        @DecimalMin("0.0") @DecimalMax("10.0")
        private BigDecimal minCgpa = BigDecimal.ZERO;
        private String allowedBranches = "ALL";
        @Min(0)
        private Integer maxActiveBacklogs = 0;
        @Min(0)
        private Integer maxTotalBacklogs = 10;
        private String allowedGraduationYears = "2026,2027";
        @DecimalMin("0.0") @DecimalMax("100.0")
        private BigDecimal minTenthPercentage = BigDecimal.ZERO;
        @DecimalMin("0.0") @DecimalMax("100.0")
        private BigDecimal minTwelfthPercentage = BigDecimal.ZERO;
        private String additionalNotes;

        public BigDecimal getMinCgpa() { return minCgpa; }
        public void setMinCgpa(BigDecimal minCgpa) { this.minCgpa = minCgpa; }
        public String getAllowedBranches() { return allowedBranches; }
        public void setAllowedBranches(String allowedBranches) { this.allowedBranches = allowedBranches; }
        public Integer getMaxActiveBacklogs() { return maxActiveBacklogs; }
        public void setMaxActiveBacklogs(Integer maxActiveBacklogs) { this.maxActiveBacklogs = maxActiveBacklogs; }
        public Integer getMaxTotalBacklogs() { return maxTotalBacklogs; }
        public void setMaxTotalBacklogs(Integer maxTotalBacklogs) { this.maxTotalBacklogs = maxTotalBacklogs; }
        public String getAllowedGraduationYears() { return allowedGraduationYears; }
        public void setAllowedGraduationYears(String allowedGraduationYears) { this.allowedGraduationYears = allowedGraduationYears; }
        public BigDecimal getMinTenthPercentage() { return minTenthPercentage; }
        public void setMinTenthPercentage(BigDecimal minTenthPercentage) { this.minTenthPercentage = minTenthPercentage; }
        public BigDecimal getMinTwelfthPercentage() { return minTwelfthPercentage; }
        public void setMinTwelfthPercentage(BigDecimal minTwelfthPercentage) { this.minTwelfthPercentage = minTwelfthPercentage; }
        public String getAdditionalNotes() { return additionalNotes; }
        public void setAdditionalNotes(String additionalNotes) { this.additionalNotes = additionalNotes; }
    }

    public static class DriveRequest {
        @NotNull(message = "Company ID is required")
        private Long companyId;
        private String companyName;

        @NotBlank(message = "Drive title is required")
        private String title;

        @NotBlank(message = "Job role is required")
        private String jobRole;

        private String description;

        @NotNull(message = "Package (LPA) is required")
        @DecimalMin(value = "0.1", message = "Package must be positive")
        private BigDecimal packageLpa;

        private BigDecimal stipendMonthly;

        @NotBlank(message = "Job location is required")
        private String location;

        private String employmentType = "FULL_TIME";

        @NotNull(message = "Drive date is required")
        private LocalDate driveDate;

        @NotNull(message = "Application deadline is required")
        private LocalDate applicationDeadline;

        private String requiredSkills;
        private String selectionProcess;
        @Min(1)
        private Integer openings = 1;
        private String status = "DRAFT";
        private CriteriaRequest criteria;

        public Long getCompanyId() { return companyId; }
        public void setCompanyId(Long companyId) { this.companyId = companyId; }
        public String getCompanyName() { return companyName; }
        public void setCompanyName(String companyName) { this.companyName = companyName; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getJobRole() { return jobRole; }
        public void setJobRole(String jobRole) { this.jobRole = jobRole; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public BigDecimal getPackageLpa() { return packageLpa; }
        public void setPackageLpa(BigDecimal packageLpa) { this.packageLpa = packageLpa; }
        public BigDecimal getStipendMonthly() { return stipendMonthly; }
        public void setStipendMonthly(BigDecimal stipendMonthly) { this.stipendMonthly = stipendMonthly; }
        public String getLocation() { return location; }
        public void setLocation(String location) { this.location = location; }
        public String getEmploymentType() { return employmentType; }
        public void setEmploymentType(String employmentType) { this.employmentType = employmentType; }
        public LocalDate getDriveDate() { return driveDate; }
        public void setDriveDate(LocalDate driveDate) { this.driveDate = driveDate; }
        public LocalDate getApplicationDeadline() { return applicationDeadline; }
        public void setApplicationDeadline(LocalDate applicationDeadline) { this.applicationDeadline = applicationDeadline; }
        public String getRequiredSkills() { return requiredSkills; }
        public void setRequiredSkills(String requiredSkills) { this.requiredSkills = requiredSkills; }
        public String getSelectionProcess() { return selectionProcess; }
        public void setSelectionProcess(String selectionProcess) { this.selectionProcess = selectionProcess; }
        public Integer getOpenings() { return openings; }
        public void setOpenings(Integer openings) { this.openings = openings; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public CriteriaRequest getCriteria() { return criteria; }
        public void setCriteria(CriteriaRequest criteria) { this.criteria = criteria; }
    }

    public static class DriveResponse {
        private PlacementDrive drive;
        private EligibilityCriteria criteria;

        public DriveResponse(PlacementDrive drive, EligibilityCriteria criteria) {
            this.drive = drive;
            this.criteria = criteria;
        }

        public PlacementDrive getDrive() { return drive; }
        public EligibilityCriteria getCriteria() { return criteria; }
    }
}
