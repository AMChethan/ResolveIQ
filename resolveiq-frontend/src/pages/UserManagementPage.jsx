import { useCallback, useEffect, useState } from "react";
import { usersApi } from "../api/client";
import { ConfirmDialog } from "../components/ConfirmDialog";
import { useAuth } from "../context/useAuth";
import { useToast } from "../context/useToast";
import { formatDate } from "../utils/format";

export function UserManagementPage() {
  const { user: currentUser } = useAuth();
  const toast = useToast();

  const [users, setUsers] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  const [showCreate, setShowCreate] = useState(false);
  const [fullName, setFullName] = useState("");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [role, setRole] = useState("SUPPORT_ENGINEER");
  const [creating, setCreating] = useState(false);

  const [statusTarget, setStatusTarget] = useState(null);
  const [togglingStatus, setTogglingStatus] = useState(false);

  const loadUsers = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const list = await usersApi.list();
      setUsers(list || []);
    } catch (err) {
      setError(err.message || "Failed to load users.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    let cancelled = false;
    usersApi
      .list()
      .then((list) => {
        if (!cancelled) {
          setUsers(list || []);
          setError("");
        }
      })
      .catch((err) => {
        if (!cancelled) setError(err.message || "Failed to load users.");
      })
      .finally(() => {
        if (!cancelled) setLoading(false);
      });
    return () => {
      cancelled = true;
    };
  }, []);

  const handleCreateUser = async (e) => {
    e.preventDefault();
    if (!fullName.trim() || !email.trim() || password.length < 8) {
      toast.error("Name, valid email, and password (min 8 chars) are required.");
      return;
    }

    setCreating(true);
    try {
      await usersApi.create({
        fullName: fullName.trim(),
        email: email.trim(),
        password,
        role
      });
      toast.success(`User ${fullName.trim()} created as ${role}.`);
      setShowCreate(false);
      setFullName("");
      setEmail("");
      setPassword("");
      setRole("SUPPORT_ENGINEER");
      await loadUsers();
    } catch (err) {
      toast.error(err.message || "Failed to create user.");
    } finally {
      setCreating(false);
    }
  };

  const handleRoleChange = async (userId, newRole) => {
    try {
      await usersApi.updateRole(userId, newRole);
      toast.success("User role updated.");
      await loadUsers();
    } catch (err) {
      toast.error(err.message || "Failed to update role.");
    }
  };

  const handleConfirmStatusToggle = async () => {
    if (!statusTarget) return;
    setTogglingStatus(true);
    try {
      await usersApi.updateStatus(statusTarget.id, !statusTarget.active);
      toast.success(
        `User ${statusTarget.fullName} ${statusTarget.active ? "deactivated" : "activated"}.`
      );
      setStatusTarget(null);
      await loadUsers();
    } catch (err) {
      toast.error(err.message || "Failed to update user status.");
    } finally {
      setTogglingStatus(false);
    }
  };

  return (
    <div className="page-stack">
      <div className="page-header-row">
        <div>
          <p className="eyebrow">IDENTITY &amp; ACCESS CONTROL</p>
          <h1>User Management</h1>
          <p className="subheading">
            Provision Support Engineers and Administrators, manage roles, and control account status.
          </p>
        </div>
        <button
          type="button"
          className="primary-button"
          onClick={() => setShowCreate((v) => !v)}
        >
          {showCreate ? "Close Form" : "+ Provision User"}
        </button>
      </div>

      {showCreate && (
        <form className="panel form-stack" onSubmit={handleCreateUser}>
          <h3>Provision New User</h3>
          <div className="two-col-grid">
            <div className="field-group">
              <label htmlFor="u-name">Full Name *</label>
              <input
                id="u-name"
                className="input-control"
                value={fullName}
                onChange={(e) => setFullName(e.target.value)}
                required
              />
            </div>
            <div className="field-group">
              <label htmlFor="u-email">Work Email *</label>
              <input
                id="u-email"
                type="email"
                className="input-control"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                required
              />
            </div>
          </div>

          <div className="two-col-grid">
            <div className="field-group">
              <label htmlFor="u-password">Temporary Password (min 8 chars) *</label>
              <input
                id="u-password"
                type="password"
                className="input-control"
                minLength={8}
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                required
              />
            </div>
            <div className="field-group">
              <label htmlFor="u-role">Assigned Role *</label>
              <select
                id="u-role"
                className="select-control"
                value={role}
                onChange={(e) => setRole(e.target.value)}
              >
                <option value="EMPLOYEE">EMPLOYEE</option>
                <option value="SUPPORT_ENGINEER">SUPPORT_ENGINEER</option>
                <option value="ADMIN">ADMIN</option>
              </select>
            </div>
          </div>

          <div className="form-actions">
            <button type="submit" className="primary-button" disabled={creating}>
              {creating ? "Creating..." : "Create Account"}
            </button>
          </div>
        </form>
      )}

      <section className="panel">
        {error && <div className="error-message">{error}</div>}
        {loading ? (
          <div className="loading-panel">
            <div className="spinner" />
            <p>Loading users...</p>
          </div>
        ) : (
          <div className="table-wrap">
            <table className="data-table">
              <thead>
                <tr>
                  <th>ID</th>
                  <th>Name</th>
                  <th>Email</th>
                  <th>Role</th>
                  <th>Status</th>
                  <th>Created</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {users.map((u) => {
                  const isSelf = u.id === currentUser?.id;
                  return (
                    <tr key={u.id}>
                      <td>#{u.id}</td>
                      <td>
                        <strong>{u.fullName}</strong>
                        {isSelf && <span className="self-tag"> (You)</span>}
                      </td>
                      <td>{u.email}</td>
                      <td>
                        <select
                          className="select-control select-sm"
                          value={u.role}
                          disabled={isSelf}
                          onChange={(e) => handleRoleChange(u.id, e.target.value)}
                          aria-label={`Role for ${u.fullName}`}
                        >
                          <option value="EMPLOYEE">EMPLOYEE</option>
                          <option value="SUPPORT_ENGINEER">SUPPORT_ENGINEER</option>
                          <option value="ADMIN">ADMIN</option>
                        </select>
                      </td>
                      <td>
                        <span
                          className={`badge ${u.active ? "badge-status-resolved" : "badge-priority-critical"}`}
                        >
                          {u.active ? "Active" : "Deactivated"}
                        </span>
                      </td>
                      <td className="muted-cell">{formatDate(u.createdAt)}</td>
                      <td>
                        <button
                          type="button"
                          className={u.active ? "danger-button btn-sm" : "secondary-button btn-sm"}
                          disabled={isSelf}
                          onClick={() => setStatusTarget(u)}
                        >
                          {u.active ? "Deactivate" : "Activate"}
                        </button>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        )}
      </section>

      <ConfirmDialog
        open={Boolean(statusTarget)}
        title={statusTarget?.active ? "Deactivate User?" : "Reactivate User?"}
        message={
          statusTarget?.active
            ? `${statusTarget?.fullName} will immediately be blocked from signing in or using active tokens.`
            : `Allow ${statusTarget?.fullName} to sign in again?`
        }
        confirmLabel={statusTarget?.active ? "Deactivate" : "Activate"}
        danger={Boolean(statusTarget?.active)}
        loading={togglingStatus}
        onConfirm={handleConfirmStatusToggle}
        onCancel={() => setStatusTarget(null)}
      />
    </div>
  );
}
