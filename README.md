# 🧠 PDF Q&A System

A full-stack application that allows users to upload a PDF document and ask natural language questions based on its content using vector embeddings and semantic search. Built with **Spring Boot**, **React (Vite)**, **pgvector**, and **modern AI embedding models**.

---

## 📸 Demo

![Demo](./assets/demo.gif) <!-- You can capture your app using a screen recorder and link it here -->

---

## ✨ Features

- 📄 Upload any PDF document
- 🔍 Extracts text and stores embedding vectors in PostgreSQL (with `pgvector`)
- 💬 Ask questions and receive AI-generated answers using semantic similarity
- 🔄 Session-based conversations using `conversationId`
- 🔁 Reuse past session IDs or generate new ones
- 📋 Copy & reuse conversation IDs for continuity
- ✅ Simple, clean, responsive UI built in React + Vite

---

## 🛠️ Tech Stack

| Layer       | Technology                     |
|------------|---------------------------------|
| Frontend   | React (Vite), Axios, Vanilla CSS |
| Backend    | Spring Boot, Spring AI, Apache Tika |
| Embeddings | HuggingFace model (e.g., `intfloat/e5-small-v2`) |
| Vector DB  | PostgreSQL with `pgvector` extension |
| Language   | Java 17                         |

---

## 📂 Project Structure

📁 embeddingpdf-frontend
├── src/
│ ├── App.jsx
│ ├── App.css
│ └── main.jsx
└── public/
└── vite.svg

📁 embeddingpdf-backend
├── controller/
│ └── PdfController.java
├── service/
│ └── PdfStorageService.java
├── config/
│ └── EmbeddingConfig.java
└── application.properties 


---

## ⚙️ Setup Instructions

### 🧠 Prerequisites

- Node.js v18+
- Java 17+ (e.g., Amazon Corretto or OpenJDK)
- PostgreSQL with `pgvector` extension
- [HuggingFace Embedding Model](https://huggingface.co/intfloat/e5-small-v2) (ONNX or Spring AI compatible)

---

### 🔧 Backend Setup (Spring Boot)

cd embeddingpdf-backend
./mvnw clean install
./mvnw spring-boot:run


Configure application.properties:
spring.datasource.url=jdbc:postgresql://localhost:5432/pdf_db
spring.datasource.username=youruser
spring.datasource.password=yourpass
vectorstore.pgvector.table-name=pdf_embeddings


Ensure pgvector is installed:
CREATE EXTENSION IF NOT EXISTS vector;
⚛️ Frontend Setup (React + Vite)
bash
Copy
Edit
cd embeddingpdf-frontend
npm install
npm run dev
Vite will launch the frontend on: http://localhost:5173

🔌 API Endpoints
POST /api/pdf/upload
Uploads and processes a PDF.

Request:

Multipart File file

Response:
PDF uploaded and stored successfully.

GET /api/pdf/ask?question=...&conversationId=...
Asks a question from the PDF's content.

question (required)

conversationId (optional) – Auto-generated if blank

Response Format:

vbnet
Copy
Edit
Conversation ID: 2ae6e181-d87e-4609-bfd7-c78b15825990
Response: The answer based on the context...
🧪 Sample Usage
Upload a file.

Ask: "What is Artificial Intelligence?"

View the response.

Save your Conversation ID and use it in the next session to continue the thread.

🧠 Future Enhancements
🧾 Multi-PDF support

📚 Chat history persistence

🌐 OAuth login with session linking

💬 Typing animation for answers

📄 Stream answers with SSE or WebSockets

🧑‍💻 Author
Ansh Thapliyal
Associate Software Developer - Coditas

📄 License
MIT License — Feel free to use and modify for academic and personal projects.
