package com.talentflow.application_service.entities;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Table(name = "application_stage_history")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ApplicationStageChange {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long applicationId;
    @Enumerated(EnumType.STRING)
    private ApplicationStatus previousStatus;
    @Enumerated(EnumType.STRING)
    private ApplicationStatus nextStatus;
    @JsonIgnore
    private Long actorUserId;
    private Instant occurredAt;

    public ApplicationStageChange(Long applicationId, ApplicationStatus previousStatus, ApplicationStatus nextStatus,
                                  Long actorUserId) {
        this.applicationId = applicationId;
        this.previousStatus = previousStatus;
        this.nextStatus = nextStatus;
        this.actorUserId = actorUserId;
        this.occurredAt = Instant.now();
    }
}
