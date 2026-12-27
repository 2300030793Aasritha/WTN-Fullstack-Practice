-- ============================================================================
-- University Placement Management System - MySQL Database Schema
-- Database: university_placement_db
-- Compatible with MySQL 8.0+ / 9.x
-- ============================================================================

CREATE DATABASE IF NOT EXISTS university_placement_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE university_placement_db;

-- 1. users (AuthService)
CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(150) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(30) NOT NULL,
    phone VARCHAR(25),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_users_role (role),
    INDEX idx_users_email (email)
) ENGINE=InnoDB;

-- 2. students (StudentService)
CREATE TABLE IF NOT EXISTS students (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE,
    roll_number VARCHAR(50) NOT NULL UNIQUE,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(150) NOT NULL,
    phone VARCHAR(25),
    date_of_birth DATE,
    gender VARCHAR(20),
    address VARCHAR(500),
    department VARCHAR(100) NOT NULL,
    branch VARCHAR(50) NOT NULL,
    cgpa DECIMAL(4,2) NOT NULL DEFAULT 0.00,
    active_backlogs INT NOT NULL DEFAULT 0,
    total_backlogs INT NOT NULL DEFAULT 0,
    graduation_year INT NOT NULL,
    tenth_percentage DECIMAL(5,2),
    twelfth_percentage DECIMAL(5,2),
    skills VARCHAR(1000),
    resume_url VARCHAR(500),
    resume_file_name VARCHAR(255),
    placed BOOLEAN NOT NULL DEFAULT FALSE,
    placed_company VARCHAR(150),
    placed_package_lpa DECIMAL(8,2),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_students_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_students_branch (branch),
    INDEX idx_students_grad_year (graduation_year),
    INDEX idx_students_cgpa (cgpa),
    INDEX idx_students_placed (placed)
) ENGINE=InnoDB;

-- 3. academic_details (StudentService)
CREATE TABLE IF NOT EXISTS academic_details (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id BIGINT NOT NULL,
    semester INT NOT NULL,
    academic_year VARCHAR(20) NOT NULL,
    sgpa DECIMAL(4,2) NOT NULL,
    credits_earned INT DEFAULT 0,
    backlogs_in_semester INT NOT NULL DEFAULT 0,
    institution VARCHAR(200),
    remarks VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_academic_student FOREIGN KEY (student_id) REFERENCES students(id) ON DELETE CASCADE,
    UNIQUE KEY uk_student_semester (student_id, semester),
    INDEX idx_academic_student (student_id)
) ENGINE=InnoDB;

-- 4. companies (CompanyService)
CREATE TABLE IF NOT EXISTS companies (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(150) NOT NULL UNIQUE,
    industry VARCHAR(100) NOT NULL,
    website VARCHAR(255),
    contact_email VARCHAR(150) NOT NULL,
    contact_phone VARCHAR(25),
    headquarters VARCHAR(150),
    description VARCHAR(2000),
    company_size VARCHAR(60),
    logo_url VARCHAR(500),
    status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_companies_industry (industry),
    INDEX idx_companies_status (status)
) ENGINE=InnoDB;

-- 5. recruiters (CompanyService)
CREATE TABLE IF NOT EXISTS recruiters (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE,
    company_id BIGINT NOT NULL,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(150) NOT NULL,
    phone VARCHAR(25),
    designation VARCHAR(100),
    department VARCHAR(100),
    verified BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_recruiters_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_recruiters_company FOREIGN KEY (company_id) REFERENCES companies(id) ON DELETE CASCADE,
    INDEX idx_recruiters_company (company_id)
) ENGINE=InnoDB;

-- 6. placement_drives (PlacementService)
CREATE TABLE IF NOT EXISTS placement_drives (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    company_id BIGINT NOT NULL,
    company_name VARCHAR(150) NOT NULL,
    title VARCHAR(200) NOT NULL,
    job_role VARCHAR(150) NOT NULL,
    description VARCHAR(2500),
    package_lpa DECIMAL(8,2) NOT NULL,
    stipend_monthly DECIMAL(10,2),
    location VARCHAR(150) NOT NULL,
    employment_type VARCHAR(50) NOT NULL DEFAULT 'FULL_TIME',
    drive_date DATE NOT NULL,
    application_deadline DATE NOT NULL,
    required_skills VARCHAR(1000),
    selection_process VARCHAR(500),
    openings INT NOT NULL DEFAULT 1,
    status VARCHAR(30) NOT NULL DEFAULT 'DRAFT',
    created_by_user_id BIGINT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_drives_company FOREIGN KEY (company_id) REFERENCES companies(id) ON DELETE CASCADE,
    CONSTRAINT fk_drives_created_by FOREIGN KEY (created_by_user_id) REFERENCES users(id) ON DELETE SET NULL,
    INDEX idx_drives_company (company_id),
    INDEX idx_drives_status (status),
    INDEX idx_drives_date (drive_date)
) ENGINE=InnoDB;

-- 7. eligibility_criteria (PlacementService / EligibilityService)
CREATE TABLE IF NOT EXISTS eligibility_criteria (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    drive_id BIGINT NOT NULL UNIQUE,
    min_cgpa DECIMAL(4,2) NOT NULL DEFAULT 0.00,
    allowed_branches VARCHAR(500) NOT NULL DEFAULT 'ALL',
    max_active_backlogs INT NOT NULL DEFAULT 0,
    max_total_backlogs INT NOT NULL DEFAULT 10,
    allowed_graduation_years VARCHAR(200) NOT NULL,
    min_tenth_percentage DECIMAL(5,2) DEFAULT 0.00,
    min_twelfth_percentage DECIMAL(5,2) DEFAULT 0.00,
    additional_notes VARCHAR(1000),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_criteria_drive FOREIGN KEY (drive_id) REFERENCES placement_drives(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- 8. applications (ApplicationService)
CREATE TABLE IF NOT EXISTS applications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id BIGINT NOT NULL,
    student_user_id BIGINT NOT NULL,
    student_name VARCHAR(120) NOT NULL,
    student_branch VARCHAR(50) NOT NULL,
    student_cgpa DECIMAL(4,2) NOT NULL,
    drive_id BIGINT NOT NULL,
    drive_title VARCHAR(200) NOT NULL,
    company_id BIGINT NOT NULL,
    company_name VARCHAR(150) NOT NULL,
    job_role VARCHAR(150) NOT NULL,
    package_lpa DECIMAL(8,2) NOT NULL,
    status VARCHAR(40) NOT NULL DEFAULT 'APPLIED',
    cover_note VARCHAR(1000),
    resume_url_snapshot VARCHAR(500),
    applied_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_applications_student FOREIGN KEY (student_id) REFERENCES students(id) ON DELETE CASCADE,
    CONSTRAINT fk_applications_drive FOREIGN KEY (drive_id) REFERENCES placement_drives(id) ON DELETE CASCADE,
    CONSTRAINT fk_applications_company FOREIGN KEY (company_id) REFERENCES companies(id) ON DELETE CASCADE,
    UNIQUE KEY uk_student_drive (student_id, drive_id),
    INDEX idx_applications_student (student_id),
    INDEX idx_applications_drive (drive_id),
    INDEX idx_applications_company (company_id),
    INDEX idx_applications_status (status)
) ENGINE=InnoDB;

-- 9. aptitude_results (ApplicationService)
CREATE TABLE IF NOT EXISTS aptitude_results (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    application_id BIGINT NOT NULL UNIQUE,
    score DECIMAL(6,2) NOT NULL,
    max_score DECIMAL(6,2) NOT NULL DEFAULT 100.00,
    percentage DECIMAL(5,2) NOT NULL,
    status VARCHAR(30) NOT NULL,
    test_date DATE,
    remarks VARCHAR(500),
    evaluated_by_user_id BIGINT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_aptitude_application FOREIGN KEY (application_id) REFERENCES applications(id) ON DELETE CASCADE,
    INDEX idx_aptitude_status (status)
) ENGINE=InnoDB;

-- 10. technical_results (ApplicationService)
CREATE TABLE IF NOT EXISTS technical_results (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    application_id BIGINT NOT NULL,
    round_name VARCHAR(100) NOT NULL DEFAULT 'Technical Assessment',
    score DECIMAL(6,2) NOT NULL,
    max_score DECIMAL(6,2) NOT NULL DEFAULT 100.00,
    percentage DECIMAL(5,2) NOT NULL,
    status VARCHAR(30) NOT NULL,
    test_date DATE,
    remarks VARCHAR(500),
    evaluated_by_user_id BIGINT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_technical_application FOREIGN KEY (application_id) REFERENCES applications(id) ON DELETE CASCADE,
    INDEX idx_technical_application (application_id),
    INDEX idx_technical_status (status)
) ENGINE=InnoDB;

-- 11. interviews (ApplicationService)
CREATE TABLE IF NOT EXISTS interviews (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    application_id BIGINT NOT NULL,
    round_name VARCHAR(100) NOT NULL,
    interview_type VARCHAR(50) NOT NULL,
    scheduled_at DATETIME NOT NULL,
    mode VARCHAR(30) NOT NULL DEFAULT 'ONLINE',
    location_or_link VARCHAR(500),
    interviewer_name VARCHAR(120),
    status VARCHAR(30) NOT NULL DEFAULT 'SCHEDULED',
    feedback VARCHAR(1000),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_interviews_application FOREIGN KEY (application_id) REFERENCES applications(id) ON DELETE CASCADE,
    INDEX idx_interviews_application (application_id),
    INDEX idx_interviews_scheduled_at (scheduled_at),
    INDEX idx_interviews_status (status)
) ENGINE=InnoDB;

-- 12. placement_results (ApplicationService)
CREATE TABLE IF NOT EXISTS placement_results (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    application_id BIGINT NOT NULL UNIQUE,
    decision VARCHAR(30) NOT NULL,
    offered_package_lpa DECIMAL(8,2),
    joining_date DATE,
    offer_letter_url VARCHAR(500),
    remarks VARCHAR(1000),
    published_by_user_id BIGINT,
    published_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_results_application FOREIGN KEY (application_id) REFERENCES applications(id) ON DELETE CASCADE,
    INDEX idx_results_decision (decision)
) ENGINE=InnoDB;

-- 13. notifications (NotificationService)
CREATE TABLE IF NOT EXISTS notifications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    title VARCHAR(200) NOT NULL,
    message VARCHAR(1500) NOT NULL,
    type VARCHAR(50) NOT NULL DEFAULT 'GENERAL',
    reference_id BIGINT,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_notifications_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_notifications_user (user_id),
    INDEX idx_notifications_read (user_id, is_read)
) ENGINE=InnoDB;

-- 14. application_status_history (ApplicationService)
CREATE TABLE IF NOT EXISTS application_status_history (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    application_id BIGINT NOT NULL,
    previous_status VARCHAR(40),
    new_status VARCHAR(40) NOT NULL,
    remarks VARCHAR(1000),
    changed_by_user_id BIGINT,
    changed_by_role VARCHAR(30),
    changed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_history_application FOREIGN KEY (application_id) REFERENCES applications(id) ON DELETE CASCADE,
    INDEX idx_history_application (application_id)
) ENGINE=InnoDB;
