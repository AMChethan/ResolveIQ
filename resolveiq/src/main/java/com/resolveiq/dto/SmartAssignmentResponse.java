
package com.resolveiq.dto;

public class SmartAssignmentResponse {

    private Long teamId;
    private String teamName;

    private Long employeeId;
    private String employeeName;

    private double score;
    private double skillMatch;
    private double workloadScore;

    private int currentWorkload;
    private int maxWorkload;

    private String recommendationReason;

    public SmartAssignmentResponse(
            Long teamId,
            String teamName,
            Long employeeId,
            String employeeName,
            double score,
            double skillMatch,
            double workloadScore,
            int currentWorkload,
            int maxWorkload,
            String recommendationReason) {

        this.teamId = teamId;
        this.teamName = teamName;
        this.employeeId = employeeId;
        this.employeeName = employeeName;
        this.score = score;
        this.skillMatch = skillMatch;
        this.workloadScore = workloadScore;
        this.currentWorkload = currentWorkload;
        this.maxWorkload = maxWorkload;
        this.recommendationReason = recommendationReason;
    }

    public Long getTeamId() {
        return teamId;
    }

    public String getTeamName() {
        return teamName;
    }

    public Long getEmployeeId() {
        return employeeId;
    }

    public String getEmployeeName() {
        return employeeName;
    }

    public double getScore() {
        return score;
    }

    public double getSkillMatch() {
        return skillMatch;
    }

    public double getWorkloadScore() {
        return workloadScore;
    }

    public int getCurrentWorkload() {
        return currentWorkload;
    }

    public int getMaxWorkload() {
        return maxWorkload;
    }

    public String getRecommendationReason() {
        return recommendationReason;
    }
}
