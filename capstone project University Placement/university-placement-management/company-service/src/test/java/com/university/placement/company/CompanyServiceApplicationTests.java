package com.university.placement.company;

import com.university.placement.company.dto.CompanyDtos.CompanyRequest;
import com.university.placement.company.dto.CompanyDtos.RecruiterRequest;
import com.university.placement.company.dto.CompanyDtos.RecruiterResponse;
import com.university.placement.company.entity.Company;
import com.university.placement.company.exception.Exceptions.ForbiddenException;
import com.university.placement.company.security.CustomUserPrincipal;
import com.university.placement.company.service.CompanyService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class CompanyServiceApplicationTests {

    @Autowired
    private CompanyService companyService;

    @Test
    void registerCompanyAndEnforceRecruiterAuthorization() {
        CompanyRequest c1 = new CompanyRequest();
        c1.setName("Acme Corp");
        c1.setIndustry("Software");
        c1.setContactEmail("hr@acme.com");
        Company saved1 = companyService.createCompany(c1);

        CompanyRequest c2 = new CompanyRequest();
        c2.setName("Beta Systems");
        c2.setIndustry("Cloud");
        c2.setContactEmail("hr@beta.com");
        Company saved2 = companyService.createCompany(c2);

        CustomUserPrincipal recPrincipal = new CustomUserPrincipal(201L, "rec@acme.com", "Rec Acme", "RECRUITER");
        RecruiterRequest recReq = new RecruiterRequest();
        recReq.setUserId(201L);
        recReq.setCompanyId(saved1.getId());
        recReq.setFullName("Rec Acme");
        recReq.setEmail("rec@acme.com");
        RecruiterResponse rec = companyService.createRecruiter(recReq, recPrincipal);
        assertEquals("Acme Corp", rec.getCompanyName());

        // Recruiter of Acme cannot update Beta
        assertThrows(ForbiddenException.class, () -> companyService.updateCompany(saved2.getId(), c2, recPrincipal));
    }
}
