package com.talentflow.application_service.service;

import com.talentflow.application_service.dtos.ApplicationResponseDTO;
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

@Component
public class ApplicationAccess {
    private final RestClient jobs;

    public ApplicationAccess(RestClient.Builder builder,
                             @Value("${services.job.url:http://localhost:8083}") String jobUrl) {
        var requests = new JdkClientHttpRequestFactory(HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(2)).build());
        requests.setReadTimeout(Duration.ofSeconds(5));
        this.jobs = builder.baseUrl(jobUrl).requestFactory(requests).build();
    }

    public void requireAvailableJob(Long jobId, String authorization) {
        check("/api/jobs/{id}/application-availability", jobId, authorization);
    }

    public void requireRecruitmentAccess(Long jobId, String authorization) {
        check("/api/jobs/{id}/recruitment-access", jobId, authorization);
    }

    public void requireReadAccess(ApplicationResponseDTO application, Authentication auth, String authorization) {
        if (application.getUserId().toString().equals(auth.getName()) || hasRole(auth, "ROLE_ADMIN")) {
            return;
        }
        if (!hasRole(auth, "ROLE_RECRUITER")) {
            throw new AccessDeniedException("Application access denied");
        }
        requireRecruitmentAccess(application.getJobId(), authorization);
    }

    private void check(String path, Long jobId, String authorization) {
        try {
            jobs.get().uri(path, jobId).header(HttpHeaders.AUTHORIZATION, authorization)
                    .retrieve().toBodilessEntity();
        } catch (HttpClientErrorException ex) {
            switch (ex.getStatusCode().value()) {
                case 401, 403 -> throw new AccessDeniedException("Application access denied");
                case 404 -> throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Job not found");
                case 409 -> throw new ResponseStatusException(HttpStatus.CONFLICT, "This job does not accept applications");
                default -> throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Job Service is unavailable");
            }
        } catch (RestClientException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Job Service is unavailable");
        }
    }

    private static boolean hasRole(Authentication auth, String role) {
        return auth.getAuthorities().stream().anyMatch(authority -> authority.getAuthority().equals(role));
    }
}
