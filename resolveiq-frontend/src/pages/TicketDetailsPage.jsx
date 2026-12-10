import { useEffect, useState } from "react";
import { Link, useNavigate, useParams } from "react-router-dom";
import {
  aiApi,
  assignmentsApi,
  commentsApi,
  historyApi,
  ticketsApi
} from "../api/client";
import { ConfirmDialog } from "../components/ConfirmDialog";
import { AiStatusBadge, PriorityBadge, StatusBadge } from "../components/StatusBadge";
import { useAuth } from "../context/useAuth";
import { useToast } from "../context/useToast";
import { formatDate } from "../utils/format";

const NEXT_STATUS = {
  NEW: "ASSIGNED",
  ASSIGNED: "IN_PROGRESS",
  IN_PROGRESS: "RESOLVED",
  RESOLVED: "CLOSED",
  CLOSED: null
};

export function TicketDetailsPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const { user } = useAuth();
  const toast = useToast();

  const [ticket, setTicket] = useState(null);
  const [comments, setComments] = useState([]);
  const [history, setHistory] = useState([]);
  const [assignments, setAssignments] = useState([]);
  const [analysis, setAnalysis] = useState(null);
  const [similarTickets, setSimilarTickets] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  // Edit ticket state (Employee creator or Admin)
  const [editing, setEditing] = useState(false);
  const [editTitle, setEditTitle] = useState("");
  const [editDescription, setEditDescription] = useState("");
  const [editPriority, setEditPriority] = useState("MEDIUM");
  const [editCategory, setEditCategory] = useState("");
  const [savingEdit, setSavingEdit] = useState(false);

  // Comment state
  const [commentText, setCommentText] = useState("");
  const [postingComment, setPostingComment] = useState(false);

  // Status transition state
  const [resolutionNotes, setResolutionNotes] = useState("");
  const [updatingStatus, setUpdatingStatus] = useState(false);

  // AI retry state
  const [retryingAi, setRetryingAi] = useState(false);

  // Delete confirm state
  const [confirmDelete, setConfirmDelete] = useState(false);
  const [deleting, setDeleting] = useState(false);

  useEffect(() => {
    let cancelled = false;
    async function fetchTicketBundle() {
      try {
        const ticketData = await ticketsApi.getById(id);
        if (cancelled) return;
        setTicket(ticketData);
        setEditTitle(ticketData.title);
        setEditDescription(ticketData.description);
        setEditPriority(ticketData.priority || "MEDIUM");
        setEditCategory(ticketData.category || "");
        setResolutionNotes(ticketData.resolutionNotes || "");
        setError("");

        const [commentsRes, historyRes, assignmentsRes, analysisRes, similarRes] =
          await Promise.allSettled([
            commentsApi.listByTicket(id),
            historyApi.listByTicket(id),
            assignmentsApi.historyByTicket(id),
            aiApi.getAnalysis(id),
            aiApi.similarTickets(id)
          ]);

        if (cancelled) return;
        setComments(commentsRes.status === "fulfilled" ? commentsRes.value || [] : []);
        setHistory(historyRes.status === "fulfilled" ? historyRes.value || [] : []);
        setAssignments(assignmentsRes.status === "fulfilled" ? assignmentsRes.value || [] : []);
        setAnalysis(analysisRes.status === "fulfilled" ? analysisRes.value : null);
        setSimilarTickets(similarRes.status === "fulfilled" ? similarRes.value || [] : []);
      } catch (err) {
        if (!cancelled) setError(err.message || "Failed to load ticket details.");
      } finally {
        if (!cancelled) setLoading(false);
      }
    }
    fetchTicketBundle();
    return () => {
      cancelled = true;
    };
  }, [id]);

  const isAdmin = user?.role === "ADMIN";
  const isEngineer = user?.role === "SUPPORT_ENGINEER";
  const isCreator = user?.id === ticket?.createdById;
  const canEditDetails =
    isAdmin ||
    (isCreator && ticket?.status !== "RESOLVED" && ticket?.status !== "CLOSED");
  const canChangeStatus =
    isAdmin || (isEngineer && ticket?.assignedToId === user?.id);
  const nextStatus = ticket ? NEXT_STATUS[ticket.status] : null;

  const handleSaveEdit = async (e) => {
    e.preventDefault();
    if (!editTitle.trim() || !editDescription.trim()) {
      toast.error("Title and description are required.");
      return;
    }
    setSavingEdit(true);
    try {
      const updated = await ticketsApi.update(id, {
        title: editTitle.trim(),
        description: editDescription.trim(),
        priority: editPriority,
        category: editCategory.trim() || null
      });
      setTicket(updated);
      setEditing(false);
      toast.success("Ticket updated successfully.");
      const updatedHistory = await historyApi.listByTicket(id);
      setHistory(updatedHistory || []);
    } catch (err) {
      toast.error(err.message || "Could not update ticket.");
    } finally {
      setSavingEdit(false);
    }
  };

  const handleStatusTransition = async (targetStatus) => {
    setUpdatingStatus(true);
    try {
      const updated = await ticketsApi.updateStatus(id, {
        status: targetStatus,
        resolutionNotes: resolutionNotes.trim() || null
      });
      setTicket(updated);
      toast.success(`Ticket status moved to ${targetStatus}.`);
      const updatedHistory = await historyApi.listByTicket(id);
      setHistory(updatedHistory || []);
    } catch (err) {
      toast.error(err.message || "Failed to update ticket status.");
    } finally {
      setUpdatingStatus(false);
    }
  };

  const handleAddComment = async (e) => {
    e.preventDefault();
    if (!commentText.trim()) return;
    setPostingComment(true);
    try {
      await commentsApi.add({
        ticketId: Number(id),
        comment: commentText.trim()
      });
      setCommentText("");
      toast.success("Comment posted.");
      const [updatedComments, updatedHistory] = await Promise.all([
        commentsApi.listByTicket(id),
        historyApi.listByTicket(id)
      ]);
      setComments(updatedComments || []);
      setHistory(updatedHistory || []);
    } catch (err) {
      toast.error(err.message || "Failed to add comment.");
    } finally {
      setPostingComment(false);
    }
  };

  const handleRetryAi = async () => {
    setRetryingAi(true);
    try {
      const res = await aiApi.retryAnalysis(id);
      setAnalysis(res);
      if (res.status === "COMPLETED") {
        toast.success("AI ticket analysis completed.");
      } else {
        toast.error(res.errorMessage || "AI service is still unavailable.");
      }
    } catch (err) {
      toast.error(err.message || "Failed to run AI analysis.");
    } finally {
      setRetryingAi(false);
    }
  };

  const handleDelete = async () => {
    setDeleting(true);
    try {
      await ticketsApi.remove(id);
      toast.success(`Ticket #${id} deleted.`);
      navigate("/tickets", { replace: true });
    } catch (err) {
      toast.error(err.message || "Failed to delete ticket.");
      setDeleting(false);
      setConfirmDelete(false);
    }
  };

  if (loading) {
    return (
      <div className="panel loading-panel">
        <div className="spinner" />
        <p>Loading ticket #{id}...</p>
      </div>
    );
  }

  if (error || !ticket) {
    return (
      <div className="panel empty-state">
        <h2>Unable to open ticket</h2>
        <p>{error || "Ticket not found."}</p>
        <Link to="/tickets" className="primary-button button-link">
          ← Back to Tickets
        </Link>
      </div>
    );
  }

  return (
    <div className="page-stack">
      <div className="page-header-row">
        <div>
          <Link to="/tickets" className="text-link">
            ← Back to Tickets
          </Link>
          <div className="ticket-title-row">
            <h1>
              #{ticket.id} · {ticket.title}
            </h1>
            <StatusBadge status={ticket.status} />
            <PriorityBadge priority={ticket.priority} />
          </div>
          <p className="subheading">
            Created by {ticket.createdByName || "Unknown"} on {formatDate(ticket.createdAt)}
            {ticket.category ? ` · Category: ${ticket.category}` : ""}
          </p>
        </div>

        <div className="action-row">
          {canEditDetails && !editing && (
            <button
              type="button"
              className="secondary-button"
              onClick={() => setEditing(true)}
            >
              Edit Ticket
            </button>
          )}
          {isAdmin && (
            <Link
              to={`/admin/assignments?ticketId=${ticket.id}`}
              className="secondary-button button-link"
            >
              Assign Engineer
            </Link>
          )}
          {isAdmin && (
            <button
              type="button"
              className="danger-button"
              onClick={() => setConfirmDelete(true)}
            >
              Delete Ticket
            </button>
          )}
        </div>
      </div>

      <div className="detail-grid">
        <div className="detail-main">
          <section className="panel">
            {editing ? (
              <form className="form-stack" onSubmit={handleSaveEdit}>
                <h3>Edit Ticket Details</h3>
                <div className="field-group">
                  <label htmlFor="edit-title">Title</label>
                  <input
                    id="edit-title"
                    className="input-control"
                    value={editTitle}
                    onChange={(e) => setEditTitle(e.target.value)}
                    maxLength={150}
                    required
                  />
                </div>
                <div className="two-col-grid">
                  <div className="field-group">
                    <label htmlFor="edit-priority">Priority</label>
                    <select
                      id="edit-priority"
                      className="select-control"
                      value={editPriority}
                      onChange={(e) => setEditPriority(e.target.value)}
                    >
                      <option value="LOW">LOW</option>
                      <option value="MEDIUM">MEDIUM</option>
                      <option value="HIGH">HIGH</option>
                      <option value="CRITICAL">CRITICAL</option>
                    </select>
                  </div>
                  <div className="field-group">
                    <label htmlFor="edit-category">Category</label>
                    <input
                      id="edit-category"
                      className="input-control"
                      value={editCategory}
                      onChange={(e) => setEditCategory(e.target.value)}
                    />
                  </div>
                </div>
                <div className="field-group">
                  <label htmlFor="edit-description">Description</label>
                  <textarea
                    id="edit-description"
                    className="textarea-control"
                    rows={5}
                    value={editDescription}
                    onChange={(e) => setEditDescription(e.target.value)}
                    required
                  />
                </div>
                <div className="form-actions">
                  <button
                    type="button"
                    className="secondary-button"
                    onClick={() => setEditing(false)}
                    disabled={savingEdit}
                  >
                    Cancel
                  </button>
                  <button type="submit" className="primary-button" disabled={savingEdit}>
                    {savingEdit ? "Saving..." : "Save Changes"}
                  </button>
                </div>
              </form>
            ) : (
              <>
                <h3>Issue Description</h3>
                <p className="ticket-description-body">{ticket.description}</p>

                <div className="meta-grid">
                  <div>
                    <span className="meta-label">Assigned Team</span>
                    <strong>{ticket.assignedTeamName || "Unassigned"}</strong>
                  </div>
                  <div>
                    <span className="meta-label">Assigned Engineer</span>
                    <strong>{ticket.assignedToName || "Unassigned"}</strong>
                  </div>
                  <div>
                    <span className="meta-label">Last Updated</span>
                    <strong>{formatDate(ticket.updatedAt || ticket.createdAt)}</strong>
                  </div>
                  <div>
                    <span className="meta-label">Resolved At</span>
                    <strong>{formatDate(ticket.resolvedAt)}</strong>
                  </div>
                </div>

                {ticket.resolutionNotes && (
                  <div className="resolution-box">
                    <h4>Resolution Notes</h4>
                    <p>{ticket.resolutionNotes}</p>
                  </div>
                )}
              </>
            )}
          </section>

          {canChangeStatus && nextStatus && (
            <section className="panel">
              <h3>Workflow &amp; Resolution Controls</h3>
              <p className="panel-subtitle">
                Current status is <strong>{ticket.status}</strong>. Next permitted transition:{" "}
                <strong>{nextStatus}</strong>.
              </p>

              {(nextStatus === "RESOLVED" || nextStatus === "IN_PROGRESS" || nextStatus === "CLOSED") && (
                <div className="field-group">
                  <label htmlFor="resolution-notes">
                    Resolution / Work Notes {nextStatus === "RESOLVED" ? "(Recommended)" : "(Optional)"}
                  </label>
                  <textarea
                    id="resolution-notes"
                    className="textarea-control"
                    rows={3}
                    placeholder="Document root cause, troubleshooting performed, or verification steps..."
                    value={resolutionNotes}
                    onChange={(e) => setResolutionNotes(e.target.value)}
                  />
                </div>
              )}

              <div className="form-actions">
                <button
                  type="button"
                  className="primary-button"
                  disabled={updatingStatus}
                  onClick={() => handleStatusTransition(nextStatus)}
                >
                  {updatingStatus ? "Updating..." : `Move to ${nextStatus}`}
                </button>
              </div>
            </section>
          )}

          <section className="panel">
            <h3>Comments ({comments.length})</h3>
            {comments.length === 0 ? (
              <p className="muted-cell">No comments yet. Add an update below.</p>
            ) : (
              <div className="comment-list">
                {comments.map((c) => (
                  <div key={c.id} className="comment-item">
                    <div className="comment-header">
                      <strong>{c.userName}</strong>
                      <span>{formatDate(c.createdAt)}</span>
                    </div>
                    <p>{c.comment}</p>
                  </div>
                ))}
              </div>
            )}

            <form className="comment-form" onSubmit={handleAddComment}>
              <textarea
                className="textarea-control"
                rows={3}
                placeholder="Write a comment or troubleshooting update..."
                value={commentText}
                onChange={(e) => setCommentText(e.target.value)}
                required
              />
              <button
                type="submit"
                className="primary-button"
                disabled={postingComment || !commentText.trim()}
              >
                {postingComment ? "Posting..." : "Post Comment"}
              </button>
            </form>
          </section>

          <section className="panel">
            <h3>Audit History ({history.length})</h3>
            {history.length === 0 ? (
              <p className="muted-cell">No history entries recorded.</p>
            ) : (
              <ul className="timeline-list">
                {history.map((item) => (
                  <li key={item.id} className="timeline-item">
                    <div className="timeline-top">
                      <strong>{item.action}</strong>
                      <span>{formatDate(item.createdAt)}</span>
                    </div>
                    <p>
                      By {item.performedByName}
                      {item.oldValue || item.newValue
                        ? ` · ${item.oldValue || "—"} → ${item.newValue || "—"}`
                        : ""}
                    </p>
                    {item.details && <small>{item.details}</small>}
                  </li>
                ))}
              </ul>
            )}
          </section>
        </div>

        <aside className="detail-side">
          <section className="panel ai-panel">
            <div className="panel-header">
              <div>
                <p className="eyebrow">AI TICKET INTELLIGENCE</p>
                <h3>Automated Triage</h3>
              </div>
              {analysis && <AiStatusBadge status={analysis.status} />}
            </div>

            {!analysis ? (
              <div className="empty-state-inline">
                <p>No AI analysis recorded for this ticket yet.</p>
                <button
                  type="button"
                  className="primary-button"
                  onClick={handleRetryAi}
                  disabled={retryingAi}
                >
                  {retryingAi ? "Analyzing..." : "Run AI Analysis"}
                </button>
              </div>
            ) : (
              <div className="ai-details-list">
                {analysis.status === "FAILED" && (
                  <div className="error-message">
                    <strong>AI Analysis Failed:</strong>{" "}
                    {analysis.errorMessage || "AI service unavailable"} (Retries:{" "}
                    {analysis.retryCount || 0})
                  </div>
                )}

                <div>
                  <span className="meta-label">Predicted Category</span>
                  <strong>{analysis.category || "Pending"}</strong>
                </div>
                <div>
                  <span className="meta-label">Recommended Priority</span>
                  <strong>{analysis.priority || "Pending"}</strong>
                </div>
                <div>
                  <span className="meta-label">Recommended Team</span>
                  <strong>{analysis.recommendedTeam || "Pending"}</strong>
                </div>
                <div>
                  <span className="meta-label">Reasoning</span>
                  <p>{analysis.reason || "—"}</p>
                </div>
                <div>
                  <span className="meta-label">Suggested Troubleshooting Step</span>
                  <p>{analysis.suggestedAction || "—"}</p>
                </div>

                <button
                  type="button"
                  className="secondary-button full-width"
                  onClick={handleRetryAi}
                  disabled={retryingAi}
                >
                  {retryingAi
                    ? "Running AI Analysis..."
                    : analysis.status === "FAILED"
                      ? "Retry AI Analysis"
                      : "Re-run AI Analysis"}
                </button>
              </div>
            )}
          </section>

          <section className="panel">
            <p className="eyebrow">SIMILAR &amp; DUPLICATE CHECK</p>
            <h3>Related Tickets</h3>
            {similarTickets.length === 0 ? (
              <p className="muted-cell">No similar tickets detected.</p>
            ) : (
              <div className="similar-list">
                {similarTickets.map((match) => (
                  <div key={match.ticketId} className="similar-card">
                    <div className="similar-top">
                      <Link to={`/tickets/${match.ticketId}`} className="table-link">
                        #{match.ticketId} · {match.title}
                      </Link>
                      {match.potentialDuplicate && (
                        <span className="badge badge-warning">Possible Duplicate</span>
                      )}
                    </div>
                    <p className="muted-cell">
                      Similarity: {match.similarityScore}% · Status: {match.status}
                    </p>
                    <small>{match.matchReason}</small>
                  </div>
                ))}
              </div>
            )}
          </section>

          {assignments.length > 0 && (
            <section className="panel">
              <h3>Assignment Log</h3>
              <ul className="timeline-list">
                {assignments.map((a) => (
                  <li key={a.id} className="timeline-item">
                    <strong>
                      {a.assignedToName} ({a.teamName})
                    </strong>
                    <p>
                      Assigned by {a.assignedByName} · {formatDate(a.assignedAt)}
                    </p>
                    {a.assignmentNote && <small>{a.assignmentNote}</small>}
                  </li>
                ))}
              </ul>
            </section>
          )}
        </aside>
      </div>

      <ConfirmDialog
        open={confirmDelete}
        title={`Delete Ticket #${ticket.id}?`}
        message="This permanently removes the ticket along with its comments, assignments, AI analysis, and audit history."
        confirmLabel="Delete Permanently"
        danger
        loading={deleting}
        onConfirm={handleDelete}
        onCancel={() => setConfirmDelete(false)}
      />
    </div>
  );
}
