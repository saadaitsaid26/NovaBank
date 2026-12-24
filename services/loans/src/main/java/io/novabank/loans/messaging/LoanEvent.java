package io.novabank.loans.messaging;

import io.novabank.loans.domain.LoanApplication;
import java.time.Instant;
import java.util.UUID;

public record LoanEvent(
        UUID eventId,
        String reference,
        String ownerId,
        String eventType,
        String status,
        String reason,
        Instant occurredAt) {

    public static LoanEvent of(LoanApplication application, String type) {
        return new LoanEvent(
                UUID.randomUUID(),
                application.getReference(),
                application.getOwnerId(),
                type,
                application.getStatus(),
                application.getDecisionReason(),
                Instant.now());
    }
}
