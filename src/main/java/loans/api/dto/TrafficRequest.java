package loans.api.dto;

import jakarta.validation.constraints.Min;

public record TrafficRequest(
        @Min(1) int durationSeconds,
        @Min(1) int requestsPerSecond,
        @Min(0) long delayMillis
) { }

