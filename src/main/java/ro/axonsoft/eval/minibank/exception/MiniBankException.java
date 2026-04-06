package ro.axonsoft.eval.minibank.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/**
 * Base exception for business-related errors in the system.
 */
@Getter
public abstract class MiniBankException extends RuntimeException {
    private final HttpStatus status;

    protected MiniBankException(String message, HttpStatus status) {
        super(message);
        this.status = status;
    }
}
