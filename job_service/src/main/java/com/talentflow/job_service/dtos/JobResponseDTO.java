package com.talentflow.job_service.dtos;

import lombok.*;
import java.time.LocalDateTime;
import java.time.Instant;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class JobResponseDTO {

    private Long id;
    private String title;
    private String description;
    private Long companyId;
    private String location;
    private double minSalary;
    private double maxSalary;
    private String jobType;
    private int experienceRequired;
    private Instant applicationDeadline;
    private String status;
    private LocalDateTime createdAt;
    private List<String> skills;
    private String source;
    private String externalUrl;
    private String companyName;
}
