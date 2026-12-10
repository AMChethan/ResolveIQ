import { useCallback, useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { dashboardApi, ticketsApi } from "../api/client";
import { PriorityBadge, StatusBadge } from "../components/StatusBadge";
import { useToast } from "../context/useToast";
import { formatDate } from "../utils/format";

export function EngineerDashboardPage() {
  const toast = useToast();
  const [metrics, setMetrics] = useState(null);
  const [assignedPage, setAssignedPage] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [resolveModalTicket, setResolveModalTicket] = useState(null);
  const [resolutionNotes, setResolutionNotes] = useState("");
  const [updatingId, setUpdatingId] = useState(null);

  const loadData = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const [dash, tickets] = await Promise.all([
        dashboardApi.getEngineer(),
        ticketsApi.list({ page: 0, size: 25 })
      ]);
      setMetrics(dash);
      setAssignedPage(tickets);
    } catch (err) {
      setError(err.message || "Failed to load Support Engineer workbench.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    let cancelled = false;
    Promise.all([
      dashboardApi.getEngineer(),
      ticketsApi.list({ page: 0, size: 25 })
    ])
      .then(([dash, tickets]) => {
        if (!cancelled) {
          setMetrics(dash);
          setAssignedPage(tickets);
          setError("");
        }
      })
      .catch((err) => {
        if (!cancelled) setError(err.message || "Failed to load Support Engineer workbench.");
      })
      .finally(() => {
        if (!cancelled) setLoading(false);
      });
    return () => {
      cancelled = true;
    };
  }, []);

  const handleTransition = async (ticketId, status, notes = null) => {
    setUpdatingId(ticketId);
    try {
      await ticketsApi.updateStatus(ticketId, { status, resolutionNotes: notes });
      toast.success(`Ticket #${ticketId} updated to ${status}.`);
      setResolveModalTicket(null);
      setResolutionNotes("");
      await loadData();
    } catch (err) {
      toast.error(err.message || "Status update failed.");
    } finally {
      setUpdatingId(null);
    }
  };

  if (loading) {
    return (
      <div className="panel loading-panel">
        <div className="spinner" />
        <p>Loading Support Engineer workbench...</p>
      </div>
    );
  }

  if (error) {
    return <div className="error-message">{error}</div>;
  }

  const queue = assignedPage?.content || [];

  return (
    <div className="page-stack">
      <div className="page-header-row">
        <div>
          <p className="eyebrow">SUPPORT OPERATIONS</p>
          <h1>Support Engineer Workbench</h1>
          <p className="subheading">
            Review assigned tickets, inspect AI troubleshooting insights, and resolve incidents.
          </p>
        </div>
        <Link to="/ai-assistant" className="secondary-button button-link">
          Open RAG Assistant
        </Link>
      </div>

      <div className="stats">
        <div className="stat-card">
          <span className="stat-icon blue">Q</span>
          <p>Assigned Queue</p>
          <h2>{metrics?.totalTickets ?? 0}</h2>
          <small>Total assigned to you</small>
        </div>
        <div className="stat-card">
          <span className="stat-icon orange">NEW</span>
          <p>Awaiting Start</p>
          <h2>{metrics?.assignedTickets ?? 0}</h2>
          <small>Ready to start work</small>
        </div>
        <div className="stat-card">
          <span className="stat-icon purple">WIP</span>
          <p>In Progress</p>
          <h2>{metrics?.inProgressTickets ?? 0}</h2>
          <small>{metrics?.highOrCriticalTickets ?? 0} High/Critical open</small>
        </div>
        <div className="stat-card">
          <span className="stat-icon green">OK</span>
          <p>Resolved</p>
          <h2>{(metrics?.resolvedTickets || 0) + (metrics?.closedTickets || 0)}</h2>
          <small>Completed incidents</small>
        </div>
      </div>

      <section className="panel">
        <h3>Assigned Tickets Queue</h3>
        {queue.length === 0 ? (
          <div className="empty-state">
            <h3>Your queue is clear</h3>
            <p>Tickets assigned to you by an administrator will appear here.</p>
          </div>
        ) : (
          <div className="table-wrap">
            <table className="data-table">
              <thead>
                <tr>
                  <th>ID</th>
                  <th>Title</th>
                  <th>Priority</th>
                  <th>Status</th>
                  <th>Created</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {queue.map((ticket) => (
                  <tr key={ticket.id}>
                    <td>#{ticket.id}</td>
                    <td>
                      <Link to={`/tickets/${ticket.id}`} className="table-link">
                        {ticket.title}
                      </Link>
                    </td>
                    <td>
                      <PriorityBadge priority={ticket.priority} />
                    </td>
                    <td>
                      <StatusBadge status={ticket.status} />
                    </td>
                    <td className="muted-cell">{formatDate(ticket.createdAt)}</td>
                    <td>
                      <div className="action-row">
                        {ticket.status === "ASSIGNED" && (
                          <button
                            type="button"
                            className="primary-button btn-sm"
                            disabled={updatingId === ticket.id}
                            onClick={() => handleTransition(ticket.id, "IN_PROGRESS")}
                          >
                            Start Work
                          </button>
                        )}
                        {ticket.status === "IN_PROGRESS" && (
                          <button
                            type="button"
                            className="primary-button btn-sm"
                            disabled={updatingId === ticket.id}
                            onClick={() => {
                              setResolveModalTicket(ticket);
                              setResolutionNotes(ticket.resolutionNotes || "");
                            }}
                          >
                            Resolve
                          </button>
                        )}
                        <Link
                          to={`/tickets/${ticket.id}`}
                          className="secondary-button btn-sm button-link"
                        >
                          Inspect
                        </Link>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>

      {resolveModalTicket && (
        <div className="modal-backdrop" role="dialog" aria-modal="true">
          <div className="modal-card">
            <h3>Resolve Ticket #{resolveModalTicket.id}</h3>
            <p className="modal-message">{resolveModalTicket.title}</p>
            <div className="field-group">
              <label htmlFor="modal-res-notes">Resolution Notes</label>
              <textarea
                id="modal-res-notes"
                className="textarea-control"
                rows={4}
                placeholder="Summarize the fix and verification..."
                value={resolutionNotes}
                onChange={(e) => setResolutionNotes(e.target.value)}
              />
            </div>
            <div className="modal-actions">
              <button
                type="button"
                className="secondary-button"
                onClick={() => setResolveModalTicket(null)}
              >
                Cancel
              </button>
              <button
                type="button"
                className="primary-button"
                disabled={updatingId === resolveModalTicket.id}
                onClick={() =>
                  handleTransition(
                    resolveModalTicket.id,
                    "RESOLVED",
                    resolutionNotes.trim() || null
                  )
                }
              >
                {updatingId === resolveModalTicket.id ? "Resolving..." : "Confirm Resolution"}
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
