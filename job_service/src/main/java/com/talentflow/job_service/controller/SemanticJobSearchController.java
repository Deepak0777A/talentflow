package com.talentflow.job_service.controller;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import com.talentflow.job_service.service.JobDiscovery;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/jobs/search")
@RequiredArgsConstructor
public class SemanticJobSearchController {
    private final JobDiscovery discovery;

    @GetMapping("/semantic")
    @PreAuthorize("isAuthenticated()")
    public JobDiscovery.SearchResponse search(@RequestParam("q") @NotBlank @Size(max = 300) String query,
                                              @RequestParam(required = false) @Size(max = 160) String location,
                                              @RequestParam(required = false) @Size(max = 40) String jobType,
                                              @RequestParam(required = false) @PositiveOrZero Integer maxExperience,
                                              @RequestParam(required = false) @PositiveOrZero Double minSalary,
                                              Authentication auth) {
        return discovery.search(auth.getName(), query, location, jobType, maxExperience, minSalary);
    }
}
