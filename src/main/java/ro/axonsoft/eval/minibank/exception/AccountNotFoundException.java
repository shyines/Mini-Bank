package ro.axonsoft.eval.minibank.exception;

import org.springframework.http.HttpStatus;

/**
 * Thrown when an account cannot be found by ID or IBAN.
 * Translates to 404 Not Found.
 */
public class AccountNotFoundException extends MiniBankException {
    public AccountNotFoundException(String message) {
        super(message, HttpStatus.NOT_FOUND);
    }
}
