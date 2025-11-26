package loans.services;

import loans.api.dto.ApplicationRequest;
import loans.api.dto.ApplicationResponse;
import loans.api.dto.ApplicationStatusResponse;
import loans.api.dto.BorrowerPayload;
import loans.api.dto.StatusEvent;
import loans.api.dto.TrafficRequest;
import loans.api.dto.TrafficResponse;
import loans.generators.BorrowerGenerator;
import loans.models.ApplicationStatus;
import loans.models.Borrower;
import loans.models.LoanOffer;
import loans.models.Term;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.publisher.Sinks;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class ApplicationService {

    private static final Duration DEFAULT_STATUS_DELAY = Duration.ofSeconds(1);

    private final OfferService offerService;
    private final StatsService statsService;
    private final Map<String, ApplicationRecord> applications = new ConcurrentHashMap<>();
    private final Sinks.Many<StatusEvent> statusSink = Sinks.many().multicast().onBackpressureBuffer();

    public ApplicationService(OfferService offerService, StatsService statsService) {
        this.offerService = offerService;
        this.statsService = statsService;
    }

    public Mono<ApplicationResponse> submit(ApplicationRequest request) {
        LoanOffer offer = offerService.getById(request.offerId());
        if (offer == null) {
            return Mono.error(new IllegalArgumentException("Offer not found"));
        }
        return registerApplication(offer, request.borrower(), DEFAULT_STATUS_DELAY);
    }

    public Mono<ApplicationStatusResponse> findById(String applicationId) {
        ApplicationRecord record = applications.get(applicationId);
        if (record == null) {
            return Mono.empty();
        }
        return Mono.just(new ApplicationStatusResponse(record.id(), record.status(), record.offer()));
    }

    public Flux<StatusEvent> statusStream(String applicationId) {
        Flux<StatusEvent> source = statusSink.asFlux();
        if (applicationId == null || applicationId.isBlank()) {
            return source;
        }
        return source.filter(event -> applicationId.equals(event.applicationId()));
    }

    public Mono<TrafficResponse> startTraffic(TrafficRequest request) {
        int rps = Math.max(1, request.requestsPerSecond());
        Duration interval = Duration.ofMillis(Math.max(1, 1000 / rps));
        long total = (long) rps * Math.max(1, request.durationSeconds());
        Duration statusDelay = Duration.ofMillis(Math.max(1, request.delayMillis()));

        return Flux.interval(interval)
                .take(total)
                .flatMap(tick -> autoSubmit(statusDelay), 4)
                .count()
                .map(processed -> new TrafficResponse(
                        processed,
                        request.durationSeconds(),
                        rps,
                        request.delayMillis()
                ));
    }

    private Mono<ApplicationResponse> registerApplication(LoanOffer offer,
                                                          BorrowerPayload borrower,
                                                          Duration statusDelay) {
        String appId = UUID.randomUUID().toString();
        ApplicationRecord record = new ApplicationRecord(appId, offer, borrower, ApplicationStatus.SUBMITTED);
        applications.put(appId, record);
        emitStatus(record, ApplicationStatus.SUBMITTED);
        simulateProgress(record, statusDelay);
        return Mono.just(new ApplicationResponse(appId, ApplicationStatus.SUBMITTED));
    }

    private Mono<Void> autoSubmit(Duration statusDelay) {
        BigDecimal amount = BigDecimal.valueOf(ThreadLocalRandom.current().nextInt(100_000, 2_000_000));
        int termMonths = ThreadLocalRandom.current().nextInt(6, 60);
        LoanOffer offer = offerService.createOffer(amount, termMonths);
        Borrower borrower = BorrowerGenerator.generateBorrower();
        BorrowerPayload payload = new BorrowerPayload(borrower.fullName(), borrower.monthlyIncome());
        return registerApplication(offer, payload, statusDelay).then();
    }

    private void simulateProgress(ApplicationRecord record, Duration delay) {
        Flux.just(ApplicationStatus.PROCESSING, chooseFinalStatus())
                .delayElements(delay)
                .subscribe(status -> updateStatus(record.id(), status));
    }

    private ApplicationStatus chooseFinalStatus() {
        return Math.random() > 0.2 ? ApplicationStatus.APPROVED : ApplicationStatus.REJECTED;
    }

    private void updateStatus(String applicationId, ApplicationStatus status) {
        applications.computeIfPresent(applicationId, (id, record) -> {
            ApplicationRecord updated = record.withStatus(status);
            emitStatus(updated, status);
            return updated;
        });
    }

    private void emitStatus(ApplicationRecord record, ApplicationStatus status) {
        StatusEvent event = new StatusEvent(
                record.id(),
                status,
                Instant.now(),
                record.offer().amount(),
                categorizeTerm(record.offer().termMonths())
        );
        statusSink.tryEmitNext(event);
        statsService.publishStatus(event);
    }

    private Term categorizeTerm(int months) {
        if (months <= 12) return Term.SHORT;
        if (months <= 60) return Term.MEDIUM;
        return Term.LONG;
    }

    private record ApplicationRecord(
            String id,
            LoanOffer offer,
            BorrowerPayload borrower,
            ApplicationStatus status
    ) {
        ApplicationRecord withStatus(ApplicationStatus newStatus) {
            return new ApplicationRecord(id, offer, borrower, newStatus);
        }
    }
}
