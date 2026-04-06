package ro.axonsoft.eval.minibank.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ro.axonsoft.eval.minibank.dto.AccountRequest;
import ro.axonsoft.eval.minibank.dto.AccountResponse;
import ro.axonsoft.eval.minibank.mapper.AccountMapper;
import ro.axonsoft.eval.minibank.model.Account;
import ro.axonsoft.eval.minibank.service.AccountService;

/**
 * Controller for managing accounts.
 */
@RestController
@RequestMapping("/api/accounts")
@RequiredArgsConstructor
public class AccountController {

    private final AccountService accountService;
    private final AccountMapper accountMapper;

    /**
     * POST /api/accounts: Create a new bank account.
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AccountResponse createAccount(@RequestBody @Valid AccountRequest request) {
        Account account = accountService.createAccount(
                request.ownerName(),
                request.iban(),
                request.currency(),
                request.accountType()
        );
        return accountMapper.toAccountResponse(account);
    }

    /**
     * GET /api/accounts/{accountId}: Retrieve a single account by its ID.
     */
    @GetMapping("/{accountId}")
    public AccountResponse getAccount(@PathVariable Long accountId) {
        Account account = accountService.getAccount(accountId);
        return accountMapper.toAccountResponse(account);
    }

    /**
     * GET /api/accounts: List all accounts with pagination.
     */
    @GetMapping
    public Page<AccountResponse> listAccounts(Pageable pageable) {
        return accountService.listAccounts(pageable).map(accountMapper::toAccountResponse);
    }
}
