package com.university.placement.company.service;

import com.university.placement.company.dto.CompanyDtos.*;
import com.university.placement.company.entity.Company;
import com.university.placement.company.entity.Recruiter;
import com.university.placement.company.exception.Exceptions.*;
import com.university.placement.company.repository.CompanyRepository;
import com.university.placement.company.repository.RecruiterRepository;
import com.university.placement.company.security.CustomUserPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Service
public class CompanyService {

    private final CompanyRepository companyRepository;
    private final RecruiterRepository recruiterRepository;

    public CompanyService(CompanyRepository companyRepository, RecruiterRepository recruiterRepository) {
        this.companyRepository = companyRepository;
        this.recruiterRepository = recruiterRepository;
    }

    @Transactional
    public Company createCompany(CompanyRequest req) {
        if (companyRepository.existsByNameIgnoreCase(req.getName().trim())) {
            throw new ConflictException("Company already registered: " + req.getName());
        }
        Company company = new Company();
        applyCompany(company, req);
        return companyRepository.save(company);
    }

    public List<Company> listCompanies(String search, String industry, String status) {
        return companyRepository.findAll().stream()
                .filter(c -> industry == null || industry.isBlank() || c.getIndustry().toLowerCase().contains(industry.toLowerCase()))
                .filter(c -> status == null || status.isBlank() || c.getStatus().equalsIgnoreCase(status.trim()))
                .filter(c -> search == null || search.isBlank()
                        || c.getName().toLowerCase().contains(search.toLowerCase())
                        || c.getIndustry().toLowerCase().contains(search.toLowerCase())
                        || (c.getHeadquarters() != null && c.getHeadquarters().toLowerCase().contains(search.toLowerCase())))
                .sorted(Comparator.comparing(Company::getName, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    public Company getCompanyById(Long id) {
        return companyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Company not found with id: " + id));
    }

    @Transactional
    public Company updateCompany(Long id, CompanyRequest req, CustomUserPrincipal principal) {
        Company company = getCompanyById(id);
        if ("RECRUITER".equals(principal.getRole())) {
            Recruiter rec = recruiterRepository.findByUserId(principal.getUserId())
                    .orElseThrow(() -> new ForbiddenException("Recruiter profile not found."));
            if (!Objects.equals(rec.getCompanyId(), id)) {
                throw new ForbiddenException("Recruiters can only update their own company profile.");
            }
        }
        if (!company.getName().equalsIgnoreCase(req.getName().trim())
                && companyRepository.existsByNameIgnoreCase(req.getName().trim())) {
            throw new ConflictException("Another company with name " + req.getName() + " already exists.");
        }
        applyCompany(company, req);
        return companyRepository.save(company);
    }

    @Transactional
    public void deleteCompany(Long id) {
        if (!companyRepository.existsById(id)) {
            throw new ResourceNotFoundException("Company not found with id: " + id);
        }
        companyRepository.deleteById(id);
    }

    // ---- Recruiters ----
    @Transactional
    public RecruiterResponse createRecruiter(RecruiterRequest req, CustomUserPrincipal principal) {
        Long userId = req.getUserId() != null ? req.getUserId() : principal.getUserId();
        Company company = getCompanyById(req.getCompanyId());
        if (recruiterRepository.existsByUserId(userId)) {
            throw new ConflictException("Recruiter profile already exists for userId: " + userId);
        }
        Recruiter r = new Recruiter();
        r.setUserId(userId);
        r.setCompanyId(company.getId());
        r.setFullName(req.getFullName().trim());
        r.setEmail(req.getEmail().trim().toLowerCase());
        r.setPhone(req.getPhone());
        r.setDesignation(req.getDesignation());
        r.setDepartment(req.getDepartment());
        r.setVerified(true);
        return toRecruiterResponse(recruiterRepository.save(r), company.getName());
    }

    public List<RecruiterResponse> listRecruiters() {
        Map<Long, String> names = new HashMap<>();
        companyRepository.findAll().forEach(c -> names.put(c.getId(), c.getName()));
        return recruiterRepository.findAll().stream()
                .map(r -> toRecruiterResponse(r, names.getOrDefault(r.getCompanyId(), "Unknown")))
                .toList();
    }

    public RecruiterResponse getRecruiterByUserId(Long userId) {
        Recruiter r = recruiterRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Recruiter profile not found for userId: " + userId));
        String companyName = companyRepository.findById(r.getCompanyId()).map(Company::getName).orElse("Unknown");
        return toRecruiterResponse(r, companyName);
    }

    public List<RecruiterResponse> getRecruitersByCompany(Long companyId) {
        Company company = getCompanyById(companyId);
        return recruiterRepository.findByCompanyId(companyId).stream()
                .map(r -> toRecruiterResponse(r, company.getName()))
                .toList();
    }

    @Transactional
    public RecruiterResponse updateRecruiter(Long id, RecruiterRequest req, CustomUserPrincipal principal) {
        Recruiter r = recruiterRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Recruiter not found with id: " + id));
        if ("RECRUITER".equals(principal.getRole()) && !Objects.equals(r.getUserId(), principal.getUserId())) {
            throw new ForbiddenException("You can only update your own recruiter profile.");
        }
        Company company = getCompanyById(req.getCompanyId());
        if ("OFFICER".equals(principal.getRole()) || "INTERNAL".equals(principal.getRole())) {
            r.setCompanyId(company.getId());
        }
        r.setFullName(req.getFullName().trim());
        r.setEmail(req.getEmail().trim().toLowerCase());
        r.setPhone(req.getPhone());
        r.setDesignation(req.getDesignation());
        r.setDepartment(req.getDepartment());
        return toRecruiterResponse(recruiterRepository.save(r), company.getName());
    }

    @Transactional
    public void deleteRecruiter(Long id) {
        if (!recruiterRepository.existsById(id)) {
            throw new ResourceNotFoundException("Recruiter not found with id: " + id);
        }
        recruiterRepository.deleteById(id);
    }

    public Map<String, Object> getStats() {
        long total = companyRepository.count();
        long active = companyRepository.countByStatusIgnoreCase("ACTIVE");
        long recruiters = recruiterRepository.count();
        return Map.of(
                "totalCompanies", total,
                "activeCompanies", active,
                "totalRecruiters", recruiters
        );
    }

    private void applyCompany(Company c, CompanyRequest req) {
        c.setName(req.getName().trim());
        c.setIndustry(req.getIndustry().trim());
        c.setWebsite(req.getWebsite());
        c.setContactEmail(req.getContactEmail().trim().toLowerCase());
        c.setContactPhone(req.getContactPhone());
        c.setHeadquarters(req.getHeadquarters());
        c.setDescription(req.getDescription());
        c.setCompanySize(req.getCompanySize());
        c.setStatus(req.getStatus() != null && !req.getStatus().isBlank() ? req.getStatus().toUpperCase() : "ACTIVE");
        if (req.getLogoUrl() != null && !req.getLogoUrl().isBlank()) {
            c.setLogoUrl(req.getLogoUrl().trim());
        } else if (c.getLogoUrl() == null || c.getLogoUrl().isBlank()) {
            String encoded = URLEncoder.encode(req.getName().trim(), StandardCharsets.UTF_8);
            c.setLogoUrl("https://ui-avatars.com/api/?name=" + encoded + "&background=1e3a8a&color=fff&bold=true");
        }
    }

    private RecruiterResponse toRecruiterResponse(Recruiter r, String companyName) {
        RecruiterResponse resp = new RecruiterResponse();
        resp.setId(r.getId());
        resp.setUserId(r.getUserId());
        resp.setCompanyId(r.getCompanyId());
        resp.setCompanyName(companyName);
        resp.setFullName(r.getFullName());
        resp.setEmail(r.getEmail());
        resp.setPhone(r.getPhone());
        resp.setDesignation(r.getDesignation());
        resp.setDepartment(r.getDepartment());
        resp.setVerified(r.isVerified());
        return resp;
    }
}
