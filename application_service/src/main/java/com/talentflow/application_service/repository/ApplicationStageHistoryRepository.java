package com.talentflow.application_service.repository;

import com.talentflow.application_service.entities.ApplicationStageChange;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ApplicationStageHistoryRepository extends JpaRepository<ApplicationStageChange, Long> {
    List<ApplicationStageChange> findByApplicationIdOrderByIdAsc(Long applicationId);
}
