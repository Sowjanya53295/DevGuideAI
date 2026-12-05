import { useState } from "react";
import ReactMarkdown from "react-markdown";
import { Link } from "react-router-dom";
import { apiRequest } from "../services/api";

const DOMAINS = [
  { value: "TECHNOLOGY", label: "Technology" },
  { value: "EDUCATION", label: "Education" },
  { value: "CAREER", label: "Career" },
  { value: "BUSINESS_HR", label: "Business and HR" },
  { value: "GENERAL", label: "General" },
];

export default function Chat() {
  const [question, setQuestion] = useState("");
  const [domain, setDomain] = useState("TECHNOLOGY");
  const [messages, setMessages] = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");

  async function handleSubmit(event) {
    event.preventDefault();

    const trimmedQuestion = question.trim();

    if (!trimmedQuestion || loading) {
      return;
    }

    setError("");
    setLoading(true);
    setMessages((current) => [
      ...current,
      {
        id: `${Date.now()}-question`,
        type: "question",
        text: trimmedQuestion,
        domain,
      },
    ]);
    setQuestion("");

    try {
      const response = await apiRequest("/chat/ask", {
        method: "POST",
        body: JSON.stringify({
          question: trimmedQuestion,
          domain,
        }),
      });

      setMessages((current) => [
        ...current,
        {
          id: `${Date.now()}-answer`,
          type: "answer",
          text: response?.answer || "The assistant returned an empty answer.",
          sources: Array.isArray(response?.sources) ? response.sources : [],
          retrievedChunks: response?.retrievedChunks ?? 0,
        },
      ]);
    } catch (err) {
      setError(err.message || "Unable to get an answer. Please try again.");
    } finally {
      setLoading(false);
    }
  }

  return (
    <div className="dashboard">
      <header className="topbar">
        <div className="brand">
          <span className="brand-mark small">DG</span>
          <span>DevGuide AI</span>
        </div>

        <nav className="chat-nav">
          <Link to="/dashboard">Back to dashboard</Link>
          <Link to="/documents">My Documents</Link>
        </nav>
      </header>

      <main className="chat-page">
        <div className="chat-heading">
          <p className="eyebrow">YOUR KNOWLEDGE ASSISTANT</p>
          <h1>Ask your documents</h1>
          <p className="muted">
            Ask questions and get answers based on the documents in your
            knowledge base.
          </p>
        </div>

        <section className="chat-panel">
          <div className="chat-messages" aria-live="polite">
            {messages.length === 0 && (
              <div className="chat-empty">
                <div className="feature-icon">AI</div>
                <h2>What would you like to know?</h2>
                <p>
                  Choose a domain, then ask a question. Answers are generated
                  using relevant content from your uploaded documents.
                </p>
                <p className="chat-example">
                  Example: What is Java and how is Spring Boot used in backend
                  development?
                </p>
              </div>
            )}

            {messages.map((message) =>
              message.type === "question" ? (
                <article className="chat-message question-message" key={message.id}>
                  <span className="message-label">YOU</span>
                  <p>{message.text}</p>
                  <span className="message-domain">
                    {DOMAINS.find((item) => item.value === message.domain)?.label}
                  </span>
                </article>
              ) : (
                <article className="chat-message answer-message" key={message.id}>
                  <span className="message-label">DEVGUIDE AI</span>
                  <div className="answer-text">
  <ReactMarkdown>
    {message.text.replace(/\\([*_\-#])/g, "$1")}
  </ReactMarkdown>
</div>

                  {message.sources.length > 0 ? (
                    <div className="source-section">
                      <h3>Sources</h3>
                      <p className="source-count">
                        {message.sources.length} source(s) ·{" "}
                        {message.retrievedChunks} retrieved chunk(s)
                      </p>
                      <div className="source-list">
                        {message.sources.map((source, index) => (
                          <div
                            className="source-item"
                            key={`${source.documentId}-${source.chunkIndex}-${index}`}
                          >
                            <strong>
                              {source.citation || `[S${index + 1}]`}{" "}
                              {source.filename || "Uploaded document"}
                            </strong>
                            <span>
                              {source.domain?.replace("_", " ") || "General"}
                              {source.chunkIndex !== undefined &&
                                ` · Chunk ${source.chunkIndex}`}
                            </span>
                          </div>
                        ))}
                      </div>
                    </div>
                  ) : (
                    <p className="no-sources">
                      No source documents were returned for this answer.
                    </p>
                  )}
                </article>
              )
            )}

            {loading && (
              <div className="chat-loading" role="status">
                <span className="loading-dot" />
                Searching your documents and generating an answer...
              </div>
            )}
          </div>

          {error && (
            <div className="chat-error" role="alert">
              {error}
            </div>
          )}

          <form className="chat-form" onSubmit={handleSubmit}>
            <label htmlFor="chat-domain">Knowledge domain</label>
            <select
              id="chat-domain"
              value={domain}
              onChange={(event) => setDomain(event.target.value)}
              disabled={loading}
            >
              {DOMAINS.map((item) => (
                <option value={item.value} key={item.value}>
                  {item.label}
                </option>
              ))}
            </select>

            <label htmlFor="chat-question">Your question</label>
            <textarea
              id="chat-question"
              value={question}
              onChange={(event) => setQuestion(event.target.value)}
              placeholder="Ask a question about your uploaded documents..."
              rows={3}
              maxLength={2000}
              disabled={loading}
              required
            />

            <div className="chat-form-footer">
              <span>{question.length}/2000 characters</span>
              <button
                className="primary-button"
                type="submit"
                disabled={loading || !question.trim()}
              >
                {loading ? "Thinking..." : "Ask DevGuide AI"}
              </button>
            </div>
          </form>
        </section>
      </main>
    </div>
  );
}