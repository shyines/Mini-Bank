package ro.axonsoft.eval.minibank.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.*;
import ro.axonsoft.eval.minibank.dto.TransactionResponse;
import ro.axonsoft.eval.minibank.mapper.AccountMapper;
import ro.axonsoft.eval.minibank.repository.TransactionRepository;

/**
 * Controller for retrieving transaction history.
 */
@RestController
@RequestMapping("/api/accounts/{accountId}/transactions")
@RequiredArgsConstructor
public class TransactionController {

    private final TransactionRepository transactionRepository;
    private final AccountMapper accountMapper;

    /**
     * GET /api/accounts/{accountId}/transactions: Retrieve chronological transaction history.
     */
    @GetMapping
    public Page<TransactionResponse> getTransactions(
            @PathVariable Long accountId,
            Pageable pageable) {
        return transactionRepository.findByAccountIdOrderByTimestampAsc(accountId, pageable)
                .map(accountMapper::toTransactionResponse);
    }
}
