
package com.krikbuzz.service;

import com.krikbuzz.entity.Match;
import com.krikbuzz.repository.MatchRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class MatchService {

    private final MatchRepository matchRepository;

    public MatchService(MatchRepository matchRepository) {
        this.matchRepository = matchRepository;
    }

    // Create a new match
    public Match createMatch(Match match) {
        return matchRepository.save(match);
    }

    // Get all matches
    public List<Match> getAllMatches() {
        return matchRepository.findAll();
    }

    // Get match by ID
    public Match getMatchById(Long id) {
        return matchRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Match not found with ID: " + id));
    }

    // Delete match
    public void deleteMatch(Long id) {
        if (!matchRepository.existsById(id)) {
            throw new RuntimeException("Match not found with ID: " + id);
        }

        matchRepository.deleteById(id);
    }
}
