package io.novabank.loans.api;

import io.novabank.loans.application.LoanApplicationService;
import io.novabank.loans.domain.LoanApplication;
import io.novabank.loans.domain.TelegramLink;
import io.novabank.loans.repository.LoanRepository;
import io.novabank.loans.repository.TelegramLinkRepository;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/loan-applications")
public class LoanController {

    private final LoanRepository repository;
    private final LoanApplicationService applications;
    private final TelegramLinkRepository links;

    public LoanController(
            LoanRepository repository,
            LoanApplicationService applications,
            TelegramLinkRepository links) {
        this.repository = repository;
        this.applications = applications;
        this.links = links;
    }

    public record SubmitRequest(long amount, int durationMonths) {
    }

    public record DecisionRequest(String decision, String reason) {
    }

    public record Dashboard(long pending, long accepted, long refused, double averageDecisionHours) {
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('CUSTOMER')")
    public LoanApplication submit(@RequestBody SubmitRequest request, @AuthenticationPrincipal Jwt jwt) {
        return applications.submit(ownerId(jwt), request.amount(), request.durationMonths(), "ANGULAR");
    }

    @PostMapping("/telegram-link")
    @PreAuthorize("hasRole('CUSTOMER')")
    public Map<String, String> createTelegramLink(@AuthenticationPrincipal Jwt jwt) {
        String code = UUID.randomUUID().toString().replace("-", "");
        links.save(new TelegramLink(code, ownerId(jwt)));
        return Map.of("code", code, "expiresIn", "10 minutes");
    }

    @GetMapping("/mine")
    @PreAuthorize("hasRole('CUSTOMER')")
    public List<LoanApplication> mine(@AuthenticationPrincipal Jwt jwt) {
        return repository.findByOwnerIdOrderBySubmittedAtDesc(ownerId(jwt));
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

    @PostMapping("/{reference}/decision")
    @PreAuthorize("hasRole('ADVISOR')")
    public LoanApplication decide(@PathVariable String reference, @RequestBody DecisionRequest request) {
        if (!List.of("ACCEPTED", "REFUSED").contains(request.decision())
                || request.reason() == null
                || request.reason().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Décision et motif obligatoires");
        }
        var application = repository.findByReference(reference)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!"PENDING".equals(application.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Demande déjà traitée");
        }
        application.decide(request.decision(), request.reason().trim());
        var saved = repository.save(application);
        applications.publishDecision(saved);
        return saved;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADVISOR')")
    public List<LoanApplication> all(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return repository.findBySubmittedAtBetweenOrderBySubmittedAtDesc(
                from.atStartOfDay(ZoneOffset.UTC).toInstant(),
                to.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant());
    }

    @GetMapping("/dashboard")
    @PreAuthorize("hasRole('ADVISOR')")
    public Dashboard dashboard(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        var applicationsInRange = repository.findBySubmittedAtBetweenOrderBySubmittedAtDesc(
                from.atStartOfDay(ZoneOffset.UTC).toInstant(),
                to.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant());
        var decided = applicationsInRange.stream().filter(app -> app.getDecidedAt() != null).toList();
        double averageHours = decided.stream()
                .mapToLong(app -> Duration.between(app.getSubmittedAt(), app.getDecidedAt()).toMillis())
                .average()
                .orElse(0) / 3_600_000d;
        return new Dashboard(
                applicationsInRange.stream().filter(app -> app.getStatus().equals("PENDING")).count(),
                applicationsInRange.stream().filter(app -> app.getStatus().equals("ACCEPTED")).count(),
                applicationsInRange.stream().filter(app -> app.getStatus().equals("REFUSED")).count(),
                averageHours);
    }
}
