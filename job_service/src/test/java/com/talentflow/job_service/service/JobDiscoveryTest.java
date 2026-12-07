package com.talentflow.job_service.service;

import org.junit.jupiter.api.Test;
import com.talentflow.job_service.entities.Job;
import com.talentflow.job_service.entities.JobStatus;
import com.talentflow.job_service.repository.JobRepository;
import com.talentflow.job_service.repository.JobSkillRepository;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class JobDiscoveryTest {
    @Test
    void unavailableGeminiFallsBackToKeywordWithAllFilters() {
        JobRepository repository = mock(JobRepository.class);
        JobVectorIndex index = mock(JobVectorIndex.class);
        StaticListableBeanFactory beans = new StaticListableBeanFactory();
        beans.addBean("index", index);
        JobDiscovery discovery = new JobDiscovery(beans.getBeanProvider(JobVectorIndex.class), repository,
                mock(JobSkillRepository.class));
        when(index.search("3", "Java", "Remote", "FULL_TIME", 2, 50.0))
                .thenThrow(GeminiRequests.unavailable());
        when(repository.searchJobs(eq(JobStatus.OPEN), eq("Java"), eq("Remote"), eq("FULL_TIME"),
                eq(50.0), eq(2), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(Job.builder().id(42L).title("Java engineer").build())));

        var result = discovery.search("3", "Java", "Remote", "FULL_TIME", 2, 50.0);

        assertThat(result.mode()).isEqualTo("keyword");
        assertThat(result.jobs()).hasSize(1);
        assertThat(result.jobs().getFirst().getId()).isEqualTo(42L);
    }
}
