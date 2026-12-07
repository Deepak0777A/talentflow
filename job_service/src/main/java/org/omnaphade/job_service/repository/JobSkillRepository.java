package org.omnaphade.job_service.repository;

import org.omnaphade.job_service.entities.JobSkill;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface JobSkillRepository extends JpaRepository<JobSkill, Long> {
    List<JobSkill> findByJobId(Long jobId);
    List<JobSkill> findByJobIdInOrderById(List<Long> jobIds);
    void deleteByJobId(Long jobId);
}
