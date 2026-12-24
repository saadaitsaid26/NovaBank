package io.novabank.notifications.api;

import io.novabank.notifications.domain.Notification;
import io.novabank.notifications.repository.NotificationRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationRepository repository;

    public NotificationController(NotificationRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    @PreAuthorize("hasRole('CUSTOMER')")
    List<Notification> mine(@AuthenticationPrincipal Jwt jwt) {
        return repository.findByOwnerIdOrderByCreatedAtDesc(ownerId(jwt));
    }

    private String ownerId(Jwt jwt) {
        if (jwt == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Identité utilisateur absente");
        }
        String subject = jwt.getSubject();
        if (StringUtils.hasText(subject)) {
            return subject;
        }
        String username = jwt.getClaimAsString("preferred_username");
        if (StringUtils.hasText(username)) {
            return username;
        }
        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Identifiant utilisateur absent du jeton");
    }
}
