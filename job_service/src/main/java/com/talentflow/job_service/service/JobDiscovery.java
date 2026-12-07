package com.talentflow.job_service.service;

import lombok.RequiredArgsConstructor;
import com.talentflow.job_service.dtos.JobResponseDTO;
import com.talentflow.job_service.entities.Job;
import com.talentflow.job_service.entities.JobSkill;
import com.talentflow.job_service.entities.JobStatus;
import com.talentflow.job_service.mapper.JobMapper;
import com.talentflow.job_service.repository.JobRepository;
import com.talentflow.job_service.repository.JobSkillRepository;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.DataAccessException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class JobDiscovery {
    private final ObjectProvider<JobVectorIndex> indexes;
    private final JobRepository jobRepository;
    private final JobSkillRepository skills;

    public SearchResponse search(String principal, String query, String location, String jobType,
                                 Integer maxExperience, Double minSalary) {
        List<JobResponseDTO> semantic = semantic(principal, query, location, jobType, maxExperience, minSalary);
        if (!semantic.isEmpty()) {
            return new SearchResponse("semantic", semantic);
        }
        // Career questions may contain personal text. Keep this fallback out of the shared query cache.
        var matches = jobRepository.searchJobs(JobStatus.OPEN, query.strip(), location, jobType, minSalary,
                maxExperience, PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "createdAt"))).getContent();
        return new SearchResponse("keyword", withSkills(matches));
    }

    public List<JobResponseDTO> semantic(String principal, String query, String location, String jobType,
                                         Integer maxExperience, Double minSalary) {
        JobVectorIndex index = indexes.getIfAvailable();
        if (index != null) {
            try {
                return openJobs(index.search(principal, query.strip(), location, jobType, maxExperience, minSalary));
            } catch (GeminiRequests.Failure | DataAccessException ex) {
                // Preserve keyword search when the optional vector path is unavailable.
            }
        }
        return List.of();
    }

    public List<JobResponseDTO> matchingSkills(List<String> skillNames) {
        return openJobs(jobRepository.findByMatchingSkills(JobStatus.OPEN, skillNames, PageRequest.of(0, 20)));
    }

    private List<JobResponseDTO> openJobs(List<Long> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        Instant now = Instant.now();
        return withSkills(jobRepository.findAllById(ids).stream()
                .filter(job -> job.getStatus() == JobStatus.OPEN &&
                        (job.getApplicationDeadline() == null || job.getApplicationDeadline().isAfter(now)))
                .sorted(Comparator.comparingInt(job -> ids.indexOf(job.getId()))).toList());
    }

    private List<JobResponseDTO> withSkills(List<Job> jobs) {
        if (jobs.isEmpty()) {
            return List.of();
        }
        var byJob = skills.findByJobIdInOrderById(jobs.stream().map(Job::getId).toList()).stream()
                .collect(Collectors.groupingBy(JobSkill::getJobId, Collectors.mapping(JobSkill::getSkillName, Collectors.toList())));
        return jobs.stream().map(job -> {
            JobResponseDTO dto = JobMapper.toDTO(job);
            dto.setSkills(byJob.getOrDefault(job.getId(), List.of()));
            return dto;
        }).toList();
    }

    public record SearchResponse(String mode, List<JobResponseDTO> jobs) {
    }
}
