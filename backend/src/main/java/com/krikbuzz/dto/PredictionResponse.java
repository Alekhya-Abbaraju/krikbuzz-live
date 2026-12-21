
package com.krikbuzz.dto;

public record PredictionResponse(
        Long id,
        Long fanId,
        String fanEmail,
        Long inningsId,
        Integer overNumber,
        Integer predictedRuns,
        Boolean locked,
        Integer actualRuns,
        Integer points
) {}
