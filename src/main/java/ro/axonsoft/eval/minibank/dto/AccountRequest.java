package ro.axonsoft.eval.minibank.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import ro.axonsoft.eval.minibank.model.AccountType;

/**
 * Data Transfer Object for creating an account.
 */
public record AccountRequest(
        @NotBlank(message = "Owner name is required")
        String ownerName,

        @NotBlank(message = "IBAN is required")
        String iban,

        @NotBlank(message = "Currency is required")
        @Pattern(regexp = "RON|EUR|USD|GBP", message = "Currency must be one of: RON, EUR, USD, GBP")
        String currency,

        @NotNull(message = "Account type is required")
        AccountType accountType
) {}
