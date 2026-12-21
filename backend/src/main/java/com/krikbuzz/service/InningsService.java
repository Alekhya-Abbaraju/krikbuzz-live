
package com.krikbuzz.service;

import com.krikbuzz.dto.InningsResponse;
import com.krikbuzz.entity.Innings;
import com.krikbuzz.entity.Match;
import com.krikbuzz.repository.InningsRepository;
import com.krikbuzz.repository.MatchRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class InningsService {

    private final InningsRepository inningsRepository;
    private final MatchRepository matchRepository;

    public InningsService(
            InningsRepository inningsRepository,
            MatchRepository matchRepository
    ) {
        this.inningsRepository = inningsRepository;
        this.matchRepository = matchRepository;
    }

    // Convert Entity to DTO
    private InningsResponse convertToResponse(Innings innings) {

        return new InningsResponse(
                innings.getId(),
                innings.getMatch().getId(),
                innings.getInningsNumber(),
                innings.getBattingTeam(),
                innings.getTotalRuns(),
                innings.getWickets(),
                innings.getLegalBalls()
        );
    }

    // Create innings
    public InningsResponse createInnings(Long matchId, Innings innings) {

        Match match = matchRepository.findById(matchId)
                .orElseThrow(() ->
                        new RuntimeException("Match not found: " + matchId));

        if (innings.getInningsNumber() == null ||
                innings.getInningsNumber() < 1 ||
                innings.getInningsNumber() > 4) {
            throw new IllegalArgumentException(
                    "Innings number must be between 1 and 4");
        }

        if (inningsRepository.existsByMatchIdAndInningsNumber(
                matchId, innings.getInningsNumber())) {
            throw new IllegalArgumentException(
                    "This innings already exists for the match");
        }

        innings.setMatch(match);
        innings.setTotalRuns(0);
        innings.setWickets(0);
        innings.setLegalBalls(0);

        Innings savedInnings = inningsRepository.save(innings);

        return convertToResponse(savedInnings);
    }

    // Get all innings
    public List<InningsResponse> getAllInnings() {

        return inningsRepository.findAll()
                .stream()
                .map(this::convertToResponse)
                .toList();
    }

    // Get innings by ID
    public InningsResponse getInningsById(Long id) {

        Innings innings = inningsRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Innings not found: " + id));

        return convertToResponse(innings);
    }

    // Get innings by match ID
    public List<InningsResponse> getInningsByMatchId(Long matchId) {

        if (!matchRepository.existsById(matchId)) {
            throw new RuntimeException("Match not found: " + matchId);
        }

        return inningsRepository.findByMatchId(matchId)
                .stream()
                .map(this::convertToResponse)
                .toList();
    }
}
