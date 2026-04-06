package ro.axonsoft.eval.minibank.repository;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;
import ro.axonsoft.eval.minibank.model.Account;
import ro.axonsoft.eval.minibank.model.AccountType;
import ro.axonsoft.eval.minibank.model.CheckingAccount;
import ro.axonsoft.eval.minibank.model.SavingsAccount;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Repository integration test using Core Spring Boot 4 infrastructure.
 * Uses @SpringBootTest and @Transactional to verify JPA mapping without 
 * requiring the specialized spring-boot-starter-data-jpa-test library.
 */
@SpringBootTest
@Transactional
class AccountRepositoryTest {

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private AccountRepository accountRepository;

    @Test
    void shouldPersistAndRetrieveCheckingAccount() {
        // Given
        CheckingAccount checking = new CheckingAccount("John Doe", "RO-CHECK-123", "RON");
        checking.setBalance(new BigDecimal("150.00"));
        
        entityManager.persist(checking);
        entityManager.flush();

        // When
        Optional<Account> result = accountRepository.findByIban("RO-CHECK-123");

        // Then
        assertThat(result).isPresent();
        assertThat(result.get()).isInstanceOf(CheckingAccount.class);
        assertThat(result.get().getOwnerName()).isEqualTo("John Doe");
        assertThat(result.get().getAccountType()).isEqualTo(AccountType.CHECKING);
        assertThat(result.get().getBalance()).isEqualByComparingTo("150.00");
    }

    @Test
    void shouldPersistAndRetrieveSavingsAccount() {
        // Given
        SavingsAccount savings = new SavingsAccount();
        savings.setOwnerName("Jane Doe");
        savings.setIban("RO-SAVE-456");
        savings.setCurrency("EUR");
        savings.setBalance(new BigDecimal("5000.00"));
        savings.setDailySpentEur(new BigDecimal("100.00"));
        
        entityManager.persist(savings);
        entityManager.flush();

        // When
        Optional<Account> result = accountRepository.findByIbanWithLock("RO-SAVE-456");

        // Then
        assertThat(result).isPresent();
        assertThat(result.get()).isInstanceOf(SavingsAccount.class);
        assertThat(result.get().getAccountType()).isEqualTo(AccountType.SAVINGS);
        assertThat(((SavingsAccount) result.get()).getDailySpentEur()).isEqualByComparingTo("100.00");
    }

    @Test
    void shouldCheckIfIbanExists() {
        // Given
        CheckingAccount acc = new CheckingAccount("Tester", "RO-EXIST-999", "RON");
        entityManager.persist(acc);
        entityManager.flush();

        // When/Then
        assertThat(accountRepository.existsByIban("RO-EXIST-999")).isTrue();
        assertThat(accountRepository.existsByIban("NONEXISTENT")).isFalse();
    }

    @Test
    void shouldEnforceIbanUniqueness() {
        // Given
        CheckingAccount acc1 = new CheckingAccount("Owner1", "RO-DUPE-001", "RON");
        entityManager.persist(acc1);
        entityManager.flush();

        CheckingAccount acc2 = new CheckingAccount("Owner2", "RO-DUPE-001", "EUR");

        // When/Then
        // Note: We use flush() to trigger the database constraint check within the test
        assertThatThrownBy(() -> {
            accountRepository.save(acc2);
            entityManager.flush();
        }).isInstanceOf(DataIntegrityViolationException.class);
    }
}
