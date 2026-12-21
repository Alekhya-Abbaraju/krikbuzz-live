package com.krikbuzz.dto;

public class ScoreboardResponse {

    private Long inningsId;
    private Long matchId;
    private Integer inningsNumber;
    private String battingTeam;

    private Integer totalRuns;
    private Integer wickets;
    private Integer legalBalls;

    private String overs;
    private Double runRate;

    public ScoreboardResponse(
            Long inningsId,
            Long matchId,
            Integer inningsNumber,
            String battingTeam,
            Integer totalRuns,
            Integer wickets,
            Integer legalBalls,
            String overs,
            Double runRate
    ) {
        this.inningsId = inningsId;
        this.matchId = matchId;
        this.inningsNumber = inningsNumber;
        this.battingTeam = battingTeam;
        this.totalRuns = totalRuns;
        this.wickets = wickets;
        this.legalBalls = legalBalls;
        this.overs = overs;
        this.runRate = runRate;
    }

    public Long getInningsId() {
        return inningsId;
    }

    public Long getMatchId() {
        return matchId;
    }

    public Integer getInningsNumber() {
        return inningsNumber;
    }

    public String getBattingTeam() {
        return battingTeam;
    }

    public Integer getTotalRuns() {
        return totalRuns;
    }

    public Integer getWickets() {
        return wickets;
    }

    public Integer getLegalBalls() {
        return legalBalls;
    }

    public String getOvers() {
        return overs;
    }

    public Double getRunRate() {
        return runRate;
    }
}