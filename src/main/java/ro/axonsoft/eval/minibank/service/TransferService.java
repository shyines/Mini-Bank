package ro.axonsoft.eval.minibank.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ro.axonsoft.eval.minibank.exception.AccountNotFoundException;
import ro.axonsoft.eval.minibank.exception.BusinessRuleViolationException;
import ro.axonsoft.eval.minibank.exception.ValidationException;
import ro.axonsoft.eval.minibank.model.*;
import ro.axonsoft.eval.minibank.repository.AccountRepository;
import ro.axonsoft.eval.minibank.repository.TransactionRepository;
import ro.axonsoft.eval.minibank.repository.TransferRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Optional;

/**
 * Core business logic for processing transfers between accounts.
 * Handles concurrency, currency conversion, idempotency, and the bank ledger.
 */
@Service
@RequiredArgsConstructor
public class TransferService {

    private final AccountRepository accountRepository;
    private final TransferRepository transferRepository;
    private final TransactionRepository transactionRepository;
    private final CurrencyService currencyService;
    private final IbanValidationService ibanValidationService;

    private static final String SYSTEM_BANK_IBAN = "RO49AAAA1B31007593840000";
    private static final Long SYSTEM_BANK_ID = 1L;

    /**
     * Executes a fund transfer between two accounts.
     *
     * @param sourceIban IBAN of the account to debit.
     * @param targetIban IBAN of the account to credit.
     * @param amount Amount to transfer (in source account currency).
     * @param idempotencyKey Optional key to prevent duplicate transfers.
     * @return The recorded Transfer object.
     */
    @Transactional
    public Transfer createTransfer(String sourceIban, String targetIban, BigDecimal amount, String idempotencyKey) {
        // 1. Idempotency Check: Return existing record if key is already processed
        if (idempotencyKey != null && !idempotencyKey.isBlank()) {
            Optional<Transfer> existing = transferRepository.findByIdempotencyKey(idempotencyKey);
            if (existing.isPresent()) {
                return existing.get();
            }
        }

        // 2. Pre-Validation (Stateless)
        validateTransferParameters(sourceIban, targetIban, amount);

        // 3. Locking Strategy: Lock accounts in alphabetical order to prevent deadlocks
        Account sourceAccount;
        Account targetAccount;

        if (sourceIban.compareTo(targetIban) < 0) {
            sourceAccount = getLockedAccount(sourceIban);
            targetAccount = getLockedAccount(targetIban);
        } else {
            targetAccount = getLockedAccount(targetIban);
            sourceAccount = getLockedAccount(sourceIban);
        }

        // 4. Daily Limit Validation for Savings Accounts
        validateSavingsLimit(sourceAccount, amount);

        // 5. Balance Check (System Bank has unlimited funds)
        if (!isSystemBank(sourceAccount)) {
            if (sourceAccount.getBalance().compareTo(amount) < 0) {
                throw new BusinessRuleViolationException("Insufficient funds in source account");
            }
        }

        // 6. Currency Conversion & Record Preparation
        BigDecimal effectiveRate = null;
        BigDecimal convertedAmount = amount;
        
        if (!sourceAccount.getCurrency().equals(targetAccount.getCurrency())) {
            effectiveRate = currencyService.calculateEffectiveRate(sourceAccount.getCurrency(), targetAccount.getCurrency());
            convertedAmount = currencyService.convert(amount, sourceAccount.getCurrency(), targetAccount.getCurrency());
        }

        // 7. Balance Mutation
        if (!isSystemBank(sourceAccount)) {
            sourceAccount.setBalance(sourceAccount.getBalance().subtract(amount));
        }
        if (!isSystemBank(targetAccount)) {
            targetAccount.setBalance(targetAccount.getBalance().add(convertedAmount));
        }

        // 8. Persist the Transfer record
        Transfer transfer = new Transfer(sourceIban, targetIban, amount, sourceAccount.getCurrency(), idempotencyKey);
        transfer.setTargetCurrency(targetAccount.getCurrency());
        if (effectiveRate != null) {
            transfer.setExchangeRate(effectiveRate);
            transfer.setConvertedAmount(convertedAmount);
        }
        transfer = transferRepository.save(transfer);

        // 9. Generate Ledger Entries (Transactions)
        recordLedgerEntries(transfer, sourceAccount, targetAccount, amount, convertedAmount);

        return transfer;
    }

    /**
     * Retrieves a single transfer by ID.
     */
    public Transfer getTransfer(Long id) {
        return transferRepository.findById(id)
                .orElseThrow(() -> new ValidationException("Transfer not found with ID: " + id));
    }

    /**
     * Lists transfers with filters and pagination.
     */
    public Page<Transfer> listTransfers(String iban, OffsetDateTime fromDate, OffsetDateTime toDate, Pageable pageable) {
        Specification<Transfer> spec = (root, query, cb) -> cb.conjunction();
        if (iban != null && !iban.isBlank()) {
            spec = spec.and((root, query, cb) -> cb.or(
                    cb.equal(root.get("sourceIban"), iban),
                    cb.equal(root.get("targetIban"), iban)
            ));
        }
        if (fromDate != null) {
            spec = spec.and((root, query, cb) -> cb.greaterThanOrEqualTo(root.get("createdAt"), fromDate));
        }
        if (toDate != null) {
            spec = spec.and((root, query, cb) -> cb.lessThanOrEqualTo(root.get("createdAt"), toDate));
        }
        return transferRepository.findAll(spec, pageable);
    }

    private void validateTransferParameters(String sourceIban, String targetIban, BigDecimal amount) {
        if (sourceIban.equalsIgnoreCase(targetIban)) {
            throw new ValidationException("Source and target IBAN must be different");
        }
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ValidationException("Transfer amount must be positive");
        }
        if (!ibanValidationService.isSepa(sourceIban) || !ibanValidationService.isSepa(targetIban)) {
            throw new ValidationException("Only transfers between SEPA member countries are allowed");
        }
    }

    private Account getLockedAccount(String iban) {
        return accountRepository.findByIbanWithLock(iban)
                .orElseThrow(() -> new AccountNotFoundException("Account not found: " + iban));
    }

    private boolean isSystemBank(Account account) {
        return SYSTEM_BANK_ID.equals(account.getId()) || SYSTEM_BANK_IBAN.equalsIgnoreCase(account.getIban());
    }

    private void validateSavingsLimit(Account sourceAccount, BigDecimal amount) {
        if (sourceAccount instanceof SavingsAccount savings) {
            LocalDate today = LocalDate.now();
            
            // Reset daily spent if the date has changed
            if (savings.getLastTransferDate() == null || !savings.getLastTransferDate().equals(today)) {
                savings.setDailySpentEur(BigDecimal.ZERO);
                savings.setLastTransferDate(today);
            }

            BigDecimal amountInEur = currencyService.convert(amount, sourceAccount.getCurrency(), "EUR");
            BigDecimal projectedDailyTotal = savings.getDailySpentEur().add(amountInEur);

            if (projectedDailyTotal.compareTo(new BigDecimal("5000")) > 0) {
                throw new BusinessRuleViolationException("Daily outgoing transfer limit of 5,000 EUR exceeded for savings account");
            }
            
            savings.setDailySpentEur(projectedDailyTotal);
        }
    }

    private void recordLedgerEntries(Transfer transfer, Account source, Account target, BigDecimal sourceAmount, BigDecimal targetAmount) {
        // Source Ledger Entry (Skip if source is System Bank)
        if (!isSystemBank(source)) {
            Transaction sourceTx = new Transaction();
            sourceTx.setAccount(source);
            sourceTx.setAmount(sourceAmount);
            sourceTx.setCurrency(source.getCurrency());
            sourceTx.setBalanceAfter(source.getBalance());
            sourceTx.setTransferId(transfer.getId());
            sourceTx.setType(isSystemBank(target) ? TransactionType.WITHDRAWAL : TransactionType.TRANSFER_OUT);
            // System bank is not exposed in the ledger
            sourceTx.setCounterpartyIban(isSystemBank(target) ? null : target.getIban());
            transactionRepository.save(sourceTx);
        }

        // Target Ledger Entry (Skip if target is System Bank)
        if (!isSystemBank(target)) {
            Transaction targetTx = new Transaction();
            targetTx.setAccount(target);
            targetTx.setAmount(targetAmount);
            targetTx.setCurrency(target.getCurrency());
            targetTx.setBalanceAfter(target.getBalance());
            targetTx.setTransferId(transfer.getId());
            targetTx.setType(isSystemBank(source) ? TransactionType.DEPOSIT : TransactionType.TRANSFER_IN);
            // System bank is not exposed in the ledger
            targetTx.setCounterpartyIban(isSystemBank(source) ? null : source.getIban());
            transactionRepository.save(targetTx);
        }
    }
}
