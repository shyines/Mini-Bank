package ro.axonsoft.eval.minibank.model;

import java.math.BigDecimal;

/**
 * Strategy for validating outgoing transfers based on account type rules.
 */
public interface TransferValidationStrategy {
    /**
     * Validates if a withdrawal is allowed for the given account.
     *
     * @param account The source account being debited.
     * @param amountInEur The withdrawal amount converted to EUR for limit checking.
     */
    void validate(Account account, BigDecimal amountInEur);
}
