# Gemini architecture

Use Gemini Developer API through Spring AI for text, structured output, résumé analysis, interview preparation, retrieval-augmented answers, and embeddings. Reuse the existing `GEMINI_API_KEY` backend environment variable. Chat and embedding model identifiers are deployment settings. Do not include key values in frontend configuration, logs, fixtures, or source control.

The Job Service owns structured drafting, candidate interview preparation, résumé analysis, public-job retrieval, and the career assistant. The drafting response is validated before the editable text is returned. Interview practice uses the selected open job and the candidate's self-selected experience level. The career assistant uses up to four open listings and validates cited job IDs against those listings. The browser retains one previous question while the career page is open.

Résumé extraction runs within the Job Service for text-based PDF and DOCX files up to 2 MB. The candidate can edit the preview or paste text. Analysis requires explicit consent before the reviewed text goes to Gemini. The server masks common email addresses, URLs, and phone numbers. The structured result is validated and editable in the browser for the duration of the page. These routes use `Cache-Control: no-store`. [Apache PDFBox documentation](https://pdfbox.apache.org/3.0/getting-started.html)

Candidate-facing job matching uses listed skills and optional years of relevant experience. With consent, Gemini embeds the skill keywords for retrieval from the same pgvector index used for search. Exact skill lookup works with Gemini disabled. Scores use the percentage of listed skills matched. If the candidate provides years of experience, skill coverage contributes 75 points and meeting the listed experience requirement contributes 25. Scores are for candidate guidance. The matching request sends skill keywords to the embedder and keeps experience and the résumé contents within the application.

The current protections include bounded inputs, validated outputs, a configurable SDK timeout, a circuit breaker, and process-local quotas of five operations per minute per principal and thirty per minute per Job Service instance. Generation makes one attempt. Embeddings retry once with a short delay on HTTP 503 and have an eight-second timeout ceiling per attempt. Request metrics include latency, rejections, and outcomes. [Google Gen AI Java retry options](https://googleapis.github.io/java-genai/javadoc/com/google/genai/types/HttpRetryOptions.html)

Jobs are indexed in batches of up to twelve and only when new, changed, or missing for the current model. Closed, expired, and deleted jobs are excluded from retrieval and pruned by the scheduled indexer. Corpus and query embeddings use their respective Gemini retrieval task types. Switching to a different compatible 768-dimensional model builds a separate index by model while keyword search remains available. Multi-instance coordination and token-budget accounting remain pending.

| Environment variable | Purpose |
| --- | --- |
| `SPRING_AI_MODEL_CHAT` | Use `google-genai` to enable generation. Defaults to `none` |
| `GEMINI_API_KEY` | Backend-only key shared by chat and embedding calls |
| `GEMINI_CHAT_MODEL` | Defaults to `gemini-3.1-flash-lite` |
| `GEMINI_EMBEDDING_MODEL` | Defaults to `gemini-embedding-001` with 768 output dimensions |
| `GEMINI_TIMEOUT_MS` | Defaults to `20000` |
| `TALENTFLOW_VECTOR_ENABLED` | Enables the optional vector migration and indexer. Defaults to `false` |
