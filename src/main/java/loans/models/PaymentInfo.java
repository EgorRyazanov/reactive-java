package loans.models;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PaymentInfo(
        LocalDate dueDate,
        BigDecimal amount,
        boolean isPaid
) {}