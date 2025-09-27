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
@Warmup(iterations = 3, time = 1, timeUnit = TimeUnit.SECONDS)
@Measurement(iterations = 5, time = 1, timeUnit = TimeUnit.SECONDS)
@Fork(value = 2)
@State(Scope.Benchmark)
public class LoanStatisticsBenchmark {

    @Param({"10", "1000", "10000", "100000", "1000000"})
    public int loanCount;

    @Param({"0", "5", "10", "15"})
    public long delayMs;

    private List<Loan> loans;

    @Setup(Level.Trial)
    public void setup() {
        loans = LoanGenerator.generateLoans(loanCount);
    }

    public LoanStatistics streamApi(Blackhole bh) {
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
    public LoanStatistics customCollector(Blackhole bh) {
        LoanStatistics result = StatisticLoanManager.calculateStaticticByCustomParallelCollectorsAndCustomSpliterator(loans, delayMs);
        bh.consume(result);
        return result;
    }
}
