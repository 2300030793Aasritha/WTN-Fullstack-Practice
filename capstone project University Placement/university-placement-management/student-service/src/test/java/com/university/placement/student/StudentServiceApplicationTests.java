package com.university.placement.student;

import com.university.placement.student.dto.StudentDtos.AcademicRequest;
import com.university.placement.student.dto.StudentDtos.StudentRequest;
import com.university.placement.student.entity.AcademicDetail;
import com.university.placement.student.entity.Student;
import com.university.placement.student.exception.Exceptions.ForbiddenException;
import com.university.placement.student.security.CustomUserPrincipal;
import com.university.placement.student.service.StudentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class StudentServiceApplicationTests {

    @Autowired
    private StudentService studentService;

    @Test
    void createStudentAcademicsAndEnforceOwnership() {
        CustomUserPrincipal student1 = new CustomUserPrincipal(101L, "s1@uni.edu", "S One", "STUDENT");
        CustomUserPrincipal student2 = new CustomUserPrincipal(102L, "s2@uni.edu", "S Two", "STUDENT");

        StudentRequest req = new StudentRequest();
        req.setUserId(101L);
        req.setRollNumber("CS2027901");
        req.setFullName("S One");
        req.setEmail("s1@uni.edu");
        req.setDepartment("Engineering");
        req.setBranch("CSE");
        req.setCgpa(new BigDecimal("8.75"));
        req.setActiveBacklogs(0);
        req.setTotalBacklogs(0);
        req.setGraduationYear(2027);

        Student saved = studentService.createStudent(req, student1);
        assertNotNull(saved.getId());
        assertEquals("CSE", saved.getBranch());

        // Student 2 cannot view Student 1 profile
        assertThrows(ForbiddenException.class, () -> studentService.getById(saved.getId(), student2));

        // Add academic record
        AcademicRequest acad = new AcademicRequest();
        acad.setSemester(1);
        acad.setAcademicYear("2023-24");
        acad.setSgpa(new BigDecimal("8.80"));
        acad.setCreditsEarned(22);
        acad.setBacklogsInSemester(0);
        AcademicDetail savedAcad = studentService.addAcademic(saved.getId(), acad, student1);
        assertEquals(1, savedAcad.getSemester());

        List<AcademicDetail> list = studentService.getAcademics(saved.getId(), student1);
        assertEquals(1, list.size());
    }
}
