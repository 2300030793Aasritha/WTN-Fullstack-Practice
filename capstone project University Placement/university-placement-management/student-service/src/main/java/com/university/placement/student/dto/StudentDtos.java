package com.university.placement.student.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

public class StudentDtos {

    public static class StudentRequest {
        private Long userId;

        @NotBlank(message = "Roll number is required")
        @Size(max = 50)
        private String rollNumber;

        @NotBlank(message = "Full name is required")
        @Size(max = 120)
        private String fullName;

        @NotBlank(message = "Email is required")
        @Email(message = "Invalid email format")
        private String email;

        private String phone;
        private LocalDate dateOfBirth;
        private String gender;
        private String address;

        @NotBlank(message = "Department is required")
        private String department;

        @NotBlank(message = "Branch is required")
        private String branch;

        @NotNull(message = "CGPA is required")
        @DecimalMin(value = "0.0", message = "CGPA cannot be negative")
        @DecimalMax(value = "10.0", message = "CGPA cannot exceed 10.0")
        private BigDecimal cgpa;

        @Min(0)
        private Integer activeBacklogs = 0;

        @Min(0)
        private Integer totalBacklogs = 0;

        @NotNull(message = "Graduation year is required")
        @Min(2020)
        @Max(2035)
        private Integer graduationYear;

        @DecimalMin("0.0") @DecimalMax("100.0")
        private BigDecimal tenthPercentage;

        @DecimalMin("0.0") @DecimalMax("100.0")
        private BigDecimal twelfthPercentage;

        private String skills;
        private String resumeUrl;

        public Long getUserId() { return userId; }
        public void setUserId(Long userId) { this.userId = userId; }
        public String getRollNumber() { return rollNumber; }
        public void setRollNumber(String rollNumber) { this.rollNumber = rollNumber; }
        public String getFullName() { return fullName; }
        public void setFullName(String fullName) { this.fullName = fullName; }
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getPhone() { return phone; }
        public void setPhone(String phone) { this.phone = phone; }
        public LocalDate getDateOfBirth() { return dateOfBirth; }
        public void setDateOfBirth(LocalDate dateOfBirth) { this.dateOfBirth = dateOfBirth; }
        public String getGender() { return gender; }
        public void setGender(String gender) { this.gender = gender; }
        public String getAddress() { return address; }
        public void setAddress(String address) { this.address = address; }
        public String getDepartment() { return department; }
        public void setDepartment(String department) { this.department = department; }
        public String getBranch() { return branch; }
        public void setBranch(String branch) { this.branch = branch; }
        public BigDecimal getCgpa() { return cgpa; }
        public void setCgpa(BigDecimal cgpa) { this.cgpa = cgpa; }
        public Integer getActiveBacklogs() { return activeBacklogs; }
        public void setActiveBacklogs(Integer activeBacklogs) { this.activeBacklogs = activeBacklogs; }
        public Integer getTotalBacklogs() { return totalBacklogs; }
        public void setTotalBacklogs(Integer totalBacklogs) { this.totalBacklogs = totalBacklogs; }
        public Integer getGraduationYear() { return graduationYear; }
        public void setGraduationYear(Integer graduationYear) { this.graduationYear = graduationYear; }
        public BigDecimal getTenthPercentage() { return tenthPercentage; }
        public void setTenthPercentage(BigDecimal tenthPercentage) { this.tenthPercentage = tenthPercentage; }
        public BigDecimal getTwelfthPercentage() { return twelfthPercentage; }
        public void setTwelfthPercentage(BigDecimal twelfthPercentage) { this.twelfthPercentage = twelfthPercentage; }
        public String getSkills() { return skills; }
        public void setSkills(String skills) { this.skills = skills; }
        public String getResumeUrl() { return resumeUrl; }
        public void setResumeUrl(String resumeUrl) { this.resumeUrl = resumeUrl; }
    }

    public static class AcademicRequest {
        @NotNull @Min(1) @Max(12)
        private Integer semester;

        @NotBlank
        private String academicYear;

        @NotNull @DecimalMin("0.0") @DecimalMax("10.0")
        private BigDecimal sgpa;

        @Min(0)
        private Integer creditsEarned = 0;

        @Min(0)
        private Integer backlogsInSemester = 0;

        private String institution;
        private String remarks;

        public Integer getSemester() { return semester; }
        public void setSemester(Integer semester) { this.semester = semester; }
        public String getAcademicYear() { return academicYear; }
        public void setAcademicYear(String academicYear) { this.academicYear = academicYear; }
        public BigDecimal getSgpa() { return sgpa; }
        public void setSgpa(BigDecimal sgpa) { this.sgpa = sgpa; }
        public Integer getCreditsEarned() { return creditsEarned; }
        public void setCreditsEarned(Integer creditsEarned) { this.creditsEarned = creditsEarned; }
        public Integer getBacklogsInSemester() { return backlogsInSemester; }
        public void setBacklogsInSemester(Integer backlogsInSemester) { this.backlogsInSemester = backlogsInSemester; }
        public String getInstitution() { return institution; }
        public void setInstitution(String institution) { this.institution = institution; }
        public String getRemarks() { return remarks; }
        public void setRemarks(String remarks) { this.remarks = remarks; }
    }

    public static class ResumeUrlRequest {
        @NotBlank(message = "Resume URL is required")
        @Size(max = 500)
        private String resumeUrl;
        public String getResumeUrl() { return resumeUrl; }
        public void setResumeUrl(String resumeUrl) { this.resumeUrl = resumeUrl; }
    }

    public static class PlacementStatusRequest {
        private boolean placed;
        private String placedCompany;
        private BigDecimal placedPackageLpa;
        public boolean isPlaced() { return placed; }
        public void setPlaced(boolean placed) { this.placed = placed; }
        public String getPlacedCompany() { return placedCompany; }
        public void setPlacedCompany(String placedCompany) { this.placedCompany = placedCompany; }
        public BigDecimal getPlacedPackageLpa() { return placedPackageLpa; }
        public void setPlacedPackageLpa(BigDecimal placedPackageLpa) { this.placedPackageLpa = placedPackageLpa; }
    }
}
