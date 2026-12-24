package io.novabank.loans.repository;

import io.novabank.loans.domain.LoanApplication;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LoanRepository extends JpaRepository<LoanApplication, UUID> {

    List<LoanApplication> findByOwnerIdOrderBySubmittedAtDesc(String ownerId);

    List<LoanApplication> findBySubmittedAtBetweenOrderBySubmittedAtDesc(Instant from, Instant to);

    Optional<LoanApplication> findByReference(String reference);
}
