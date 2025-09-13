package loans.models;

import java.time.LocalDate;
import java.time.Period;
import java.util.ArrayList;
import java.util.List;

public class Loan {
    private final long id;
    private final double amount;
    private final double rate;
    private final String loanNumber;
    private final LocalDate startDate;
    private final LocalDate endDate;
    private final LoanStatus status;
    private final Borrower borrower;
    private final List<PaymentInfo> paymentSchedule;

    public Loan(long id, double amount, double rate, String loanNumber,
                LocalDate startDate, LocalDate endDate, LoanStatus status,
                Borrower borrower, List<PaymentInfo> paymentSchedule) {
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
    public double getAmount() { return amount; }
    public double getRate() { return rate; }
    public String getLoanNumber() { return loanNumber; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }
    public LoanStatus getStatus() { return status; }
    public Borrower getBorrower() { return borrower; }
    public List<PaymentInfo> getPaymentSchedule() { return paymentSchedule; }

    public Period getLoanTerm() {
        return Period.between(startDate, endDate);
    }

    public double getTotalToRepay() {
        return amount + (amount * rate * getLoanTerm().getMonths() / 12 / 100);
    }

    public double getPaidAmount() {
        return paymentSchedule.stream()
                .filter(PaymentInfo::isPaid)
                .mapToDouble(PaymentInfo::amount)
                .sum();
    }

    public double getRemainingAmount() {
        return getTotalToRepay() - getPaidAmount();
    }

    @Override
    public String toString() {
        return String.format("{id -%s, amount: %.2f, status: %s, Borrower: %s}",
                loanNumber, amount, status, borrower.fullName());
    }
}