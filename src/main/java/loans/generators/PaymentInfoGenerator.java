package loans.generators;

import loans.models.PaymentInfo;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class PaymentInfoGenerator {
    private static final Random random = new Random();

    public static List<PaymentInfo> generatePaymentInfo(
            BigDecimal loanAmount,
            BigDecimal rate,
            LocalDate startDate,
            int termMonths)
    {
        List<PaymentInfo> schedule = new ArrayList<>();
        LocalDate currentDate = startDate.plusMonths(1);

        MathContext mc = new MathContext(20, RoundingMode.HALF_UP);

        BigDecimal monthlyRate = rate.divide(BigDecimal.valueOf(12), mc);
        BigDecimal onePlusR = BigDecimal.ONE.add(monthlyRate, mc);
        BigDecimal pow = onePlusR.pow(termMonths, mc);

        BigDecimal numerator = loanAmount.multiply(monthlyRate, mc).multiply(pow, mc);
        BigDecimal denominator = pow.subtract(BigDecimal.ONE, mc);

        BigDecimal monthlyPayment = numerator.divide(denominator, 2, RoundingMode.HALF_UP);

        for (int i = 0; i < termMonths; i++) {
            boolean isPaid = random.nextDouble() < 0.8;
            PaymentInfo payment = new PaymentInfo(
                    currentDate,
                    monthlyPayment,
                    isPaid
            );

            schedule.add(payment);
            currentDate = currentDate.plusMonths(1);
        }

        return schedule;
    }
}
