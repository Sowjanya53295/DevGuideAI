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

## Installation and Setup

### Prerequisites

- Java 21
- Node.js 20.19+ or 22.12+
- npm
- PostgreSQL 17
- pgvector extension
- Google Gemini API key

### 1. Clone the Repository

```bash
git clone https://github.com/Sowjanya53295/DevGuideAI.git
cd DevGuideAI
```

### 2. Create the Database

Execute in PostgreSQL:

```sql
CREATE DATABASE devguide_ai;
```

Connect to devguide_ai and execute:

```sql
CREATE EXTENSION IF NOT EXISTS vector;
```

### 3. Configure Environment Variables

| Variable | Purpose |
|---|---|
| DEVGUIDE_DB_PASSWORD | PostgreSQL password |
| DEVGUIDE_JWT_SECRET | Base64-encoded JWT signing secret |
| GOOGLE_API_KEY | Google Gemini API key |

Never commit actual credentials or API keys to GitHub.

### 4. Run the Backend

```powershell
cd C:\DevGuideAI\backend
.\mvnw.cmd spring-boot:run
```

Backend URL: http://localhost:9080

Health check: http://localhost:9080/api/health

### 5. Run the Frontend

Open another PowerShell window:

```powershell
cd C:\DevGuideAI\frontend
npm install
npm run dev
```

Frontend URL: http://localhost:5173

## API Documentation

Base URL: http://localhost:9080

Protected endpoints require:
Authorization: Bearer <accessToken>

### Authentication APIs

| Method | Endpoint | Description |
|---|---|---|
| POST | /api/auth/register | Register a user |
| POST | /api/auth/login | Authenticate a user |
| GET | /api/auth/me | Get current user profile |

#### Register

POST /api/auth/register

Request body:

```json
{
  "fullName": "Test User",
  "email": "user@example.com",
  "password": "YourSecurePassword123"
}
```

Successful response: 201 Created.

#### Login

POST /api/auth/login

Request body:

```json
{
  "email": "user@example.com",
  "password": "YourSecurePassword123"
}
```

Successful response: 200 OK.

Response includes accessToken, tokenType, expiresIn, id, fullName, email and role.

### Document APIs

| Method | Endpoint | Description |
|---|---|---|
| POST | /api/documents | Upload a document |
| GET | /api/documents | List user's documents |
| GET | /api/documents/{id} | Get document metadata |
| GET | /api/documents/{id}/text | Get extracted text |
| GET | /api/documents/{id}/download | Download original document |
| DELETE | /api/documents/{id} | Delete a document |

All document endpoints require authentication.

#### Upload Document

POST /api/documents

Content-Type: multipart/form-data

- file: Required PDF, TXT or Markdown file.
- domain: Optional knowledge domain.
- Maximum file size: 10 MB.

Successful response: 201 Created.

### Chat API

#### Ask a Question

POST /api/chat/ask

Requires authentication.

Request body:

```json
{
  "question": "Explain the main concepts in my uploaded document.",
  "domain": "TECHNOLOGY"
}
```

Supported domains: TECHNOLOGY, EDUCATION, CAREER, BUSINESS_HR and GENERAL.

Response contains:

- answer: Generated answer.
- sources: Referenced document chunks.
- retrievedChunks: Number of retrieved chunks.

Each source includes documentId, filename, domain, chunkIndex and citation.

### Health API

GET /api/health

No authentication required. Returns application health status.

## Security

- Stateless authentication using JWT.
- Passwords are hashed using BCrypt.
- Protected endpoints require a valid Bearer token.
- Document access is restricted to the authenticated owner.
- RAG retrieval is isolated by user ownership.
- File uploads are restricted by supported format and size.
- Sensitive configuration is provided through environment variables.

## Testing

Backend tests: 54 tests passed.

Run backend tests with:
```powershell
.\mvnw.cmd clean test
```

Frontend checks:

```powershell
npm run lint
npm run build
```

## Current Limitations

- OCR for scanned PDFs is not implemented.
- Chat conversation history is not persisted.
- No administrator dashboard is included.
- The application has not been deployed publicly.

## Future Enhancements

- Add OCR support for scanned documents.
- Add persistent conversation history.
- Improve retrieval evaluation and relevance tuning.
- Add deployment and monitoring.
- Review production-grade token storage and security.

## Repository

GitHub: https://github.com/Sowjanya53295/DevGuideAI

## Application Screenshots

### Login
![Login](screenshots/login.png)

### Registration
![Registration](screenshots/register.png)

### Dashboard
![Dashboard](screenshots/dashboard.png)

### Document Upload
![Document Upload](screenshots/docs.png)

### Uploaded Documents
![Uploaded Documents](screenshots/documents.png)

### Chat
![Chat](screenshots/chat.png)

### Education Domain
![Education Domain](screenshots/education.png)

### Business and HR Domain
![Business and HR Domain](screenshots/hr.png)
