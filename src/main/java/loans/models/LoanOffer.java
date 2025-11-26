package loans.models;

import java.math.BigDecimal;

public record LoanOffer(
        String id,
        BigDecimal amount,
        int termMonths,
        BigDecimal rate,
        PaymentPlan paymentPlan
) { }

