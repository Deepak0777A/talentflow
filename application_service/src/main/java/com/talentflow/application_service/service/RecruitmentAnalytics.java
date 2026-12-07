package com.talentflow.application_service.service;

import lombok.RequiredArgsConstructor;
import com.talentflow.application_service.entities.ApplicationStatus;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.EnumMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class RecruitmentAnalytics {
    private final JdbcClient jdbc;

    public Report report(long jobId, LocalDate from, LocalDate to) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The start date must be on or before the end date");
        }

        var rows = jdbc.sql("""
                with cohort as (
                    select id, status from applications
                    where job_id = :jobId
                      and (cast(:fromDate as date) is null or applied_at >= cast(:fromDate as date))
                      and (cast(:toDate as date) is null or applied_at < cast(:toDate as date) + interval '1 day')
                ), reached as (
                    select id, 'APPLIED' as stage from cohort
                    union
                    select id, status from cohort where status is not null
                    union
                    select h.application_id, h.next_status from application_stage_history h
                    join cohort c on c.id = h.application_id
                ), durations as (
                    select min(h.occurred_at) filter (where h.next_status = 'APPLIED') as applied,
                           min(h.occurred_at) filter (where h.next_status = 'HIRED') as hired
                    from application_stage_history h join cohort c on c.id = h.application_id
                    group by h.application_id
                ), hiring as (
                    select count(*) as sample,
                           cast(avg(extract(epoch from (hired - applied)) / 86400) as double precision) as days
                    from durations where hired >= applied
                )
                select counts.stage, counts.reached, hiring.sample, hiring.days
                from hiring left join (
                    select stage, count(*) as reached from reached group by stage
                ) counts on true
                """)
                .param("jobId", jobId).param("fromDate", from).param("toDate", to)
                .query((row, index) -> new StageCount(row.getString("stage"), row.getLong("reached"),
                        row.getLong("sample"), row.getObject("days", Double.class)))
                .list();
        var counts = new EnumMap<ApplicationStatus, Long>(ApplicationStatus.class);
        for (ApplicationStatus stage : ApplicationStatus.values()) {
            counts.put(stage, 0L);
        }
        for (var row : rows) {
            if (row.stage() != null) {
                counts.put(ApplicationStatus.valueOf(row.stage()), row.reached());
            }
        }
        long total = counts.get(ApplicationStatus.APPLIED);
        double conversion = total == 0 ? 0 : 100.0 * counts.get(ApplicationStatus.HIRED) / total;
        return new Report(total, counts, conversion, rows.getFirst().sample(), rows.getFirst().days());
    }

    private record StageCount(String stage, long reached, long sample, Double days) {}

    public record Report(long applications, Map<ApplicationStatus, Long> reached,
                         double hireRate, long timeToHireSample, Double averageDaysToHire) {}
}
