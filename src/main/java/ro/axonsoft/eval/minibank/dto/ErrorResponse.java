package ro.axonsoft.eval.minibank.dto;

/**
 * Standard error response format as required by Requirement 9.
 * The status is always "REJECTED".
 */
public record ErrorResponse(String status, String message) {
    
    /**
     * Helper constructor to ensure status is always "REJECTED".
     */
    public ErrorResponse(String message) {
        this("REJECTED", message);
    }
}
