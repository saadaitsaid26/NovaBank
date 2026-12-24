package io.novabank.notifications.domain;

import io.novabank.notifications.messaging.LoanEvent;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.time.Instant;
import java.util.UUID;

@Entity
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true)
    private UUID eventId;

    @Column(nullable = false)
    private String ownerId;

    @Column(nullable = false)
    private String reference;

    @Column(nullable = false)
    private String status;

    private String reason;

    @Column(nullable = false)
    private Instant createdAt;

    protected Notification() {
    }

    public Notification(LoanEvent event) {
        this.eventId = event.eventId();
        this.ownerId = event.ownerId();
        this.reference = event.reference();
        this.status = event.status();
        this.reason = event.reason();
        this.createdAt = event.occurredAt();
    }

    public UUID getId() {
        return id;
    }

    public UUID getEventId() {
        return eventId;
    }

    public String getOwnerId() {
        return ownerId;
    }

    public String getReference() {
        return reference;
    }

    public String getStatus() {
        return status;
    }

    public String getReason() {
        return reason;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
