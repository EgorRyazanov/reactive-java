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

    @Param({"10", "2500", "50000", "250000"})
    public int loanCount;

    @Param({"0", "1"})
    public long delayMs;

    private List<Loan> loans;

    @Setup(Level.Trial)
    public void setup() {
        loans = LoanGenerator.generateLoans(loanCount);
    }

    @Benchmark
    public LoanStatistics streamApi(Blackhole bh) {
        LoanStatistics result = StatisticLoanManager.calculateStaticticByStreamAPI(loans);
        bh.consume(result);
        return result;
    }

    @Benchmark
    public LoanStatistics parallelStreamApi(Blackhole bh) {
        LoanStatistics result = StatisticLoanManager.calculateStaticticByParallelStreamAPI(loans, delayMs);
        bh.consume(result);
        return result;
    }

    @Benchmark
    public LoanStatistics loop(Blackhole bh) {
        LoanStatistics result = StatisticLoanManager.calculateStatistic(loans);
        bh.consume(result);
        return result;
    }

    @Benchmark
    public LoanStatistics parallelCollectorsAndCustomSpliterator(Blackhole bh) {
        LoanStatistics result = StatisticLoanManager.calculateStaticticByCustomParallelCollectorsAndCustomSpliterator(loans, delayMs);
        bh.consume(result);
        return result;
    }

    @Benchmark
    public LoanStatistics parallelCustomParallelCollectors(Blackhole bh) {
        LoanStatistics result = StatisticLoanManager.calculateStaticticByCustomParallelCollectors(loans, delayMs);
        bh.consume(result);
        return result;
    }

    @Benchmark
    public LoanStatistics customCollector(Blackhole bh) {
        LoanStatistics result = StatisticLoanManager.calculateStaticticByCustomCollectors(loans);
        bh.consume(result);
        return result;
    }
}
