package com.talentflow.application_service.entities;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

public enum ApplicationStatus {
    APPLIED,
    SCREENING,
    SHORTLISTED,
    TECHNICAL_INTERVIEW,
    HR_INTERVIEW,
    FINAL_REVIEW,
    OFFER_RELEASED,
    HIRED,
    REJECTED,
    WITHDRAWN;

    private Set<ApplicationStatus> allowedTransitions = Collections.emptySet();

    static {
        APPLIED.allowedTransitions = EnumSet.of(SCREENING, SHORTLISTED, REJECTED);
        SCREENING.allowedTransitions = EnumSet.of(SHORTLISTED, REJECTED);
        SHORTLISTED.allowedTransitions = EnumSet.of(TECHNICAL_INTERVIEW, HR_INTERVIEW, HIRED, REJECTED);
        TECHNICAL_INTERVIEW.allowedTransitions = EnumSet.of(HR_INTERVIEW, FINAL_REVIEW, REJECTED);
        HR_INTERVIEW.allowedTransitions = EnumSet.of(FINAL_REVIEW, REJECTED);
        FINAL_REVIEW.allowedTransitions = EnumSet.of(OFFER_RELEASED, REJECTED);
        OFFER_RELEASED.allowedTransitions = EnumSet.of(HIRED, REJECTED);
        HIRED.allowedTransitions = EnumSet.noneOf(ApplicationStatus.class);
        REJECTED.allowedTransitions = EnumSet.noneOf(ApplicationStatus.class);
        WITHDRAWN.allowedTransitions = EnumSet.noneOf(ApplicationStatus.class);
    }

    public boolean canTransitionTo(ApplicationStatus next) {
        return this.allowedTransitions.contains(next);
    }

    public Set<ApplicationStatus> getAllowedTransitions() {
        return Collections.unmodifiableSet(allowedTransitions);
    }
}
