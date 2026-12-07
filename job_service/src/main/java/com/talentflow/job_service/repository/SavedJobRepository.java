package com.talentflow.job_service.repository;

import com.talentflow.job_service.entities.SavedJob;
import com.talentflow.job_service.entities.JobStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface SavedJobRepository extends JpaRepository<SavedJob, Long> {
    @Query("select s from SavedJob s where s.userId = :userId and exists " +
            "(select 1 from Job j where j.id = s.jobId and j.status <> :hidden)")
    Page<SavedJob> findVisibleByUserId(Long userId, JobStatus hidden, Pageable pageable);
    List<SavedJob> findByUserId(Long userId);
    Optional<SavedJob> findByUserIdAndJobId(Long userId, Long jobId);
    boolean existsByUserIdAndJobId(Long userId, Long jobId);
}
