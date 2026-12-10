import { useState } from "react";
import { useNavigate } from "react-router-dom";
import { ticketsApi } from "../api/client";
import { useToast } from "../context/useToast";

export function CreateTicketPage() {
  const navigate = useNavigate();
  const toast = useToast();

  const [title, setTitle] = useState("");
  const [description, setDescription] = useState("");
  const [priority, setPriority] = useState("MEDIUM");
  const [category, setCategory] = useState("Software");
  const [error, setError] = useState("");
  const [submitting, setSubmitting] = useState(false);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError("");

    if (!title.trim()) {
      setError("Ticket title is required.");
      return;
    }
    if (title.trim().length > 150) {
      setError("Ticket title cannot exceed 150 characters.");
      return;
    }
    if (!description.trim()) {
      setError("Ticket description is required.");
      return;
    }

    setSubmitting(true);
    try {
      const created = await ticketsApi.create({
        title: title.trim(),
        description: description.trim(),
        priority,
        category
      });
      toast.success(`Ticket #${created.id} created. AI analysis queued.`);
      navigate(`/tickets/${created.id}`);
    } catch (err) {
      setError(err.message || "Failed to create support ticket.");
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="page-stack narrow-page">
      <div>
        <p className="eyebrow">NEW SUPPORT REQUEST</p>
        <h1>Create Support Ticket</h1>
        <p className="subheading">
          Describe your IT issue clearly. Your ticket is saved immediately and analyzed asynchronously
          by ResolveIQ AI.
        </p>
      </div>

      <form className="panel form-stack" onSubmit={handleSubmit} noValidate>
        <div className="field-group">
          <label htmlFor="ticket-title">Issue Summary *</label>
          <input
            id="ticket-title"
            type="text"
            className="input-control"
            placeholder="e.g., Unable to connect to corporate VPN from macOS"
            maxLength={150}
            value={title}
            onChange={(e) => setTitle(e.target.value)}
            required
          />
          <small className="field-hint">{title.length}/150 characters</small>
        </div>

        <div className="two-col-grid">
          <div className="field-group">
            <label htmlFor="ticket-category">Category</label>
            <select
              id="ticket-category"
              className="select-control"
              value={category}
              onChange={(e) => setCategory(e.target.value)}
            >
              <option value="Software">Software</option>
              <option value="Hardware">Hardware</option>
              <option value="Network">Network</option>
              <option value="Security">Security</option>
              <option value="Database">Database</option>
              <option value="Access">Access &amp; Identity</option>
              <option value="Other">Other</option>
            </select>
          </div>

          <div className="field-group">
            <label htmlFor="ticket-priority">Priority</label>
            <select
              id="ticket-priority"
              className="select-control"
              value={priority}
              onChange={(e) => setPriority(e.target.value)}
            >
              <option value="LOW">Low — Minor inconvenience</option>
              <option value="MEDIUM">Medium — Normal business impact</option>
              <option value="HIGH">High — Urgent blocker</option>
              <option value="CRITICAL">Critical — System outage</option>
            </select>
          </div>
        </div>

        <div className="field-group">
          <label htmlFor="ticket-description">Detailed Description *</label>
          <textarea
            id="ticket-description"
            className="textarea-control"
            rows={6}
            placeholder="Include error messages, steps to reproduce, affected systems, and when the issue started..."
            value={description}
            onChange={(e) => setDescription(e.target.value)}
            required
          />
        </div>

        {error && (
          <div className="error-message" role="alert">
            {error}
          </div>
        )}

        <div className="form-actions">
          <button
            type="button"
            className="secondary-button"
            onClick={() => navigate("/tickets")}
            disabled={submitting}
          >
            Cancel
          </button>
          <button type="submit" className="primary-button" disabled={submitting}>
            {submitting ? "Submitting Ticket..." : "Submit Support Ticket"}
          </button>
        </div>
      </form>
    </div>
  );
}
