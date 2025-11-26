package loans.api.dto;

public record TrafficResponse(
        long scheduledRequests,
        int durationSeconds,
        int requestsPerSecond,
        long delayMillis
) { }

