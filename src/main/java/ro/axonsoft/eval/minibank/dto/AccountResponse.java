package ro.axonsoft.eval.minibank.dto;

import ro.axonsoft.eval.minibank.model.AccountType;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * Data Transfer Object for account responses.
 */
public record AccountResponse(
        Long id,
        String ownerName,
        String iban,
        String currency,
        AccountType accountType,
        BigDecimal balance,
        OffsetDateTime createdAt
) {}
