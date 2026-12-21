
package com.krikbuzz.controller;

import com.krikbuzz.dto.BallResponse;
import com.krikbuzz.entity.Ball;
import com.krikbuzz.service.BallService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/balls")
@CrossOrigin(origins = "http://localhost:5173")
public class BallController {

    private final BallService ballService;

    public BallController(BallService ballService) {
        this.ballService = ballService;
    }

    // Record a delivery
    @PostMapping("/innings/{inningsId}")
    @ResponseStatus(HttpStatus.CREATED)
    public BallResponse recordBall(
            @PathVariable Long inningsId,
            @RequestBody Ball ball
    ) {
        return ballService.recordBall(inningsId, ball);
    }

    // Get all deliveries of an innings
    @GetMapping("/innings/{inningsId}")
    public List<BallResponse> getBallsByInnings(
            @PathVariable Long inningsId
    ) {
        return ballService.getBallsByInnings(inningsId);
    }

    // Get delivery by ID
    @GetMapping("/{id}")
    public BallResponse getBallById(@PathVariable Long id) {
        return ballService.getBallById(id);
    }
}