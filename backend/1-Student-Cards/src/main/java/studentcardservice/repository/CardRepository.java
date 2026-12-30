package studentcardservice.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import studentcardservice.entity.Card;

import java.util.Optional;

// Gives save, findAll, findById, delete... for cards without writing SQL
public interface CardRepository extends JpaRepository<Card, Long> {
    Page<Card> findByFullNameContainingIgnoreCase(String name, Pageable pageable);

    // Used by the Wallet link
    Optional<Card> findBySerialNumber(String serialNumber);

    // Spring writes these queries from the method names
    boolean existsByUserId(String userId);
    Optional<Card> findByUserId(String userId);

    // A program still used by a card cannot be deleted
    boolean existsByProgramId(Long programId);

    boolean existsByCardNumber(String cardNumber);

    // Same checks, ignoring the card being updated
    boolean existsByUserIdAndIdNot(String userId, Long id);

    boolean existsByCardNumberAndIdNot(String cardNumber, Long id);
}