package ro.axonsoft.eval.minibank.exception;

import org.springframework.http.HttpStatus;

/**
 * Thrown for business rule conflicts (e.g., insufficient funds, daily limit exceeded, 
 * or duplicate IBAN). Translates to 409 Conflict.
 */
public class BusinessRuleViolationException extends MiniBankException {
    public BusinessRuleViolationException(String message) {
        super(message, HttpStatus.CONFLICT);
    }
}
