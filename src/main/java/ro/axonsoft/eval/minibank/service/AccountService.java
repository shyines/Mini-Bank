package ro.axonsoft.eval.minibank.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ro.axonsoft.eval.minibank.exception.AccountNotFoundException;
import ro.axonsoft.eval.minibank.exception.BusinessRuleViolationException;
import ro.axonsoft.eval.minibank.exception.ValidationException;
import ro.axonsoft.eval.minibank.model.Account;
import ro.axonsoft.eval.minibank.model.AccountType;
import ro.axonsoft.eval.minibank.model.CheckingAccount;
import ro.axonsoft.eval.minibank.model.SavingsAccount;
import ro.axonsoft.eval.minibank.repository.AccountRepository;

/**
 * Service for account management: creation, retrieval, and listing.
 */
@Service
@RequiredArgsConstructor
public class AccountService {

    private final AccountRepository accountRepository;
    private final IbanValidationService ibanValidationService;

    /**
     * Creates a new account after validating IBAN format and uniqueness.
     */
    @Transactional
    public Account createAccount(String ownerName, String iban, String currency, AccountType type) {
        // 1. IBAN Validation
        if (!ibanValidationService.isValid(iban)) {
            throw new ValidationException("Invalid IBAN format");
        }

        // 2. Uniqueness Check
        if (accountRepository.existsByIban(iban)) {
            throw new BusinessRuleViolationException("Account with IBAN " + iban + " already exists");
        }

        // 3. Create Entity
        Account account;
        if (type == AccountType.SAVINGS) {
            account = new SavingsAccount();
        } else {
            account = new CheckingAccount();
        }
        
        account.setOwnerName(ownerName);
        account.setIban(iban);
        account.setCurrency(currency);
        
        return accountRepository.save(account);
    }

    /**
     * Retrieves a single account by ID.
     */
    public Account getAccount(Long id) {
        return accountRepository.findById(id)
                .orElseThrow(() -> new AccountNotFoundException("Account not found with ID: " + id));
    }

    /**
     * Lists accounts with pagination.
     */
    public Page<Account> listAccounts(Pageable pageable) {
        return accountRepository.findAll(pageable);
    }
}
