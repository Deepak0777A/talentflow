CREATE EXTENSION IF NOT EXISTS vector;

CREATE TABLE talentflow_job_embeddings (
    job_id BIGINT NOT NULL,
    model TEXT NOT NULL,
    source_hash CHAR(32) NOT NULL,
    embedding vector(768) NOT NULL,
    indexed_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (job_id, model)
);

CREATE INDEX talentflow_job_embeddings_cosine
    ON talentflow_job_embeddings USING hnsw (embedding vector_cosine_ops);
