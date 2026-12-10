import { useCallback, useEffect, useState } from "react";
import { Link, useSearchParams } from "react-router-dom";
import { assignmentsApi, teamsApi, ticketsApi } from "../api/client";
import { PriorityBadge, StatusBadge } from "../components/StatusBadge";
import { useToast } from "../context/useToast";

export function TicketAssignmentPage() {
  const [searchParams] = useSearchParams();
  const toast = useToast();

  const [tickets, setTickets] = useState([]);
  const [teams, setTeams] = useState([]);
  const [selectedTicketId, setSelectedTicketId] = useState(
    searchParams.get("ticketId") || ""
  );
  const [recommendations, setRecommendations] = useState([]);
  const [loadingRecs, setLoadingRecs] = useState(false);

  const [selectedTeamId, setSelectedTeamId] = useState("");
  const [teamMembers, setTeamMembers] = useState([]);
  const [selectedEngineerId, setSelectedEngineerId] = useState("");
  const [assignmentNote, setAssignmentNote] = useState("");
  const [assigning, setAssigning] = useState(false);
  const [loading, setLoading] = useState(true);

  const loadInitial = useCallback(async () => {
    setLoading(true);
    try {
      const [ticketPage, teamList] = await Promise.all([
        ticketsApi.list({ page: 0, size: 50 }),
        teamsApi.list()
      ]);
      const openTickets = (ticketPage?.content || []).filter(
        (t) => t.status !== "CLOSED"
      );
      setTickets(openTickets);
      setTeams(teamList || []);
      if (!selectedTicketId && openTickets.length > 0) {
        setSelectedTicketId(String(openTickets[0].id));
      }
      if (teamList?.length > 0 && !selectedTeamId) {
        setSelectedTeamId(String(teamList[0].id));
      }
    } catch (err) {
      toast.error(err.message || "Failed to load assignment workspace.");
    } finally {
      setLoading(false);
    }
  }, [selectedTicketId, selectedTeamId, toast]);

  useEffect(() => {
    let cancelled = false;
    Promise.all([ticketsApi.list({ page: 0, size: 50 }), teamsApi.list()])
      .then(([ticketPage, teamList]) => {
        if (cancelled) return;
        const openTickets = (ticketPage?.content || []).filter((t) => t.status !== "CLOSED");
        setTickets(openTickets);
        setTeams(teamList || []);
        if (openTickets.length > 0) {
          setSelectedTicketId((prev) => prev || String(openTickets[0].id));
        }
        if (teamList?.length > 0) {
          setSelectedTeamId((prev) => prev || String(teamList[0].id));
        }
      })
      .catch((err) => {
        if (!cancelled) toast.error(err.message || "Failed to load assignment workspace.");
      })
      .finally(() => {
        if (!cancelled) setLoading(false);
      });
    return () => {
      cancelled = true;
    };
  }, [toast]);

  useEffect(() => {
    if (!selectedTicketId) return;
    let cancelled = false;
    assignmentsApi
      .smartRecommendations(selectedTicketId)
      .then((recs) => {
        if (!cancelled) setRecommendations(recs || []);
      })
      .catch(() => {
        if (!cancelled) setRecommendations([]);
      })
      .finally(() => {
        if (!cancelled) setLoadingRecs(false);
      });
    return () => {
      cancelled = true;
    };
  }, [selectedTicketId]);

  useEffect(() => {
    if (!selectedTeamId) return;
    let cancelled = false;
    teamsApi
      .members(selectedTeamId)
      .then((members) => {
        if (cancelled) return;
        setTeamMembers(members || []);
        if (members?.length > 0) {
          setSelectedEngineerId((prev) =>
            members.some((m) => String(m.userId) === String(prev))
              ? prev
              : String(members[0].userId)
          );
        } else {
          setSelectedEngineerId("");
        }
      })
      .catch(() => {
        if (!cancelled) setTeamMembers([]);
      });
    return () => {
      cancelled = true;
    };
  }, [selectedTeamId]);

  const applyRecommendation = (rec) => {
    setSelectedTeamId(String(rec.teamId));
    setSelectedEngineerId(String(rec.employeeId));
    setAssignmentNote(
      `Smart Assignment recommendation (${rec.score}% match): ${rec.recommendationReason}`
    );
  };

  const handleAssign = async (e) => {
    e.preventDefault();
    if (!selectedTicketId || !selectedTeamId || !selectedEngineerId) {
      toast.error("Please select a ticket, team, and support engineer.");
      return;
    }

    setAssigning(true);
    try {
      await assignmentsApi.assign({
        ticketId: Number(selectedTicketId),
        teamId: Number(selectedTeamId),
        assignedToId: Number(selectedEngineerId),
        assignmentNote: assignmentNote.trim() || null
      });
      toast.success(`Ticket #${selectedTicketId} assigned successfully.`);
      setAssignmentNote("");
      await loadInitial();
    } catch (err) {
      toast.error(err.message || "Ticket assignment failed.");
    } finally {
      setAssigning(false);
    }
  };

  const currentTicket = tickets.find((t) => String(t.id) === String(selectedTicketId));

  if (loading) {
    return (
      <div className="panel loading-panel">
        <div className="spinner" />
        <p>Loading assignment console...</p>
      </div>
    );
  }

  return (
    <div className="page-stack">
      <div>
        <p className="eyebrow">INTELLIGENT ROUTING</p>
        <h1>Ticket Assignment Console</h1>
        <p className="subheading">
          Assign tickets to specialized Support Engineers using AI category alignment, skill match,
          and live workload capacity.
        </p>
      </div>

      <div className="two-col-grid">
        <section className="panel form-stack">
          <h3>Select Ticket &amp; Assign</h3>
          <form className="form-stack" onSubmit={handleAssign}>
            <div className="field-group">
              <label htmlFor="assign-ticket">Target Ticket *</label>
              <select
                id="assign-ticket"
                className="select-control"
                value={selectedTicketId}
                onChange={(e) => setSelectedTicketId(e.target.value)}
                required
              >
                <option value="">Select a ticket...</option>
                {tickets.map((t) => (
                  <option key={t.id} value={t.id}>
                    #{t.id} · [{t.status}] {t.title}
                  </option>
                ))}
              </select>
            </div>

            {currentTicket && (
              <div className="selected-ticket-summary">
                <div className="action-row">
                  <StatusBadge status={currentTicket.status} />
                  <PriorityBadge priority={currentTicket.priority} />
                  <Link to={`/tickets/${currentTicket.id}`} className="text-link">
                    Inspect Ticket →
                  </Link>
                </div>
                <p>{currentTicket.description}</p>
                <small>
                  Current Assignee:{" "}
                  {currentTicket.assignedToName
                    ? `${currentTicket.assignedToName} (${currentTicket.assignedTeamName})`
                    : "Unassigned"}
                </small>
              </div>
            )}

            <div className="field-group">
              <label htmlFor="assign-team">Support Team *</label>
              <select
                id="assign-team"
                className="select-control"
                value={selectedTeamId}
                onChange={(e) => setSelectedTeamId(e.target.value)}
                required
              >
                <option value="">Select team...</option>
                {teams.map((t) => (
                  <option key={t.id} value={t.id}>
                    {t.name}
                  </option>
                ))}
              </select>
            </div>

            <div className="field-group">
              <label htmlFor="assign-engineer">Support Engineer *</label>
              <select
                id="assign-engineer"
                className="select-control"
                value={selectedEngineerId}
                onChange={(e) => setSelectedEngineerId(e.target.value)}
                required
              >
                <option value="">Select engineer...</option>
                {teamMembers.map((m) => (
                  <option key={m.userId} value={m.userId}>
                    {m.userName} ({m.skills || "General"})
                  </option>
                ))}
              </select>
              {selectedTeamId && teamMembers.length === 0 && (
                <small className="field-hint">
                  No Support Engineers belong to this team yet.{" "}
                  <Link to="/admin/teams">Add members</Link>
                </small>
              )}
            </div>

            <div className="field-group">
              <label htmlFor="assign-note">Assignment Note</label>
              <textarea
                id="assign-note"
                className="textarea-control"
                rows={3}
                placeholder="Context or escalation instructions for the engineer..."
                value={assignmentNote}
                onChange={(e) => setAssignmentNote(e.target.value)}
              />
            </div>

            <button
              type="submit"
              className="primary-button"
              disabled={assigning || !selectedTicketId || !selectedEngineerId}
            >
              {assigning ? "Assigning..." : "Confirm Assignment"}
            </button>
          </form>
        </section>

        <section className="panel">
          <p className="eyebrow">SMART ASSIGNMENT ENGINE</p>
          <h3>Recommended Engineers</h3>
          <p className="panel-subtitle">
            Ranked by Team Relevance (40%), Skill Match (35%), and Workload Capacity (25%).
          </p>

          {loadingRecs ? (
            <div className="loading-panel">
              <div className="spinner" />
              <p>Calculating engineer scores...</p>
            </div>
          ) : recommendations.length === 0 ? (
            <div className="empty-state-inline">
              <p>
                No recommendations available. Ensure Support Engineers are added to Teams in Team
                Management.
              </p>
            </div>
          ) : (
            <div className="rec-list">
              {recommendations.map((rec) => (
                <div key={`${rec.teamId}-${rec.employeeId}`} className="rec-card">
                  <div className="rec-header">
                    <div>
                      <strong>{rec.employeeName}</strong>
                      <span>{rec.teamName}</span>
                    </div>
                    <span className="score-pill">{rec.score}% Match</span>
                  </div>
                  <p className="muted-cell">
                    Workload: {rec.currentWorkload}/{rec.maxWorkload} active · Skill match:{" "}
                    {rec.skillMatch}%
                  </p>
                  <small>{rec.recommendationReason}</small>
                  <div className="rec-actions">
                    <button
                      type="button"
                      className="secondary-button btn-sm"
                      onClick={() => applyRecommendation(rec)}
                    >
                      Select Recommendation
                    </button>
                  </div>
                </div>
              ))}
            </div>
          )}
        </section>
      </div>
    </div>
  );
}
