import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { AppRoutes } from "../App";
import { AuthProvider } from "../context/AuthContext";
import { ToastProvider } from "../context/ToastContext";

function renderApp(initialPath = "/") {
  return render(
    <MemoryRouter initialEntries={[initialPath]}>
      <ToastProvider>
        <AuthProvider>
          <AppRoutes />
        </AuthProvider>
      </ToastProvider>
    </MemoryRouter>
  );
}

describe("ResolveIQ Frontend Workflows", () => {
  beforeEach(() => {
    vi.restoreAllMocks();
    localStorage.clear();
  });

  it("validates login form and authenticates into dashboard", async () => {
    globalThis.fetch = vi.fn(async (url) => {
      if (url.endsWith("/api/auth/login")) {
        return new Response(
          JSON.stringify({
            token: "jwt-token-123",
            userId: 1,
            fullName: "Alice Employee",
            email: "alice@company.com",
            role: "EMPLOYEE"
          }),
          { status: 200 }
        );
      }
      if (url.endsWith("/api/auth/me")) {
        return new Response(
          JSON.stringify({
            id: 1,
            fullName: "Alice Employee",
            email: "alice@company.com",
            role: "EMPLOYEE",
            active: true
          }),
          { status: 200 }
        );
      }
      if (url.endsWith("/api/dashboard")) {
        return new Response(
          JSON.stringify({
            role: "EMPLOYEE",
            totalTickets: 3,
            newTickets: 1,
            assignedTickets: 1,
            inProgressTickets: 0,
            resolvedTickets: 1,
            closedTickets: 0,
            knowledgeArticlesCount: 4,
            recentTickets: []
          }),
          { status: 200 }
        );
      }
      return new Response(JSON.stringify({ status: "UP" }), { status: 200 });
    });

    renderApp("/login");

    fireEvent.click(screen.getByRole("button", { name: /Sign In/i }));
    expect(await screen.findByText(/Please enter your email and password/i)).toBeInTheDocument();

    fireEvent.change(screen.getByLabelText(/Work Email/i), {
      target: { value: "alice@company.com" }
    });
    fireEvent.change(screen.getByLabelText(/Password/i), {
      target: { value: "Password123!" }
    });
    fireEvent.click(screen.getByRole("button", { name: /Sign In/i }));

    expect(await screen.findByText(/Welcome back, Alice Employee/i)).toBeInTheDocument();
    expect(screen.queryByText(/User Management/i)).not.toBeInTheDocument();
  });

  it("validates registration password mismatch and submits valid registration", async () => {
    globalThis.fetch = vi.fn(async (url) => {
      if (url.endsWith("/api/users/register")) {
        return new Response(
          JSON.stringify({
            id: 2,
            fullName: "Bob Smith",
            email: "bob@company.com",
            role: "EMPLOYEE",
            active: true
          }),
          { status: 201 }
        );
      }
      return new Response("{}", { status: 200 });
    });

    renderApp("/register");

    fireEvent.change(screen.getByLabelText(/Full Name/i), {
      target: { value: "Bob Smith" }
    });
    fireEvent.change(screen.getByLabelText(/Work Email/i), {
      target: { value: "bob@company.com" }
    });
    fireEvent.change(screen.getByLabelText(/^Password$/i), {
      target: { value: "Password123!" }
    });
    fireEvent.change(screen.getByLabelText(/Confirm Password/i), {
      target: { value: "Mismatch123!" }
    });
    fireEvent.click(screen.getByRole("button", { name: /Create Employee Account/i }));

    expect(await screen.findByText(/Passwords do not match/i)).toBeInTheDocument();

    fireEvent.change(screen.getByLabelText(/Confirm Password/i), {
      target: { value: "Password123!" }
    });
    fireEvent.click(screen.getByRole("button", { name: /Create Employee Account/i }));

    await waitFor(() => {
      expect(globalThis.fetch).toHaveBeenCalledWith(
        expect.stringMatching(/\/api\/users\/register$/),
        expect.objectContaining({ method: "POST" })
      );
    });
  });

  it("blocks EMPLOYEE from admin-only routes", async () => {
    localStorage.setItem("resolveiq_token", "emp-jwt");
    localStorage.setItem(
      "resolveiq_user",
      JSON.stringify({
        id: 1,
        fullName: "Alice Employee",
        email: "alice@company.com",
        role: "EMPLOYEE"
      })
    );

    globalThis.fetch = vi.fn(async (url) => {
      if (url.endsWith("/api/auth/me")) {
        return new Response(
          JSON.stringify({
            id: 1,
            fullName: "Alice Employee",
            email: "alice@company.com",
            role: "EMPLOYEE",
            active: true
          }),
          { status: 200 }
        );
      }
      return new Response(JSON.stringify({ status: "UP" }), { status: 200 });
    });

    renderApp("/admin/users");
    expect(await screen.findByText(/Access Restricted/i)).toBeInTheDocument();
  });

  it("submits Create Ticket workflow and navigates to Ticket Details", async () => {
    localStorage.setItem("resolveiq_token", "emp-jwt");
    localStorage.setItem(
      "resolveiq_user",
      JSON.stringify({
        id: 1,
        fullName: "Alice Employee",
        email: "alice@company.com",
        role: "EMPLOYEE"
      })
    );

    globalThis.fetch = vi.fn(async (url, opts) => {
      if (url.endsWith("/api/auth/me")) {
        return new Response(
          JSON.stringify({
            id: 1,
            fullName: "Alice Employee",
            email: "alice@company.com",
            role: "EMPLOYEE",
            active: true
          }),
          { status: 200 }
        );
      }
      if (url.endsWith("/api/tickets") && opts?.method === "POST") {
        return new Response(
          JSON.stringify({
            id: 42,
            title: "VPN Error 789",
            description: "Cannot connect",
            status: "NEW",
            priority: "HIGH"
          }),
          { status: 201 }
        );
      }
      if (url.endsWith("/api/tickets/42")) {
        return new Response(
          JSON.stringify({
            id: 42,
            title: "VPN Error 789",
            description: "Cannot connect",
            status: "NEW",
            priority: "HIGH",
            createdById: 1,
            createdByName: "Alice Employee"
          }),
          { status: 200 }
        );
      }
      return new Response(JSON.stringify([]), { status: 200 });
    });

    renderApp("/tickets/new");
    const summaryInput = await screen.findByLabelText(/Issue Summary/i);
    fireEvent.change(summaryInput, {
      target: { value: "VPN Error 789" }
    });
    fireEvent.change(screen.getByLabelText(/Detailed Description/i), {
      target: { value: "Cannot connect to VPN gateway" }
    });
    fireEvent.click(screen.getByRole("button", { name: /Submit Support Ticket/i }));

    expect(await screen.findByText(/#42 · VPN Error 789/i)).toBeInTheDocument();
  });

  it("renders AI Assistant sources and graceful offline fallback", async () => {
    localStorage.setItem("resolveiq_token", "emp-jwt");
    localStorage.setItem(
      "resolveiq_user",
      JSON.stringify({
        id: 1,
        fullName: "Alice Employee",
        email: "alice@company.com",
        role: "EMPLOYEE"
      })
    );

    globalThis.fetch = vi.fn(async (url) => {
      if (url.endsWith("/api/auth/me")) {
        return new Response(
          JSON.stringify({
            id: 1,
            fullName: "Alice Employee",
            email: "alice@company.com",
            role: "EMPLOYEE",
            active: true
          }),
          { status: 200 }
        );
      }
      if (url.endsWith("/api/rag/ask")) {
        return new Response(
          JSON.stringify({
            question: "How to fix VPN?",
            answer: "Matching KB guides found while AI model is offline.",
            aiAvailable: false,
            fallbackReason: "AI model service is currently unreachable",
            sources: [
              {
                id: 7,
                title: "Corporate VPN Troubleshooting",
                category: "Network",
                similarity: 88.5
              }
            ]
          }),
          { status: 200 }
        );
      }
      return new Response(JSON.stringify({ status: "UP" }), { status: 200 });
    });

    renderApp("/ai-assistant");
    const questionInput = await screen.findByLabelText(/Ask a Question/i);
    fireEvent.change(questionInput, {
      target: { value: "How to fix VPN?" }
    });
    fireEvent.click(screen.getByRole("button", { name: /Ask ResolveIQ AI/i }));

    expect(await screen.findByText(/AI Model Offline · KB Fallback/i)).toBeInTheDocument();
    expect(screen.getByText(/Corporate VPN Troubleshooting/i)).toBeInTheDocument();
  });
});
