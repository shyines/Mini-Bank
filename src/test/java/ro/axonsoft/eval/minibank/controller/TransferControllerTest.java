package ro.axonsoft.eval.minibank.controller;

import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import ro.axonsoft.eval.minibank.dto.AccountRequest;
import ro.axonsoft.eval.minibank.dto.TransferRequest;
import ro.axonsoft.eval.minibank.model.AccountType;
import ro.axonsoft.eval.minibank.repository.AccountRepository;
import ro.axonsoft.eval.minibank.service.IbanValidationService;

import java.math.BigDecimal;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Transactional
class TransferControllerTest {

    private MockMvc mockMvc;

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AccountRepository accountRepository;

    @MockitoBean
    private IbanValidationService ibanValidationService;

    private static final String SYSTEM_BANK_IBAN = "RO49AAAA1B31007593840000";
    private static final String IBAN_RON_1 = "RO54AAAA1B31007593840006";
    private static final String IBAN_RON_2 = "RO38AAAA1B31007593840007";
    private static final String IBAN_EUR = "RO22AAAA1B31007593840008";

    @BeforeEach
    void setUp() throws Exception {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(context).build();

        // Bypass the strict IBAN validation for integration tests
        when(ibanValidationService.isValid(anyString())).thenReturn(true);
        when(ibanValidationService.isSepa(anyString())).thenReturn(true);

        // Create accounts
        createAccount("Alice", IBAN_RON_1, "RON", AccountType.CHECKING);
        createAccount("Bob", IBAN_RON_2, "RON", AccountType.CHECKING);
        createAccount("Charlie", IBAN_EUR, "EUR", AccountType.SAVINGS);

        // Seed Alice's account with 1000 RON from System Bank
        deposit(IBAN_RON_1, new BigDecimal("1000.00"));
    }

    @Test
    void shouldExecuteSameCurrencyTransfer() throws Exception {
        TransferRequest request = new TransferRequest(
                IBAN_RON_1,
                IBAN_RON_2,
                new BigDecimal("400.00"),
                "key-1"
        );

        mockMvc.perform(post("/api/transfers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sourceIban", is(IBAN_RON_1)))
                .andExpect(jsonPath("$.targetIban", is(IBAN_RON_2)))
                .andExpect(jsonPath("$.amount", is(400.00)))
                .andExpect(jsonPath("$.currency", is("RON")))
                .andExpect(jsonPath("$.targetCurrency", is("RON")));

        verifyBalance(IBAN_RON_1, "600.00");
        verifyBalance(IBAN_RON_2, "400.00");
    }

    @Test
    void shouldExecuteCrossCurrencyTransfer() throws Exception {
        // Alice transfers 497 RON to Charlie (EUR account)
        // Rate is 1 EUR = 4.97 RON, so 497 RON -> 100 EUR.
        TransferRequest request = new TransferRequest(
                IBAN_RON_1,
                IBAN_EUR,
                new BigDecimal("497.00"),
                "key-cross-it"
        );

        mockMvc.perform(post("/api/transfers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sourceIban", is(IBAN_RON_1)))
                .andExpect(jsonPath("$.targetIban", is(IBAN_EUR)))
                .andExpect(jsonPath("$.amount", is(497.00)))
                .andExpect(jsonPath("$.currency", is("RON")))
                .andExpect(jsonPath("$.targetCurrency", is("EUR")));

        verifyBalance(IBAN_RON_1, "503.00");
        verifyBalance(IBAN_EUR, "100.00");
    }

    @Test
    void shouldEnforceIdempotency() throws Exception {
        TransferRequest request = new TransferRequest(
                IBAN_RON_1,
                IBAN_RON_2,
                new BigDecimal("100.00"),
                "idempotency-it-key"
        );

        mockMvc.perform(post("/api/transfers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/transfers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());

        verifyBalance(IBAN_RON_1, "900.00");
    }

    @Test
    void shouldRejectTransferDueToInsufficientFunds() throws Exception {
        TransferRequest request = new TransferRequest(
                IBAN_RON_1,
                IBAN_RON_2,
                new BigDecimal("2000.00"),
                null
        );

        mockMvc.perform(post("/api/transfers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("Insufficient funds")));
    }

    @Test
    void shouldRecordTransactionsCorrectly() throws Exception {
        TransferRequest request = new TransferRequest(
                IBAN_RON_1,
                IBAN_RON_2,
                new BigDecimal("200.00"),
                "tx-ledger-test"
        );

        mockMvc.perform(post("/api/transfers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());

        Long aliceId = findAccountId(IBAN_RON_1);

        mockMvc.perform(get("/api/accounts/" + aliceId + "/transactions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(greaterThanOrEqualTo(2)))) // Seed deposit + Transfer out
                .andExpect(jsonPath("$.content[?(@.type == 'TRANSFER_OUT')].amount", contains(200.00)));
    }

    private void createAccount(String owner, String iban, String currency, AccountType type) throws Exception {
        AccountRequest request = new AccountRequest(owner, iban, currency, type);
        mockMvc.perform(post("/api/accounts")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());
    }

    private void deposit(String targetIban, BigDecimal amount) throws Exception {
        TransferRequest request = new TransferRequest(SYSTEM_BANK_IBAN, targetIban, amount, null);
        mockMvc.perform(post("/api/transfers")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());
    }

    private void verifyBalance(String iban, String expectedBalance) throws Exception {
        mockMvc.perform(get("/api/accounts/" + findAccountId(iban)))
                .andExpect(jsonPath("$.balance", is(Double.valueOf(expectedBalance))));
    }

    private Long findAccountId(String iban) {
        return accountRepository.findByIban(iban).get().getId();
    }
}
