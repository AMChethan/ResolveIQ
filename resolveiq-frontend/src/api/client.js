const API_BASE_URL = (import.meta.env.VITE_API_URL || "http://localhost:8080").replace(/\/+$/, "");

let unauthorizedHandler = null;

export function setUnauthorizedHandler(handler) {
  unauthorizedHandler = handler;
}

export function getToken() {
  return localStorage.getItem("resolveiq_token") || "";
}

export function setToken(token) {
  if (token) {
    localStorage.setItem("resolveiq_token", token);
  } else {
    localStorage.removeItem("resolveiq_token");
  }
}

export class ApiError extends Error {
  constructor(message, status, details = null) {
    super(message);
    this.name = "ApiError";
    this.status = status;
    this.details = details;
  }
}

async function request(path, options = {}) {
  const {
    method = "GET",
    body = undefined,
    auth = true,
    headers = {},
    skipUnauthorizedHandler = false
  } = options;

  const requestHeaders = {
    Accept: "application/json",
    ...headers
  };

  if (body !== undefined) {
    requestHeaders["Content-Type"] = "application/json";
  }

  const token = getToken();
  if (auth && token) {
    requestHeaders.Authorization = `Bearer ${token}`;
  }

  let response;
  try {
    response = await fetch(`${API_BASE_URL}${path}`, {
      method,
      headers: requestHeaders,
      body: body !== undefined ? JSON.stringify(body) : undefined
    });
  } catch {
    throw new ApiError("Unable to reach the ResolveIQ backend server.", 0);
  }

  const text = await response.text();
  let data = null;

  if (text.trim()) {
    try {
      data = JSON.parse(text);
    } catch {
      data = { message: text };
    }
  }

  if (!response.ok) {
    if (response.status === 401 && auth && !skipUnauthorizedHandler && unauthorizedHandler) {
      unauthorizedHandler();
    }

    const message =
      (Array.isArray(data?.messages) && data.messages[0]) ||
      data?.detail ||
      data?.message ||
      data?.error ||
      (response.status === 403
        ? "You do not have permission to perform this action."
        : `Request failed (HTTP ${response.status})`);

    throw new ApiError(message, response.status, data);
  }

  return data;
}

export const authApi = {
  login: (payload) =>
    request("/api/auth/login", { method: "POST", body: payload, auth: false }),
  register: (payload) =>
    request("/api/users/register", { method: "POST", body: payload, auth: false }),
  me: () => request("/api/auth/me"),
  logout: () =>
    request("/api/auth/logout", { method: "POST", skipUnauthorizedHandler: true })
};

export const dashboardApi = {
  get: () => request("/api/dashboard"),
  getEmployee: () => request("/api/dashboard/employee"),
  getEngineer: () => request("/api/dashboard/engineer"),
  getAdmin: () => request("/api/dashboard/admin")
};

export const ticketsApi = {
  list: ({ page = 0, size = 10, status = "", priority = "", keyword = "", sort = "createdAt,desc" } = {}) => {
    const params = new URLSearchParams();
    params.set("page", String(page));
    params.set("size", String(size));
    params.set("sort", sort);
    if (status) params.set("status", status);
    if (priority) params.set("priority", priority);
    if (keyword && keyword.trim()) params.set("keyword", keyword.trim());
    return request(`/api/tickets?${params.toString()}`);
  },
  getById: (id) => request(`/api/tickets/${id}`),
  create: (payload) => request("/api/tickets", { method: "POST", body: payload }),
  update: (id, payload) => request(`/api/tickets/${id}`, { method: "PUT", body: payload }),
  updateStatus: (id, payload) =>
    request(`/api/tickets/${id}/status`, { method: "PATCH", body: payload }),
  remove: (id) => request(`/api/tickets/${id}`, { method: "DELETE" })
};

export const commentsApi = {
  listByTicket: (ticketId) => request(`/api/ticket-comments/ticket/${ticketId}`),
  add: (payload) => request("/api/ticket-comments", { method: "POST", body: payload })
};

export const historyApi = {
  listByTicket: (ticketId) => request(`/api/ticket-history/ticket/${ticketId}`)
};

export const assignmentsApi = {
  assign: (payload) => request("/api/ticket-assignments", { method: "POST", body: payload }),
  historyByTicket: (ticketId) => request(`/api/ticket-assignments/ticket/${ticketId}`),
  smartRecommendations: (ticketId) =>
    request(`/api/assignments/smart-recommendations/${ticketId}`)
};

export const usersApi = {
  list: () => request("/api/users"),
  listEngineers: () => request("/api/users/support-engineers"),
  create: (payload) => request("/api/users", { method: "POST", body: payload }),
  updateRole: (id, role) =>
    request(`/api/users/${id}/role`, { method: "PATCH", body: { role } }),
  updateStatus: (id, active) =>
    request(`/api/users/${id}/status`, { method: "PATCH", body: { active } })
};

export const teamsApi = {
  list: () => request("/api/teams"),
  create: (payload) => request("/api/teams", { method: "POST", body: payload }),
  update: (id, payload) => request(`/api/teams/${id}`, { method: "PUT", body: payload }),
  remove: (id) => request(`/api/teams/${id}`, { method: "DELETE" }),
  members: (teamId) => request(`/api/team-memberships/team/${teamId}`),
  addMember: (payload) => request("/api/team-memberships", { method: "POST", body: payload }),
  updateMember: (membershipId, payload) =>
    request(`/api/team-memberships/${membershipId}`, { method: "PATCH", body: payload }),
  removeMember: (membershipId) =>
    request(`/api/team-memberships/${membershipId}`, { method: "DELETE" })
};

export const knowledgeApi = {
  list: () => request("/api/knowledge"),
  search: (keyword) =>
    request(`/api/knowledge/search?keyword=${encodeURIComponent(keyword)}`),
  create: (payload) => request("/api/knowledge", { method: "POST", body: payload }),
  update: (id, payload) => request(`/api/knowledge/${id}`, { method: "PUT", body: payload }),
  remove: (id) => request(`/api/knowledge/${id}`, { method: "DELETE" }),
  reindex: () => request("/api/knowledge/reindex", { method: "POST" })
};

export const ragApi = {
  ask: (question) => request("/api/rag/ask", { method: "POST", body: { question } }),
  search: (query) => request(`/api/rag/search?query=${encodeURIComponent(query)}`)
};

export const aiApi = {
  getAnalysis: (ticketId) => request(`/api/ai/tickets/${ticketId}/analysis`),
  analyzeTicket: (ticketId) =>
    request(`/api/ai/tickets/${ticketId}/analyze`, { method: "POST" }),
  retryAnalysis: (ticketId) =>
    request(`/api/ai/tickets/${ticketId}/retry`, { method: "POST" }),
  similarTickets: (ticketId) => request(`/api/ai/tickets/${ticketId}/similar`)
};

export const settingsApi = {
  list: () => request("/api/admin/settings"),
  update: (key, payload) =>
    request(`/api/admin/settings/${encodeURIComponent(key)}`, {
      method: "PUT",
      body: payload
    })
};

export const healthApi = {
  check: () => request("/api/health", { auth: false })
};
