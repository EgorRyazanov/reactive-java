package loans;

import loans.generators.LoanGenerator;
import loans.models.Loan;
import loans.models.LoanStatistics;
import loans.services.StatisticLoanManager;

import java.util.List;

public class Main {
    public static void main(String[] args) {
        runCase(10);
        runCase(5_000);
        runCase(50_000);
        runCase(250_000);
        runCase(1_000_000);
    }

    private static void runCase(int loanCount) {
        System.gc();

        long startGenerateLoans = System.nanoTime();
        List<Loan> loans = LoanGenerator.generateLoans(loanCount);
        long endGenerateLoans = System.nanoTime();

        long startParallelStream = System.nanoTime();
        StatisticLoanManager.calculateStatisticByParallelStreamAPI(loans, 0);
        long endParallelStream = System.nanoTime();

        long startStream = System.nanoTime();
        LoanStatistics streamStats = StatisticLoanManager.calculateStatisticByStreamAPI(loans);
        long endStream = System.nanoTime();

        long startCollector = System.nanoTime();
        LoanStatistics collectorStats = StatisticLoanManager.calculateStatisticByCustomCollectors(loans);
        long endCollector = System.nanoTime();

        long startLoop = System.nanoTime();
        LoanStatistics loopStats = StatisticLoanManager.calculateStatistic(loans);
        long endLoop = System.nanoTime();

        long startParallelCollector = System.nanoTime();
        StatisticLoanManager.calculateStatisticByCustomParallelCollectors(loans, 0);
        long endParallelCollector = System.nanoTime();

        long startCollectorAndSpliterator = System.nanoTime();
        StatisticLoanManager.calculateStatisticByCustomParallelCollectorsAndCustomSpliterator(loans, 0);
        long endCollectorAndSpliterator = System.nanoTime();

        long startFlowable = System.nanoTime();
        StatisticLoanManager.calculateStatisticByFlowableGeneration(loanCount, 4096);
        long endFlowable = System.nanoTime();

        long startReactive = System.nanoTime();
        LoanStatistics reactiveStats = StatisticLoanManager.calculateStatisticByObservable(loans, 0, 4096)
                .blockingGet();
        long endReactive = System.nanoTime();

        double generateLoans = (endGenerateLoans - startGenerateLoans) / 1_000_000.0;
        double collectorMs = (endCollector - startCollector) / 1_000_000.0;
        double streamMs = (endStream - startStream) / 1_000_000.0;
        double streamParallelMs = (endParallelStream - startParallelStream) / 1_000_000.0;
        double collectorParallelMs = (endParallelCollector - startParallelCollector) / 1_000_000.0;
        double loopMs   = (endLoop - startLoop) / 1_000_000.0;
        double collectorsSpliteratorMs   = (endCollectorAndSpliterator - startCollectorAndSpliterator) / 1_000_000.0;
        double reactiveMs = (endReactive - startReactive) / 1_000_000.0;
        double flowableMs = (endFlowable - startFlowable) / 1_000_000.0;

        System.out.printf("N = %,d%n", loanCount);
        System.out.printf("  Spliterator  : %8.3f ms%n", collectorsSpliteratorMs + generateLoans);
        System.out.printf("  Custom collector: %8.3f ms%n", collectorMs + generateLoans);
        System.out.printf("  Stream API: %8.3f ms%n", streamMs + generateLoans);
        System.out.printf("  Parallel Custom collector: %8.3f ms%n", collectorParallelMs + generateLoans);
        System.out.printf("  Parallel Stream API: %8.3f ms%n", streamParallelMs + generateLoans);
        System.out.printf("  Loop  : %8.3f ms%n", loopMs  + generateLoans);
        System.out.printf("  Reactive Observable: %8.3f ms%n", reactiveMs + generateLoans);
        System.out.printf("  Flowable generation: %8.3f ms%n", flowableMs);
        System.out.printf("     Loans generation: %8.3f ms%n", generateLoans);

        if (!loopStats.equals(streamStats)) {
            System.out.println("LoopStats Equals Stream Stats: false");
        }

        if (!loopStats.equals(collectorStats)) {
            System.out.println("LoopStats Equals CollectorStats: false");
        }

        if (!loopStats.equals(reactiveStats)) {
            System.out.println("LoopStats Equals ReactiveStats: false");
        }

        System.out.println();
    }
}
