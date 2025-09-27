package loans.services;

import loans.models.Loan;
import loans.models.LoanStatistics;
import loans.models.LoanStatus;
import loans.models.Term;
import loans.models.LoanBatchingSpliterator;

import java.math.BigDecimal;
import java.time.Period;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collector;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

public class StatisticLoanManager {

    public static LoanStatistics calculateStaticticByStreamAPI(List<Loan> loans) {
        Map<LoanStatus, Long> loansByStatus = loans.stream()
                .collect(Collectors.groupingBy(
                        Loan::getStatus,
                        Collectors.counting()
                ));

        Map<LoanStatus, BigDecimal> amountByStatus = loans.stream()
                .collect(Collectors.groupingBy(
                        Loan::getStatus,
                        Collectors.reducing(BigDecimal.ZERO, loan -> loan.getAmount(0), BigDecimal::add)
                ));

        Map<Term, Long> loansByTerm = loans.stream()
                .collect(Collectors.groupingBy(
                        loan -> categorizeLoanTerm(loan.getLoanTerm()),
                        Collectors.counting()
                ));

        Map<Term, BigDecimal> amountByTerm = loans.stream()
                .collect(Collectors.groupingBy(
                        loan -> categorizeLoanTerm(loan.getLoanTerm()),
                        Collectors.reducing(BigDecimal.ZERO, loan -> loan.getAmount(0), BigDecimal::add)
                ));

        return new LoanStatistics(loansByStatus, amountByStatus, loansByTerm, amountByTerm);
    }

    public static LoanStatistics calculateStaticticByCustomCollectors(List<Loan> loans) {
        Collector<Loan, ?, LoanStatistics> loanStatisticsCollector = Collector.of(
                () -> new Object() {
                    Map<LoanStatus, Long> loansByStatus = new EnumMap<>(LoanStatus.class);
                    Map<LoanStatus, BigDecimal> amountByStatus = new EnumMap<>(LoanStatus.class);
                    Map<Term, Long> loansByTerm = new EnumMap<>(Term.class);
                    Map<Term, BigDecimal> amountByTerm = new EnumMap<>(Term.class);
                },
                (acc, loan) -> {
                    LoanStatus status = loan.getStatus();
                    Term term = categorizeLoanTerm(loan.getLoanTerm());
                    BigDecimal amount = loan.getAmount(0);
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

    public static LoanStatistics calculateStaticticByParallelStreamAPI(List<Loan> loans, long delay) {
        record StatusAggregator(Map<LoanStatus, Long> counts, Map<LoanStatus, BigDecimal> sums) {}
        record TermAggregator(Map<Term,       Long> counts, Map<Term,       BigDecimal> sums) {}

        return loans.parallelStream().collect(
                Collectors.teeing(
                        Collectors.teeing(
                                Collectors.groupingByConcurrent(
                                        Loan::getStatus,
                                        ConcurrentHashMap::new,
                                        Collectors.counting()
                                ),
                                Collectors.groupingByConcurrent(
                                        Loan::getStatus,
                                        ConcurrentHashMap::new,
                                        Collectors.reducing(
                                                BigDecimal.ZERO,
                                                loan -> loan.getAmount(delay),
                                                BigDecimal::add
                                        )
                                ),
                                StatusAggregator::new
                        ),
                        Collectors.teeing(
                                Collectors.groupingByConcurrent(
                                        loan -> categorizeLoanTerm(loan.getLoanTerm()),
                                        ConcurrentHashMap::new,
                                        Collectors.counting()
                                ),
                                Collectors.groupingByConcurrent(
                                        loan -> categorizeLoanTerm(loan.getLoanTerm()),
                                        ConcurrentHashMap::new,
                                        Collectors.reducing(
                                                BigDecimal.ZERO,
                                                loan -> loan.getAmount(delay),
                                                BigDecimal::add
                                        )
                                ),
                                TermAggregator::new
                        ),
                        (statusAgg, termAgg) -> new LoanStatistics(
                                statusAgg.counts(), statusAgg.sums(),
                                termAgg.counts(), termAgg.sums()
                        )
                )
        );
    }

    public static LoanStatistics calculateStaticticByCustomParallelCollectors(List<Loan> loans, long delay) {
        Collector<Loan, ?, LoanStatistics> loanStatisticsCollector = Collector.of(
                () -> new Object() {
                    final Map<LoanStatus, Long> loansByStatus = new ConcurrentHashMap<>();
                    final Map<LoanStatus, BigDecimal> amountByStatus = new ConcurrentHashMap<>();
                    final Map<Term, Long> loansByTerm = new ConcurrentHashMap<>();
                    final Map<Term, BigDecimal> amountByTerm = new ConcurrentHashMap<>();
                },
                (acc, loan) -> {
                    LoanStatus status = loan.getStatus();
                    Term term = categorizeLoanTerm(loan.getLoanTerm());
                    BigDecimal amount = loan.getAmount(delay);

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

        return loans.parallelStream().collect(loanStatisticsCollector);
    }

    public static LoanStatistics calculateStaticticByCustomParallelCollectorsAndCustomSpliterator(List<Loan> loans, long delay) {
        Collector<Loan, ?, LoanStatistics> loanStatisticsCollector = Collector.of(
                () -> new Object() {
                    final EnumMap<LoanStatus, Long> loansByStatus = new EnumMap<>(LoanStatus.class);
                    final EnumMap<LoanStatus, BigDecimal> amountByStatus = new EnumMap<>(LoanStatus.class);
                    final EnumMap<Term, Long> loansByTerm = new EnumMap<>(Term.class);
                    final EnumMap<Term, BigDecimal> amountByTerm = new EnumMap<>(Term.class);
                },
                (acc, loan) -> {
                    LoanStatus status = loan.getStatus();
                    Term term = categorizeLoanTerm(loan.getLoanTerm());
                    BigDecimal amount = loan.getAmount(delay);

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

        var spliterator = new LoanBatchingSpliterator(loans);
        return StreamSupport.stream(spliterator, true).collect(loanStatisticsCollector);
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
                    amountByStatus.getOrDefault(loan.getStatus(), BigDecimal.ZERO).add(loan.getAmount(0))
            );

            Term termCategory = categorizeLoanTerm(loan.getLoanTerm());

            loansByTerm.put(
                    termCategory,
                    loansByTerm.getOrDefault(termCategory, 0L) + 1
            );

            amountByTerm.put(
                    termCategory,
                    amountByTerm.getOrDefault(termCategory, BigDecimal.ZERO).add(loan.getAmount(0))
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