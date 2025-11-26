package loans.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

public record BorrowerPayload(
        @NotBlank String fullName,
        @Positive double monthlyIncome
) { }

