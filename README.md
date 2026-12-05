# DevGuide AI – Multi-Domain AI Knowledge Assistant

DevGuide AI is a document-grounded AI knowledge assistant. Users can upload documents, organize them by domain, and ask natural-language questions about their uploaded content.

The application uses Retrieval-Augmented Generation (RAG) to retrieve relevant document chunks from PostgreSQL with pgvector and generate answers using Google's Gemini models. Answers include references to the source documents.

## Key Features

- User registration and login with JWT authentication.
- Secure, user-specific document management.
- PDF, TXT and Markdown document uploads.
- Maximum upload size of 10 MB.
- PDF and text document extraction.
- Automatic text cleaning and overlapping chunking.
- Gemini embedding generation.
- Vector storage and similarity search using PostgreSQL and pgvector.
- RAG-based question answering using Gemini.
- Source references in AI-generated answers.
- Domain-based document filtering.
- React-based user interface.
- Document preview, download and deletion.
- Ownership checks to prevent cross-user document access.

## Supported Knowledge Domains

| Domain | Description |
|---|---|
| TECHNOLOGY | Programming and software development |
| EDUCATION | Learning materials and educational content |
| CAREER | Resumes, interviews and employment |
| BUSINESS_HR | Business operations and human resources |
| GENERAL | General-purpose documents |

## Technology Stack

### Backend
- Java 21
- Spring Boot 4.2.0
- Spring AI 2.1.0
- Spring Security and JWT
- Spring Data JPA / Hibernate
- Apache PDFBox
- Maven Wrapper

### Frontend
- React 19
- Vite 8
- React Router
- React Markdown
- JavaScript and CSS

### Database and AI
- PostgreSQL 17
- pgvector 0.8.7
- Google Gemini API
- Gemini embedding model: gemini-embedding-001
- Gemini chat model: gemini-3.5-flash-lite
