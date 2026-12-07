package com.talentflow.company_service.service;

import org.junit.jupiter.api.Test;
import com.talentflow.company_service.entities.Company;
import com.talentflow.company_service.repository.CompanyRepository;
import com.talentflow.company_service.repository.RecruiterRepository;
import org.springframework.security.authentication.TestingAuthenticationToken;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CompanyAccessTest {
    @Test
    void companyGrantDoesNotAuthorizeOtherCompaniesOrLegacyMemberships() {
        CompanyRepository companies = mock(CompanyRepository.class);
        RecruiterRepository recruiters = mock(RecruiterRepository.class);
        CompanyAccess access = new CompanyAccess(companies, recruiters);
        var actor = new TestingAuthenticationToken("9", null, "ROLE_RECRUITER");

        when(companies.findById(1L)).thenReturn(Optional.of(Company.builder().ownerUserId(9L).build()));
        when(companies.existsById(2L)).thenReturn(true);
        when(companies.existsById(3L)).thenReturn(true);
        when(recruiters.existsByUserIdAndCompanyIdAndAccessGrantedTrue(9L, 3L)).thenReturn(true);

        assertThat(access.isOwner(1L, actor)).isTrue();
        assertThat(access.canRecruit(2L, actor)).isFalse();
        assertThat(access.canRecruit(3L, actor)).isTrue();
        assertThat(access.isOwner(3L, actor)).isFalse();
    }
}
