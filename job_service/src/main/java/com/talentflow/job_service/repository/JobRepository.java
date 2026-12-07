package com.talentflow.job_service.repository;

import com.talentflow.job_service.entities.Job;
import com.talentflow.job_service.entities.JobSource;
import com.talentflow.job_service.entities.JobStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface JobRepository extends JpaRepository<Job, Long> {
    List<Job> findByStatus(JobStatus status);
    Page<Job> findByStatusNot(JobStatus status, Pageable pageable);
    Page<Job> findByCompanyIdAndStatusNot(Long companyId, JobStatus status, Pageable pageable);
    List<Job> findByCreatedBy(Long createdBy);
    Optional<Job> findBySourceAndExternalId(JobSource source, String externalId);

    @Query("""
            select j.id from Job j join JobSkill s on s.jobId = j.id
             where j.status = :status and (j.applicationDeadline is null or j.applicationDeadline > CURRENT_TIMESTAMP)
               and lower(trim(s.skillName)) in :skills
             group by j.id order by count(distinct lower(trim(s.skillName))) desc, j.id desc
            """)
    List<Long> findByMatchingSkills(@Param("status") JobStatus status, @Param("skills") List<String> skills,
                                    Pageable pageable);

    @Query("SELECT j FROM Job j WHERE j.status = :status AND " +
           "(j.applicationDeadline IS NULL OR j.applicationDeadline > CURRENT_TIMESTAMP) AND " +
           "(:keyword IS NULL OR LOWER(j.title) LIKE LOWER(CONCAT('%', CAST(:keyword AS string), '%')) OR LOWER(j.description) LIKE LOWER(CONCAT('%', CAST(:keyword AS string), '%'))) AND " +
           "(:location IS NULL OR LOWER(j.location) LIKE LOWER(CONCAT('%', CAST(:location AS string), '%'))) AND " +
           "(:jobType IS NULL OR j.jobType = CAST(:jobType AS string)) AND " +
           "(:minSalary IS NULL OR j.salaryMin >= :minSalary) AND " +
           "(:maxExperience IS NULL OR j.experienceRequired <= :maxExperience)")
       Page<Job> searchJobs(@Param("status") JobStatus status,
                                           @Param("keyword") String keyword,
                                           @Param("location") String location,
                                           @Param("jobType") String jobType,
                                           @Param("minSalary") Double minSalary,
                                           @Param("maxExperience") Integer maxExperience,
                                           Pageable pageable);
}
