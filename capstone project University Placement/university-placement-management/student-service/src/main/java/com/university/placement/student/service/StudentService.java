package com.university.placement.student.service;

import com.university.placement.student.dto.StudentDtos.*;
import com.university.placement.student.entity.AcademicDetail;
import com.university.placement.student.entity.Student;
import com.university.placement.student.exception.Exceptions.*;
import com.university.placement.student.repository.AcademicDetailRepository;
import com.university.placement.student.repository.StudentRepository;
import com.university.placement.student.security.CustomUserPrincipal;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.*;
import java.util.*;

@Service
public class StudentService {

    private final StudentRepository studentRepository;
    private final AcademicDetailRepository academicRepository;
    private final Path uploadDir;

    public StudentService(
            StudentRepository studentRepository,
            AcademicDetailRepository academicRepository,
            @Value("${file.upload-dir:./uploads/resumes}") String uploadDir) {
        this.studentRepository = studentRepository;
        this.academicRepository = academicRepository;
        this.uploadDir = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    @Transactional
    public Student createStudent(StudentRequest req, CustomUserPrincipal principal) {
        Long userId = req.getUserId();
        if (userId == null) {
            userId = principal.getUserId();
        }
        if ("STUDENT".equals(principal.getRole()) && !Objects.equals(userId, principal.getUserId())) {
            throw new ForbiddenException("Students can only create their own profile.");
        }
        if (studentRepository.existsByUserId(userId)) {
            throw new ConflictException("Student profile already exists for userId: " + userId);
        }
        if (studentRepository.existsByRollNumberIgnoreCase(req.getRollNumber().trim())) {
            throw new ConflictException("Roll number already registered: " + req.getRollNumber());
        }

        Student student = new Student();
        student.setUserId(userId);
        applyRequest(student, req);
        return studentRepository.save(student);
    }

    public List<Student> searchStudents(String branch, BigDecimal minCgpa, Integer maxBacklogs,
                                        Integer graduationYear, Boolean placed, String search) {
        return studentRepository.findAll().stream()
                .filter(s -> branch == null || branch.isBlank() || s.getBranch().equalsIgnoreCase(branch.trim()))
                .filter(s -> minCgpa == null || s.getCgpa().compareTo(minCgpa) >= 0)
                .filter(s -> maxBacklogs == null || s.getActiveBacklogs() <= maxBacklogs)
                .filter(s -> graduationYear == null || Objects.equals(s.getGraduationYear(), graduationYear))
                .filter(s -> placed == null || s.isPlaced() == placed)
                .filter(s -> search == null || search.isBlank()
                        || s.getFullName().toLowerCase().contains(search.toLowerCase())
                        || s.getRollNumber().toLowerCase().contains(search.toLowerCase())
                        || s.getEmail().toLowerCase().contains(search.toLowerCase())
                        || (s.getSkills() != null && s.getSkills().toLowerCase().contains(search.toLowerCase())))
                .sorted(Comparator.comparing(Student::getId))
                .toList();
    }

    public Student getById(Long id, CustomUserPrincipal principal) {
        Student student = studentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found with id: " + id));
        if ("STUDENT".equals(principal.getRole()) && !Objects.equals(student.getUserId(), principal.getUserId())) {
            throw new ForbiddenException("You can only access your own student profile.");
        }
        return student;
    }

    public Student getByUserId(Long userId, CustomUserPrincipal principal) {
        if ("STUDENT".equals(principal.getRole()) && !Objects.equals(userId, principal.getUserId())) {
            throw new ForbiddenException("You can only access your own student profile.");
        }
        return studentRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found for userId: " + userId));
    }

    @Transactional
    public Student updateStudent(Long id, StudentRequest req, CustomUserPrincipal principal) {
        Student student = studentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found with id: " + id));
        if ("STUDENT".equals(principal.getRole()) && !Objects.equals(student.getUserId(), principal.getUserId())) {
            throw new ForbiddenException("You can only update your own student profile.");
        }
        if (!student.getRollNumber().equalsIgnoreCase(req.getRollNumber().trim())
                && studentRepository.existsByRollNumberIgnoreCase(req.getRollNumber().trim())) {
            throw new ConflictException("Roll number already in use: " + req.getRollNumber());
        }
        applyRequest(student, req);
        return studentRepository.save(student);
    }

    @Transactional
    public void deleteStudent(Long id) {
        if (!studentRepository.existsById(id)) {
            throw new ResourceNotFoundException("Student not found with id: " + id);
        }
        studentRepository.deleteById(id);
    }

    @Transactional
    public Student updateResumeUrl(Long id, String resumeUrl, CustomUserPrincipal principal) {
        Student student = getById(id, principal);
        student.setResumeUrl(resumeUrl.trim());
        return studentRepository.save(student);
    }

    @Transactional
    public Student uploadResume(Long id, MultipartFile file, CustomUserPrincipal principal) {
        Student student = getById(id, principal);
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Resume file cannot be empty.");
        }
        String original = StringUtils.cleanPath(Objects.requireNonNullElse(file.getOriginalFilename(), "resume.pdf"));
        String lower = original.toLowerCase();
        if (!lower.endsWith(".pdf") && !lower.endsWith(".doc") && !lower.endsWith(".docx")) {
            throw new BadRequestException("Only PDF, DOC, and DOCX files are allowed.");
        }
        try {
            Files.createDirectories(uploadDir);
            String storedName = "student_" + id + "_" + System.currentTimeMillis() + "_" + original.replaceAll("[^a-zA-Z0-9._-]", "_");
            Path target = uploadDir.resolve(storedName).normalize();
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
            student.setResumeFileName(storedName);
            student.setResumeUrl("http://localhost:8082/api/students/" + id + "/resume/download");
            return studentRepository.save(student);
        } catch (IOException ex) {
            throw new BadRequestException("Failed to store resume file: " + ex.getMessage());
        }
    }

    public Resource downloadResume(Long id, CustomUserPrincipal principal) {
        Student student = getById(id, principal);
        if (student.getResumeFileName() == null || student.getResumeFileName().isBlank()) {
            throw new ResourceNotFoundException("No uploaded resume file found for this student.");
        }
        try {
            Path path = uploadDir.resolve(student.getResumeFileName()).normalize();
            Resource resource = new UrlResource(path.toUri());
            if (!resource.exists()) {
                throw new ResourceNotFoundException("Resume file not found on disk.");
            }
            return resource;
        } catch (Exception ex) {
            throw new ResourceNotFoundException("Unable to load resume file.");
        }
    }

    @Transactional
    public Student updatePlacementStatus(Long id, PlacementStatusRequest req) {
        Student student = studentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found with id: " + id));
        student.setPlaced(req.isPlaced());
        student.setPlacedCompany(req.isPlaced() ? req.getPlacedCompany() : null);
        student.setPlacedPackageLpa(req.isPlaced() ? req.getPlacedPackageLpa() : null);
        return studentRepository.save(student);
    }

    // ---- Academic Details ----
    public List<AcademicDetail> getAcademics(Long studentId, CustomUserPrincipal principal) {
        getById(studentId, principal);
        return academicRepository.findByStudentIdOrderBySemesterAsc(studentId);
    }

    @Transactional
    public AcademicDetail addAcademic(Long studentId, AcademicRequest req, CustomUserPrincipal principal) {
        Student student = getById(studentId, principal);
        if (academicRepository.findByStudentIdAndSemester(studentId, req.getSemester()).isPresent()) {
            throw new ConflictException("Academic record for semester " + req.getSemester() + " already exists.");
        }
        AcademicDetail detail = new AcademicDetail();
        detail.setStudentId(student.getId());
        applyAcademic(detail, req);
        return academicRepository.save(detail);
    }

    @Transactional
    public AcademicDetail updateAcademic(Long studentId, Long academicId, AcademicRequest req, CustomUserPrincipal principal) {
        getById(studentId, principal);
        AcademicDetail detail = academicRepository.findById(academicId)
                .orElseThrow(() -> new ResourceNotFoundException("Academic detail not found: " + academicId));
        if (!Objects.equals(detail.getStudentId(), studentId)) {
            throw new ForbiddenException("Academic record does not belong to this student.");
        }
        applyAcademic(detail, req);
        return academicRepository.save(detail);
    }

    @Transactional
    public void deleteAcademic(Long studentId, Long academicId, CustomUserPrincipal principal) {
        getById(studentId, principal);
        AcademicDetail detail = academicRepository.findById(academicId)
                .orElseThrow(() -> new ResourceNotFoundException("Academic detail not found: " + academicId));
        if (!Objects.equals(detail.getStudentId(), studentId)) {
            throw new ForbiddenException("Academic record does not belong to this student.");
        }
        academicRepository.delete(detail);
    }

    public Map<String, Object> getStats() {
        List<Student> all = studentRepository.findAll();
        long total = all.size();
        long placed = all.stream().filter(Student::isPlaced).count();
        Map<String, Long> branchTotal = new LinkedHashMap<>();
        Map<String, Long> branchPlaced = new LinkedHashMap<>();
        for (Student s : all) {
            String b = s.getBranch().toUpperCase();
            branchTotal.merge(b, 1L, Long::sum);
            if (s.isPlaced()) {
                branchPlaced.merge(b, 1L, Long::sum);
            } else {
                branchPlaced.putIfAbsent(b, 0L);
            }
        }
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("totalStudents", total);
        stats.put("placedStudents", placed);
        stats.put("unplacedStudents", total - placed);
        stats.put("branchTotal", branchTotal);
        stats.put("branchPlaced", branchPlaced);
        return stats;
    }

    private void applyRequest(Student student, StudentRequest req) {
        student.setRollNumber(req.getRollNumber().trim().toUpperCase());
        student.setFullName(req.getFullName().trim());
        student.setEmail(req.getEmail().trim().toLowerCase());
        student.setPhone(req.getPhone());
        student.setDateOfBirth(req.getDateOfBirth());
        student.setGender(req.getGender());
        student.setAddress(req.getAddress());
        student.setDepartment(req.getDepartment().trim());
        student.setBranch(req.getBranch().trim().toUpperCase());
        student.setCgpa(req.getCgpa());
        student.setActiveBacklogs(req.getActiveBacklogs() != null ? req.getActiveBacklogs() : 0);
        student.setTotalBacklogs(req.getTotalBacklogs() != null ? req.getTotalBacklogs() : 0);
        student.setGraduationYear(req.getGraduationYear());
        student.setTenthPercentage(req.getTenthPercentage());
        student.setTwelfthPercentage(req.getTwelfthPercentage());
        student.setSkills(req.getSkills());
        if (req.getResumeUrl() != null && !req.getResumeUrl().isBlank()) {
            student.setResumeUrl(req.getResumeUrl().trim());
        }
    }

    private void applyAcademic(AcademicDetail detail, AcademicRequest req) {
        detail.setSemester(req.getSemester());
        detail.setAcademicYear(req.getAcademicYear().trim());
        detail.setSgpa(req.getSgpa());
        detail.setCreditsEarned(req.getCreditsEarned() != null ? req.getCreditsEarned() : 0);
        detail.setBacklogsInSemester(req.getBacklogsInSemester() != null ? req.getBacklogsInSemester() : 0);
        detail.setInstitution(req.getInstitution());
        detail.setRemarks(req.getRemarks());
    }
}
