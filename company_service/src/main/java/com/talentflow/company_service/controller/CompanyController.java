package com.talentflow.company_service.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import com.talentflow.company_service.dtos.CompanyCreateDTO;
import com.talentflow.company_service.dtos.CompanyResponseDTO;
import com.talentflow.company_service.dtos.RecruiterDTO;
import com.talentflow.company_service.service.ICompanyService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/companies")
@RequiredArgsConstructor
public class CompanyController {

    private final ICompanyService companyService;

    @PostMapping
    @PreAuthorize("hasAnyRole('RECRUITER', 'ADMIN')")
    public ResponseEntity<CompanyResponseDTO> createCompany(@Valid @RequestBody CompanyCreateDTO dto, Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED).body(companyService.createCompany(dto, Long.valueOf(auth.getName())));
    }

    @GetMapping
    public ResponseEntity<List<CompanyResponseDTO>> getAllCompanies() {
        return ResponseEntity.ok(companyService.getAllCompanies());
    }

    @GetMapping("/{id}")
    public ResponseEntity<CompanyResponseDTO> getCompanyById(@PathVariable Long id) {
        return ResponseEntity.ok(companyService.getCompanyById(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @companyAccess.isOwner(#id, authentication)")
    public ResponseEntity<CompanyResponseDTO> updateCompany(
            @PathVariable Long id,
            @Valid @RequestBody CompanyCreateDTO dto) {
        return ResponseEntity.ok(companyService.updateCompany(id, dto));
    }

    @PutMapping("/{id}/owner")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> assignOwner(@PathVariable Long id, @RequestParam @Positive Long userId) {
        companyService.assignOwner(id, userId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/recruitment-access")
    @PreAuthorize("hasRole('ADMIN') or @companyAccess.canRecruit(#id, authentication)")
    public ResponseEntity<Void> checkRecruitmentAccess(@PathVariable Long id) {
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteCompany(@PathVariable Long id) {
        companyService.deleteCompany(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{companyId}/recruiters")
    @PreAuthorize("hasRole('ADMIN') or @companyAccess.isOwner(#companyId, authentication)")
    public ResponseEntity<RecruiterDTO> addRecruiter(
            @PathVariable Long companyId,
            @Valid @RequestBody RecruiterDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(companyService.addRecruiter(companyId, dto));
    }

    @GetMapping("/{companyId}/recruiters")
    @PreAuthorize("hasRole('ADMIN') or @companyAccess.canRecruit(#companyId, authentication)")
    public ResponseEntity<List<RecruiterDTO>> getRecruiters(@PathVariable Long companyId) {
        return ResponseEntity.ok(companyService.getRecruiters(companyId));
    }

    @DeleteMapping("/{companyId}/recruiters/{recruiterId}")
    @PreAuthorize("hasRole('ADMIN') or @companyAccess.isOwner(#companyId, authentication)")
    public ResponseEntity<Void> removeRecruiter(
            @PathVariable Long companyId,
            @PathVariable Long recruiterId) {
        companyService.removeRecruiter(companyId, recruiterId);
        return ResponseEntity.noContent().build();
    }
}
