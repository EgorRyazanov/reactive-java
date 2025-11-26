package loans.services;

import loans.models.PaymentPlan;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

@Service
public class PaymentPlanService {

    private static final MathContext MC = new MathContext(16, RoundingMode.HALF_UP);

    public PaymentPlan calculatePlan(BigDecimal amount, BigDecimal annualRatePercent, int termMonths) {
        if (termMonths <= 0) {
            return new PaymentPlan(amount, amount, BigDecimal.ZERO);
        }

        BigDecimal rateDecimal = annualRatePercent.divide(BigDecimal.valueOf(100), MC);
        BigDecimal monthlyRate = rateDecimal.divide(BigDecimal.valueOf(12), MC);

        if (monthlyRate.compareTo(BigDecimal.ZERO) == 0) {
            BigDecimal payment = amount.divide(BigDecimal.valueOf(termMonths), 2, RoundingMode.HALF_UP);
            BigDecimal total = payment.multiply(BigDecimal.valueOf(termMonths));
            return new PaymentPlan(payment, total, total.subtract(amount));
        }

        BigDecimal onePlusR = BigDecimal.ONE.add(monthlyRate, MC);
        BigDecimal pow = onePlusR.pow(termMonths, MC);

        BigDecimal numerator = amount.multiply(monthlyRate, MC).multiply(pow, MC);
        BigDecimal denominator = pow.subtract(BigDecimal.ONE, MC);
        BigDecimal monthlyPayment = numerator.divide(denominator, 2, RoundingMode.HALF_UP);
        BigDecimal totalPayment = monthlyPayment.multiply(BigDecimal.valueOf(termMonths));
        BigDecimal overpayment = totalPayment.subtract(amount).setScale(2, RoundingMode.HALF_UP);

        return new PaymentPlan(monthlyPayment, totalPayment.setScale(2, RoundingMode.HALF_UP), overpayment);
    }
}

