package loans.models;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.Period;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class Loan {
    private final long id;
    private final BigDecimal amount;
    private final BigDecimal rate;
    private final String loanNumber;
    private final LocalDate startDate;
    private final LocalDate endDate;
    private final LoanStatus status;
    private final Borrower borrower;
    private final List<PaymentInfo> paymentSchedule;

    public Loan(long id,
                BigDecimal amount,
                BigDecimal rate,
                String loanNumber,
                LocalDate startDate,
                LocalDate endDate,
                LoanStatus status,
                Borrower borrower,
                List<PaymentInfo> paymentSchedule) {
        this.id = id;
        this.amount = amount;
        this.rate = rate;
        this.loanNumber = loanNumber;
        this.startDate = startDate;
        this.endDate = endDate;
        this.status = status;
        this.borrower = borrower;
        this.paymentSchedule = new ArrayList<>(paymentSchedule);
    }

    public long getId() { return id; }
    public BigDecimal getAmount(long millis) {
        if (millis > 0) {
            try {
                Thread.sleep(millis);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RuntimeException("Thread was interrupted", e);
            }
        }

        return amount;
    }
    public BigDecimal getRate() { return rate; }
    public String getLoanNumber() { return loanNumber; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }
    public LoanStatus getStatus() { return status; }
    public Borrower getBorrower() { return borrower; }
    public List<PaymentInfo> getPaymentSchedule() { return paymentSchedule; }

    public Period getLoanTerm() {
        return Period.between(startDate, endDate);
    }

    public BigDecimal getTotalToRepay() {
        int termMonths = getLoanTerm().getYears() * 12 + getLoanTerm().getMonths();
        if (termMonths <= 0) {
            return amount;
        }
        BigDecimal interest = amount
                .multiply(rate)
                .multiply(BigDecimal.valueOf(termMonths))
                .divide(BigDecimal.valueOf(12 * 100), 2, RoundingMode.HALF_UP);
        return amount.add(interest);
    }

    public BigDecimal getPaidAmount() {
        return paymentSchedule.stream()
                .filter(PaymentInfo::isPaid)
                .map(PaymentInfo::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal getRemainingAmount() {
        return getTotalToRepay().subtract(getPaidAmount());
    }

    @Override
    public String toString() {
        return String.format("{id - %s, amount: %s, status: %s, Borrower: %s}",
                loanNumber, amount.toPlainString(), status, borrower.fullName());
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Loan loan)) return false;
        return id == loan.id;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
