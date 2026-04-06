package ro.axonsoft.eval.minibank.exception;

import org.springframework.http.HttpStatus;

/**
 * Thrown for validation errors (e.g., negative amount, invalid IBAN format).
 * Translates to 400 Bad Request.
 */
public class ValidationException extends MiniBankException {
    public ValidationException(String message) {
        super(message, HttpStatus.BAD_REQUEST);
    }
}
