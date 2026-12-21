package com.krikbuzz.service;

import com.krikbuzz.dto.ScoreboardResponse;
import com.krikbuzz.entity.Innings;
import com.krikbuzz.repository.InningsRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ScoreboardService {

    private final InningsRepository inningsRepository;

    public ScoreboardService(InningsRepository inningsRepository) {
        this.inningsRepository = inningsRepository;
    }

    @Transactional(readOnly = true)
    public ScoreboardResponse getScoreboard(Long inningsId) {

        Innings innings = inningsRepository.findById(inningsId)
                .orElseThrow(() ->
                        new RuntimeException("Innings not found with id: " + inningsId)
                );

        int totalRuns = innings.getTotalRuns();
        int wickets = innings.getWickets();
        int legalBalls = innings.getLegalBalls();

        int completedOvers = legalBalls / 6;
        int ballsInCurrentOver = legalBalls % 6;

        String overs = completedOvers + "." + ballsInCurrentOver;

        double runRate = legalBalls == 0
                ? 0.0
                : (totalRuns * 6.0) / legalBalls;

        return new ScoreboardResponse(
                innings.getId(),
                innings.getMatch().getId(),
                innings.getInningsNumber(),
                innings.getBattingTeam(),
                totalRuns,
                wickets,
                legalBalls,
                overs,
                Math.round(runRate * 100.0) / 100.0
        );
    }
}