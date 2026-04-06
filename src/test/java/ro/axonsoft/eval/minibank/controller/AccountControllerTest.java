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
import ro.axonsoft.eval.minibank.model.AccountType;
import ro.axonsoft.eval.minibank.repository.AccountRepository;
import ro.axonsoft.eval.minibank.service.IbanValidationService;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Transactional
class AccountControllerTest {

    private MockMvc mockMvc;

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AccountRepository accountRepository;

    @MockitoBean
    private IbanValidationService ibanValidationService;

    @BeforeEach
    void setUp() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
        
        // Bypass the strict IBAN validation for integration tests
        when(ibanValidationService.isValid(anyString())).thenReturn(true);
        when(ibanValidationService.isSepa(anyString())).thenReturn(true);
    }

    @Test
    void shouldCreateCheckingAccount() throws Exception {
        AccountRequest request = new AccountRequest(
                "John Doe",
                "RO33AAAA1B31007593840001",
                "RON",
                AccountType.CHECKING
        );

        mockMvc.perform(post("/api/accounts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ownerName", is("John Doe")))
                .andExpect(jsonPath("$.iban", is("RO33AAAA1B31007593840001")))
                .andExpect(jsonPath("$.currency", is("RON")))
                .andExpect(jsonPath("$.accountType", is("CHECKING")))
                .andExpect(jsonPath("$.balance").value(0))
                .andExpect(jsonPath("$.id", notNullValue()));
    }

    @Test
    void shouldFailWhenIbanAlreadyExists() throws Exception {
        String iban = "RO17AAAA1B31007593840002";
        AccountRequest request = new AccountRequest(
                "John Doe",
                iban,
                "RON",
                AccountType.CHECKING
        );
        mockMvc.perform(post("/api/accounts")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());

        // Duplicate account
        mockMvc.perform(post("/api/accounts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("already exists")));
    }

    @Test
    void shouldGetAccountById() throws Exception {
        AccountRequest request = new AccountRequest(
                "Jane Smith",
                "RO01AAAA1B31007593840003",
                "EUR",
                AccountType.SAVINGS
        );
        String response = mockMvc.perform(post("/api/accounts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        
        Long accountId = objectMapper.readTree(response).get("id").asLong();

        mockMvc.perform(get("/api/accounts/" + accountId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ownerName", is("Jane Smith")))
                .andExpect(jsonPath("$.currency", is("EUR")))
                .andExpect(jsonPath("$.accountType", is("SAVINGS")));
    }

    @Test
    void shouldReturn404WhenAccountNotFound() throws Exception {
        mockMvc.perform(get("/api/accounts/99999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message", containsString("Account not found")));
    }

    @Test
    void shouldListAccountsWithPagination() throws Exception {
        String[] ibans = {
            "RO86AAAA1B31007593840004",
            "RO70AAAA1B31007593840005"
        };
        for (String iban : ibans) {
            AccountRequest request = new AccountRequest(
                    "Owner",
                    iban,
                    "RON",
                    AccountType.CHECKING
            );
            mockMvc.perform(post("/api/accounts")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isCreated());
        }

        mockMvc.perform(get("/api/accounts")
                        .param("page", "0")
                        .param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(greaterThanOrEqualTo(2))));
    }
}
