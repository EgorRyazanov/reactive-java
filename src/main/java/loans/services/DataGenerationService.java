package loans.services;

import loans.api.dto.GenerationSummary;
import loans.generators.LoanGenerator;
import loans.models.Loan;
import loans.models.LoanStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
public class DataGenerationService {

    private final PaymentPlanService paymentPlanService;
    public DataGenerationService(PaymentPlanService paymentPlanService) {
        this.paymentPlanService = paymentPlanService;
    }

    public GenerationSummary generate(int count) {
        List<Loan> loans = LoanGenerator.generateLoans(count);
        long approved = loans.stream().filter(loan -> loan.getStatus() == LoanStatus.APPROVED).count();
        BigDecimal totalAmount = loans.stream()
                .map(loan -> loan.getAmount(0))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal overpaymentEstimate = loans.stream()
                .filter(loan -> loan.getStatus() == LoanStatus.APPROVED || loan.getStatus() == LoanStatus.PROCESSING)
                .map(loan -> paymentPlanService.calculatePlan(loan.getAmount(0), loan.getRate(), 24).overpayment())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new GenerationSummary(loans.size(), approved, totalAmount, overpaymentEstimate);
    }
}
