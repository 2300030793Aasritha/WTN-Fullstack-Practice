-- ============================================================================
-- University Placement Management System - Demo Seed Data
-- Default password for ALL seeded accounts: Password@123
-- ============================================================================

USE university_placement_db;

-- BCrypt hash for 'Password@123'
SET @pwd_hash = '$2a$10$xaK46i1cHrbHcGHXyhwHv.IasdNu1p3U5kk9exs3FT66KFij0QGpW';

-- 1. Seed Users
INSERT INTO users (id, full_name, email, password_hash, role, phone, active) VALUES
(1, 'Dr. Meera Nair', 'officer@university.edu', @pwd_hash, 'OFFICER', '9876500001', TRUE),
(2, 'Rahul Verma', 'recruiter.tcs@company.com', @pwd_hash, 'RECRUITER', '9876500002', TRUE),
(3, 'Sneha Kapoor', 'recruiter.infosys@company.com', @pwd_hash, 'RECRUITER', '9876500003', TRUE),
(4, 'Vikram Joshi', 'recruiter.amazon@company.com', @pwd_hash, 'RECRUITER', '9876500004', TRUE),
(5, 'Aarav Sharma', 'aarav.sharma@university.edu', @pwd_hash, 'STUDENT', '9876511001', TRUE),
(6, 'Priya Reddy', 'priya.reddy@university.edu', @pwd_hash, 'STUDENT', '9876511002', TRUE),
(7, 'Rohan Kulkarni', 'rohan.k@university.edu', @pwd_hash, 'STUDENT', '9876511003', TRUE),
(8, 'Ananya Iyer', 'ananya.iyer@university.edu', @pwd_hash, 'STUDENT', '9876511004', TRUE),
(9, 'Karan Malhotra', 'karan.m@university.edu', @pwd_hash, 'STUDENT', '9876511005', TRUE),
(10, 'Divya Menon', 'divya.menon@university.edu', @pwd_hash, 'STUDENT', '9876511006', TRUE)
ON DUPLICATE KEY UPDATE email = VALUES(email);

-- 2. Seed Students
INSERT INTO students (id, user_id, roll_number, full_name, email, phone, date_of_birth, gender, address, department, branch, cgpa, active_backlogs, total_backlogs, graduation_year, tenth_percentage, twelfth_percentage, skills, resume_url, placed, placed_company, placed_package_lpa) VALUES
(1, 5, 'CS2023001', 'Aarav Sharma', 'aarav.sharma@university.edu', '9876511001', '2004-04-12', 'MALE', 'Hyderabad, Telangana', 'Engineering', 'CSE', 8.92, 0, 0, 2027, 94.50, 92.80, 'Java, Spring Boot, MySQL, React, Docker, DSA', 'https://example.com/resumes/aarav-sharma.pdf', TRUE, 'Amazon India', 28.00),
(2, 6, 'IT2023014', 'Priya Reddy', 'priya.reddy@university.edu', '9876511002', '2004-08-23', 'FEMALE', 'Bengaluru, Karnataka', 'Engineering', 'IT', 8.45, 0, 0, 2027, 91.20, 89.40, 'Java, Python, SQL, Microservices, Cloud', 'https://example.com/resumes/priya-reddy.pdf', TRUE, 'Infosys Digital', 9.50),
(3, 7, 'EC2023022', 'Rohan Kulkarni', 'rohan.k@university.edu', '9876511003', '2004-01-19', 'MALE', 'Pune, Maharashtra', 'Engineering', 'ECE', 7.35, 0, 1, 2027, 86.00, 82.50, 'C++, Embedded Systems, Python, SQL, IoT', 'https://example.com/resumes/rohan-kulkarni.pdf', FALSE, NULL, NULL),
(4, 8, 'CS2023045', 'Ananya Iyer', 'ananya.iyer@university.edu', '9876511004', '2004-11-05', 'FEMALE', 'Chennai, Tamil Nadu', 'Engineering', 'CSE', 9.18, 0, 0, 2027, 96.00, 95.20, 'Java, Kotlin, Spring Security, AWS, System Design', 'https://example.com/resumes/ananya-iyer.pdf', FALSE, NULL, NULL),
(5, 9, 'ME2023019', 'Karan Malhotra', 'karan.m@university.edu', '9876511005', '2003-09-14', 'MALE', 'New Delhi', 'Engineering', 'MECH', 6.40, 2, 3, 2027, 78.50, 74.00, 'AutoCAD, SolidWorks, Python Basics, Excel', 'https://example.com/resumes/karan-malhotra.pdf', FALSE, NULL, NULL),
(6, 10, 'IT2023033', 'Divya Menon', 'divya.menon@university.edu', '9876511006', '2004-06-30', 'FEMALE', 'Kochi, Kerala', 'Engineering', 'IT', 7.85, 0, 0, 2026, 89.00, 88.00, 'JavaScript, Bootstrap, Java, MySQL, REST APIs', 'https://example.com/resumes/divya-menon.pdf', TRUE, 'TCS Digital', 7.50)
ON DUPLICATE KEY UPDATE roll_number = VALUES(roll_number);

-- 3. Seed Academic Details
INSERT INTO academic_details (id, student_id, semester, academic_year, sgpa, credits_earned, backlogs_in_semester, institution, remarks) VALUES
(1, 1, 1, '2023-24', 8.75, 22, 0, 'University Institute of Technology', 'Distinction'),
(2, 1, 2, '2023-24', 8.90, 22, 0, 'University Institute of Technology', 'Distinction'),
(3, 1, 3, '2024-25', 9.05, 24, 0, 'University Institute of Technology', 'Top 5%'),
(4, 1, 4, '2024-25', 8.98, 24, 0, 'University Institute of Technology', 'Dean List'),
(5, 2, 1, '2023-24', 8.20, 22, 0, 'University Institute of Technology', 'First Class'),
(6, 2, 2, '2023-24', 8.55, 22, 0, 'University Institute of Technology', 'Distinction'),
(7, 2, 3, '2024-25', 8.60, 24, 0, 'University Institute of Technology', 'Distinction'),
(8, 3, 1, '2023-24', 7.10, 22, 1, 'University Institute of Technology', 'Cleared in supplementary'),
(9, 3, 2, '2023-24', 7.60, 22, 0, 'University Institute of Technology', 'Improved'),
(10, 4, 1, '2023-24', 9.10, 22, 0, 'University Institute of Technology', 'Rank 1'),
(11, 4, 2, '2023-24', 9.25, 22, 0, 'University Institute of Technology', 'Rank 1'),
(12, 5, 1, '2023-24', 6.50, 20, 1, 'University Institute of Technology', 'Pending math backlog'),
(13, 6, 1, '2022-23', 7.80, 22, 0, 'University Institute of Technology', 'First Class'),
(14, 6, 2, '2022-23', 7.90, 22, 0, 'University Institute of Technology', 'First Class')
ON DUPLICATE KEY UPDATE sgpa = VALUES(sgpa);

-- 4. Seed Companies
INSERT INTO companies (id, name, industry, website, contact_email, contact_phone, headquarters, description, company_size, logo_url, status) VALUES
(1, 'TCS Digital', 'IT Services & Consulting', 'https://www.tcs.com', 'campus.tcs@company.com', '022-67789999', 'Mumbai, India', 'Global leader in IT services, consulting, and business solutions hiring fresh engineering graduates for digital engineering roles.', '50000+', 'https://ui-avatars.com/api/?name=TCS&background=1d4ed8&color=fff&bold=true', 'ACTIVE'),
(2, 'Infosys Digital', 'IT Services & Cloud', 'https://www.infosys.com', 'campus.infosys@company.com', '080-28520261', 'Bengaluru, India', 'Next-generation digital services and consulting enterprise recruiting specialists in Java, cloud, and AI.', '50000+', 'https://ui-avatars.com/api/?name=INFY&background=0f766e&color=fff&bold=true', 'ACTIVE'),
(3, 'Amazon India', 'Cloud & E-Commerce', 'https://www.amazon.jobs', 'university.amazon@company.com', '040-66778899', 'Hyderabad, India', 'Global technology leader hiring Software Development Engineers for distributed systems, AWS, and retail platforms.', '50000+', 'https://ui-avatars.com/api/?name=AMZN&background=d97706&color=fff&bold=true', 'ACTIVE')
ON DUPLICATE KEY UPDATE name = VALUES(name);

-- 5. Seed Recruiters
INSERT INTO recruiters (id, user_id, company_id, full_name, email, phone, designation, department, verified) VALUES
(1, 2, 1, 'Rahul Verma', 'recruiter.tcs@company.com', '9876500002', 'Senior Campus Recruiter', 'Talent Acquisition', TRUE),
(2, 3, 2, 'Sneha Kapoor', 'recruiter.infosys@company.com', '9876500003', 'HR Lead - University Hiring', 'Human Resources', TRUE),
(3, 4, 3, 'Vikram Joshi', 'recruiter.amazon@company.com', '9876500004', 'University Recruiting Manager', 'Student Programs', TRUE)
ON DUPLICATE KEY UPDATE email = VALUES(email);

-- 6. Seed Placement Drives
INSERT INTO placement_drives (id, company_id, company_name, title, job_role, description, package_lpa, stipend_monthly, location, employment_type, drive_date, application_deadline, required_skills, selection_process, openings, status, created_by_user_id) VALUES
(1, 1, 'TCS Digital', 'TCS Digital Campus Drive 2027', 'Systems Engineer - Digital', 'Full-stack Java and cloud engineering role across BFSI and enterprise platforms.', 7.50, 25000.00, 'Hyderabad / Pune / Chennai', 'FULL_TIME', '2027-01-20', '2027-01-15', 'Java, Spring Boot, SQL, REST APIs, Problem Solving', 'Aptitude Test -> Technical Round -> HR Interview', 25, 'PUBLISHED', 1),
(2, 2, 'Infosys Digital', 'Infosys Specialist Programmer Drive', 'Specialist Programmer', 'Build scalable microservices, enterprise APIs, and cloud-native web applications.', 9.50, 30000.00, 'Bengaluru / Mysore', 'FULL_TIME', '2027-01-28', '2027-01-22', 'Java, Microservices, Data Structures, MySQL, Git', 'Online Assessment -> Technical Interview -> Managerial Round', 15, 'PUBLISHED', 3),
(3, 3, 'Amazon India', 'Amazon SDE-1 University Drive', 'Software Development Engineer I', 'Design and deliver highly reliable, low-latency distributed systems powering global customers.', 28.00, 80000.00, 'Hyderabad / Bengaluru', 'FULL_TIME', '2027-02-10', '2027-02-01', 'DSA, Java, System Design, AWS, Distributed Systems', 'Coding Test -> 2 Technical Interviews -> Bar Raiser', 8, 'PUBLISHED', 4),
(4, 1, 'TCS Digital', 'TCS Summer Internship 2027', 'Software Engineering Intern', 'Six-month summer internship with pre-placement offer opportunity.', 6.00, 20000.00, 'Mumbai / Hyderabad', 'INTERNSHIP', '2027-03-05', '2027-02-25', 'Java, HTML, CSS, JavaScript, SQL', 'Aptitude -> Technical Interview', 10, 'DRAFT', 2)
ON DUPLICATE KEY UPDATE title = VALUES(title);

-- 7. Seed Eligibility Criteria
INSERT INTO eligibility_criteria (id, drive_id, min_cgpa, allowed_branches, max_active_backlogs, max_total_backlogs, allowed_graduation_years, min_tenth_percentage, min_twelfth_percentage, additional_notes) VALUES
(1, 1, 6.50, 'CSE,IT,ECE', 0, 2, '2026,2027', 65.00, 65.00, 'No active backlogs permitted at the time of application.'),
(2, 2, 7.50, 'CSE,IT', 0, 1, '2026,2027', 75.00, 75.00, 'Strong foundation in Java and SQL preferred.'),
(3, 3, 8.00, 'CSE,IT,ECE', 0, 0, '2027', 80.00, 80.00, 'Zero backlog history required for SDE-1.'),
(4, 4, 6.00, 'ALL', 1, 2, '2027,2028', 60.00, 60.00, 'Open to all branches with good programming fundamentals.')
ON DUPLICATE KEY UPDATE min_cgpa = VALUES(min_cgpa);

-- 8. Seed Applications
INSERT INTO applications (id, student_id, student_user_id, student_name, student_branch, student_cgpa, drive_id, drive_title, company_id, company_name, job_role, package_lpa, status, cover_note, resume_url_snapshot) VALUES
(1, 1, 5, 'Aarav Sharma', 'CSE', 8.92, 3, 'Amazon SDE-1 University Drive', 3, 'Amazon India', 'Software Development Engineer I', 28.00, 'SELECTED', 'Strong experience building Java Spring Boot microservices.', 'https://example.com/resumes/aarav-sharma.pdf'),
(2, 2, 6, 'Priya Reddy', 'IT', 8.45, 2, 'Infosys Specialist Programmer Drive', 2, 'Infosys Digital', 'Specialist Programmer', 9.50, 'SELECTED', 'Passionate about cloud-native Java applications.', 'https://example.com/resumes/priya-reddy.pdf'),
(3, 3, 7, 'Rohan Kulkarni', 'ECE', 7.35, 1, 'TCS Digital Campus Drive 2027', 1, 'TCS Digital', 'Systems Engineer - Digital', 7.50, 'INTERVIEW_SCHEDULED', 'Eager to contribute to full-stack digital engineering teams.', 'https://example.com/resumes/rohan-kulkarni.pdf'),
(4, 4, 8, 'Ananya Iyer', 'CSE', 9.18, 3, 'Amazon SDE-1 University Drive', 3, 'Amazon India', 'Software Development Engineer I', 28.00, 'SHORTLISTED', 'Competitive programmer with strong system design skills.', 'https://example.com/resumes/ananya-iyer.pdf'),
(5, 4, 8, 'Ananya Iyer', 'CSE', 9.18, 2, 'Infosys Specialist Programmer Drive', 2, 'Infosys Digital', 'Specialist Programmer', 9.50, 'APTITUDE_PASSED', 'Interested in enterprise microservices engineering.', 'https://example.com/resumes/ananya-iyer.pdf'),
(6, 6, 10, 'Divya Menon', 'IT', 7.85, 1, 'TCS Digital Campus Drive 2027', 1, 'TCS Digital', 'Systems Engineer - Digital', 7.50, 'SELECTED', 'Solid web and backend engineering project portfolio.', 'https://example.com/resumes/divya-menon.pdf'),
(7, 3, 7, 'Rohan Kulkarni', 'ECE', 7.35, 3, 'Amazon SDE-1 University Drive', 3, 'Amazon India', 'Software Development Engineer I', 28.00, 'REJECTED', 'Interested in software engineering roles.', 'https://example.com/resumes/rohan-kulkarni.pdf')
ON DUPLICATE KEY UPDATE status = VALUES(status);

-- 9. Seed Aptitude Results
INSERT INTO aptitude_results (id, application_id, score, max_score, percentage, status, test_date, remarks, evaluated_by_user_id) VALUES
(1, 1, 92.00, 100.00, 92.00, 'PASSED', '2026-12-10', 'Outstanding logical and quantitative reasoning', 4),
(2, 2, 86.00, 100.00, 86.00, 'PASSED', '2026-12-12', 'Strong analytical score', 3),
(3, 3, 74.00, 100.00, 74.00, 'PASSED', '2026-12-14', 'Cleared cutoff comfortably', 2),
(4, 4, 95.00, 100.00, 95.00, 'PASSED', '2026-12-10', 'Top scorer in batch', 4),
(5, 5, 90.00, 100.00, 90.00, 'PASSED', '2026-12-12', 'Cleared aptitude round', 3),
(6, 6, 81.00, 100.00, 81.00, 'PASSED', '2026-12-14', 'Good performance', 2)
ON DUPLICATE KEY UPDATE score = VALUES(score);

-- 10. Seed Technical Results
INSERT INTO technical_results (id, application_id, round_name, score, max_score, percentage, status, test_date, remarks, evaluated_by_user_id) VALUES
(1, 1, 'Coding & DSA Round', 94.00, 100.00, 94.00, 'PASSED', '2026-12-15', 'Solved both optimal DP and graph problems', 4),
(2, 2, 'Java & SQL Round', 88.00, 100.00, 88.00, 'PASSED', '2026-12-16', 'Clean Spring Boot and SQL design', 3),
(3, 3, 'Core Programming Round', 72.00, 100.00, 72.00, 'PASSED', '2026-12-18', 'Good fundamentals in OOP and SQL', 2),
(4, 4, 'Coding & DSA Round', 96.00, 100.00, 96.00, 'PASSED', '2026-12-15', 'Exceptional problem solving', 4),
(5, 6, 'Web & Java Round', 83.00, 100.00, 83.00, 'PASSED', '2026-12-18', 'Strong REST API knowledge', 2)
ON DUPLICATE KEY UPDATE score = VALUES(score);

-- 11. Seed Interviews
INSERT INTO interviews (id, application_id, round_name, interview_type, scheduled_at, mode, location_or_link, interviewer_name, status, feedback) VALUES
(1, 1, 'Final Bar Raiser', 'TECHNICAL', '2026-12-20 11:00:00', 'ONLINE', 'https://meet.example.com/amazon-aarav', 'Vikram Joshi', 'COMPLETED', 'Strong hire recommendation.'),
(2, 2, 'Managerial & Tech Round', 'HR', '2026-12-21 15:00:00', 'ONLINE', 'https://meet.example.com/infosys-priya', 'Sneha Kapoor', 'COMPLETED', 'Great communication and technical clarity.'),
(3, 3, 'Technical & HR Panel', 'TECHNICAL', '2027-01-05 10:30:00', 'OFFLINE', 'Placement Block, Room 304', 'Rahul Verma', 'SCHEDULED', 'Bring printed resume and academic transcripts.'),
(4, 4, 'Technical Round 2', 'TECHNICAL', '2027-01-08 14:00:00', 'ONLINE', 'https://meet.example.com/amazon-ananya', 'SDE Panel B', 'SCHEDULED', 'Focus on system design and concurrency.')
ON DUPLICATE KEY UPDATE status = VALUES(status);

-- 12. Seed Placement Results
INSERT INTO placement_results (id, application_id, decision, offered_package_lpa, joining_date, offer_letter_url, remarks, published_by_user_id) VALUES
(1, 1, 'SELECTED', 28.00, '2027-07-05', 'https://example.com/offers/amazon-aarav.pdf', 'Congratulations! Welcome to Amazon India.', 4),
(2, 2, 'SELECTED', 9.50, '2027-07-12', 'https://example.com/offers/infosys-priya.pdf', 'Offer extended for Specialist Programmer role.', 3),
(3, 6, 'SELECTED', 7.50, '2027-06-28', 'https://example.com/offers/tcs-divya.pdf', 'Selected for TCS Digital Systems Engineer role.', 2),
(4, 7, 'REJECTED', NULL, NULL, NULL, 'Did not meet coding round benchmark for this drive.', 4)
ON DUPLICATE KEY UPDATE decision = VALUES(decision);

-- 13. Seed Application Status History
INSERT INTO application_status_history (id, application_id, previous_status, new_status, remarks, changed_by_user_id, changed_by_role) VALUES
(1, 1, NULL, 'APPLIED', 'Application submitted by student', 5, 'STUDENT'),
(2, 1, 'APPLIED', 'APTITUDE_PASSED', 'Aptitude score: 92/100', 4, 'RECRUITER'),
(3, 1, 'APTITUDE_PASSED', 'TECHNICAL_PASSED', 'Technical score: 94/100', 4, 'RECRUITER'),
(4, 1, 'TECHNICAL_PASSED', 'INTERVIEW_SCHEDULED', 'Final Bar Raiser scheduled', 4, 'RECRUITER'),
(5, 1, 'INTERVIEW_SCHEDULED', 'SELECTED', 'Selected with 28.0 LPA package', 4, 'RECRUITER'),
(6, 2, NULL, 'APPLIED', 'Application submitted by student', 6, 'STUDENT'),
(7, 2, 'APPLIED', 'SELECTED', 'Selected for Specialist Programmer at 9.5 LPA', 3, 'RECRUITER'),
(8, 3, NULL, 'APPLIED', 'Application submitted by student', 7, 'STUDENT'),
(9, 3, 'APPLIED', 'INTERVIEW_SCHEDULED', 'Interview scheduled at Placement Block, Room 304', 2, 'RECRUITER'),
(10, 4, NULL, 'APPLIED', 'Application submitted by student', 8, 'STUDENT'),
(11, 4, 'APPLIED', 'SHORTLISTED', 'Shortlisted for final interview loop', 4, 'RECRUITER')
ON DUPLICATE KEY UPDATE new_status = VALUES(new_status);

-- 14. Seed Notifications
INSERT INTO notifications (id, user_id, title, message, type, reference_id, is_read) VALUES
(1, 5, 'Congratulations! Selected at Amazon India', 'You have been SELECTED for Software Development Engineer I at Amazon India with a package of 28.0 LPA.', 'SELECTION', 1, FALSE),
(2, 6, 'Congratulations! Selected at Infosys Digital', 'You have been SELECTED for Specialist Programmer at Infosys Digital with a package of 9.5 LPA.', 'SELECTION', 2, FALSE),
(3, 7, 'Interview Scheduled - TCS Digital', 'Your Technical & HR Panel interview for TCS Digital Campus Drive 2027 is scheduled on 2027-01-05 at 10:30 AM (Placement Block, Room 304).', 'INTERVIEW', 3, FALSE),
(4, 8, 'Shortlisted - Amazon SDE-1 Drive', 'You have been shortlisted for Technical Round 2 at Amazon India on 2027-01-08 at 2:00 PM.', 'INTERVIEW', 4, FALSE),
(5, 8, 'New Placement Drive Published', 'TCS Digital Campus Drive 2027 (7.5 LPA) is now open for applications. Check your eligibility and apply!', 'DRIVE', 1, TRUE),
(6, 7, 'Application Status Update - Amazon India', 'We regret to inform you that your application for Amazon SDE-1 University Drive was not selected for further rounds.', 'REJECTION', 7, FALSE),
(7, 10, 'Offer Released - TCS Digital', 'Congratulations! Your selection result for TCS Digital Systems Engineer (7.5 LPA) has been published.', 'SELECTION', 6, FALSE)
ON DUPLICATE KEY UPDATE title = VALUES(title);
