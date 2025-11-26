package loans.api.dto;

import loans.models.ApplicationStatus;
import loans.models.Term;

import java.math.BigDecimal;
import java.time.Instant;

public record StatusEvent(
        String applicationId,
        ApplicationStatus status,
        Instant timestamp,
        BigDecimal amount,
        Term term
) {
    public static StatusEvent resetEvent() {
        return new StatusEvent("reset", ApplicationStatus.SUBMITTED, Instant.now(), BigDecimal.ZERO, Term.SHORT);
    }

    public boolean isReset() {
        return "reset".equals(applicationId());
    }
}
