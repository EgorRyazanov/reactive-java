package loans.services;

import loans.models.Loan;
import loans.models.LoanStatistics;
import loans.models.LoanStatus;
import loans.models.Term;

import java.math.BigDecimal;
import java.time.Period;
import java.util.*;
import java.util.stream.Collector;
import java.util.stream.Collectors;

public class StatisticLoanManager {

    public static LoanStatistics calculateStaticticByStreamAPI(List<Loan> loans) {
        record StatusAggregator(Map<LoanStatus, Long> counts, Map<LoanStatus, BigDecimal> sums) {}
        record TermAggregator(Map<Term,       Long> counts, Map<Term,       BigDecimal> sums) {}

        return loans.stream().collect(
                Collectors.teeing(
                        Collectors.teeing(
                                Collectors.groupingBy(
                                        Loan::getStatus,
                                        () -> new EnumMap<>(LoanStatus.class),
                                        Collectors.counting()
                                ),
                                Collectors.groupingBy(
                                        Loan::getStatus,
                                        () -> new EnumMap<>(LoanStatus.class),
                                        Collectors.reducing(BigDecimal.ZERO, Loan::getAmount, BigDecimal::add)
                                ),
                                StatusAggregator::new
                        ),
                        Collectors.teeing(
                                Collectors.groupingBy(
                                        loan -> categorizeLoanTerm(loan.getLoanTerm()),
                                        () -> new EnumMap<>(Term.class),
                                        Collectors.counting()
                                ),
                                Collectors.groupingBy(
                                        loan -> categorizeLoanTerm(loan.getLoanTerm()),
                                        () -> new EnumMap<>(Term.class),
                                        Collectors.reducing(BigDecimal.ZERO, Loan::getAmount, BigDecimal::add)
                                ),
                                TermAggregator::new
                        ),
                        (statusAggregator, termAggregator) -> new LoanStatistics(
                                statusAggregator.counts(), statusAggregator.sums(),
                                termAggregator.counts(), termAggregator.sums()
                        )
                )
        );
    }

    public static LoanStatistics calculateStaticticByCustomCollectors(List<Loan> loans) {
        Collector<Loan, ?, LoanStatistics> loanStatisticsCollector = Collector.of(
                () -> new Object() {
                    final Map<LoanStatus, Long> loansByStatus = new EnumMap<>(LoanStatus.class);
                    final Map<LoanStatus, BigDecimal> amountByStatus = new EnumMap<>(LoanStatus.class);
                    final Map<Term, Long> loansByTerm = new EnumMap<>(Term.class);
                    final Map<Term, BigDecimal> amountByTerm = new EnumMap<>(Term.class);
                },
                (acc, loan) -> {
                    LoanStatus status = loan.getStatus();
                    Term term = categorizeLoanTerm(loan.getLoanTerm());
                    BigDecimal amount = loan.getAmount();
                    acc.loansByStatus.merge(status, 1L, Long::sum);
                    acc.amountByStatus.merge(status, amount, BigDecimal::add);
                    acc.loansByTerm.merge(term, 1L, Long::sum);
                    acc.amountByTerm.merge(term, amount, BigDecimal::add);
                },
                (acc1, acc2) -> {
                    acc2.loansByStatus.forEach((k, v) -> acc1.loansByStatus.merge(k, v, Long::sum));
                    acc2.amountByStatus.forEach((k, v) -> acc1.amountByStatus.merge(k, v, BigDecimal::add));
                    acc2.loansByTerm.forEach((k, v) -> acc1.loansByTerm.merge(k, v, Long::sum));
                    acc2.amountByTerm.forEach((k, v) -> acc1.amountByTerm.merge(k, v, BigDecimal::add));
                    return acc1;
                },
                acc -> new LoanStatistics(
                        new EnumMap<>(acc.loansByStatus),
                        new EnumMap<>(acc.amountByStatus),
                        new EnumMap<>(acc.loansByTerm),
                        new EnumMap<>(acc.amountByTerm)
                ),
                Collector.Characteristics.UNORDERED
        );

        return loans.stream().collect(loanStatisticsCollector);
    }

    public static LoanStatistics calculateStatistic(List<Loan> loans) {
        Map<LoanStatus, Long> loansByStatus = new HashMap<>();
        Map<LoanStatus, BigDecimal> amountByStatus = new HashMap<>();
        Map<Term, Long> loansByTerm = new HashMap<>();
        Map<Term, BigDecimal> amountByTerm = new HashMap<>();

        for (Loan loan : loans) {
            loansByStatus.put(
                    loan.getStatus(),
                    loansByStatus.getOrDefault(loan.getStatus(), 0L) + 1
            );

            amountByStatus.put(
                    loan.getStatus(),
                    amountByStatus.getOrDefault(loan.getStatus(), BigDecimal.ZERO).add(loan.getAmount())
            );

            Term termCategory = categorizeLoanTerm(loan.getLoanTerm());

            loansByTerm.put(
                    termCategory,
                    loansByTerm.getOrDefault(termCategory, 0L) + 1
            );

            amountByTerm.put(
                    termCategory,
                    amountByTerm.getOrDefault(termCategory, BigDecimal.ZERO).add(loan.getAmount())
            );
        }

        return new LoanStatistics(loansByStatus, amountByStatus, loansByTerm, amountByTerm);
    }

    private static Term categorizeLoanTerm(Period termPeriod) {
        int months = termPeriod.getYears() * 12 + termPeriod.getMonths();
        if (months <= 12) return Term.SHORT;
        if (months <= 60) return Term.MEDIUM;
        return Term.LONG;
    }
}
