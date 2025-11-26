package loans.services;

import loans.generators.LoanGenerator;
import loans.models.Loan;
import loans.models.LoanOffer;
import loans.models.PaymentPlan;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
public class OfferService {

    private static final int SAMPLE_MULTIPLIER = 5;

    private final PaymentPlanService paymentPlanService;
    private final Map<String, LoanOffer> offers = new ConcurrentHashMap<>();

    public OfferService(PaymentPlanService paymentPlanService) {
        this.paymentPlanService = paymentPlanService;
    }

    public List<LoanOffer> findTopOffers(BigDecimal amount, int termMonths, int limit) {
        int sampleSize = Math.max(limit * SAMPLE_MULTIPLIER, 10);
        return Stream.generate(LoanGenerator::generateLoan)
                .limit(sampleSize)
                .map(loan -> toOffer(loan, amount, termMonths))
                .sorted(Comparator.comparing(LoanOffer::rate))
                .limit(limit)
                .map(this::registerOffer)
                .collect(Collectors.toList());
    }

    public LoanOffer getById(String id) {
        return offers.get(id);
    }

    public LoanOffer createOffer(BigDecimal amount, int termMonths) {
        Loan loan = LoanGenerator.generateLoan();
        PaymentPlan plan = paymentPlanService.calculatePlan(amount, loan.getRate(), termMonths);
        LoanOffer offer = new LoanOffer(
                UUID.randomUUID().toString(),
                amount,
                termMonths,
                loan.getRate(),
                plan
        );
        offers.put(offer.id(), offer);
        return offer;
    }

    private LoanOffer toOffer(Loan loan, BigDecimal requestedAmount, int termMonths) {
        PaymentPlan plan = paymentPlanService.calculatePlan(requestedAmount, loan.getRate(), termMonths);
        return new LoanOffer(
                loan.getLoanNumber(),
                requestedAmount,
                termMonths,
                loan.getRate(),
                plan
        );
    }

    private LoanOffer registerOffer(LoanOffer offer) {
        offers.put(offer.id(), offer);
        return offer;
    }
}
