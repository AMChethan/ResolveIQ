import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { ticketsApi } from "../api/client";
import { PriorityBadge, StatusBadge } from "../components/StatusBadge";
import { useAuth } from "../context/useAuth";
import { formatDate } from "../utils/format";

export function TicketsPage() {
  const { user } = useAuth();
  const [ticketsPage, setTicketsPage] = useState(null);
  const [page, setPage] = useState(0);
  const [keyword, setKeyword] = useState("");
  const [searchInput, setSearchInput] = useState("");
  const [statusFilter, setStatusFilter] = useState("");
  const [priorityFilter, setPriorityFilter] = useState("");
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    let cancelled = false;
    ticketsApi
      .list({
        page,
        size: 10,
        status: statusFilter,
        priority: priorityFilter,
        keyword
      })
      .then((data) => {
        if (!cancelled) {
          setTicketsPage(data);
          setError("");
        }
      })
      .catch((err) => {
        if (!cancelled) setError(err.message || "Failed to load tickets.");
      })
      .finally(() => {
        if (!cancelled) setLoading(false);
      });
    return () => {
      cancelled = true;
    };
  }, [page, statusFilter, priorityFilter, keyword]);

  const handleSearchSubmit = (e) => {
    e.preventDefault();
    setPage(0);
    setKeyword(searchInput.trim());
  };

  const resetFilters = () => {
    setSearchInput("");
    setKeyword("");
    setStatusFilter("");
    setPriorityFilter("");
    setPage(0);
  };

  const heading =
    user?.role === "ADMIN"
      ? "All Support Tickets"
      : user?.role === "SUPPORT_ENGINEER"
        ? "Assigned Support Tickets"
        : "My Support Tickets";

  const content = ticketsPage?.content || [];
  const totalPages = ticketsPage?.totalPages || 0;
  const totalElements = ticketsPage?.totalElements || 0;

  return (
    <div className="page-stack">
      <div className="page-header-row">
        <div>
          <p className="eyebrow">TICKET MANAGEMENT</p>
          <h1>{heading}</h1>
          <p className="subheading">
            Search, filter, and track tickets with role-based access enforcement.
          </p>
        </div>
        <Link to="/tickets/new" className="primary-button button-link">
          + Create Ticket
        </Link>
      </div>

      <section className="panel">
        <form className="filters-bar" onSubmit={handleSearchSubmit}>
          <input
            type="search"
            className="input-control search-input"
            placeholder="Search by title, description, or category..."
            value={searchInput}
            onChange={(e) => setSearchInput(e.target.value)}
            aria-label="Search tickets"
          />

          <select
            className="select-control"
            value={statusFilter}
            onChange={(e) => {
              setStatusFilter(e.target.value);
              setPage(0);
            }}
            aria-label="Filter by status"
          >
            <option value="">All Statuses</option>
            <option value="NEW">New</option>
            <option value="ASSIGNED">Assigned</option>
            <option value="IN_PROGRESS">In Progress</option>
            <option value="RESOLVED">Resolved</option>
            <option value="CLOSED">Closed</option>
          </select>

          <select
            className="select-control"
            value={priorityFilter}
            onChange={(e) => {
              setPriorityFilter(e.target.value);
              setPage(0);
            }}
            aria-label="Filter by priority"
          >
            <option value="">All Priorities</option>
            <option value="LOW">Low</option>
            <option value="MEDIUM">Medium</option>
            <option value="HIGH">High</option>
            <option value="CRITICAL">Critical</option>
          </select>

          <button type="submit" className="primary-button">
            Search
          </button>
          {(keyword || statusFilter || priorityFilter) && (
            <button type="button" className="secondary-button" onClick={resetFilters}>
              Reset
            </button>
          )}
        </form>

        {error && (
          <div className="error-message" role="alert">
            {error}
          </div>
        )}

        {loading ? (
          <div className="loading-panel">
            <div className="spinner" />
            <p>Loading tickets...</p>
          </div>
        ) : content.length === 0 ? (
          <div className="empty-state">
            <h3>No tickets match your criteria</h3>
            <p>
              {keyword || statusFilter || priorityFilter
                ? "Try clearing your search or filter selections."
                : "Submit a new support ticket to get help from an engineer."}
            </p>
            <Link to="/tickets/new" className="primary-button button-link">
              Create Ticket
            </Link>
          </div>
        ) : (
          <>
            <div className="table-wrap">
              <table className="data-table">
                <thead>
                  <tr>
                    <th>ID</th>
                    <th>Title</th>
                    <th>Category</th>
                    <th>Priority</th>
                    <th>Status</th>
                    <th>Assignee</th>
                    <th>Created</th>
                  </tr>
                </thead>
                <tbody>
                  {content.map((ticket) => (
                    <tr key={ticket.id}>
                      <td>#{ticket.id}</td>
                      <td>
                        <Link to={`/tickets/${ticket.id}`} className="table-link">
                          {ticket.title}
                        </Link>
                      </td>
                      <td>{ticket.category || "General"}</td>
                      <td>
                        <PriorityBadge priority={ticket.priority} />
                      </td>
                      <td>
                        <StatusBadge status={ticket.status} />
                      </td>
                      <td>
                        {ticket.assignedToName
                          ? `${ticket.assignedToName} (${ticket.assignedTeamName})`
                          : "Unassigned"}
                      </td>
                      <td className="muted-cell">{formatDate(ticket.createdAt)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>

            <div className="pagination-bar">
              <span className="muted-cell">
                Showing {content.length} of {totalElements} tickets (Page {page + 1} of{" "}
                {Math.max(1, totalPages)})
              </span>
              <div className="action-row">
                <button
                  type="button"
                  className="secondary-button"
                  disabled={page === 0}
                  onClick={() => setPage((p) => Math.max(0, p - 1))}
                >
                  Previous
                </button>
                <button
                  type="button"
                  className="secondary-button"
                  disabled={page + 1 >= totalPages}
                  onClick={() => setPage((p) => p + 1)}
                >
                  Next
                </button>
              </div>
            </div>
          </>
        )}
      </section>
    </div>
  );
}
