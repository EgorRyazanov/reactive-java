package loans;

import loans.generators.*;
import loans.models.*;
import loans.services.*;
import org.openjdk.jmh.annotations.*;
import org.openjdk.jmh.infra.Blackhole;

import java.util.List;
import java.util.concurrent.TimeUnit;

@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MILLISECONDS)
@Warmup(iterations = 1, time = 1, timeUnit = TimeUnit.SECONDS)
@Measurement(iterations = 2, time = 1, timeUnit = TimeUnit.SECONDS)
@Fork(value = 1)
@State(Scope.Benchmark)
public class LoanStatisticsBenchmark {

    @Param({"5000", "50000"})
    public int loanCount;

    @Param({"0", "1"})
    public long delayMs;

    @Benchmark
    public LoanStatistics streamApi(Blackhole bh) {
        List<Loan> loans = LoanGenerator.generateLoans(loanCount);
        LoanStatistics result = StatisticLoanManager.calculateStatisticByStreamAPI(loans);
        bh.consume(result);
        return result;
    }

    @Benchmark
    public LoanStatistics parallelStreamApi(Blackhole bh) {
        List<Loan> loans = LoanGenerator.generateLoans(loanCount);
        LoanStatistics result = StatisticLoanManager.calculateStatisticByParallelStreamAPI(loans, delayMs);
        bh.consume(result);
        return result;
    }

    @Benchmark
    public LoanStatistics loop(Blackhole bh) {
        List<Loan> loans = LoanGenerator.generateLoans(loanCount);
        LoanStatistics result = StatisticLoanManager.calculateStatistic(loans);
        bh.consume(result);
        return result;
    }

    @Benchmark
    public LoanStatistics parallelCollectorsAndCustomSpliterator(Blackhole bh) {
        List<Loan> loans = LoanGenerator.generateLoans(loanCount);
        LoanStatistics result = StatisticLoanManager.calculateStatisticByCustomParallelCollectorsAndCustomSpliterator(loans, delayMs);
        bh.consume(result);
        return result;
    }

    @Benchmark
    public LoanStatistics parallelCustomParallelCollectors(Blackhole bh) {
        List<Loan> loans = LoanGenerator.generateLoans(loanCount);
        LoanStatistics result = StatisticLoanManager.calculateStatisticByCustomParallelCollectors(loans, delayMs);
        bh.consume(result);
        return result;
    }

    @Benchmark
    public LoanStatistics customCollector(Blackhole bh) {
        List<Loan> loans = LoanGenerator.generateLoans(loanCount);
        LoanStatistics result = StatisticLoanManager.calculateStatisticByCustomCollectors(loans);
        bh.consume(result);
        return result;
    }

    @Benchmark
    public LoanStatistics observable(Blackhole bh) {
        List<Loan> loans = LoanGenerator.generateLoans(loanCount);
        LoanStatistics result = StatisticLoanManager.calculateStatisticByObservable(loans, delayMs, 512).blockingGet();
        bh.consume(result);
        return result;
    }


    @Benchmark
    public LoanStatistics flowable(Blackhole bh) {
        LoanStatistics result = StatisticLoanManager.calculateStatisticByFlowableGeneration(loanCount, 4096);
        bh.consume(result);
        return result;
    }
}
