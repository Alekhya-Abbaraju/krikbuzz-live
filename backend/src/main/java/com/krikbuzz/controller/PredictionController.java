
package com.krikbuzz.controller;

import com.krikbuzz.dto.PredictionRequest;
import com.krikbuzz.dto.PredictionResponse;
import com.krikbuzz.service.PredictionService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/predictions")
public class PredictionController {

    private final PredictionService predictionService;

    public PredictionController(PredictionService predictionService) {
        this.predictionService = predictionService;
    }

    @PostMapping("/innings/{inningsId}")
    public ResponseEntity<PredictionResponse> submitPrediction(
            @PathVariable Long inningsId,
            @Valid @RequestBody PredictionRequest request,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        PredictionResponse response =
                predictionService.submitPrediction(
                        inningsId,
                        request,
                        userDetails.getUsername()
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }
}