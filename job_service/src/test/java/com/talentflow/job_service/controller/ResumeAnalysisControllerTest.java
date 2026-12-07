package com.talentflow.job_service.controller;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import com.talentflow.job_service.security.JwtUtil;
import com.talentflow.job_service.security.SecurityConfig;
import com.talentflow.job_service.service.GeminiRequests;
import com.talentflow.job_service.service.ResumeText;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ResumeAnalysisController.class)
@Import({SecurityConfig.class, JwtUtil.class, GeminiRequests.class, ResumeText.class, JobDescriptionControllerTest.Metrics.class})
class ResumeAnalysisControllerTest {
    private static final String ENDPOINT = "/api/jobs/ai/resume";
    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private ChatModel chat;

    @Test
    @WithMockUser(roles = "JOB_SEEKER")
    void extractsTextFromPdfWithoutCallingGemini() throws Exception {
        var bytes = new ByteArrayOutputStream();
        try (var document = new PDDocument()) {
            var page = new PDPage();
            document.addPage(page);
            try (var stream = new PDPageContentStream(document, page)) {
                stream.beginText();
                stream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                stream.newLineAtOffset(20, 600);
                stream.showText("Java developer, contact candidate@example.com");
                stream.endText();
            }
            document.save(bytes);
        }

        mvc.perform(multipart(ENDPOINT + "/text")
                        .file(new MockMultipartFile("file", "resume.pdf", "application/pdf", bytes.toByteArray())))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.text").value("Java developer, contact [email removed]"));
        verifyNoInteractions(chat);
    }

    @Test
    @WithMockUser(roles = "JOB_SEEKER")
    void extractsTextFromDocxWithoutCallingGemini() throws Exception {
        var bytes = new ByteArrayOutputStream();
        try (var zip = new ZipOutputStream(bytes)) {
            zip.putNextEntry(new ZipEntry("word/document.xml"));
            zip.write("""
                    <w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
                      <w:body><w:p><w:r><w:t>PostgreSQL and Spring Boot</w:t></w:r></w:p></w:body>
                    </w:document>
                    """.getBytes(StandardCharsets.UTF_8));
        }

        mvc.perform(multipart(ENDPOINT + "/text").file(new MockMultipartFile("file", "resume.docx",
                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document", bytes.toByteArray())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.text").value("PostgreSQL and Spring Boot"));
        verifyNoInteractions(chat);
    }

    @Test
    @WithMockUser(roles = "JOB_SEEKER")
    void rejectsRequestsWithoutConsentAndMalformedUploads() throws Exception {
        mvc.perform(post(ENDPOINT + "/analysis").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"Java developer\",\"consent\":false}"))
                .andExpect(status().isBadRequest());
        mvc.perform(multipart(ENDPOINT + "/text").file(new MockMultipartFile("file", "resume.pdf",
                        "application/pdf", "just text".getBytes(StandardCharsets.UTF_8))))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(chat);
    }

    @Test
    @WithMockUser(roles = "RECRUITER")
    void recruitersCannotAnalyseCandidateResumes() throws Exception {
        mvc.perform(post(ENDPOINT + "/analysis").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"Java developer\",\"consent\":true}"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(chat);
    }

    @Test
    @WithMockUser(roles = "JOB_SEEKER")
    void returnsValidatedAnalysisAndRedactsContactDetailsBeforeCallingGemini() throws Exception {
        when(chat.call(any(SystemMessage.class), any(UserMessage.class))).thenReturn("""
                {"summary":"Java developer","skills":["Java"],"experience":[],"education":[],"projects":[],"certifications":[]}
                """);
        mvc.perform(post(ENDPOINT + "/analysis").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"text":"Java developer candidate@example.com +91 98765 43210 https://example.com","consent":true}
                                """))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.skills[0]").value("Java"));
        var input = ArgumentCaptor.forClass(UserMessage.class);
        verify(chat).call(any(SystemMessage.class), input.capture());
        assertThat(input.getValue().getText()).isEqualTo("Java developer [email removed] [phone removed] [link removed]");
    }

    @Test
    @WithMockUser(username = "malformed", roles = "JOB_SEEKER")
    void rejectsInvalidModelOutput() throws Exception {
        when(chat.call(any(SystemMessage.class), any(UserMessage.class))).thenReturn("{\"summary\":\"Unstructured result\"}");
        mvc.perform(post(ENDPOINT + "/analysis").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"Java developer\",\"consent\":true}"))
                .andExpect(status().isServiceUnavailable());
    }
}
