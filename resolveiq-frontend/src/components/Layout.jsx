import { useEffect, useState } from "react";
import { NavLink, Outlet, useLocation, useNavigate } from "react-router-dom";
import { healthApi } from "../api/client";
import { useAuth } from "../context/useAuth";
import { formatRoleLabel, getInitials } from "../utils/format";

const CURRENT_YEAR = new Date().getFullYear();

function getNavSections(role) {
  const workspace = [
    { to: "/", label: "Dashboard", end: true },
    {
      to: "/tickets",
      label:
        role === "ADMIN"
          ? "All Tickets"
          : role === "SUPPORT_ENGINEER"
            ? "Assigned Tickets"
            : "My Tickets"
    },
    { to: "/tickets/new", label: "Create Ticket" },
    { to: "/ai-assistant", label: "AI Assistant" },
    { to: "/knowledge", label: "Knowledge Base" }
  ];

  const operations = [];
  if (role === "SUPPORT_ENGINEER" || role === "ADMIN") {
    operations.push({ to: "/engineer", label: "Engineer Workbench" });
  }
  if (role === "ADMIN") {
    operations.push(
      { to: "/admin", label: "Admin Overview" },
      { to: "/admin/assignments", label: "Ticket Assignment" },
      { to: "/admin/users", label: "User Management" },
      { to: "/admin/teams", label: "Team Management" },
      { to: "/admin/settings", label: "System Settings" }
    );
  }

  return { workspace, operations };
}

function getBreadcrumbTitle(pathname) {
  if (pathname === "/") return "Dashboard";
  if (pathname === "/tickets") return "Tickets";
  if (pathname === "/tickets/new") return "Create Ticket";
  if (pathname.startsWith("/tickets/")) return "Ticket Details";
  if (pathname === "/ai-assistant") return "AI Assistant";
  if (pathname === "/knowledge") return "Knowledge Base";
  if (pathname === "/engineer") return "Support Engineer Workbench";
  if (pathname === "/admin") return "Admin Dashboard";
  if (pathname === "/admin/assignments") return "Ticket Assignment";
  if (pathname === "/admin/users") return "User Management";
  if (pathname === "/admin/teams") return "Team Management";
  if (pathname === "/admin/settings") return "System Settings";
  return "Workspace";
}

export function Layout() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [backendOnline, setBackendOnline] = useState(true);
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);

  useEffect(() => {
    let active = true;
    healthApi
      .check()
      .then(() => {
        if (active) setBackendOnline(true);
      })
      .catch(() => {
        if (active) setBackendOnline(false);
      });
    return () => {
      active = false;
    };
  }, [location.pathname]);

  const { workspace, operations } = getNavSections(user?.role);

  const handleLogout = async () => {
    await logout();
    navigate("/login", { replace: true });
  };

  return (
    <div className="app">
      <aside className={`sidebar ${mobileMenuOpen ? "sidebar-open" : ""}`}>
        <div className="brand-row">
          <div className="brand">
            <div className="brand-icon">R</div>
            <div>
              <h2>ResolveIQ</h2>
              <span>Enterprise AI Support</span>
            </div>
          </div>
          <button
            type="button"
            className="mobile-menu-toggle"
            onClick={() => setMobileMenuOpen((v) => !v)}
            aria-label="Toggle navigation"
          >
            {mobileMenuOpen ? "✕" : "☰"}
          </button>
        </div>

        <div className="sidebar-scroll">
          <p className="menu-label">WORKSPACE</p>
          <nav aria-label="Workspace navigation">
            {workspace.map((item) => (
              <NavLink
                key={item.to}
                to={item.to}
                end={item.end}
                className={({ isActive }) => (isActive ? "nav-item active" : "nav-item")}
                onClick={() => setMobileMenuOpen(false)}
              >
                {item.label}
              </NavLink>
            ))}
          </nav>

          {operations.length > 0 && (
            <>
              <p className="menu-label menu-label-spaced">OPERATIONS &amp; ADMIN</p>
              <nav aria-label="Operations navigation">
                {operations.map((item) => (
                  <NavLink
                    key={item.to}
                    to={item.to}
                    end
                    className={({ isActive }) => (isActive ? "nav-item active" : "nav-item")}
                    onClick={() => setMobileMenuOpen(false)}
                  >
                    {item.label}
                  </NavLink>
                ))}
              </nav>
            </>
          )}
        </div>

        <div className="sidebar-bottom">
          <div className="profile">
            <div className="avatar">{getInitials(user?.fullName)}</div>
            <div className="profile-meta">
              <strong>{user?.fullName || "ResolveIQ User"}</strong>
              <span>{formatRoleLabel(user?.role)}</span>
            </div>
          </div>
          <button type="button" className="logout-button" onClick={handleLogout}>
            Sign Out
          </button>
        </div>
      </aside>

      <main className="main">
        <header className="topbar">
          <div className="topbar-left">
            <span className="breadcrumb">ResolveIQ /</span>
            <strong>{getBreadcrumbTitle(location.pathname)}</strong>
          </div>

          <div className="top-actions">
            <span
              className={`status-pill ${backendOnline ? "status-online" : "status-offline"}`}
            >
              <span className="online-dot" />
              {backendOnline ? "API Connected" : "API Offline"}
            </span>
            <span className="role-chip">{formatRoleLabel(user?.role)}</span>
            <div className="avatar" title={user?.email}>
              {getInitials(user?.fullName)}
            </div>
          </div>
        </header>

        <section className="content">
          <Outlet />
          <footer>
            ResolveIQ © {CURRENT_YEAR} · Enterprise IT Support &amp; AI Ticket Intelligence
          </footer>
        </section>
      </main>
    </div>
  );
}
