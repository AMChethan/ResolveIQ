import { useCallback, useEffect, useState } from "react";
import { teamsApi, usersApi } from "../api/client";
import { ConfirmDialog } from "../components/ConfirmDialog";
import { useToast } from "../context/useToast";

export function TeamManagementPage() {
  const toast = useToast();

  const [teams, setTeams] = useState([]);
  const [engineers, setEngineers] = useState([]);
  const [selectedTeamId, setSelectedTeamId] = useState(null);
  const [members, setMembers] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  // Create team form
  const [teamName, setTeamName] = useState("");
  const [teamDesc, setTeamDesc] = useState("");
  const [savingTeam, setSavingTeam] = useState(false);

  // Add member form
  const [selectedUserId, setSelectedUserId] = useState("");
  const [skills, setSkills] = useState("");
  const [maxWorkload, setMaxWorkload] = useState(10);
  const [addingMember, setAddingMember] = useState(false);

  // Delete confirm
  const [deleteTeamTarget, setDeleteTeamTarget] = useState(null);
  const [deletingTeam, setDeletingTeam] = useState(false);

  useEffect(() => {
    let cancelled = false;
    Promise.all([teamsApi.list(), usersApi.listEngineers()])
      .then(([teamList, engineerList]) => {
        if (cancelled) return;
        setTeams(teamList || []);
        setEngineers(engineerList || []);
        if (teamList?.length > 0) {
          setSelectedTeamId((prev) => prev || teamList[0].id);
        }
        setError("");
      })
      .catch((err) => {
        if (!cancelled) setError(err.message || "Failed to load teams.");
      })
      .finally(() => {
        if (!cancelled) setLoading(false);
      });
    return () => {
      cancelled = true;
    };
  }, []);

  const loadMembers = useCallback(async (teamId) => {
    if (!teamId) {
      setMembers([]);
      return;
    }
    try {
      const data = await teamsApi.members(teamId);
      setMembers(data || []);
    } catch (err) {
      toast.error(err.message || "Failed to load team members.");
    }
  }, [toast]);

  useEffect(() => {
    if (!selectedTeamId) return;
    let cancelled = false;
    teamsApi
      .members(selectedTeamId)
      .then((data) => {
        if (!cancelled) setMembers(data || []);
      })
      .catch((err) => {
        if (!cancelled) toast.error(err.message || "Failed to load team members.");
      });
    return () => {
      cancelled = true;
    };
  }, [selectedTeamId, toast]);

  const handleCreateTeam = async (e) => {
    e.preventDefault();
    if (!teamName.trim()) {
      toast.error("Team name is required.");
      return;
    }
    setSavingTeam(true);
    try {
      const created = await teamsApi.create({
        name: teamName.trim(),
        description: teamDesc.trim() || null
      });
      toast.success(`Team "${created.name}" created.`);
      setTeamName("");
      setTeamDesc("");
      const updated = await teamsApi.list();
      setTeams(updated || []);
      setSelectedTeamId(created.id);
    } catch (err) {
      toast.error(err.message || "Could not create team.");
    } finally {
      setSavingTeam(false);
    }
  };

  const handleAddMember = async (e) => {
    e.preventDefault();
    if (!selectedTeamId || !selectedUserId) {
      toast.error("Select both a team and a support engineer.");
      return;
    }
    setAddingMember(true);
    try {
      await teamsApi.addMember({
        teamId: Number(selectedTeamId),
        userId: Number(selectedUserId),
        skills: skills.trim() || null,
        maxWorkload: Number(maxWorkload) || 10
      });
      toast.success("Engineer added to team.");
      setSelectedUserId("");
      setSkills("");
      setMaxWorkload(10);
      await loadMembers(selectedTeamId);
    } catch (err) {
      toast.error(err.message || "Failed to add member.");
    } finally {
      setAddingMember(false);
    }
  };

  const handleRemoveMember = async (membershipId) => {
    try {
      await teamsApi.removeMember(membershipId);
      toast.success("Member removed from team.");
      await loadMembers(selectedTeamId);
    } catch (err) {
      toast.error(err.message || "Failed to remove member.");
    }
  };

  const handleDeleteTeam = async () => {
    if (!deleteTeamTarget) return;
    setDeletingTeam(true);
    try {
      await teamsApi.remove(deleteTeamTarget.id);
      toast.success(`Team "${deleteTeamTarget.name}" deleted.`);
      setDeleteTeamTarget(null);
      const updated = await teamsApi.list();
      setTeams(updated || []);
      setSelectedTeamId(updated?.[0]?.id || null);
    } catch (err) {
      toast.error(err.message || "Cannot delete team.");
    } finally {
      setDeletingTeam(false);
    }
  };

  const selectedTeam = teams.find((t) => t.id === selectedTeamId);

  return (
    <div className="page-stack">
      <div>
        <p className="eyebrow">SUPPORT ORGANIZATION</p>
        <h1>Team &amp; Skill Management</h1>
        <p className="subheading">
          Organize Support Engineers into specialized teams with skills and workload limits for
          Smart Assignment.
        </p>
      </div>

      {error && <div className="error-message">{error}</div>}

      <div className="two-col-grid">
        <section className="panel form-stack">
          <h3>Create Support Team</h3>
          <form className="form-stack" onSubmit={handleCreateTeam}>
            <div className="field-group">
              <label htmlFor="team-name">Team Name *</label>
              <input
                id="team-name"
                className="input-control"
                placeholder="e.g., Platform Infrastructure"
                value={teamName}
                onChange={(e) => setTeamName(e.target.value)}
                required
              />
            </div>
            <div className="field-group">
              <label htmlFor="team-desc">Specialization / Description</label>
              <textarea
                id="team-desc"
                className="textarea-control"
                rows={3}
                placeholder="Keywords here power Smart Assignment team relevance..."
                value={teamDesc}
                onChange={(e) => setTeamDesc(e.target.value)}
              />
            </div>
            <button type="submit" className="primary-button" disabled={savingTeam}>
              {savingTeam ? "Creating..." : "Create Team"}
            </button>
          </form>

          <hr className="divider" />

          <h3>Existing Teams ({teams.length})</h3>
          {loading ? (
            <p className="muted-cell">Loading teams...</p>
          ) : teams.length === 0 ? (
            <p className="muted-cell">No teams configured yet.</p>
          ) : (
            <div className="team-list">
              {teams.map((t) => (
                <div
                  key={t.id}
                  className={`team-item ${t.id === selectedTeamId ? "team-item-active" : ""}`}
                >
                  <button
                    type="button"
                    className="team-select-btn"
                    onClick={() => setSelectedTeamId(t.id)}
                  >
                    <strong>{t.name}</strong>
                    <span>{t.description || "No description"}</span>
                  </button>
                  <button
                    type="button"
                    className="danger-button btn-sm"
                    onClick={() => setDeleteTeamTarget(t)}
                  >
                    Delete
                  </button>
                </div>
              ))}
            </div>
          )}
        </section>

        <section className="panel form-stack">
          <h3>
            {selectedTeam ? `Members · ${selectedTeam.name}` : "Select a Team to Manage Members"}
          </h3>

          {selectedTeam && (
            <>
              <form className="form-stack" onSubmit={handleAddMember}>
                <div className="field-group">
                  <label htmlFor="member-user">Support Engineer *</label>
                  <select
                    id="member-user"
                    className="select-control"
                    value={selectedUserId}
                    onChange={(e) => setSelectedUserId(e.target.value)}
                    required
                  >
                    <option value="">Select Support Engineer...</option>
                    {engineers.map((eng) => (
                      <option key={eng.id} value={eng.id}>
                        {eng.fullName} ({eng.email})
                      </option>
                    ))}
                  </select>
                </div>

                <div className="two-col-grid">
                  <div className="field-group">
                    <label htmlFor="member-skills">Skills (comma-separated)</label>
                    <input
                      id="member-skills"
                      className="input-control"
                      placeholder="postgres, spring, docker, vpn"
                      value={skills}
                      onChange={(e) => setSkills(e.target.value)}
                    />
                  </div>
                  <div className="field-group">
                    <label htmlFor="member-cap">Max Active Workload</label>
                    <input
                      id="member-cap"
                      type="number"
                      min={1}
                      max={100}
                      className="input-control"
                      value={maxWorkload}
                      onChange={(e) => setMaxWorkload(e.target.value)}
                    />
                  </div>
                </div>

                <button type="submit" className="primary-button" disabled={addingMember}>
                  {addingMember ? "Adding..." : "Add Engineer to Team"}
                </button>
              </form>

              <hr className="divider" />

              {members.length === 0 ? (
                <p className="muted-cell">No engineers assigned to this team yet.</p>
              ) : (
                <div className="table-wrap">
                  <table className="data-table">
                    <thead>
                      <tr>
                        <th>Engineer</th>
                        <th>Skills</th>
                        <th>Max Load</th>
                        <th>Action</th>
                      </tr>
                    </thead>
                    <tbody>
                      {members.map((m) => (
                        <tr key={m.id}>
                          <td>
                            <strong>{m.userName}</strong>
                          </td>
                          <td>{m.skills || "—"}</td>
                          <td>{m.maxWorkload}</td>
                          <td>
                            <button
                              type="button"
                              className="danger-button btn-sm"
                              onClick={() => handleRemoveMember(m.id)}
                            >
                              Remove
                            </button>
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
            </>
          )}
        </section>
      </div>

      <ConfirmDialog
        open={Boolean(deleteTeamTarget)}
        title={`Delete Team "${deleteTeamTarget?.name}"?`}
        message="This removes the team and its memberships. Teams with historical ticket assignments cannot be deleted."
        confirmLabel="Delete Team"
        danger
        loading={deletingTeam}
        onConfirm={handleDeleteTeam}
        onCancel={() => setDeleteTeamTarget(null)}
      />
    </div>
  );
}
