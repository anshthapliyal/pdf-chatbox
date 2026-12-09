# Configuration

Secrets and environment-specific values are read from environment variables. For local development, copy
`.env.example` to `.env` in the project root; the backend loads it at start-up if it exists (via
`dotenv-java`), and `.env` is git-ignored.

| Variable | Required | Description |
|---|---|---|
| `DB_URL` | No | JDBC URL. Defaults to `jdbc:postgresql://localhost:5432/pdf_qa`. |
| `DB_USERNAME` | Yes | Database user |
| `DB_PASSWORD` | Yes | Database password |
| `OPENAI_API_KEY` | Yes | API key for the chat model provider |
| `OPENAI_BASE_URL` | Yes | Base URL of an OpenAI-compatible API, e.g. `https://api.openai.com` or another provider's compatible endpoint |
| `OPENAI_MODEL` | Yes | Chat model name offered by that provider |

Other settings in `src/main/resources/application.properties`:

| Property | Value | Notes |
|---|---|---|
| `spring.servlet.multipart.max-file-size` | `10MB` | Largest PDF accepted |
| `spring.ai.vectorstore.pgvector.dimension` | `384` | Must match the embedding model |
| `spring.ai.vectorstore.pgvector.index-type` | `HNSW` | Approximate nearest-neighbour index |
| `spring.ai.vectorstore.pgvector.distance-type` | `COSINE_DISTANCE` | Similarity metric |
| `spring.ai.vectorstore.pgvector.table-name` | `documents` | Table for chunk vectors |
| `spring.ai.embedding.transformer.onnx.modelUri` | e5-small-v2 ONNX model | Downloaded from Hugging Face on first start |
| `spring.ai.openai.chat.options.temperature` | `0.6` | Lower it for more literal answers |

Prompt and response logging (`spring.ai.chat.*observations*`, `SimpleLoggerAdvisor` at `DEBUG`) is on for
development. Turn it off before running anywhere shared, because it logs document excerpts and questions.
