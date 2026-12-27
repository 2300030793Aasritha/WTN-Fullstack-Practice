package com.university.placement.application.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class ApplicationDtos {

    public static class ApplyRequest {
        @NotNull(message = "studentId is required")
        private Long studentId;
        @NotNull(message = "driveId is required")
        private Long driveId;
        private String coverNote;

        public Long getStudentId() { return studentId; }
        public void setStudentId(Long studentId) { this.studentId = studentId; }
        public Long getDriveId() { return driveId; }
        public void setDriveId(Long driveId) { this.driveId = driveId; }
        public String getCoverNote() { return coverNote; }
        public void setCoverNote(String coverNote) { this.coverNote = coverNote; }
    }

    public static class StatusUpdateRequest {
        @NotBlank(message = "status is required")
        private String status;
        private String remarks;

        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public String getRemarks() { return remarks; }
        public void setRemarks(String remarks) { this.remarks = remarks; }
    }

    public static class TestResultRequest {
        private String roundName = "Technical Assessment";
        @NotNull @DecimalMin("0.0")
        private BigDecimal score;
        @NotNull @DecimalMin("1.0")
        private BigDecimal maxScore = BigDecimal.valueOf(100);
        @NotBlank
        private String status; // PASSED, FAILED, PENDING
        private LocalDate testDate;
        private String remarks;

        public String getRoundName() { return roundName; }
        public void setRoundName(String roundName) { this.roundName = roundName; }
        public BigDecimal getScore() { return score; }
        public void setScore(BigDecimal score) { this.score = score; }
        public BigDecimal getMaxScore() { return maxScore; }
        public void setMaxScore(BigDecimal maxScore) { this.maxScore = maxScore; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public LocalDate getTestDate() { return testDate; }
        public void setTestDate(LocalDate testDate) { this.testDate = testDate; }
        public String getRemarks() { return remarks; }
        public void setRemarks(String remarks) { this.remarks = remarks; }
    }

    public static class InterviewRequest {
        @NotBlank
        private String roundName;
        @NotBlank
        private String interviewType; // TECHNICAL, HR, MANAGERIAL, GROUP_DISCUSSION
        @NotNull
        private LocalDateTime scheduledAt;
        private String mode = "ONLINE";
        private String locationOrLink;
        private String interviewerName;
        private String status = "SCHEDULED";
        private String feedback;

        public String getRoundName() { return roundName; }
        public void setRoundName(String roundName) { this.roundName = roundName; }
        public String getInterviewType() { return interviewType; }
        public void setInterviewType(String interviewType) { this.interviewType = interviewType; }
        public LocalDateTime getScheduledAt() { return scheduledAt; }
        public void setScheduledAt(LocalDateTime scheduledAt) { this.scheduledAt = scheduledAt; }
        public String getMode() { return mode; }
        public void setMode(String mode) { this.mode = mode; }
        public String getLocationOrLink() { return locationOrLink; }
        public void setLocationOrLink(String locationOrLink) { this.locationOrLink = locationOrLink; }
        public String getInterviewerName() { return interviewerName; }
        public void setInterviewerName(String interviewerName) { this.interviewerName = interviewerName; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public String getFeedback() { return feedback; }
        public void setFeedback(String feedback) { this.feedback = feedback; }
    }

    public static class PlacementResultRequest {
        @NotBlank
        private String decision; // SELECTED, REJECTED, OFFER_ACCEPTED, OFFER_DECLINED
        private BigDecimal offeredPackageLpa;
        private LocalDate joiningDate;
        private String offerLetterUrl;
        private String remarks;

        public String getDecision() { return decision; }
        public void setDecision(String decision) { this.decision = decision; }
        public BigDecimal getOfferedPackageLpa() { return offeredPackageLpa; }
        public void setOfferedPackageLpa(BigDecimal offeredPackageLpa) { this.offeredPackageLpa = offeredPackageLpa; }
        public LocalDate getJoiningDate() { return joiningDate; }
        public void setJoiningDate(LocalDate joiningDate) { this.joiningDate = joiningDate; }
        public String getOfferLetterUrl() { return offerLetterUrl; }
        public void setOfferLetterUrl(String offerLetterUrl) { this.offerLetterUrl = offerLetterUrl; }
        public String getRemarks() { return remarks; }
        public void setRemarks(String remarks) { this.remarks = remarks; }
    }
}
