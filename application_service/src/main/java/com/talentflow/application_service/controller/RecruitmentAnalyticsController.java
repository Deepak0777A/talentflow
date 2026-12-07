package com.talentflow.application_service.controller;

import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import com.talentflow.application_service.service.ApplicationAccess;
import com.talentflow.application_service.service.RecruitmentAnalytics;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/applications/analytics")
@PreAuthorize("hasAnyRole('RECRUITER', 'ADMIN')")
@RequiredArgsConstructor
public class RecruitmentAnalyticsController {
    private final ApplicationAccess access;
    private final RecruitmentAnalytics analytics;

    @GetMapping("/jobs/{jobId}")
    public ResponseEntity<RecruitmentAnalytics.Report> report(
            @PathVariable @Positive long jobId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
        access.requireRecruitmentAccess(jobId, authorization);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(analytics.report(jobId, from, to));
    }

    @GetMapping("/jobs/{jobId}/csv")
    public ResponseEntity<String> csv(
            @PathVariable @Positive long jobId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
        access.requireRecruitmentAccess(jobId, authorization);
        var report = analytics.report(jobId, from, to);
        var csv = new StringBuilder("metric,value\r\n");
        report.reached().forEach((stage, count) -> csv.append(stage.name()).append(',').append(count).append("\r\n"));
        csv.append("hire_rate_percent,").append(report.hireRate()).append("\r\n")
                .append("time_to_hire_sample,").append(report.timeToHireSample()).append("\r\n")
                .append("average_days_to_hire,");
        if (report.averageDaysToHire() != null) {
            csv.append(report.averageDaysToHire());
        }
        csv.append("\r\n");
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"job-" + jobId + "-funnel.csv\"")
                .contentType(MediaType.parseMediaType("text/csv")).body(csv.toString());
    }
}
