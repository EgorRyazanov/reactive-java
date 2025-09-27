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
        List<Loan> loans = LoanGenerator.generateLoans(loanCount);

        long startStream = System.nanoTime();
        LoanStatistics streamStats = StatisticLoanManager.calculateStaticticByStreamAPI(loans, 0);
        long endStream = System.nanoTime();

        long startLoop = System.nanoTime();
        LoanStatistics loopStats = StatisticLoanManager.calculateStatistic(loans, 0);
        long endLoop = System.nanoTime();

        long startCollector = System.nanoTime();
        LoanStatistics collectorStats = StatisticLoanManager.calculateStaticticByCustomCollectors(loans, 0);
        long endCollector = System.nanoTime();

        long startCollectorAndSpliterator = System.nanoTime();
        StatisticLoanManager.calculateStaticticByCustomCollectorsAndCustomSpliterator(loans, 0);
        long endCollectorAndSpliterator = System.nanoTime();

        double collectorMs = (endCollector - startCollector) / 1_000_000.0;
        double streamMs = (endStream - startStream) / 1_000_000.0;
        double loopMs   = (endLoop - startLoop) / 1_000_000.0;
        double collectorsSpliteratorMs   = (endCollectorAndSpliterator - startCollectorAndSpliterator) / 1_000_000.0;

        System.out.printf("N = %,d%n", loanCount);
        System.out.printf("  Spliterator  : %8.3f ms%n", collectorsSpliteratorMs);
        System.out.printf("  Custom collector: %8.3f ms%n", collectorMs);
        System.out.printf("  Stream API: %8.3f ms%n", streamMs);
        System.out.printf("  Loop  : %8.3f ms%n", loopMs);

        if (!loopStats.equals(streamStats)) {
            System.out.println("LoopStats Equals Stream Stats: false");
        }

        if (!loopStats.equals(collectorStats)) {
            System.out.println("LoopStats Equals CollectorStats: false");
        }

        System.out.println();
    }
}
