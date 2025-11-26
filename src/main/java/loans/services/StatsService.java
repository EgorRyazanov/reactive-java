package loans.services;

import loans.api.dto.StatusEvent;
import loans.api.dto.StatusEvent;
import loans.models.ApplicationStatus;
import loans.models.LoanStatistics;
import loans.models.LoanStatus;
import loans.models.Term;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.publisher.Sinks;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

@Service
public class StatsService {

    private final Sinks.Many<StatusEvent> statusSink = Sinks.many().multicast().onBackpressureBuffer();
    private final Flux<LoanStatistics> statisticsFlux;

    public StatsService() {
        Flux<StatusEvent> baseline = Flux.interval(Duration.ZERO, Duration.ofSeconds(1))
                .map(this::baselineEvent);

        statisticsFlux = statusSink.asFlux()
                .mergeWith(baseline)
                .scan(State.empty(), State::withEvent)
                .map(State::toStatistics)
                .replay(1)
                .autoConnect();
    }

    public void publishStatus(StatusEvent event) {
        statusSink.tryEmitNext(event);
    }

    private StatusEvent baselineEvent(long tick) {
        BigDecimal amount = BigDecimal.valueOf(100_000 + (tick % 5) * 25_000);
        Term term = Term.values()[(int) (tick % Term.values().length)];
        LoanStatus status = LoanStatus.values()[(int) (tick % LoanStatus.values().length)];
        ApplicationStatus applicationStatus = switch (status) {
            case PENDING -> ApplicationStatus.SUBMITTED;
            case APPROVED -> ApplicationStatus.APPROVED;
            case REJECTED -> ApplicationStatus.REJECTED;
            case ACTIVE, PAID_OFF -> ApplicationStatus.PROCESSING;
        };
        return new StatusEvent("baseline-" + tick, applicationStatus, Instant.now(), amount, term);
    }

    public Flux<LoanStatistics> statisticsStream() {
        return statisticsFlux;
    }

    public Mono<LoanStatistics> currentStatistics() {
        return statisticsFlux.next();
    }

    public void reset() {
        statusSink.tryEmitNext(StatusEvent.resetEvent());
    }

    private static final class State {
        private final EnumMap<LoanStatus, Long> loansByStatus;
        private final EnumMap<LoanStatus, BigDecimal> amountByStatus;
        private final EnumMap<Term, Long> loansByTerm;
        private final EnumMap<Term, BigDecimal> amountByTerm;
        private final Map<String, ApplicationEntry> applications;

        private State(EnumMap<LoanStatus, Long> loansByStatus,
                      EnumMap<LoanStatus, BigDecimal> amountByStatus,
                      EnumMap<Term, Long> loansByTerm,
                      EnumMap<Term, BigDecimal> amountByTerm,
                      Map<String, ApplicationEntry> applications) {
            this.loansByStatus = loansByStatus;
            this.amountByStatus = amountByStatus;
            this.loansByTerm = loansByTerm;
            this.amountByTerm = amountByTerm;
            this.applications = applications;
        }

        static State empty() {
            return new State(
                    new EnumMap<>(LoanStatus.class),
                    new EnumMap<>(LoanStatus.class),
                    new EnumMap<>(Term.class),
                    new EnumMap<>(Term.class),
                    new HashMap<>()
            );
        }

        State withEvent(StatusEvent event) {
            if (event.isReset()) {
                return empty();
            }

            EnumMap<LoanStatus, Long> statusCounts = new EnumMap<>(loansByStatus);
            EnumMap<LoanStatus, BigDecimal> statusAmounts = new EnumMap<>(amountByStatus);
            EnumMap<Term, Long> termCounts = new EnumMap<>(loansByTerm);
            EnumMap<Term, BigDecimal> termAmounts = new EnumMap<>(amountByTerm);
            Map<String, ApplicationEntry> entries = new HashMap<>(applications);

            LoanStatus mappedStatus = mapStatus(event.status());
            ApplicationEntry previous = entries.get(event.applicationId());
            if (previous == null) {
                ApplicationEntry entry = new ApplicationEntry(event.amount(), event.term(), mappedStatus);
                entries.put(event.applicationId(), entry);
                incrementTerm(termCounts, termAmounts, entry.amount(), entry.term());
                incrementStatus(statusCounts, statusAmounts, entry.amount(), entry.status());
            } else {
                decrementStatus(statusCounts, statusAmounts, previous.amount(), previous.status());
                ApplicationEntry updated = previous.withStatus(mappedStatus);
                entries.put(event.applicationId(), updated);
                incrementStatus(statusCounts, statusAmounts, updated.amount(), updated.status());
            }

            return new State(statusCounts, statusAmounts, termCounts, termAmounts, entries);
        }

        LoanStatistics toStatistics() {
            return new LoanStatistics(
                    new EnumMap<>(loansByStatus),
                    new EnumMap<>(amountByStatus),
                    new EnumMap<>(loansByTerm),
                    new EnumMap<>(amountByTerm)
            );
        }

        private static void incrementStatus(EnumMap<LoanStatus, Long> counts,
                                            EnumMap<LoanStatus, BigDecimal> amounts,
                                            BigDecimal amount,
                                            LoanStatus status) {
            counts.merge(status, 1L, Long::sum);
            amounts.merge(status, amount, BigDecimal::add);
        }

        private static void decrementStatus(EnumMap<LoanStatus, Long> counts,
                                            EnumMap<LoanStatus, BigDecimal> amounts,
                                            BigDecimal amount,
                                            LoanStatus status) {
            counts.computeIfPresent(status, (s, value) -> value > 1 ? value - 1 : null);
            amounts.computeIfPresent(status, (s, value) -> {
                BigDecimal updated = value.subtract(amount);
                return updated.compareTo(BigDecimal.ZERO) > 0 ? updated : BigDecimal.ZERO;
            });
        }

        private static void incrementTerm(EnumMap<Term, Long> counts,
                                          EnumMap<Term, BigDecimal> amounts,
                                          BigDecimal amount,
                                          Term term) {
            counts.merge(term, 1L, Long::sum);
            amounts.merge(term, amount, BigDecimal::add);
        }
    }

    private record ApplicationEntry(
            BigDecimal amount,
            Term term,
            LoanStatus status
    ) {
        ApplicationEntry withStatus(LoanStatus newStatus) {
            return new ApplicationEntry(amount, term, newStatus);
        }
    }

    private static LoanStatus mapStatus(ApplicationStatus status) {
        return switch (status) {
            case SUBMITTED -> LoanStatus.PENDING;
            case PROCESSING -> LoanStatus.ACTIVE;
            case APPROVED -> LoanStatus.APPROVED;
            case REJECTED -> LoanStatus.REJECTED;
        };
    }
}
