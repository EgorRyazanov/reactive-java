package loans.generators;

import loans.models.Borrower;
import loans.models.Loan;
import loans.models.LoanStatus;
import loans.models.PaymentInfo;
import loans.utils.Constants;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class LoanGenerator {
    private static final Random random = new Random();
    private static long nextId = 1;

    public static Loan generateLoan() {
        long id = nextId++;

        BigDecimal amount = BigDecimal.valueOf(Constants.MIN_LOAN_AMOUNT)
                .add(BigDecimal.valueOf(random.nextDouble())
                        .multiply(BigDecimal.valueOf(Constants.MAX_LOAN_AMOUNT)))
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal rate = BigDecimal.valueOf(Constants.MIN_RATE)
                .add(BigDecimal.valueOf(random.nextDouble())
                        .multiply(BigDecimal.valueOf(Constants.MAX_RATE)))
                .setScale(4, RoundingMode.HALF_UP);

        String loanNumber = "LoanNumber" + String.format("%d", id);

        LocalDate startDate = LocalDate.now().minusDays(random.nextInt(365));
        int termMonths = 12 + random.nextInt(120);
        LocalDate endDate = startDate.plusMonths(termMonths);

        Borrower borrower = BorrowerGenerator.generateBorrower();

        LoanStatus status;
        if (!borrower.isEligibleForLoan()) {
            status = LoanStatus.REJECTED;
        } else {
            status = LoanStatus.values()[random.nextInt(LoanStatus.values().length)];
        }

        List<PaymentInfo> paymentSchedule = new ArrayList<>();
        if (status != LoanStatus.REJECTED && status != LoanStatus.SUBMITTED) {
            paymentSchedule = PaymentInfoGenerator.generatePaymentInfo(
                    amount, rate, startDate, termMonths
            );
        }

        return new Loan(id, amount, rate, loanNumber, startDate, endDate, status, borrower, paymentSchedule);
    }

    public static List<Loan> generateLoans(int count) {
        List<Loan> loans = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            loans.add(generateLoan());
        }
        return loans;
    }
}
