
package com.krikbuzz.controller;

import com.krikbuzz.dto.InningsResponse;
import com.krikbuzz.entity.Innings;
import com.krikbuzz.service.InningsService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/innings")
@CrossOrigin(origins = "http://localhost:5173")
public class InningsController {

    private final InningsService inningsService;

    public InningsController(InningsService inningsService) {
        this.inningsService = inningsService;
    }

    @PostMapping("/match/{matchId}")
    @ResponseStatus(HttpStatus.CREATED)
    public InningsResponse createInnings(
            @PathVariable Long matchId,
            @RequestBody Innings innings
    ) {
        return inningsService.createInnings(matchId, innings);
    }

    @GetMapping
    public List<InningsResponse> getAllInnings() {
        return inningsService.getAllInnings();
    }

    @GetMapping("/{id}")
    public InningsResponse getInningsById(@PathVariable Long id) {
        return inningsService.getInningsById(id);
    }

    @GetMapping("/match/{matchId}")
    public List<InningsResponse> getInningsByMatchId(
            @PathVariable Long matchId
    ) {
        return inningsService.getInningsByMatchId(matchId);
    }
}
