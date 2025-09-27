package loans.services;

import loans.models.Loan;
import loans.models.LoanStatistics;
import loans.models.LoanStatus;
import loans.models.Term;

import java.math.BigDecimal;
import java.time.Period;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.stream.Collector;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

public class StatisticLoanManager {

    public static LoanStatistics calculateStaticticByStreamAPI(List<Loan> loans, long delay) {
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

    public static LoanStatistics calculateStaticticByCustomCollectors(List<Loan> loans, long delay) {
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
                Collector.Characteristics.CONCURRENT, Collector.Characteristics.UNORDERED
        );

        return loans.parallelStream().collect(loanStatisticsCollector);
    }

    public static LoanStatistics calculateStaticticByCustomCollectorsAndCustomSpliterator(List<Loan> loans, long delay) {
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
                Collector.Characteristics.CONCURRENT, Collector.Characteristics.UNORDERED
        );

        var spliterator = new LoanBatchingSpliterator(loans);
        return StreamSupport.stream(spliterator, true).collect(loanStatisticsCollector);
    }

    public static LoanStatistics calculateStatistic(List<Loan> loans, long delay) {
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
                    amountByStatus.getOrDefault(loan.getStatus(), BigDecimal.ZERO).add(loan.getAmount(delay))
            );

            Term termCategory = categorizeLoanTerm(loan.getLoanTerm());

            loansByTerm.put(
                    termCategory,
                    loansByTerm.getOrDefault(termCategory, 0L) + 1
            );

            amountByTerm.put(
                    termCategory,
                    amountByTerm.getOrDefault(termCategory, BigDecimal.ZERO).add(loan.getAmount(delay))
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


class LoanBatchingSpliterator implements Spliterator<Loan> {
    private final List<Loan> list;
    private int index;
    private final int fence;
    private final int minBatch;

    public LoanBatchingSpliterator(List<Loan> list) {
        this(list, 0, list.size(), 4_096);
    }
    public LoanBatchingSpliterator(List<Loan> list, int index, int fence, int minBatch) {
        this.list = Objects.requireNonNull(list);
        this.index = index;
        this.fence = fence;
        this.minBatch = Math.max(256, minBatch);
    }

    @Override
    public Spliterator<Loan> trySplit() {
        int lo = index, hi = fence, remaining = hi - lo;
        if (remaining <= minBatch) return null;
        int mid = lo + remaining / 2;
        index = mid;
        return new LoanBatchingSpliterator(list, lo, mid, minBatch);
    }

    @Override
    public boolean tryAdvance(Consumer<? super Loan> action) {
        Objects.requireNonNull(action);
        if (index < fence) {
            action.accept(list.get(index++));
            return true;
        }
        return false;
    }

    @Override public long estimateSize() { return fence - index; }

    @Override public int characteristics() {
        return ORDERED | SIZED | SUBSIZED | NONNULL | IMMUTABLE;
    }
}
