package io.novabank.loans.application;

import io.novabank.loans.domain.LoanApplication;
import io.novabank.loans.domain.TelegramLink;
import io.novabank.loans.messaging.LoanEvent;
import io.novabank.loans.repository.LoanRepository;
import io.novabank.loans.repository.TelegramLinkRepository;
import java.util.List;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
public class LoanApplicationService {

    static final String LOAN_TOPIC = "loan-events";

    private final LoanRepository repository;
    private final KafkaTemplate<String, LoanEvent> kafka;

    public LoanApplicationService(LoanRepository repository, KafkaTemplate<String, LoanEvent> kafka) {
        this.repository = repository;
        this.kafka = kafka;
    }

    public LoanApplication submit(String owner, long amount, int duration, String channel) {
        if (amount < 100 || amount > 100_000_000 || duration < 1 || duration > 360) {
            throw new IllegalArgumentException("Montant ou durée hors limites");
        }
        var application = repository.save(new LoanApplication(owner, amount, duration, channel));
        kafka.send(LOAN_TOPIC, application.getReference(), LoanEvent.of(application, "LOAN_SUBMITTED")).join();
        return application;
    }

    public void publishDecision(LoanApplication application) {
        kafka.send(LOAN_TOPIC, application.getReference(), LoanEvent.of(application, "LOAN_DECIDED")).join();
    }

    public TelegramLink linkTelegram(String code, long telegramUserId, TelegramLinkRepository links) {
        var link = links.findByCode(code)
                .orElseThrow(() -> new IllegalArgumentException("Code de liaison invalide"));
        if (!link.valid()) {
            throw new IllegalArgumentException("Code expiré ou déjà utilisé");
        }
        if (links.existsByTelegramUserId(telegramUserId)) {
            throw new IllegalArgumentException("Ce compte Telegram est déjà associé");
        }
        link.consume(telegramUserId);
        return links.save(link);
    }

    public LoanApplication submitTelegram(long telegramUserId, long amount, int duration, TelegramLinkRepository links) {
        var link = links.findByTelegramUserId(telegramUserId)
                .orElseThrow(() -> new IllegalArgumentException("Associez d'abord votre compte NovaBank"));
        return submit(link.getOwnerId(), amount, duration, "TELEGRAM");
    }

    public List<LoanApplication> telegramRequests(long telegramUserId, TelegramLinkRepository links) {
        var link = links.findByTelegramUserId(telegramUserId)
                .orElseThrow(() -> new IllegalArgumentException("Associez d'abord votre compte depuis le portail web"));
        return repository.findByOwnerIdOrderBySubmittedAtDesc(link.getOwnerId());
    }
}
