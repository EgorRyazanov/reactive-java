package loans.api.dto;

import loans.models.ApplicationStatus;

public record ApplicationResponse(
        String applicationId,
        ApplicationStatus status
) { }

