import { Link } from "react-router-dom";
import { useAuth } from "../context/useAuth";

export default function Dashboard() {
  const { user, logout } = useAuth();

  return (
    <div className="dashboard">
      <header className="topbar">
        <div className="brand">
          <span className="brand-mark small">DG</span>
          <span>DevGuide AI</span>
        </div>

        <div className="account-area">
          <span>{user?.fullName || user?.email}</span>
          <button className="secondary-button" onClick={logout}>
            Sign out
          </button>
        </div>
      </header>

      <main className="dashboard-content">
        <p className="eyebrow">YOUR WORKSPACE</p>
        <h1>Welcome, {user?.fullName || "there"}!</h1>
        <p className="muted">
          Your multi-domain AI knowledge assistant is ready.
        </p>

        <section className="feature-grid">
          <article className="feature-card">
            <div className="feature-icon">01</div>
            <h2>My Documents</h2>
            <p>Upload, organize and manage your knowledge documents.</p>
            <Link className="feature-link" to="/documents">
              Open My Documents
            </Link>
          </article>

          <article className="feature-card">
            <div className="feature-icon">02</div>
            <h2>AI Assistant</h2>
            <p>Ask questions and receive answers grounded in your documents.</p>
            <Link className="feature-link" to="/chat">
              Open AI Assistant
            </Link>
          </article>

          <article className="feature-card">
            <div className="feature-icon">03</div>
            <h2>Knowledge Domains</h2>
            <p>Technology, Education, Career, Business and HR, and General.</p>
            <span className="coming-soon">
              Select a domain when uploading or asking questions
            </span>
          </article>
        </section>

        <section className="account-card">
          <h2>Account information</h2>
          <p><strong>Name:</strong> {user?.fullName}</p>
          <p><strong>Email:</strong> {user?.email}</p>
          <p><strong>Role:</strong> {user?.role}</p>
        </section>
      </main>
    </div>
  );
}