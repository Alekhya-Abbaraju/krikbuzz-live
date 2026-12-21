
package com.krikbuzz.dto;

public class InningsResponse {

    private Long id;
    private Long matchId;
    private Integer inningsNumber;
    private String battingTeam;
    private Integer totalRuns;
    private Integer wickets;
    private Integer legalBalls;

    public InningsResponse() {
    }

    public InningsResponse(
            Long id,
            Long matchId,
            Integer inningsNumber,
            String battingTeam,
            Integer totalRuns,
            Integer wickets,
            Integer legalBalls
    ) {
        this.id = id;
        this.matchId = matchId;
        this.inningsNumber = inningsNumber;
        this.battingTeam = battingTeam;
        this.totalRuns = totalRuns;
        this.wickets = wickets;
        this.legalBalls = legalBalls;
    }

    public Long getId() {
        return id;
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
}
