package com.krikbuzz.dto;

public class LiveBallEvent {

    private String type;
    private Long matchId;
    private Long inningsId;
    private Integer sequenceNumber;

    private String batter;
    private String bowler;

    private Integer runs;
    private Integer extraRuns;
    private String extraType;

    private Boolean wicket;
    private String wicketType;
    private String dismissedBatter;

    private Boolean legalDelivery;
    private String commentary;

    private Integer totalRuns;
    private Integer totalWickets;
    private Integer legalBalls;
    private String overs;
    private Double runRate;

    public LiveBallEvent(
            String type,
            Long matchId,
            Long inningsId,
            Integer sequenceNumber,
            String batter,
            String bowler,
            Integer runs,
            Integer extraRuns,
            String extraType,
            Boolean wicket,
            String wicketType,
            String dismissedBatter,
            Boolean legalDelivery,
            String commentary,
            Integer totalRuns,
            Integer totalWickets,
            Integer legalBalls,
            String overs,
            Double runRate
    ) {
        this.type = type;
        this.matchId = matchId;
        this.inningsId = inningsId;
        this.sequenceNumber = sequenceNumber;
        this.batter = batter;
        this.bowler = bowler;
        this.runs = runs;
        this.extraRuns = extraRuns;
        this.extraType = extraType;
        this.wicket = wicket;
        this.wicketType = wicketType;
        this.dismissedBatter = dismissedBatter;
        this.legalDelivery = legalDelivery;
        this.commentary = commentary;
        this.totalRuns = totalRuns;
        this.totalWickets = totalWickets;
        this.legalBalls = legalBalls;
        this.overs = overs;
        this.runRate = runRate;
    }

    public String getType() {
        return type;
    }

    public Long getMatchId() {
        return matchId;
    }

    public Long getInningsId() {
        return inningsId;
    }

    public Integer getSequenceNumber() {
        return sequenceNumber;
    }

    public String getBatter() {
        return batter;
    }

    public String getBowler() {
        return bowler;
    }

    public Integer getRuns() {
        return runs;
    }

    public Integer getExtraRuns() {
        return extraRuns;
    }

    public String getExtraType() {
        return extraType;
    }

    public Boolean getWicket() {
        return wicket;
    }

    public String getWicketType() {
        return wicketType;
    }

    public String getDismissedBatter() {
        return dismissedBatter;
    }

    public Boolean getLegalDelivery() {
        return legalDelivery;
    }

    public String getCommentary() {
        return commentary;
    }

    public Integer getTotalRuns() {
        return totalRuns;
    }

    public Integer getTotalWickets() {
        return totalWickets;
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