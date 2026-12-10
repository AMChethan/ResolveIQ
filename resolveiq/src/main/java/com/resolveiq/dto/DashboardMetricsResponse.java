package com.resolveiq.dto;

import java.util.List;
import java.util.Map;

public class DashboardMetricsResponse {

    private String role;
    private long totalTickets;
    private long newTickets;
    private long assignedTickets;
    private long inProgressTickets;
    private long resolvedTickets;
    private long closedTickets;
    private long unassignedTickets;
    private long highOrCriticalTickets;
    private long totalUsers;
    private long supportEngineersCount;
    private long totalTeams;
    private long knowledgeArticlesCount;
    private long aiCompletedCount;
    private long aiFailedCount;
    private Map<String, Long> ticketsByStatus;
    private Map<String, Long> ticketsByPriority;
    private List<TeamWorkloadDto> teamWorkloads;
    private List<TicketResponse> recentTickets;

    public DashboardMetricsResponse() {
    }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public long getTotalTickets() { return totalTickets; }
    public void setTotalTickets(long totalTickets) { this.totalTickets = totalTickets; }

    public long getNewTickets() { return newTickets; }
    public void setNewTickets(long newTickets) { this.newTickets = newTickets; }

    public long getAssignedTickets() { return assignedTickets; }
    public void setAssignedTickets(long assignedTickets) { this.assignedTickets = assignedTickets; }

    public long getInProgressTickets() { return inProgressTickets; }
    public void setInProgressTickets(long inProgressTickets) { this.inProgressTickets = inProgressTickets; }

    public long getResolvedTickets() { return resolvedTickets; }
    public void setResolvedTickets(long resolvedTickets) { this.resolvedTickets = resolvedTickets; }

    public long getClosedTickets() { return closedTickets; }
    public void setClosedTickets(long closedTickets) { this.closedTickets = closedTickets; }

    public long getUnassignedTickets() { return unassignedTickets; }
    public void setUnassignedTickets(long unassignedTickets) { this.unassignedTickets = unassignedTickets; }

    public long getHighOrCriticalTickets() { return highOrCriticalTickets; }
    public void setHighOrCriticalTickets(long highOrCriticalTickets) { this.highOrCriticalTickets = highOrCriticalTickets; }

    public long getTotalUsers() { return totalUsers; }
    public void setTotalUsers(long totalUsers) { this.totalUsers = totalUsers; }

    public long getSupportEngineersCount() { return supportEngineersCount; }
    public void setSupportEngineersCount(long supportEngineersCount) { this.supportEngineersCount = supportEngineersCount; }

    public long getTotalTeams() { return totalTeams; }
    public void setTotalTeams(long totalTeams) { this.totalTeams = totalTeams; }

    public long getKnowledgeArticlesCount() { return knowledgeArticlesCount; }
    public void setKnowledgeArticlesCount(long knowledgeArticlesCount) { this.knowledgeArticlesCount = knowledgeArticlesCount; }

    public long getAiCompletedCount() { return aiCompletedCount; }
    public void setAiCompletedCount(long aiCompletedCount) { this.aiCompletedCount = aiCompletedCount; }

    public long getAiFailedCount() { return aiFailedCount; }
    public void setAiFailedCount(long aiFailedCount) { this.aiFailedCount = aiFailedCount; }

    public Map<String, Long> getTicketsByStatus() { return ticketsByStatus; }
    public void setTicketsByStatus(Map<String, Long> ticketsByStatus) { this.ticketsByStatus = ticketsByStatus; }

    public Map<String, Long> getTicketsByPriority() { return ticketsByPriority; }
    public void setTicketsByPriority(Map<String, Long> ticketsByPriority) { this.ticketsByPriority = ticketsByPriority; }

    public List<TeamWorkloadDto> getTeamWorkloads() { return teamWorkloads; }
    public void setTeamWorkloads(List<TeamWorkloadDto> teamWorkloads) { this.teamWorkloads = teamWorkloads; }

    public List<TicketResponse> getRecentTickets() { return recentTickets; }
    public void setRecentTickets(List<TicketResponse> recentTickets) { this.recentTickets = recentTickets; }

    public static class TeamWorkloadDto {
        private Long teamId;
        private String teamName;
        private long memberCount;
        private long activeTickets;

        public TeamWorkloadDto(Long teamId, String teamName, long memberCount, long activeTickets) {
            this.teamId = teamId;
            this.teamName = teamName;
            this.memberCount = memberCount;
            this.activeTickets = activeTickets;
        }

        public Long getTeamId() { return teamId; }
        public String getTeamName() { return teamName; }
        public long getMemberCount() { return memberCount; }
        public long getActiveTickets() { return activeTickets; }
    }
}
