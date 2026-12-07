package com.talentflow.notification_service.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/notifications/preferences")
@PreAuthorize("isAuthenticated()")
@RequiredArgsConstructor
public class NotificationPreferencesController {
    private final JdbcClient jdbc;

    @GetMapping
    public ResponseEntity<Preferences> get(Authentication auth) {
        boolean enabled = jdbc.sql("""
                select job_alerts_visible from notification_preferences where user_id = :userId
                """).param("userId", Long.parseLong(auth.getName())).query(Boolean.class).optional().orElse(true);
        return response(new Preferences(enabled));
    }

    @PutMapping
    public ResponseEntity<Preferences> update(Authentication auth, @Valid @RequestBody Preferences preferences) {
        jdbc.sql("""
                insert into notification_preferences (user_id, job_alerts_visible)
                values (:userId, :visible)
                on conflict (user_id) do update set job_alerts_visible = excluded.job_alerts_visible
                """).param("userId", Long.parseLong(auth.getName())).param("visible", preferences.jobAlertsVisible()).update();
        return response(preferences);
    }

    private static ResponseEntity<Preferences> response(Preferences preferences) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(preferences);
    }

    public record Preferences(@NotNull Boolean jobAlertsVisible) {}
}
