package ro.axonsoft.eval.minibank.dto;

import ro.axonsoft.eval.minibank.model.TransactionType;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * Data Transfer Object for transaction responses.
 */
public record TransactionResponse(
        Long id,
        OffsetDateTime timestamp,
        TransactionType type,
        BigDecimal amount,
        String currency,
        BigDecimal balanceAfter,
        String counterpartyIban,
        Long transferId
) {}
