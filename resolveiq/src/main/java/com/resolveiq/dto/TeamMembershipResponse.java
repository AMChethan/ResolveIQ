package com.resolveiq.dto;

import java.time.LocalDateTime;

public class TeamMembershipResponse {

    private Long id;
    private Long userId;
    private String userName;
    private Long teamId;
    private String teamName;
    private String skills;
    private Integer maxWorkload;
    private LocalDateTime joinedAt;

    public TeamMembershipResponse(
            Long id,
            Long userId,
            String userName,
            Long teamId,
            String teamName,
            String skills,
            Integer maxWorkload,
            LocalDateTime joinedAt) {

        this.id = id;
        this.userId = userId;
        this.userName = userName;
        this.teamId = teamId;
        this.teamName = teamName;
        this.skills = skills;
        this.maxWorkload = maxWorkload;
        this.joinedAt = joinedAt;
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public String getUserName() { return userName; }
    public Long getTeamId() { return teamId; }
    public String getTeamName() { return teamName; }
    public String getSkills() { return skills; }
    public Integer getMaxWorkload() { return maxWorkload; }
    public LocalDateTime getJoinedAt() { return joinedAt; }
}