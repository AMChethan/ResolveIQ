const STATUS_LABELS = {
  NEW: "New",
  ASSIGNED: "Assigned",
  IN_PROGRESS: "In Progress",
  RESOLVED: "Resolved",
  CLOSED: "Closed"
};

export function StatusBadge({ status }) {
  const normalized = (status || "NEW").toUpperCase();
  const label = STATUS_LABELS[normalized] || normalized;
  return <span className={`badge badge-status-${normalized.toLowerCase()}`}>{label}</span>;
}

export function PriorityBadge({ priority }) {
  const normalized = (priority || "MEDIUM").toUpperCase();
  return <span className={`badge badge-priority-${normalized.toLowerCase()}`}>{normalized}</span>;
}

export function AiStatusBadge({ status }) {
  const normalized = (status || "PENDING").toUpperCase();
  return <span className={`badge badge-ai-${normalized.toLowerCase()}`}>{normalized}</span>;
}
