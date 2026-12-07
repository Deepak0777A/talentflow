package com.talentflow.job_service.service;

import com.talentflow.job_service.entities.Job;
import com.talentflow.job_service.entities.JobSource;
import com.talentflow.job_service.entities.JobStatus;
import com.talentflow.job_service.exception.ResourceNotFoundException;
import com.talentflow.job_service.repository.JobRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.net.http.HttpClient;
import java.time.Duration;
import java.time.Instant;

@Component
public class JobRecruitmentAccess {
    private final JobRepository jobs;
    private final RestClient companies;

    public JobRecruitmentAccess(JobRepository jobs, RestClient.Builder builder,
                                @Value("${services.company.url:http://localhost:8084}") String companyUrl) {
        this.jobs = jobs;
        var requests = new JdkClientHttpRequestFactory(HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(2)).build());
        requests.setReadTimeout(Duration.ofSeconds(3));
        this.companies = builder.baseUrl(companyUrl).requestFactory(requests).build();
    }

    public void requireOpenJob(Long jobId) {
        Job job = find(jobId);
        if (job.getStatus() != JobStatus.OPEN || job.getSource() != JobSource.RECRUITER
                || (job.getApplicationDeadline() != null && !job.getApplicationDeadline().isAfter(Instant.now()))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This job does not accept applications");
        }
    }

    public void requireJobAccess(Long jobId, Authentication auth, String authorization) {
        requireCompanyAccess(find(jobId).getCompanyId(), auth, authorization);
    }

    public void requireCompanyAccess(Long companyId, Authentication auth, String authorization) {
        if (auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"))) {
            return;
        }
        if (companyId == null) {
            throw new AccessDeniedException("A company membership is required");
        }
        try {
            companies.get().uri("/api/companies/{id}/recruitment-access", companyId)
                    .header(HttpHeaders.AUTHORIZATION, authorization).retrieve().toBodilessEntity();
        } catch (HttpClientErrorException ex) {
            if (ex.getStatusCode().value() == 401 || ex.getStatusCode().value() == 403 || ex.getStatusCode().value() == 404) {
                throw new AccessDeniedException("A company membership is required");
            }
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Company authorization is unavailable");
        } catch (RestClientException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Company authorization is unavailable");
        }
    }

    private Job find(Long jobId) {
        return jobs.findById(jobId).orElseThrow(() -> new ResourceNotFoundException("Job not found: " + jobId));
    }
}
