package loans.models;

import java.math.BigDecimal;

public record PaymentPlan(
        BigDecimal monthlyPayment,
        BigDecimal totalPayment,
        BigDecimal overpayment
) { }

