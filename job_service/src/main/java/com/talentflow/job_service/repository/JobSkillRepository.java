package com.talentflow.job_service.repository;

import com.talentflow.job_service.entities.JobSkill;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface JobSkillRepository extends JpaRepository<JobSkill, Long> {
    List<JobSkill> findByJobId(Long jobId);
    List<JobSkill> findByJobIdInOrderById(List<Long> jobIds);
    void deleteByJobId(Long jobId);
}
