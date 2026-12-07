package com.talentflow.auth_service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void register_withValidData_returns200() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                        "email", "test@example.com",
                        "password", "password123",
                        "role", "JOB_SEEKER"
                ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").exists())
                .andExpect(jsonPath("$.refreshToken").exists())
                .andExpect(jsonPath("$.role").value("JOB_SEEKER"));
    }

    @Test
    void login_withInvalidCredentials_returns404() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                        "email", "nonexistent@example.com",
                        "password", "wrongpassword"
                ))))
                .andExpect(status().isNotFound());
    }

    @Test
    void register_withInvalidEmail_returns400() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                        "email", "not-an-email",
                        "password", "password123",
                        "role", "JOB_SEEKER"
                ))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void refreshTokenRotatesAndLogoutRevokesTheReplacement() throws Exception {
        String payload = objectMapper.writeValueAsString(Map.of(
                "email", UUID.randomUUID() + "@example.test",
                "password", "password123",
                "role", "JOB_SEEKER"));
        var registration = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isOk()).andReturn();
        String original = objectMapper.readTree(registration.getResponse().getContentAsString())
                .get("refreshToken").asText();

        var rotation = mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON).content(refreshBody(original)))
                .andExpect(status().isOk()).andReturn();
        String replacement = objectMapper.readTree(rotation.getResponse().getContentAsString())
                .get("refreshToken").asText();
        assertThat(replacement).isNotEqualTo(original);
        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON).content(refreshBody(original)))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/auth/logout")
                        .contentType(MediaType.APPLICATION_JSON).content(refreshBody(replacement)))
                .andExpect(status().isNoContent());
        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON).content(refreshBody(replacement)))
                .andExpect(status().isUnauthorized());
    }

    private String refreshBody(String token) throws Exception {
        return objectMapper.writeValueAsString(Map.of("refreshToken", token));
    }
}
