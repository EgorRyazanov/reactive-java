package loans.api.dto;

import loans.models.PaymentPlan;

import java.math.BigDecimal;

public record OfferResponse(
        String offerId,
        BigDecimal amount,
        int termMonths,
        BigDecimal rate,
        PaymentPlan paymentPlan
) { }

