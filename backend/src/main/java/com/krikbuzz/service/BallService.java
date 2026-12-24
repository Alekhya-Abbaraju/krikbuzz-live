
package com.krikbuzz.service;

import com.krikbuzz.dto.BallResponse;
import com.krikbuzz.dto.LiveBallEvent;
import com.krikbuzz.entity.Ball;
import com.krikbuzz.entity.Innings;
import com.krikbuzz.repository.BallRepository;
import com.krikbuzz.repository.InningsRepository;
import com.krikbuzz.websocket.MatchWebSocketHandler;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import com.krikbuzz.entity.Prediction;
import com.krikbuzz.repository.PredictionRepository;

import java.util.List;

@Service
public class BallService {

    private final BallRepository ballRepository;
    private final InningsRepository inningsRepository;
    private final MatchWebSocketHandler matchWebSocketHandler;
    private final PredictionRepository predictionRepository;

    public BallService(
            BallRepository ballRepository,
            InningsRepository inningsRepository,
            MatchWebSocketHandler matchWebSocketHandler,
            PredictionRepository predictionRepository
    ) {
        this.ballRepository = ballRepository;
        this.inningsRepository = inningsRepository;
        this.matchWebSocketHandler = matchWebSocketHandler;
        this.predictionRepository=predictionRepository;
    }

    private BallResponse convertToResponse(Ball ball) {
        return new BallResponse(
                ball.getId(),
                ball.getInnings().getId(),
                ball.getSequenceNumber(),
                ball.getOverNumber(),
                ball.getBallInOver(),
                ball.getBatter(),
                ball.getBowler(),
                ball.getRuns(),
                ball.getExtraRuns(),
                ball.getExtraType(),
                ball.getWicket(),
                ball.getWicketType(),
                ball.getDismissedBatter(),
                ball.getLegalDelivery(),
                ball.getCommentary()
        );
    }
    private void lockPredictions(Long inningsId, Integer overNumber) {

        List<Prediction> predictions =
                predictionRepository.findByInningsIdAndOverNumber(
                        inningsId,
                        overNumber
                );

        for (Prediction prediction : predictions) {
            prediction.setLocked(true);
        }

        predictionRepository.saveAll(predictions);
    }

    private void scorePredictions(
            Long inningsId,
            Integer overNumber,
            int actualRuns
    ) {

        List<Prediction> predictions =
                predictionRepository.findByInningsIdAndOverNumber(
                        inningsId,
                        overNumber
                );
        for (Prediction prediction : predictions) {
            int difference = Math.abs(
                    prediction.getPredictedRuns() - actualRuns
            );
            int points;
            if (difference == 0) {
                points = 10;
            } else if (difference == 1) {
                points = 7;
            } else if (difference == 2) {
                points = 5;
            } else if (difference == 3) {
                points = 3;
            } else if (difference == 4) {
                points = 1;
            } else {
                points = 0;
            }
            prediction.setLocked(true);
            prediction.setActualRuns(actualRuns);
            prediction.setPoints(points);
        }
        predictionRepository.saveAll(predictions);
    }
    @Transactional
    public BallResponse recordBall(Long inningsId, Ball ball) {
        Innings innings = inningsRepository.findById(inningsId)
                .orElseThrow(() ->
                        new RuntimeException("Innings not found: " + inningsId)
                );
        if (innings.getWickets() >= 10) {
            throw new IllegalArgumentException(
                    "All wickets have fallen. Innings is complete."
            );
        }
        if (ball.getRuns() == null ||
                ball.getRuns() < 0 ||
                ball.getRuns() > 6) {
            throw new IllegalArgumentException(
                    "Runs must be between 0 and 6"
            );
        }

        if (ball.getExtraRuns() == null || ball.getExtraRuns() < 0) {
            throw new IllegalArgumentException(
                    "Extra runs cannot be negative"
            );
        }
        if (ball.getBatter() == null || ball.getBatter().isBlank() ||
                ball.getBowler() == null || ball.getBowler().isBlank()) {
            throw new IllegalArgumentException(
                    "Batter and bowler are required"
            );
        }
        String extraType = ball.getExtraType();
        if (extraType != null) {
            extraType = extraType.toUpperCase();
            if (!List.of("WIDE", "NO_BALL", "BYE", "LEG_BYE")
                    .contains(extraType)) {
                throw new IllegalArgumentException(
                        "Invalid extra type"
                );
            }
        }

        if (("WIDE".equals(extraType) ||
                "NO_BALL".equals(extraType)) &&
                ball.getExtraRuns() < 1) {
            throw new IllegalArgumentException(
                    "Wide and no-ball must include at least one extra run"
            );
        }

        boolean legalDelivery =
                !"WIDE".equals(extraType) &&
                        !"NO_BALL".equals(extraType);

        if (Boolean.TRUE.equals(ball.getWicket()) &&
                (ball.getWicketType() == null ||
                        ball.getWicketType().isBlank() ||
                        ball.getDismissedBatter() == null ||
                        ball.getDismissedBatter().isBlank())) {
            throw new IllegalArgumentException(
                    "Wicket type and dismissed batter are required"
            );
        }

        int currentLegalBalls = innings.getLegalBalls();

        int sequenceNumber =
                (int) ballRepository.countByInningsId(inningsId) + 1;

        ball.setInnings(innings);
        ball.setSequenceNumber(sequenceNumber);
        ball.setOverNumber(currentLegalBalls / 6 + 1);
        ball.setBallInOver(currentLegalBalls % 6 + 1);
        ball.setExtraType(extraType);
        ball.setLegalDelivery(legalDelivery);

        if (ball.getWicket() == null) {
            ball.setWicket(false);
        }
        Ball savedBall = ballRepository.save(ball);

        int totalRunsThisBall = ball.getRuns() + ball.getExtraRuns();
        innings.setTotalRuns(
                innings.getTotalRuns() + totalRunsThisBall
        );
        if (Boolean.TRUE.equals(ball.getWicket())) {
            innings.setWickets(innings.getWickets() + 1);
        }
        if (legalDelivery) {
            innings.setLegalBalls(innings.getLegalBalls() + 1);
        }

        inningsRepository.save(innings);
        List<Ball> currentOverBalls =
                ballRepository.findByInningsIdAndOverNumberOrderBySequenceNumberAsc(
                        inningsId,
                        savedBall.getOverNumber()
                );

        if (currentOverBalls.size() == 1) {
            lockPredictions(inningsId, savedBall.getOverNumber());
        }
        boolean overComplete =
                legalDelivery && innings.getLegalBalls() % 6 == 0;

        boolean inningsComplete = innings.getWickets() >= 10;

        if (overComplete || inningsComplete) {

            int actualRuns = currentOverBalls.stream()
                    .mapToInt(b -> b.getRuns() + b.getExtraRuns())
                    .sum();

            scorePredictions(
                    inningsId,
                    savedBall.getOverNumber(),
                    actualRuns
            );
        }
        int totalRuns = innings.getTotalRuns();
        int totalWickets = innings.getWickets();
        int legalBalls = innings.getLegalBalls();

        String overs = (legalBalls / 6) + "." + (legalBalls % 6);

        double runRate = legalBalls == 0
                ? 0.0
                : (totalRuns * 6.0) / legalBalls;

        LiveBallEvent liveEvent = new LiveBallEvent(
                "BALL_UPDATE",
                innings.getMatch().getId(),
                innings.getId(),
                savedBall.getSequenceNumber(),
                savedBall.getBatter(),
                savedBall.getBowler(),
                savedBall.getRuns(),
                savedBall.getExtraRuns(),
                savedBall.getExtraType(),
                savedBall.getWicket(),
                savedBall.getWicketType(),
                savedBall.getDismissedBatter(),
                savedBall.getLegalDelivery(),
                savedBall.getCommentary(),
                totalRuns,
                totalWickets,
                legalBalls,
                overs,
                Math.round(runRate * 100.0) / 100.0
        );
        Long matchId = innings.getMatch().getId();
        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        matchWebSocketHandler.broadcast(matchId, liveEvent);
                    }
                }
        );
        return convertToResponse(savedBall);
    }
    @Transactional(readOnly = true)
    public List<BallResponse> getBallsByInnings(Long inningsId) {

        if (!inningsRepository.existsById(inningsId)) {
            throw new RuntimeException(
                    "Innings not found: " + inningsId
            );
        }

        return ballRepository
                .findByInningsIdOrderBySequenceNumberAsc(inningsId)
                .stream()
                .map(this::convertToResponse)
                .toList();
    }
    @Transactional(readOnly = true)
    public BallResponse getBallById(Long id) {

        Ball ball = ballRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Ball not found: " + id)
                );

        return convertToResponse(ball);
    }
}
