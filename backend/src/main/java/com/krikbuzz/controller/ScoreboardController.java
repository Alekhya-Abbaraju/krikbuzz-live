package com.krikbuzz.controller;

import com.krikbuzz.dto.ScoreboardResponse;
import com.krikbuzz.service.ScoreboardService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/scoreboard")
@CrossOrigin(origins = "http://localhost:5173")
public class ScoreboardController {

    private final ScoreboardService scoreboardService;

    public ScoreboardController(ScoreboardService scoreboardService) {
        this.scoreboardService = scoreboardService;
    }

    @GetMapping("/innings/{inningsId}")
    public ScoreboardResponse getScoreboard(
            @PathVariable Long inningsId
    ) {
        return scoreboardService.getScoreboard(inningsId);
    }
}