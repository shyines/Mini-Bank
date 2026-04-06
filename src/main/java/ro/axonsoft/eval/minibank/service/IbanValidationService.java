package ro.axonsoft.eval.minibank.service;

import org.apache.commons.validator.routines.IBANValidator;
import org.springframework.stereotype.Service;

import java.util.Set;

@Service
public class IbanValidationService {

    private static final IBANValidator VALIDATOR = IBANValidator.getInstance();

    /**
     * Set of ISO 3166-1 alpha-2 codes for SEPA member countries.
     * Includes all 27 EU members, 3 EEA members (IS, LI, NO),
     * and non-EEA members (GB, CH, MC, SM, AD, VA, GI, IM, JE, GG).
     */
    private static final Set<String> SEPA_COUNTRIES = Set.of(
            "AT", "BE", "BG", "CY", "CZ", "DE", "DK", "EE", "ES", "FI",
            "FR", "GR", "HR", "HU", "IE", "IT", "LT", "LU", "LV", "MT",
            "NL", "PL", "PT", "RO", "SE", "SI", "SK", // EU Members
            "IS", "LI", "NO", // EEA Members
            "GB", "CH", "MC", "SM", "AD", "VA", // Non-EEA SEPA Members
            "GI", "IM", "JE", "GG" // Additional SEPA jurisdictions
    );

    /**
     * Validates if the string is a mathematically valid IBAN (checksum + format).
     */
    public boolean isValid(String iban) {
        if (iban == null || iban.isBlank()) {
            return false;
        }
        return VALIDATOR.isValid(iban.trim().toUpperCase());
    }

    /**
     * Validates if the IBAN is valid AND belongs to a SEPA country.
     */
    public boolean isSepa(String iban) {
        if (iban == null || iban.length() < 2) {
            return false;
        }

        String normalizedIban = iban.trim().toUpperCase();
        if (!VALIDATOR.isValid(normalizedIban)) {
            return false;
        }

        String countryCode = normalizedIban.substring(0, 2);
        return SEPA_COUNTRIES.contains(countryCode);
    }
}
