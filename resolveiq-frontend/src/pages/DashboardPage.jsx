import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { dashboardApi } from "../api/client";
import { PriorityBadge, StatusBadge } from "../components/StatusBadge";
import { useAuth } from "../context/useAuth";
import { formatDate, formatRoleLabel } from "../utils/format";

export function DashboardPage() {
  const { user } = useAuth();
  const [metrics, setMetrics] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    let cancelled = false;

    dashboardApi
      .get()
      .then((data) => {
        if (!cancelled) {
          setMetrics(data);
          setError("");
        }
      })
      .catch((err) => {
        if (!cancelled) setError(err.message || "Failed to load dashboard metrics.");
      })
      .finally(() => {
        if (!cancelled) setLoading(false);
      });

    return () => {
      cancelled = true;
    };
  }, []);

  if (loading) {
    return (
      <div className="panel loading-panel">
        <div className="spinner" />
        <p>Loading live workspace metrics...</p>
      </div>
    );
  }

  if (error) {
    return (
      <div className="error-message" role="alert">
        {error}
      </div>
    );
  }

  const openCount = (metrics?.newTickets || 0) + (metrics?.assignedTickets || 0);

  return (
    <div className="page-stack">
      <div className="welcome">
        <div>
          <p className="eyebrow">RESOLVEIQ {formatRoleLabel(user?.role).toUpperCase()} WORKSPACE</p>
          <h1>Welcome back, {user?.fullName}</h1>
          <p className="subheading">
            Real-time overview of support operations, ticket progress, and AI knowledge retrieval.
          </p>
        </div>

        <div className="action-row">
          <Link to="/tickets/new" className="primary-button button-link">
            + New Support Ticket
          </Link>
          <Link to="/ai-assistant" className="secondary-button button-link">
            Ask AI Assistant
          </Link>
        </div>
      </div>

      <div className="stats">
        <div className="stat-card">
          <span className="stat-icon blue">ALL</span>
          <p>{user?.role === "SUPPORT_ENGINEER" ? "Assigned Tickets" : "Total Tickets"}</p>
          <h2>{metrics?.totalTickets ?? 0}</h2>
          <small>Tracked in PostgreSQL</small>
        </div>

        <div className="stat-card">
          <span className="stat-icon orange">OPEN</span>
          <p>Open &amp; Assigned</p>
          <h2>{openCount}</h2>
          <small>
            {metrics?.newTickets ?? 0} new · {metrics?.assignedTickets ?? 0} assigned
          </small>
        </div>

        <div className="stat-card">
          <span className="stat-icon purple">WIP</span>
          <p>In Progress</p>
          <h2>{metrics?.inProgressTickets ?? 0}</h2>
          <small>Actively being worked</small>
        </div>

        <div className="stat-card">
          <span className="stat-icon green">DONE</span>
          <p>Resolved &amp; Closed</p>
          <h2>{(metrics?.resolvedTickets || 0) + (metrics?.closedTickets || 0)}</h2>
          <small>{metrics?.knowledgeArticlesCount ?? 0} KB articles available</small>
        </div>
      </div>

      <div className="dashboard-grid">
        <section className="panel">
          <div className="panel-header">
            <div>
              <h3>Recent Tickets</h3>
              <p className="panel-subtitle">Latest activity scoped to your permissions</p>
            </div>
            <Link to="/tickets" className="text-link">
              View all →
            </Link>
          </div>

          {!metrics?.recentTickets || metrics.recentTickets.length === 0 ? (
            <div className="empty-state-inline">
              <p>No tickets found yet.</p>
              <Link to="/tickets/new" className="primary-button button-link">
                Create your first ticket
              </Link>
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
                  </tr>
                </thead>
                <tbody>
                  {metrics.recentTickets.map((ticket) => (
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
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </section>

        <section className="panel ai-panel">
          <div className="ai-symbol">✧</div>
          <p className="eyebrow">RAG KNOWLEDGE ASSISTANT</p>
          <h3>AI Troubleshooting &amp; Triage</h3>
          <p className="panel-description">
            Query enterprise runbooks using Retrieval-Augmented Generation, inspect AI ticket
            classifications, or jump straight to your role workbench.
          </p>

          <div className="quick-links-stack">
            <Link to="/ai-assistant" className="primary-button button-link">
              Open AI Assistant →
            </Link>
            <Link to="/knowledge" className="secondary-button button-link">
              Browse Knowledge Base ({metrics?.knowledgeArticlesCount ?? 0})
            </Link>
            {user?.role === "SUPPORT_ENGINEER" && (
              <Link to="/engineer" className="secondary-button button-link">
                Open Engineer Workbench
              </Link>
            )}
            {user?.role === "ADMIN" && (
              <Link to="/admin" className="secondary-button button-link">
                Open Admin Dashboard
              </Link>
            )}
          </div>
        </section>
      </div>
    </div>
  );
}
