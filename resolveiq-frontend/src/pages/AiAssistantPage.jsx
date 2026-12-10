import { useState } from "react";
import { ragApi } from "../api/client";

const SAMPLE_QUESTIONS = [
  "Why is my Spring Boot application unable to connect to PostgreSQL?",
  "How do I troubleshoot corporate VPN connection timeouts?",
  "What are the steps to reset a locked SSO or MFA account?"
];

export function AiAssistantPage() {
  const [question, setQuestion] = useState("");
  const [history, setHistory] = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");

  const submitQuestion = async (promptText) => {
    const trimmed = promptText.trim();
    if (!trimmed) {
      setError("Please enter a technical question.");
      return;
    }

    setLoading(true);
    setError("");
    try {
      const response = await ragApi.ask(trimmed);
      setHistory((prev) => [
        {
          id: Date.now(),
          question: response.question || trimmed,
          answer: response.answer,
          sources: response.sources || [],
          aiAvailable: response.aiAvailable !== false,
          fallbackReason: response.fallbackReason || null
        },
        ...prev
      ]);
      setQuestion("");
    } catch (err) {
      setError(err.message || "Unable to reach the AI assistant.");
    } finally {
      setLoading(false);
    }
  };

  const handleSubmit = (e) => {
    e.preventDefault();
    submitQuestion(question);
  };

  return (
    <div className="page-stack narrow-page">
      <div>
        <p className="eyebrow">SPRING AI · OLLAMA · RAG</p>
        <h1>ResolveIQ AI Assistant</h1>
        <p className="subheading">
          Ask IT support questions grounded exclusively in your organization&apos;s verified
          Knowledge Base.
        </p>
      </div>

      <section className="panel">
        <form className="form-stack" onSubmit={handleSubmit}>
          <label htmlFor="ai-question">Ask a Question</label>
          <textarea
            id="ai-question"
            className="textarea-control"
            rows={4}
            placeholder="Example: Why is my Spring Boot application unable to connect to PostgreSQL?"
            value={question}
            onChange={(e) => setQuestion(e.target.value)}
            required
          />

          <div className="prompt-chips">
            {SAMPLE_QUESTIONS.map((sample) => (
              <button
                key={sample}
                type="button"
                className="chip-button"
                onClick={() => setQuestion(sample)}
              >
                {sample}
              </button>
            ))}
          </div>

          {error && (
            <div className="error-message" role="alert">
              {error}
            </div>
          )}

          <div className="form-actions">
            <button
              type="submit"
              className="primary-button"
              disabled={loading || !question.trim()}
            >
              {loading ? "Retrieving & Generating Answer..." : "Ask ResolveIQ AI"}
            </button>
          </div>
        </form>
      </section>

      {history.map((item) => (
        <section key={item.id} className="panel answer-card">
          <div className="panel-header">
            <h3>Q: {item.question}</h3>
            {!item.aiAvailable && (
              <span className="badge badge-warning">AI Model Offline · KB Fallback</span>
            )}
          </div>

          {!item.aiAvailable && item.fallbackReason && (
            <div className="error-message">{item.fallbackReason}</div>
          )}

          <div className="answer-body">{item.answer}</div>

          {item.sources.length > 0 && (
            <div className="sources-block">
              <p className="meta-label">Knowledge Base Sources Cited</p>
              <div className="sources-grid">
                {item.sources.map((src) => (
                  <div key={src.id} className="source-chip">
                    <strong>{src.title}</strong>
                    <span>
                      {src.category || "General"} · Match {src.similarity}%
                    </span>
                  </div>
                ))}
              </div>
            </div>
          )}
        </section>
      ))}
    </div>
  );
}
