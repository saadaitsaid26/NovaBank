package io.novabank.notifications.messaging;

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
}
