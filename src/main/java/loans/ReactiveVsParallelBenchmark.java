package loans;

import loans.generators.LoanGenerator;
import loans.models.Loan;
import loans.models.LoanStatistics;
import loans.services.StatisticLoanManager;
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
public class ReactiveVsParallelBenchmark {

    @Param({"500", "2000"})
    public int loanCount;

    @Param({"1"})
    public long delayMs;

    private List<Loan> loans;

    @Setup(Level.Trial)
    public void setup() {
        loans = LoanGenerator.generateLoans(loanCount);
    }

    @Benchmark
    public LoanStatistics parallelStream(Blackhole bh) {
        LoanStatistics result = StatisticLoanManager.calculateStatisticByParallelStreamAPI(loans, delayMs);
        bh.consume(result);
        return result;
    }

    @Benchmark
    public LoanStatistics reactiveObservable(Blackhole bh) {
        LoanStatistics result = StatisticLoanManager.calculateStatisticByObservable(loans, delayMs, 256)
                .blockingGet();
        bh.consume(result);
        return result;
    }
}
