package com.talentflow.job_service.service;

import com.talentflow.job_service.config.GeminiConfiguration;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.google.genai.text.GoogleGenAiTextEmbeddingOptions;
import org.springframework.ai.google.genai.text.GoogleGenAiTextEmbeddingOptions.TaskType;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;

@Service
@ConditionalOnProperty(name = "talentflow.ai.vector.enabled", havingValue = "true")
public class JobVectorIndex {
    private static final int BATCH_SIZE = 12;
    private static final String OPEN_JOBS = """
            select j.id, j.location, j.job_type, j.experience_required, j.salary_min,
                   left(concat_ws(' ', j.title, j.description, j.location, j.job_type,
                                    j.company_name, j.experience_required,
                                    (select string_agg(s.skill_name, ', ' order by s.skill_name)
                                     from job_skills s where s.job_id = j.id)), 4000) as content
              from jobs j where j.status = 'OPEN'
                   and (j.application_deadline is null or j.application_deadline > now())
            """;

    private final JdbcClient jdbc;
    private final ObjectProvider<EmbeddingModel> models;
    private final GeminiRequests gemini;
    private final String model;

    public JobVectorIndex(JdbcClient jdbc, ObjectProvider<EmbeddingModel> models, GeminiRequests gemini,
                          @Value("${spring.ai.google.genai.embedding.text.options.model}") String model) {
        this.jdbc = jdbc;
        this.models = models;
        this.gemini = gemini;
        this.model = model;
    }

    public List<Long> search(String principal, String query, String location, String jobType,
                             Integer maxExperience, Double minSalary) {
        if (models.getIfAvailable() == null || !hasIndex()) {
            return List.of();
        }
        String vector = embed(principal, "job_query_embedding", List.of(query), TaskType.RETRIEVAL_QUERY).getFirst();
        return jdbc.sql("""
                with open_jobs as (%s)
                select e.job_id
                  from talentflow_job_embeddings e join open_jobs j on j.id = e.job_id
                 where e.model = :model and e.source_hash = md5(j.content)
                   and (:location = '' or coalesce(j.location, '') ilike ('%%' || :location || '%%'))
                   and (:jobType = '' or j.job_type = :jobType)
                   and (:experience < 0 or j.experience_required <= :experience)
                   and (:salary < 0 or j.salary_min >= :salary)
                 order by e.embedding <=> cast(:vector as vector)
                 limit 20
                """.formatted(OPEN_JOBS))
                .param("model", model).param("location", location == null ? "" : location.strip())
                .param("jobType", jobType == null ? "" : jobType)
                .param("experience", maxExperience == null ? -1 : maxExperience)
                .param("salary", minSalary == null ? -1.0 : minSalary)
                .param("vector", vector).query(Long.class).list();
    }

    @Scheduled(fixedDelayString = "${talentflow.ai.vector.index-delay-ms:300000}",
               initialDelayString = "${talentflow.ai.vector.index-delay-ms:300000}")
    void refreshIndex() {
        jdbc.sql("""
                delete from talentflow_job_embeddings e
                 where not exists (select 1 from jobs j where j.id = e.job_id and j.status = 'OPEN'
                   and (j.application_deadline is null or j.application_deadline > now()))
                """).update();
        if (models.getIfAvailable() == null) {
            return;
        }
        List<IndexEntry> jobs = jdbc.sql("""
                with open_jobs as (%s)
                select j.id, j.content, md5(j.content) as hash
                  from open_jobs j
                  left join talentflow_job_embeddings e on e.job_id = j.id and e.model = :model
                 where e.job_id is null or e.source_hash <> md5(j.content)
                 order by j.id limit :batchSize
                """.formatted(OPEN_JOBS))
                .param("model", model).param("batchSize", BATCH_SIZE)
                .query((row, index) -> new IndexEntry(row.getLong("id"), row.getString("content"), row.getString("hash")))
                .list();
        if (jobs.isEmpty()) {
            return;
        }
        List<String> vectors;
        try {
            vectors = embed("indexer", "job_index_embedding", jobs.stream().map(IndexEntry::content).toList(),
                    TaskType.RETRIEVAL_DOCUMENT);
        } catch (GeminiRequests.Failure ex) {
            return;
        }
        for (int i = 0; i < jobs.size(); i++) {
            IndexEntry job = jobs.get(i);
            jdbc.sql("""
                    insert into talentflow_job_embeddings(job_id, model, source_hash, embedding)
                    values (:id, :model, :hash, cast(:vector as vector))
                    on conflict (job_id, model) do update
                    set source_hash = excluded.source_hash, embedding = excluded.embedding, indexed_at = now()
                    """).param("id", job.id()).param("model", model).param("hash", job.hash())
                    .param("vector", vectors.get(i)).update();
        }
    }

    private boolean hasIndex() {
        return jdbc.sql("""
                select exists (select 1 from talentflow_job_embeddings where model = :model)
                """).param("model", model).query(Boolean.class).single();
    }

    private List<String> embed(String principal, String operation, List<String> input, TaskType taskType) {
        var options = GoogleGenAiTextEmbeddingOptions.builder().model(model).taskType(taskType)
                .dimensions(GeminiConfiguration.EMBEDDING_DIMENSIONS).build();
        return gemini.call(principal, operation, () -> {
            var results = models.getObject().call(new EmbeddingRequest(input, options)).getResults();
            if (results.size() != input.size()) {
                throw GeminiRequests.unavailable();
            }
            return results.stream().map(result -> vectorValue(result.getOutput())).toList();
        });
    }

    private static String vectorValue(float[] vector) {
        if (vector == null || vector.length != GeminiConfiguration.EMBEDDING_DIMENSIONS) {
            throw GeminiRequests.unavailable();
        }
        for (float value : vector) {
            if (!Float.isFinite(value)) {
                throw GeminiRequests.unavailable();
            }
        }
        return Arrays.toString(vector);
    }

    private record IndexEntry(long id, String content, String hash) {
    }
}
