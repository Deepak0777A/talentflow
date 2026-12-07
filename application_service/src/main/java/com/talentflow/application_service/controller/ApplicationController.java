package com.talentflow.application_service.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import com.talentflow.application_service.dtos.ApplicationCreateDTO;
import com.talentflow.application_service.dtos.ApplicationResponseDTO;
import com.talentflow.application_service.entities.ApplicationStatus;
import com.talentflow.application_service.entities.ApplicationStageChange;
import com.talentflow.application_service.service.ApplicationAccess;
import com.talentflow.application_service.service.IApplicationService;
import com.talentflow.application_service.storage.FileStorageService;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Paths;
import java.util.List;

@RestController
@RequestMapping("/api/applications")
@RequiredArgsConstructor
public class ApplicationController {

    private final IApplicationService applicationService;
    private final FileStorageService fileStorageService;
    private final ApplicationAccess access;

    @PostMapping
    @PreAuthorize("hasRole('JOB_SEEKER')")
    public ResponseEntity<ApplicationResponseDTO> applyForJob(
            @Valid @RequestBody ApplicationCreateDTO dto,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization,
            Authentication auth) {
        access.requireAvailableJob(dto.getJobId(), authorization);
        dto.setUserId(Long.parseLong(auth.getName()));
        return ResponseEntity.status(HttpStatus.CREATED).body(applicationService.applyForJob(dto));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApplicationResponseDTO> getApplicationById(@PathVariable Long id,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization, Authentication auth) {
        return ResponseEntity.ok(authorizedApplication(id, authorization, auth));
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('JOB_SEEKER')")
    public ResponseEntity<List<ApplicationResponseDTO>> getMyApplications(Authentication auth) {
        Long userId = Long.parseLong(auth.getName());
        return ResponseEntity.ok(applicationService.getApplicationsByUser(userId));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('RECRUITER', 'ADMIN')")
    public ResponseEntity<List<ApplicationResponseDTO>> getApplicationsByJob(@RequestParam Long jobId,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
        access.requireRecruitmentAccess(jobId, authorization);
        return ResponseEntity.ok(applicationService.getApplicationsByJob(jobId));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('RECRUITER', 'ADMIN')")
    public ResponseEntity<ApplicationResponseDTO> updateStatus(
            @PathVariable Long id,
            @RequestParam ApplicationStatus status,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization,
            Authentication auth) {
        access.requireRecruitmentAccess(applicationService.getApplicationById(id).getJobId(), authorization);
        return ResponseEntity.ok(applicationService.updateStatus(id, status, Long.valueOf(auth.getName())));
    }

    @GetMapping("/{id}/history")
    public ResponseEntity<List<ApplicationStageChange>> history(@PathVariable Long id,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization, Authentication auth) {
        authorizedApplication(id, authorization, auth);
        return ResponseEntity.ok().header(HttpHeaders.CACHE_CONTROL, "no-store").body(applicationService.getStageHistory(id));
    }

    @PatchMapping("/{id}/withdraw")
    @PreAuthorize("hasRole('JOB_SEEKER')")
    public ResponseEntity<Void> withdraw(@PathVariable Long id, Authentication auth) {
        Long userId = Long.parseLong(auth.getName());
        applicationService.withdrawApplication(id, userId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping(value = "/{id}/resume", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('JOB_SEEKER')")
    public ResponseEntity<ApplicationResponseDTO> uploadResume(
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file,
            Authentication auth) {
        Long userId = Long.parseLong(auth.getName());
        return ResponseEntity.ok(applicationService.uploadResume(id, userId, file));
    }

    @GetMapping("/{id}/resume")
    public ResponseEntity<Resource> downloadResume(@PathVariable Long id,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization, Authentication auth) {
        authorizedApplication(id, authorization, auth);
        String path = applicationService.getResumePath(id, Long.valueOf(auth.getName()), true);
        Resource resource = fileStorageService.loadAsResource(path);
        String filename = Paths.get(path).getFileName().toString();
        return ResponseEntity.ok()
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(resource);
    }

    private ApplicationResponseDTO authorizedApplication(Long id, String authorization, Authentication auth) {
        ApplicationResponseDTO application = applicationService.getApplicationById(id);
        access.requireReadAccess(application, auth, authorization);
        return application;
    }
}
