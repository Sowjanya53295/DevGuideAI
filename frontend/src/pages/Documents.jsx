import { useEffect, useRef, useState } from "react";
import { Link } from "react-router-dom";
import { apiRequest } from "../services/api";

const DOMAINS = [
  { value: "TECHNOLOGY", label: "Technology" },
  { value: "EDUCATION", label: "Education" },
  { value: "CAREER", label: "Career" },
  { value: "BUSINESS_HR", label: "Business and HR" },
  { value: "GENERAL", label: "General" },
];

function formatSize(bytes) {
  if (bytes < 1024) return `${bytes} B`;
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
  return `${(bytes / (1024 * 1024)).toFixed(2)} MB`;
}

function formatDate(value) {
  return new Date(value).toLocaleString();
}

export default function Documents() {
  const [documents, setDocuments] = useState([]);
  const [domain, setDomain] = useState("TECHNOLOGY");
  const [file, setFile] = useState(null);
  const [loading, setLoading] = useState(true);
  const [uploading, setUploading] = useState(false);
  const [error, setError] = useState("");
  const [message, setMessage] = useState("");
  const [selectedText, setSelectedText] = useState(null);
  const [viewingText, setViewingText] = useState(false);
  const fileInputRef = useRef(null);

  async function loadDocuments() {
    setLoading(true);
    setError("");

    try {
      const result = await apiRequest("/documents");
      setDocuments(Array.isArray(result) ? result : []);
    } catch (err) {
      setError(err.message || "Unable to load documents.");
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    let active = true;

    apiRequest("/documents")
      .then((result) => {
        if (active) {
          setDocuments(Array.isArray(result) ? result : []);
        }
      })
      .catch((err) => {
        if (active) {
          setError(err.message || "Unable to load documents.");
        }
      })
      .finally(() => {
        if (active) {
          setLoading(false);
        }
      });

    return () => {
      active = false;
    };
  }, []);

  async function handleUpload(event) {
    event.preventDefault();

    if (!file) {
      setError("Please select a file first.");
      return;
    }

    const allowedExtensions = /\.(pdf|txt|md|markdown)$/i;

    if (!allowedExtensions.test(file.name)) {
      setError("Only PDF, TXT and Markdown files are supported.");
      return;
    }

    if (file.size > 10 * 1024 * 1024) {
      setError("File size must not exceed 10 MB.");
      return;
    }

    const formData = new FormData();
    formData.append("file", file);
    formData.append("domain", domain);

    setUploading(true);
    setError("");
    setMessage("");

    try {
      await apiRequest("/documents", {
        method: "POST",
        body: formData,
      });

      setFile(null);

      if (fileInputRef.current) {
        fileInputRef.current.value = "";
      }

      setMessage("Document uploaded and processed successfully.");
      await loadDocuments();
    } catch (err) {
      setError(err.message || "Document upload failed.");
    } finally {
      setUploading(false);
    }
  }

  async function handleViewText(id) {
    setViewingText(true);
    setError("");
    setSelectedText(null);

    try {
      const result = await apiRequest(`/documents/${id}/text`);
      setSelectedText(result);
    } catch (err) {
      setError(err.message || "Unable to retrieve extracted text.");
    } finally {
      setViewingText(false);
    }
  }

  async function handleDownload(document) {
    setError("");

    try {
      const token = localStorage.getItem("accessToken");

      const response = await fetch(
        `/api/documents/${document.id}/download`,
        {
          headers: {
            Authorization: `Bearer ${token}`,
          },
        }
      );

      if (!response.ok) {
        throw new Error("Unable to download document.");
      }

      const blob = await response.blob();
      const url = URL.createObjectURL(blob);
      const anchor = window.document.createElement("a");

      anchor.href = url;
      anchor.download = document.originalFilename;
      window.document.body.appendChild(anchor);
      anchor.click();
      anchor.remove();

      URL.revokeObjectURL(url);
    } catch (err) {
      setError(err.message || "Download failed.");
    }
  }

  async function handleDelete(document) {
    const confirmed = window.confirm(
      `Delete "${document.originalFilename}"? This action cannot be undone.`
    );

    if (!confirmed) return;

    setError("");
    setMessage("");

    try {
      await apiRequest(`/documents/${document.id}`, {
        method: "DELETE",
      });

      setDocuments((current) =>
        current.filter((item) => item.id !== document.id)
      );

      if (selectedText?.documentId === document.id) {
        setSelectedText(null);
      }

      setMessage("Document deleted successfully.");
    } catch (err) {
      setError(err.message || "Unable to delete document.");
    }
  }

  return (
    <div className="dashboard">
      <header className="topbar">
        <Link to="/dashboard" className="brand">
          <span className="brand-mark small">DG</span>
          <span>DevGuide AI</span>
        </Link>

        <Link to="/dashboard" className="secondary-button">
          Back to dashboard
        </Link>
      </header>

      <main className="dashboard-content">
        <p className="eyebrow">KNOWLEDGE MANAGEMENT</p>
        <h1>My Documents</h1>
        <p className="muted">
          Upload and manage the documents used by your AI knowledge assistant.
        </p>

        <section className="document-upload-card">
          <h2>Upload a document</h2>
          <p className="muted">
            Supported formats: PDF, TXT and Markdown. Maximum size: 10 MB.
          </p>

          <form onSubmit={handleUpload}>
            <label htmlFor="document-file">Choose document</label>
            <input
              ref={fileInputRef}
              id="document-file"
              type="file"
              accept=".pdf,.txt,.md,.markdown"
              onChange={(event) => setFile(event.target.files?.[0] || null)}
            />

            <label htmlFor="document-domain">Knowledge domain</label>
            <select
              id="document-domain"
              value={domain}
              onChange={(event) => setDomain(event.target.value)}
            >
              {DOMAINS.map((item) => (
                <option key={item.value} value={item.value}>
                  {item.label}
                </option>
              ))}
            </select>

            {file && (
              <p className="muted">
                Selected: {file.name} ({formatSize(file.size)})
              </p>
            )}

            <button
              className="primary-button"
              type="submit"
              disabled={uploading || !file}
            >
              {uploading ? "Uploading and processing..." : "Upload document"}
            </button>
          </form>
        </section>

        {error && <div className="error-message">{error}</div>}
        {message && <div className="success-message">{message}</div>}

        <section className="document-list-section">
          <div className="document-section-heading">
            <div>
              <h2>Uploaded documents</h2>
              <p className="muted">
                {documents.length} document(s) in your workspace
              </p>
            </div>

            <button
              className="secondary-button"
              onClick={loadDocuments}
              disabled={loading}
            >
              Refresh
            </button>
          </div>

          {loading ? (
            <p className="muted">Loading documents...</p>
          ) : documents.length === 0 ? (
            <div className="empty-documents">
              <h3>No documents uploaded yet</h3>
              <p>Upload your first document to start building your knowledge base.</p>
            </div>
          ) : (
            <div className="document-list">
              {documents.map((document) => (
                <article className="document-card" key={document.id}>
                  <div className="document-info">
                    <h3>{document.originalFilename}</h3>
                    <p>
                      Domain: {document.domain.replace("_", " ")}
                    </p>
                    <p>
                      Size: {formatSize(document.fileSize)}
                    </p>
                    <p>
                      Uploaded: {formatDate(document.uploadedAt)}
                    </p>
                    <span className={`status-label ${document.status.toLowerCase()}`}>
                      {document.status}
                    </span>
                  </div>

                  <div className="document-actions">
                    <button
                      className="secondary-button"
                      onClick={() => handleViewText(document.id)}
                    >
                      View text
                    </button>

                    <button
                      className="secondary-button"
                      onClick={() => handleDownload(document)}
                    >
                      Download
                    </button>

                    <button
                      className="delete-button"
                      onClick={() => handleDelete(document)}
                    >
                      Delete
                    </button>
                  </div>
                </article>
              ))}
            </div>
          )}
        </section>

        {viewingText && (
          <p className="muted">Loading extracted text...</p>
        )}

        {selectedText && (
          <section className="extracted-text-card">
            <div className="document-section-heading">
              <div>
                <h2>{selectedText.filename}</h2>
                <p className="muted">
                  {selectedText.characterCount} extracted characters
                </p>
              </div>

              <button
                className="secondary-button"
                onClick={() => setSelectedText(null)}
              >
                Close
              </button>
            </div>

            <pre>{selectedText.extractedText}</pre>
          </section>
        )}
      </main>
    </div>
  );
}