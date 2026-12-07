package com.talentflow.job_service.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import com.talentflow.job_service.dtos.JobResponseDTO;
import com.talentflow.job_service.service.JobDiscovery;
import com.talentflow.job_service.service.ResumeText;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

@RestController
@PreAuthorize("hasRole('JOB_SEEKER')")
@RequiredArgsConstructor
public class JobMatchController {
    private final JobDiscovery discovery;

    @PostMapping("/api/jobs/ai/matches")
    public ResponseEntity<Matches> match(@Valid @RequestBody MatchRequest request, Authentication auth) {
        List<String> skills = request.skills().stream().map(JobMatchController::normalize).distinct().toList();
        if (request.useGemini()) {
            List<Match> matches = rank(discovery.semantic(auth.getName(), ResumeText.redact(String.join(", ", skills)),
                    null, null, null, null), skills, request.experienceYears());
            if (!matches.isEmpty()) {
                return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(new Matches("semantic", matches));
            }
        }
        List<Match> matches = rank(discovery.matchingSkills(skills), skills, request.experienceYears());
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(new Matches("skills", matches));
    }

    private static List<Match> rank(List<JobResponseDTO> jobs, List<String> skills, Integer years) {
        return jobs.stream().filter(job -> !job.getSkills().isEmpty())
                .map(job -> score(job, skills, years))
                .sorted(Comparator.comparingInt(Match::score).reversed()).limit(8).toList();
    }

    private static Match score(JobResponseDTO job, List<String> skills, Integer years) {
        List<String> matched = new ArrayList<>();
        List<String> missing = new ArrayList<>();
        for (String skill : job.getSkills().stream().map(JobMatchController::normalize).distinct().toList()) {
            (skills.contains(skill) ? matched : missing).add(skill);
        }
        double coverage = (double) matched.size() / (matched.size() + missing.size());
        int required = Math.max(job.getExperienceRequired(), 0);
        Boolean meetsExperience = years == null ? null : years >= required;
        double total = meetsExperience == null ? 100 * coverage : 75 * coverage + (meetsExperience ? 25 : 0);
        return new Match(job.getId(), job.getTitle(), (int) Math.round(total), matched, missing, required, meetsExperience);
    }

    private static String normalize(String skill) {
        return skill.strip().toLowerCase(Locale.ROOT);
    }

    public record MatchRequest(@NotEmpty @Size(max = 30) List<@NotBlank @Size(max = 80) String> skills,
                               @PositiveOrZero @Max(80) Integer experienceYears, boolean useGemini) {
    }

    public record Matches(String mode, List<Match> jobs) {
    }

    public record Match(Long id, String title, int score, List<String> matchedSkills, List<String> missingSkills,
                        int experienceRequired, Boolean meetsExperience) {
    }
}
