package ro.axonsoft.eval.minibank.service;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;

@Service
@ConfigurationProperties(prefix = "exchange")
@Getter
@Setter
public class CurrencyService {

    /**
     * Map of currency codes (EUR, USD, etc.) to their RON rates.
     * Automatically populated from exchange-rates.yml.
     */
    private Map<String, BigDecimal> rates;

    /**
     * Requirement: convertedAmount = amount * (sourceToRON / targetToRON)
     * Rounds to scale 2 using HALF_EVEN.
     */
    public BigDecimal convert(BigDecimal amount, String sourceCurrency, String targetCurrency) {
        if (sourceCurrency.equals(targetCurrency)) {
            return amount.setScale(2, RoundingMode.HALF_EVEN);
        }

        BigDecimal sourceToRon = getRate(sourceCurrency);
        BigDecimal targetToRon = getRate(targetCurrency);

        BigDecimal effectiveRate = calculateEffectiveRate(sourceToRon, targetToRon);
        
        return amount.multiply(effectiveRate)
                .setScale(2, RoundingMode.HALF_EVEN);
    }

    /**
     * Requirement: Effective rate (sourceToRON / targetToRON) rounded to scale 6 with HALF_EVEN.
     */
    public BigDecimal calculateEffectiveRate(String sourceCurrency, String targetCurrency) {
        if (sourceCurrency.equals(targetCurrency)) {
            return BigDecimal.ONE.setScale(6, RoundingMode.HALF_EVEN);
        }
        return calculateEffectiveRate(getRate(sourceCurrency), getRate(targetCurrency));
    }

    private BigDecimal calculateEffectiveRate(BigDecimal sourceToRon, BigDecimal targetToRon) {
        return sourceToRon.divide(targetToRon, 6, RoundingMode.HALF_EVEN);
    }

    public BigDecimal getRate(String currency) {
        BigDecimal rate = rates.get(currency);
        if (rate == null) {
            throw new IllegalArgumentException("Unknown currency: " + currency);
        }
        return rate;
    }
}
