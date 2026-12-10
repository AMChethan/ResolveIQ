import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { dashboardApi } from "../api/client";
import { PriorityBadge, StatusBadge } from "../components/StatusBadge";
import { formatDate } from "../utils/format";

export function AdminDashboardPage() {
  const [metrics, setMetrics] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    let cancelled = false;
    dashboardApi
      .getAdmin()
      .then((data) => {
        if (!cancelled) setMetrics(data);
      })
      .catch((err) => {
        if (!cancelled) setError(err.message || "Failed to load admin metrics.");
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
        <p>Loading enterprise analytics...</p>
      </div>
    );
  }

  if (error) {
    return <div className="error-message">{error}</div>;
  }

  const totalTickets = metrics?.totalTickets || 0;
  const statusEntries = Object.entries(metrics?.ticketsByStatus || {});
  const priorityEntries = Object.entries(metrics?.ticketsByPriority || {});

  return (
    <div className="page-stack">
      <div className="page-header-row">
        <div>
          <p className="eyebrow">ENTERPRISE COMMAND CENTER</p>
          <h1>Admin Dashboard</h1>
          <p className="subheading">
            Organization-wide ticket metrics, team workloads, AI health, and operational controls.
          </p>
        </div>
        <div className="action-row">
          <Link to="/admin/assignments" className="primary-button button-link">
            Assign Tickets
          </Link>
          <Link to="/admin/users" className="secondary-button button-link">
            Manage Users
          </Link>
        </div>
      </div>

      <div className="stats">
        <div className="stat-card">
          <span className="stat-icon blue">TKT</span>
          <p>Total Tickets</p>
          <h2>{totalTickets}</h2>
          <small>{metrics?.unassignedTickets ?? 0} awaiting assignment</small>
        </div>
        <div className="stat-card">
          <span className="stat-icon orange">SLA</span>
          <p>High &amp; Critical</p>
          <h2>{metrics?.highOrCriticalTickets ?? 0}</h2>
          <small>{metrics?.inProgressTickets ?? 0} currently in progress</small>
        </div>
        <div className="stat-card">
          <span className="stat-icon purple">ORG</span>
          <p>Users &amp; Teams</p>
          <h2>{metrics?.totalUsers ?? 0}</h2>
          <small>
            {metrics?.supportEngineersCount ?? 0} engineers across {metrics?.totalTeams ?? 0} teams
          </small>
        </div>
        <div className="stat-card">
          <span className="stat-icon green">AI</span>
          <p>AI Analysis Health</p>
          <h2>{metrics?.aiCompletedCount ?? 0} OK</h2>
          <small>{metrics?.aiFailedCount ?? 0} failed / pending retry</small>
        </div>
      </div>

      <div className="two-col-grid">
        <section className="panel">
          <h3>Ticket Distribution by Status</h3>
          <div className="bars-stack">
            {statusEntries.map(([label, count]) => {
              const pct = totalTickets > 0 ? Math.round((count / totalTickets) * 100) : 0;
              return (
                <div key={label} className="bar-row">
                  <div className="bar-label">
                    <span>{label}</span>
                    <strong>
                      {count} ({pct}%)
                    </strong>
                  </div>
                  <div className="bar-track">
                    <div className="bar-fill" style={{ width: `${pct}%` }} />
                  </div>
                </div>
              );
            })}
          </div>
        </section>

        <section className="panel">
          <h3>Ticket Distribution by Priority</h3>
          <div className="bars-stack">
            {priorityEntries.map(([label, count]) => {
              const pct = totalTickets > 0 ? Math.round((count / totalTickets) * 100) : 0;
              return (
                <div key={label} className="bar-row">
                  <div className="bar-label">
                    <span>{label}</span>
                    <strong>
                      {count} ({pct}%)
                    </strong>
                  </div>
                  <div className="bar-track">
                    <div className="bar-fill bar-fill-accent" style={{ width: `${pct}%` }} />
                  </div>
                </div>
              );
            })}
          </div>
        </section>
      </div>

      <div className="two-col-grid">
        <section className="panel">
          <div className="panel-header">
            <h3>Support Team Workloads</h3>
            <Link to="/admin/teams" className="text-link">
              Manage Teams →
            </Link>
          </div>
          {!metrics?.teamWorkloads || metrics.teamWorkloads.length === 0 ? (
            <p className="muted-cell">No teams created yet.</p>
          ) : (
            <div className="table-wrap">
              <table className="data-table">
                <thead>
                  <tr>
                    <th>Team</th>
                    <th>Engineers</th>
                    <th>Active Tickets</th>
                  </tr>
                </thead>
                <tbody>
                  {metrics.teamWorkloads.map((tw) => (
                    <tr key={tw.teamId}>
                      <td>
                        <strong>{tw.teamName}</strong>
                      </td>
                      <td>{tw.memberCount}</td>
                      <td>{tw.activeTickets}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </section>

        <section className="panel">
          <div className="panel-header">
            <h3>Latest Organization Tickets</h3>
            <Link to="/tickets" className="text-link">
              All Tickets →
            </Link>
          </div>
          {!metrics?.recentTickets || metrics.recentTickets.length === 0 ? (
            <p className="muted-cell">No tickets recorded yet.</p>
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
      </div>
    </div>
  );
}
