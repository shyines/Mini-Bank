package ro.axonsoft.eval.minibank.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import ro.axonsoft.eval.minibank.model.Account;

import java.util.Optional;

@Repository
public interface AccountRepository extends JpaRepository<Account, Long> {

    /**
     * Standard lookup by IBAN.
     */
    Optional<Account> findByIban(String iban);

    /**
     * Critical for transfers: Fetches the account and places a PESSIMISTIC_WRITE lock.
     * This prevents race conditions where two threads try to update the same balance simultaneously.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM Account a WHERE a.iban = :iban")
    Optional<Account> findByIbanWithLock(String iban);

    /**
     * Checks if an IBAN already exists in the system.
     */
    boolean existsByIban(String iban);
}
