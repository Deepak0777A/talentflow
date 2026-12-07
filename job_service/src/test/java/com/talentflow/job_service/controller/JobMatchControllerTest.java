package com.talentflow.job_service.controller;

import org.junit.jupiter.api.Test;
import com.talentflow.job_service.dtos.JobResponseDTO;
import com.talentflow.job_service.service.JobDiscovery;
import org.springframework.security.core.Authentication;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

class JobMatchControllerTest {
    private final JobDiscovery discovery = mock(JobDiscovery.class);
    private final JobMatchController controller = new JobMatchController(discovery);
    private final Authentication auth = mock(Authentication.class);

    @Test
    void scoreComparesUniqueListedSkillsAndYearsWithoutGeminiByDefault() {
        var first = job(1L, 3, "JAVA", " Java ", "PostgreSQL");
        var second = job(2L, 1, "Java");
        when(discovery.matchingSkills(List.of("java"))).thenReturn(List.of(first, second));

        var result = controller.match(new JobMatchController.MatchRequest(List.of("java", "Java"), 2, false), auth).getBody();

        assertThat(result.mode()).isEqualTo("skills");
        assertThat(result.jobs()).extracting(JobMatchController.Match::id).containsExactly(2L, 1L);
        assertThat(result.jobs()).extracting(JobMatchController.Match::score).containsExactly(100, 38);
        assertThat(result.jobs().getLast().missingSkills()).containsExactly("postgresql");
    }

    @Test
    void sendsOnlySkillKeywordsForOptInSemanticRetrievalAndSkipsFallbackWhenItWorks() {
        when(auth.getName()).thenReturn("2");
        when(discovery.semantic("2", "java, sql", null, null, null, null))
                .thenReturn(List.of(job(1L, 4, "SQL", "Java")));

        var result = controller.match(new JobMatchController.MatchRequest(List.of("Java", "SQL"), null, true), auth).getBody();

        assertThat(result.mode()).isEqualTo("semantic");
        assertThat(result.jobs().getFirst().score()).isEqualTo(100);
        assertThat(result.jobs().getFirst().meetsExperience()).isNull();
        org.mockito.Mockito.verify(discovery).semantic("2", "java, sql", null, null, null, null);
        verifyNoMoreInteractions(discovery);
    }

    private static JobResponseDTO job(long id, int required, String... skills) {
        return JobResponseDTO.builder().id(id).title("Backend engineering").experienceRequired(required)
                .skills(List.of(skills)).build();
    }
}
