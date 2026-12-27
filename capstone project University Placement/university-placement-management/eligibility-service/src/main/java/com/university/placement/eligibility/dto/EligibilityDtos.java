package com.university.placement.eligibility.dto;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class EligibilityDtos {

    public static class CriterionCheck {
        private String criterion;
        private String required;
        private String actual;
        private boolean passed;

        public CriterionCheck() {}

        public CriterionCheck(String criterion, String required, String actual, boolean passed) {
            this.criterion = criterion;
            this.required = required;
            this.actual = actual;
            this.passed = passed;
        }

        public String getCriterion() { return criterion; }
        public void setCriterion(String criterion) { this.criterion = criterion; }
        public String getRequired() { return required; }
        public void setRequired(String required) { this.required = required; }
        public String getActual() { return actual; }
        public void setActual(String actual) { this.actual = actual; }
        public boolean isPassed() { return passed; }
        public void setPassed(boolean passed) { this.passed = passed; }
    }

    public static class EligibilityCheckResponse {
        private Long studentId;
        private String studentName;
        private String studentBranch;
        private BigDecimal studentCgpa;
        private String rollNumber;
        private Long driveId;
        private String driveTitle;
        private String companyName;
        private String jobRole;
        private BigDecimal packageLpa;
        private boolean eligible;
        private List<CriterionCheck> checks = new ArrayList<>();
        private List<String> rejectionReasons = new ArrayList<>();

        public Long getStudentId() { return studentId; }
        public void setStudentId(Long studentId) { this.studentId = studentId; }
        public String getStudentName() { return studentName; }
        public void setStudentName(String studentName) { this.studentName = studentName; }
        public String getStudentBranch() { return studentBranch; }
        public void setStudentBranch(String studentBranch) { this.studentBranch = studentBranch; }
        public BigDecimal getStudentCgpa() { return studentCgpa; }
        public void setStudentCgpa(BigDecimal studentCgpa) { this.studentCgpa = studentCgpa; }
        public String getRollNumber() { return rollNumber; }
        public void setRollNumber(String rollNumber) { this.rollNumber = rollNumber; }
        public Long getDriveId() { return driveId; }
        public void setDriveId(Long driveId) { this.driveId = driveId; }
        public String getDriveTitle() { return driveTitle; }
        public void setDriveTitle(String driveTitle) { this.driveTitle = driveTitle; }
        public String getCompanyName() { return companyName; }
        public void setCompanyName(String companyName) { this.companyName = companyName; }
        public String getJobRole() { return jobRole; }
        public void setJobRole(String jobRole) { this.jobRole = jobRole; }
        public BigDecimal getPackageLpa() { return packageLpa; }
        public void setPackageLpa(BigDecimal packageLpa) { this.packageLpa = packageLpa; }
        public boolean isEligible() { return eligible; }
        public void setEligible(boolean eligible) { this.eligible = eligible; }
        public List<CriterionCheck> getChecks() { return checks; }
        public void setChecks(List<CriterionCheck> checks) { this.checks = checks; }
        public List<String> getRejectionReasons() { return rejectionReasons; }
        public void setRejectionReasons(List<String> rejectionReasons) { this.rejectionReasons = rejectionReasons; }
    }
}
