package com.university.placement.placement.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "eligibility_criteria")
public class EligibilityCriteria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "drive_id", nullable = false, unique = true)
    private Long driveId;

    @Column(name = "min_cgpa", nullable = false, precision = 4, scale = 2)
    private BigDecimal minCgpa = BigDecimal.ZERO;

    @Column(name = "allowed_branches", nullable = false, length = 500)
    private String allowedBranches = "ALL";

    @Column(name = "max_active_backlogs", nullable = false)
    private Integer maxActiveBacklogs = 0;

    @Column(name = "max_total_backlogs", nullable = false)
    private Integer maxTotalBacklogs = 10;

    @Column(name = "allowed_graduation_years", nullable = false, length = 200)
    private String allowedGraduationYears = "2026,2027";

    @Column(name = "min_tenth_percentage", precision = 5, scale = 2)
    private BigDecimal minTenthPercentage = BigDecimal.ZERO;

    @Column(name = "min_twelfth_percentage", precision = 5, scale = 2)
    private BigDecimal minTwelfthPercentage = BigDecimal.ZERO;

    @Column(name = "additional_notes", length = 1000)
    private String additionalNotes;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getDriveId() { return driveId; }
    public void setDriveId(Long driveId) { this.driveId = driveId; }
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
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
