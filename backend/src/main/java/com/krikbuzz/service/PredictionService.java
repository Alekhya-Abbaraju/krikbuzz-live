
package com.krikbuzz.service;

import com.krikbuzz.dto.PredictionRequest;
import com.krikbuzz.dto.PredictionResponse;
import com.krikbuzz.entity.AppUser;
import com.krikbuzz.entity.Ball;
import com.krikbuzz.entity.Innings;
import com.krikbuzz.entity.Prediction;
import com.krikbuzz.entity.UserRole;
import com.krikbuzz.repository.AppUserRepository;
import com.krikbuzz.repository.BallRepository;
import com.krikbuzz.repository.InningsRepository;
import com.krikbuzz.repository.PredictionRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import com.krikbuzz.dto.LeaderboardResponse;
import java.util.ArrayList;
@Service
public class PredictionService {

    private final PredictionRepository predictionRepository;
    private final AppUserRepository appUserRepository;
    private final InningsRepository inningsRepository;
    private final BallRepository ballRepository;

    public PredictionService(
            PredictionRepository predictionRepository,
            AppUserRepository appUserRepository,
            InningsRepository inningsRepository,
            BallRepository ballRepository
    ) {
        this.predictionRepository = predictionRepository;
        this.appUserRepository = appUserRepository;
        this.inningsRepository = inningsRepository;
        this.ballRepository = ballRepository;
    }

    @Transactional
    public PredictionResponse submitPrediction(
            Long inningsId,
            PredictionRequest request,
            String email
    ) {
        AppUser fan = appUserRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() ->
                        new RuntimeException("User not found")
                );
        if (fan.getRole() != UserRole.FAN) {
            throw new IllegalArgumentException(
                    "Only fans can submit predictions"
            );
        }
        Innings innings = inningsRepository.findById(inningsId)
                .orElseThrow(() ->
                        new RuntimeException("Innings not found")
                );

        if (innings.getWickets() >= 10) {
            throw new IllegalArgumentException(
                    "Cannot predict because the innings is complete"
            );
        }
        if (request.predictedRuns() == null ||
                request.predictedRuns() < 0 ||
                request.predictedRuns() > 100) {
            throw new IllegalArgumentException(
                    "Predicted runs must be between 0 and 100"
            );
        }

        int overNumber = innings.getLegalBalls() / 6 + 1;

        boolean alreadyPredicted =
                predictionRepository.existsByFanIdAndInningsIdAndOverNumber(
                        fan.getId(),
                        inningsId,
                        overNumber
                );

        if (alreadyPredicted) {
            throw new IllegalArgumentException(
                    "You have already predicted for this over"
            );
        }
        List<Ball> balls =
                ballRepository.findByInningsIdOrderBySequenceNumberAsc(
                        inningsId
                );

        boolean overAlreadyStarted = balls.stream()
                .anyMatch(ball ->
                        ball.getOverNumber().equals(overNumber)
                );

        if (overAlreadyStarted) {
            throw new IllegalArgumentException(
                    "Predictions are locked because this over has started"
            );
        }
        Prediction prediction = new Prediction();

        prediction.setFan(fan);
        prediction.setInnings(innings);
        prediction.setOverNumber(overNumber);
        prediction.setPredictedRuns(request.predictedRuns());
        prediction.setLocked(false);

        Prediction saved = predictionRepository.save(prediction);

        return convertToResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<LeaderboardResponse> getLeaderboard(Long matchId) {

        List<Object[]> results =
                predictionRepository.findLeaderboardByMatchId(matchId);

        List<LeaderboardResponse> leaderboard = new ArrayList<>();

        int rank = 1;

        for (Object[] row : results) {
            Long fanId = ((Number) row[0]).longValue();
            String fanEmail = (String) row[1];
            Long totalPoints = ((Number) row[2]).longValue();

            leaderboard.add(
                    new LeaderboardResponse(
                            rank++,
                            fanId,
                            fanEmail,
                            totalPoints
                    )
            );
        }

        return leaderboard;
    }

    private PredictionResponse convertToResponse(
            Prediction prediction
    ) {
        return new PredictionResponse(
                prediction.getId(),
                prediction.getFan().getId(),
                prediction.getFan().getEmail(),
                prediction.getInnings().getId(),
                prediction.getOverNumber(),
                prediction.getPredictedRuns(),
                prediction.getLocked(),
                prediction.getActualRuns(),
                prediction.getPoints()
        );
    }
}
