package loans.models;

import java.math.BigDecimal;
import java.util.Map;
public record LoanStatistics(
        Map<LoanStatus, Long> loansByStatus,
        Map<LoanStatus, BigDecimal> amountByStatus,
        Map<Term, Long> loansByTerm,
        Map<Term, BigDecimal> amountByTerm
) {
}
