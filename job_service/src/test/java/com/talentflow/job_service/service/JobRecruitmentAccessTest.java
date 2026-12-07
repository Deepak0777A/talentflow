package com.talentflow.job_service.service;

import org.junit.jupiter.api.Test;
import com.talentflow.job_service.entities.Job;
import com.talentflow.job_service.entities.JobSource;
import com.talentflow.job_service.entities.JobStatus;
import com.talentflow.job_service.repository.JobRepository;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class JobRecruitmentAccessTest {
    @Test
    void onlyOpenInternalJobsBeforeTheirDeadlineAcceptApplications() {
        JobRepository jobs = mock(JobRepository.class);
        JobRecruitmentAccess access = new JobRecruitmentAccess(jobs, RestClient.builder(), "http://localhost:8084");
        when(jobs.findById(1L)).thenReturn(Optional.of(Job.builder().status(JobStatus.OPEN)
                .applicationDeadline(Instant.now().plusSeconds(120)).build()));
        when(jobs.findById(2L)).thenReturn(Optional.of(Job.builder().status(JobStatus.OPEN)
                .applicationDeadline(Instant.now().minusSeconds(120)).build()));
        when(jobs.findById(3L)).thenReturn(Optional.of(Job.builder().status(JobStatus.OPEN)
                .source(JobSource.ADZUNA).build()));
        when(jobs.findById(4L)).thenReturn(Optional.of(Job.builder().status(JobStatus.DRAFT).build()));

        assertThatCode(() -> access.requireOpenJob(1L)).doesNotThrowAnyException();
        for (long id : new long[]{2, 3, 4}) {
            assertThatThrownBy(() -> access.requireOpenJob(id)).isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("409");
        }
    }
}
