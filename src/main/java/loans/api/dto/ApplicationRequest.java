package loans.api.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

public record ApplicationRequest(
        @NotBlank String offerId,
        @Valid BorrowerPayload borrower
) { }

