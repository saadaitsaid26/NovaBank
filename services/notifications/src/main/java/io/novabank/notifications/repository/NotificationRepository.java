package io.novabank.notifications.repository;

import io.novabank.notifications.domain.Notification;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationRepository extends JpaRepository<Notification, UUID> {

    boolean existsByEventId(UUID eventId);

    List<Notification> findByOwnerIdOrderByCreatedAtDesc(String ownerId);
}
