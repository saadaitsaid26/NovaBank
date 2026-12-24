package io.novabank.notifications.messaging;

import io.novabank.notifications.domain.Notification;
import io.novabank.notifications.repository.NotificationRepository;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class LoanEventListener {

    private final NotificationRepository repository;

    public LoanEventListener(NotificationRepository repository) {
        this.repository = repository;
    }

    @KafkaListener(topics = "loan-events")
    void onEvent(LoanEvent event) {
        if (event != null
                && "LOAN_DECIDED".equals(event.eventType())
                && !repository.existsByEventId(event.eventId())) {
            repository.save(new Notification(event));
        }
    }
}
