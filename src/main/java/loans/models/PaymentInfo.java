package loans.models;

import java.time.LocalDateTime;

public record PaymentInfo(
        LocalDateTime dueDate,
        double amount,
        boolean isPaid
) {}