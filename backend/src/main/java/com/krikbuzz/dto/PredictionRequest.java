
package com.krikbuzz.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record PredictionRequest(

        @NotNull(message = "Predicted runs are required")
        @Min(value = 0, message = "Predicted runs cannot be negative")
        @Max(value = 100, message = "Predicted runs cannot exceed 100")
        Integer predictedRuns

) {}
