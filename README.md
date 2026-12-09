# PDF Q&A: Chat with Your Documents

A full-stack retrieval-augmented generation (RAG) application. Upload a PDF and ask questions about it in
plain language: the backend extracts and chunks the text, embeds each chunk with a local embedding model,
stores the vectors in PostgreSQL with **pgvector**, and answers questions with an LLM grounded in the most
relevant chunks. Conversations keep their own memory, so follow-up questions work.

> Built as a training project during my internship at **Coditas** (2025) and shared with permission.

## Features

- **PDF ingestion:** text extraction with Apache Tika (up to 10 MB), split into token-sized chunks.
- **Local embeddings:** the `intfloat/e5-small-v2` model runs in-process through Spring AI Transformers
  (ONNX). No embedding API calls are needed.
- **Vector search:** chunks are stored in PostgreSQL with pgvector, using an HNSW index and cosine distance.
- **Grounded answers:** Spring AI's `QuestionAnswerAdvisor` adds the most similar chunks to the prompt, and
  the system prompt tells the model to answer only from that context and to say when it can't.
- **Conversation memory:** each conversation has an ID; recent messages are kept in a JDBC chat-memory
  repository and in the vector store, so follow-up questions keep their context.
- **Any OpenAI-compatible LLM:** the chat model, base URL and key are configurable. Reasoning blocks
  (`<think>…</think>`) from reasoning models are stripped from answers.
- **React frontend** (Vite) for uploading files, asking questions and reusing conversation IDs.

## Tech stack

| Layer | Technology |
|---|---|
| Backend | Java 17, Spring Boot 3.5, Spring AI 1.0 |
| Document parsing | Apache Tika |
| Embeddings | `intfloat/e5-small-v2` (384 dimensions) via Spring AI Transformers / ONNX |
| Vector store | PostgreSQL + pgvector (HNSW, cosine distance) |
| LLM | Any OpenAI-compatible chat API |
| Frontend | React 19, Vite 7, Axios |

## How it works

```mermaid
flowchart LR
    subgraph Ingest["Upload: POST /api/pdf/upload"]
        PDF["PDF"] --> TIKA["Extract text<br/>(Apache Tika)"] --> SPLIT["Split into chunks<br/>(512 tokens)"] --> EMB["Embed chunks<br/>(e5-small-v2)"] --> PG[("pgvector")]
    end
    subgraph Ask["Ask: GET /api/pdf/ask"]
        Q["Question +<br/>conversation ID"] --> RET["Retrieve similar chunks"] --> LLM["LLM with system prompt,<br/>context and memory"] --> A["Answer"]
    end
    PG -.-> RET
```

More detail in [docs/architecture.md](docs/architecture.md).

## Getting started

### Prerequisites

- Java 17+ and Node.js 18+
- PostgreSQL with the [pgvector](https://github.com/pgvector/pgvector) extension available
- An API key for an OpenAI-compatible chat model

### 1. Database

```sql
CREATE DATABASE pdf_qa;
\c pdf_qa
CREATE EXTENSION IF NOT EXISTS vector;
```

The vector table and the chat-memory table are created automatically on first start.

### 2. Backend (port 8080)

```bash
git clone https://github.com/anshthapliyal/pdf-chatbox.git
cd pdf-chatbox
cp .env.example .env          # then fill in the values (see docs/configuration.md)
./mvnw spring-boot:run        # Windows: mvnw.cmd spring-boot:run
```

On first start the embedding model and tokenizer are downloaded from Hugging Face.

### 3. Frontend (port 5173)

```bash
cd embeddingpdf-frontend
npm install
npm run dev
```

Open http://localhost:5173, upload a PDF and start asking questions.

## API

| Method | Path | Parameters | Response |
|---|---|---|---|
| `POST` | `/api/pdf/upload` | `file` (multipart PDF) | Confirmation message |
| `GET` | `/api/pdf/ask` | `question` (required), `conversationId` (optional), `forceNewId` (optional, default `false`) | `Conversation ID: <id>` followed by `Response: <answer>` |

Leave `conversationId` empty (or set `forceNewId=true`) to start a new conversation. Pass the returned ID to
continue it.

```bash
curl -F "file=@document.pdf" http://localhost:8080/api/pdf/upload
curl "http://localhost:8080/api/pdf/ask?question=What%20is%20this%20document%20about%3F"
```

## Project structure

```
├── src/main/java/com/anshthapliyal/pdfqa
│   ├── config/       Text splitter and .env loading
│   ├── controller/   REST endpoints (upload, ask)
│   └── service/      Extraction, chunking, embedding, retrieval and chat
├── src/main/resources/application.properties
└── embeddingpdf-frontend/   React + Vite client
```

## Possible improvements

- Restrict answers to a chosen document (chunks already carry their file name as metadata)
- Stream answers with server-sent events
- Return structured JSON from `/ask` instead of plain text
- Add integration tests with Testcontainers (PostgreSQL + pgvector)
