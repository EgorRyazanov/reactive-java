package loans.models;

import java.time.LocalDate;

public record Borrower (
        String fullName,
        String passportNumber,
        LocalDate birthDate,
        double monthlyIncome,
        int creditScore
) {
    public boolean isEligibleForLoan() {
        return creditScore >= 600 && monthlyIncome > 1000;
    }
}