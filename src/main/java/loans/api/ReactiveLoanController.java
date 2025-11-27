package loans.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import loans.api.dto.ApplicationRequest;
import loans.api.dto.ApplicationResponse;
import loans.api.dto.ApplicationStatusResponse;
import loans.api.dto.GenerationSummary;
import loans.api.dto.OfferResponse;
import loans.api.dto.StatusEvent;
import loans.api.dto.TrafficRequest;
import loans.api.dto.TrafficResponse;
import loans.models.LoanStatistics;
import loans.services.ApplicationService;
import loans.services.DataGenerationService;
import loans.services.OfferService;
import loans.services.StatsService;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import java.math.BigDecimal;

@RestController
@RequestMapping("/api")
@Validated
public class ReactiveLoanController {

    private final OfferService offerService;
    private final ApplicationService applicationService;
    private final DataGenerationService dataGenerationService;
    private final StatsService statsService;

    public ReactiveLoanController(OfferService offerService,
                                  ApplicationService applicationService,
                                  DataGenerationService dataGenerationService,
                                  StatsService statsService) {
        this.offerService = offerService;
        this.applicationService = applicationService;
        this.dataGenerationService = dataGenerationService;
        this.statsService = statsService;
    }

    @GetMapping("/offers")
    public Flux<OfferResponse> getOffers(@RequestParam @Positive BigDecimal amount,
                                         @RequestParam(name = "termMonths") @Min(1) int termMonths,
                                         @RequestParam(defaultValue = "3") @Min(1) int limit) {
        return Flux.fromIterable(offerService.findTopOffers(amount, termMonths, limit))
                .map(offer -> new OfferResponse(
                        offer.id(), offer.amount(), offer.termMonths(), offer.rate(), offer.paymentPlan()));
    }

    @PostMapping("/applications")
    public Mono<ApplicationResponse> apply(@Valid @RequestBody ApplicationRequest request) {
        return applicationService.submit(request);
    }

    @GetMapping("/applications/{id}")
    public Mono<ApplicationStatusResponse> getApplication(@PathVariable String id) {
        return applicationService.findById(id);
    }

    @GetMapping(value = "/status/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<StatusEvent>> statusStream(@RequestParam(name = "applicationId", required = false) String applicationId) {
        return applicationService.statusStream(applicationId)
                .map(event -> ServerSentEvent.<StatusEvent>builder(event)
                        .event("status")
                        .id(event.applicationId() + ":" + event.timestamp())
                        .build());
    }

    @PostMapping("/data/generate")
    public Mono<GenerationSummary> generateData(@RequestParam(defaultValue = "100") @Min(1) int count) {
        return Mono.fromSupplier(() -> dataGenerationService.generate(count));
    }

    @PostMapping("/data/traffic")
    public Mono<TrafficResponse> startTraffic(@Valid @RequestBody TrafficRequest request) {
        return applicationService.startTraffic(request);
    }

    @GetMapping("/statistics")
    public Mono<LoanStatistics> statistics() {
        return statsService.currentStatistics();
    }

    @GetMapping(value = "/statistics/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<LoanStatistics>> statisticsStream() {
        return statsService.statisticsStream()
                .map(stats -> ServerSentEvent.<LoanStatistics>builder(stats)
                        .event("statistics")
                        .build());
    }

    @PostMapping("/statistics/reset")
    public Mono<Void> resetStatistics() {
        statsService.reset();
        return Mono.empty();
    }
}
