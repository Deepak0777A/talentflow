package com.talentflow.job_service.controller;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import com.talentflow.job_service.security.JwtUtil;
import com.talentflow.job_service.security.SecurityConfig;
import com.talentflow.job_service.service.GeminiRequests;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(JobDescriptionController.class)
@Import({ SecurityConfig.class, JwtUtil.class, GeminiRequests.class, JobDescriptionControllerTest.Metrics.class })
class JobDescriptionControllerTest {

    private static final String ENDPOINT = "/api/jobs/ai/description";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private ChatModel chat;

    @Test
    @WithMockUser(roles = "RECRUITER")
    void returnsAnEditableDraft() throws Exception {
        when(chat.call(any(SystemMessage.class), any(UserMessage.class)))
                .thenReturn("""
                        {"description":"Build accessible web applications.","responsibilities":[],"qualifications":["React"]}
                        """);

        mvc.perform(post(ENDPOINT).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Frontend Engineer","skills":"React, accessibility"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").value("Build accessible web applications.\n\nQualifications\n- React"))
                .andExpect(jsonPath("$.qualifications[0]").value("React"));
    }

    @Test
    @WithMockUser(roles = "JOB_SEEKER")
    void deniesCandidatesWithoutCallingGemini() throws Exception {
        mvc.perform(post(ENDPOINT).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Frontend Engineer"}
                                """))
                .andExpect(status().isForbidden());

        verifyNoInteractions(chat);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void rejectsABlankTitleWithoutCallingGemini() throws Exception {
        mvc.perform(post(ENDPOINT).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":" "}
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(chat);
    }

    @Test
    @WithMockUser(username = "malformed", roles = "RECRUITER")
    void invalidStructuredResponseDoesNotBecomeADraft() throws Exception {
        when(chat.call(any(SystemMessage.class), any(UserMessage.class)))
                .thenReturn("""
                        {"description":"Incomplete"}
                        """);
        mvc.perform(post(ENDPOINT).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Engineer\"}"))
                .andExpect(status().isServiceUnavailable());
    }

    @TestConfiguration
    static class Metrics {
        @Bean
        MeterRegistry meterRegistry() {
            return new SimpleMeterRegistry();
        }
    }
}
