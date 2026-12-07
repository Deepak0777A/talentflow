package com.talentflow.company_service.service;

import lombok.RequiredArgsConstructor;
import com.talentflow.company_service.repository.CompanyRepository;
import com.talentflow.company_service.repository.RecruiterRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CompanyAccess {
    private final CompanyRepository companies;
    private final RecruiterRepository recruiters;

    public boolean isOwner(Long companyId, Authentication auth) {
        if (!recruiter(auth)) {
            return false;
        }
        return companies.findById(companyId).map(company -> company.getOwnerUserId())
                .filter(id -> id.toString().equals(auth.getName())).isPresent();
    }

    public boolean canRecruit(Long companyId, Authentication auth) {
        return recruiter(auth) && (isOwner(companyId, auth) ||
                (companies.existsById(companyId) &&
                        recruiters.existsByUserIdAndCompanyIdAndAccessGrantedTrue(Long.valueOf(auth.getName()), companyId)));
    }

    private static boolean recruiter(Authentication auth) {
        return auth.getAuthorities().stream().anyMatch(role -> role.getAuthority().equals("ROLE_RECRUITER"));
    }
}
