package ro.axonsoft.eval.minibank.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ro.axonsoft.eval.minibank.service.CurrencyService;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Controller for retrieving currency exchange rates.
 */
@RestController
@RequestMapping("/api/exchange-rates")
@RequiredArgsConstructor
public class ExchangeRateController {

    private final CurrencyService currencyService;

    /**
     * GET /api/exchange-rates: Retrieve current currency rates relative to RON.
     */
    @GetMapping
    public Map<String, BigDecimal> getExchangeRates() {
        return currencyService.getRates();
    }
}
