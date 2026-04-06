package ro.axonsoft.eval.minibank.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ro.axonsoft.eval.minibank.exception.BusinessRuleViolationException;
import ro.axonsoft.eval.minibank.model.CheckingAccount;
import ro.axonsoft.eval.minibank.model.SavingsAccount;
import ro.axonsoft.eval.minibank.model.Transfer;
import ro.axonsoft.eval.minibank.repository.AccountRepository;
import ro.axonsoft.eval.minibank.repository.TransactionRepository;
import ro.axonsoft.eval.minibank.repository.TransferRepository;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransferServiceTest {

    @Mock private AccountRepository accountRepository;
    @Mock private TransferRepository transferRepository;
    @Mock private TransactionRepository transactionRepository;
    @Mock private CurrencyService currencyService;
    @Mock private IbanValidationService ibanValidationService;

    @InjectMocks
    private TransferService transferService;

    private CheckingAccount source;
    private CheckingAccount target;

    @BeforeEach
    void setUp() {
        source = new CheckingAccount("Source", "RO_SRC", "RON");
        source.setBalance(new BigDecimal("1000.00"));
        
        target = new CheckingAccount("Target", "RO_TGT", "RON");
        target.setBalance(new BigDecimal("500.00"));
    }

    @Test
    void shouldReturnExistingTransferWhenIdempotencyKeyMatches() {
        // Given
        String key = "unique-key";
        Transfer existingTransfer = new Transfer("RO_SRC", "RO_TGT", new BigDecimal("100.00"), "RON", key);
        when(transferRepository.findByIdempotencyKey(key)).thenReturn(Optional.of(existingTransfer));

        // When
        Transfer result = transferService.createTransfer("RO_SRC", "RO_TGT", new BigDecimal("100.00"), key);

        // Then
        assertThat(result).isSameAs(existingTransfer);
        verifyNoInteractions(accountRepository);
    }

    @Test
    void shouldThrowExceptionWhenSavingsDailyLimitExceeded() {
        // Given
        SavingsAccount savingsSource = new SavingsAccount("Savings", "RO_SAV", "EUR");
        savingsSource.setDailySpentEur(new BigDecimal("4500.00"));
        savingsSource.setLastTransferDate(java.time.LocalDate.now()); // Prevent date reset
        savingsSource.setBalance(new BigDecimal("10000.00"));

        when(ibanValidationService.isSepa(anyString())).thenReturn(true);
        when(accountRepository.findByIbanWithLock("RO_SAV")).thenReturn(Optional.of(savingsSource));
        when(accountRepository.findByIbanWithLock("RO_TGT")).thenReturn(Optional.of(target));
        when(currencyService.convert(any(), anyString(), anyString())).thenReturn(new BigDecimal("1000.00"));
        
        // When/Then
        assertThatThrownBy(() -> 
            transferService.createTransfer("RO_SAV", "RO_TGT", new BigDecimal("1000.00"), null)
        ).isInstanceOf(BusinessRuleViolationException.class)
         .hasMessageContaining("Daily outgoing transfer limit");
    }

    @Test
    void shouldExecuteTransferCorrectly() {
        // Given
        BigDecimal amount = new BigDecimal("100.00");
        when(ibanValidationService.isSepa(anyString())).thenReturn(true);
        when(accountRepository.findByIbanWithLock("RO_SRC")).thenReturn(Optional.of(source));
        when(accountRepository.findByIbanWithLock("RO_TGT")).thenReturn(Optional.of(target));
        when(transferRepository.save(any(Transfer.class))).thenAnswer(i -> i.getArgument(0));

        // When
        Transfer result = transferService.createTransfer("RO_SRC", "RO_TGT", amount, null);

        // Then
        assertThat(source.getBalance()).isEqualByComparingTo("900.00");
        assertThat(target.getBalance()).isEqualByComparingTo("600.00");
        verify(transferRepository).save(any(Transfer.class));
        verify(transactionRepository, times(2)).save(any());
    }
}
