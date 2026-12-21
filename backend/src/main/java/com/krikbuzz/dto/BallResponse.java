
package com.krikbuzz.dto;

public class BallResponse {

    private Long id;
    private Long inningsId;
    private Integer sequenceNumber;
    private Integer overNumber;
    private Integer ballInOver;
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

    public BallResponse(
            Long id,
            Long inningsId,
            Integer sequenceNumber,
            Integer overNumber,
            Integer ballInOver,
            String batter,
            String bowler,
            Integer runs,
            Integer extraRuns,
            String extraType,
            Boolean wicket,
            String wicketType,
            String dismissedBatter,
            Boolean legalDelivery,
            String commentary
    ) {
        this.id = id;
        this.inningsId = inningsId;
        this.sequenceNumber = sequenceNumber;
        this.overNumber = overNumber;
        this.ballInOver = ballInOver;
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
    }

    public Long getId() {
        return id;
    }

    public Long getInningsId() {
        return inningsId;
    }

    public Integer getSequenceNumber() {
        return sequenceNumber;
    }

    public Integer getOverNumber() {
        return overNumber;
    }

    public Integer getBallInOver() {
        return ballInOver;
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
}
