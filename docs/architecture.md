# Architecture

## Components

| Component | Where | Role |
|---|---|---|
| React client | `embeddingpdf-frontend/` | Upload form, question box, conversation-ID handling. Calls the backend on `localhost:8080`. |
| `PdfController` | `controller/` | `POST /api/pdf/upload` and `GET /api/pdf/ask`. CORS allows the Vite dev server (`localhost:5173`). |
| `PdfStorageService` | `service/` | The whole pipeline: extraction, chunking, embedding, storage, retrieval and the chat call. |
| `MyTokenTextSplitter` | `config/` | Wraps Spring AI's `TokenTextSplitter` with the chunking settings used here. |
| PostgreSQL + pgvector | external | Stores chunk vectors (`documents` table) and chat memory. |
| Embedding model | in-process | `intfloat/e5-small-v2` (ONNX), loaded by Spring AI Transformers. |
| Chat model | external | Any OpenAI-compatible API, configured by environment variables. |

## Ingestion (upload)

1. **Extract:** Apache Tika's `AutoDetectParser` reads the uploaded file into plain text (up to 10 MB).
2. **Wrap:** the text becomes a Spring AI `Document` with metadata: `source` (the file name) and `timestamp`.
3. **Chunk:** `TokenTextSplitter` splits it into chunks of about 512 tokens (minimum 250 characters per chunk,
   at most 10,000 chunks, separators kept).
4. **Embed and store:** `vectorStore.add(chunks)` embeds each chunk with e5-small-v2 (384 dimensions) and writes
   it to pgvector. The store uses an HNSW index with cosine distance, and the schema is created at start-up.

## Answering (ask)

1. The controller uses the given conversation ID or generates a new UUID.
2. The question is added to a **message-window chat memory** (the last 6 messages) backed by a JDBC repository.
3. Spring AI's `ChatClient` sends the request with:
   - a **system prompt** that restricts answers to the provided context and memory, requires a fixed reply
     when the answer isn't in the document, and forbids speculation;
   - `QuestionAnswerAdvisor`, which retrieves the most similar chunks from pgvector and adds them as context;
   - `VectorStoreChatMemoryAdvisor`, which brings in relevant earlier messages from the conversation;
   - `SimpleLoggerAdvisor`, which logs prompts and responses at debug level.
4. Any `<think>…</think>` block (from reasoning models) is removed, the answer is saved to chat memory, and it is
   returned with the conversation ID.

## Design notes and limits

- Retrieval searches across **all** uploaded documents. Each chunk carries its `source` file name, so limiting
  a question to one document would only need a filter expression on `source`.
- Running the embedding model in-process avoids an external embedding API and keeps document text local. Only
  the retrieved chunks and the question are sent to the chat model.
- The `/ask` response is plain text, which keeps the client simple; structured JSON would be the next step.
