package loans.api.dto;

import loans.models.ApplicationStatus;
import loans.models.LoanOffer;

public record ApplicationStatusResponse(
        String applicationId,
        ApplicationStatus status,
        LoanOffer offer
) { }

