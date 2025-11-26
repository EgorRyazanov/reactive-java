package loans.api.dto;

import java.math.BigDecimal;

public record GenerationSummary(
        int loansGenerated,
        long approvedCount,
        BigDecimal totalAmount,
        BigDecimal totalOverpaymentEstimate
) { }

