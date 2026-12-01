package com.depi.bank.security;

import com.depi.bank.domain.Account;
import com.depi.bank.domain.User;
import com.depi.bank.repository.AccountRepository;
import com.depi.bank.repository.UserRepository;
import com.depi.bank.service.AccountOpeningService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Controller-level IDOR regression tests for SEC-02 / US-04 and idempotency replay handling.
 * A dedicated SQLite file keeps this context independent from the other integration tests.
 */
@SpringBootTest(properties =
        "spring.datasource.url=jdbc:sqlite:target/test-access-control.db?journal_mode=WAL&busy_timeout=5000&foreign_keys=ON")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CustomerAccessControlTest {

    private static final String CUSTOMER_A_EMAIL = "customer.a@example.com";
    private static final String CUSTOMER_A_PASSWORD = "Customer1Pass";
    private static final String CUSTOMER_B_EMAIL = "customer.b@example.com";
    private static final String CUSTOMER_B_PASSWORD = "Customer2Pass";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private AccountOpeningService accountOpeningService;

    private User customerA;
    private User customerB;

    @BeforeEach
    void resolveSeedCustomers() {
        customerA = userRepository.findByEmailIgnoreCase(CUSTOMER_A_EMAIL).orElseThrow();
        customerB = userRepository.findByEmailIgnoreCase(CUSTOMER_B_EMAIL).orElseThrow();
    }

    @Test
    @DisplayName("SEC-02: customer cannot withdraw from another customer's account (uniform 404)")
    void crossCustomerWithdrawReturns404() throws Exception {
        Account victimAccount = accountOpeningService.openCheckingAccount(
                customerB.getId(), new BigDecimal("5000.00"));

        mockMvc.perform(post("/api/v1/transactions/withdraw")
                        .with(httpBasic(CUSTOMER_A_EMAIL, CUSTOMER_A_PASSWORD))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"accountNumber\":\"" + victimAccount.getAccountNumber()
                                + "\",\"amountEgp\":100.00}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("ACCOUNT_NOT_FOUND"));

        Account unchanged = accountRepository.findByAccountNumber(victimAccount.getAccountNumber()).orElseThrow();
        assertEquals(0, unchanged.getBalance().compareTo(new BigDecimal("5000.00")));
    }

    @Test
    @DisplayName("SEC-02: customer cannot transfer out of another customer's account on any transfer endpoint")
    void crossCustomerTransferEndpointsReturn404() throws Exception {
        Account victimSource = accountOpeningService.openCheckingAccount(
                customerB.getId(), new BigDecimal("5000.00"));
        Account attackerDestination = accountOpeningService.openCheckingAccount(
                customerA.getId(), new BigDecimal("100.00"));

        String body = "{\"sourceAccountNumber\":\"" + victimSource.getAccountNumber()
                + "\",\"destinationAccountNumber\":\"" + attackerDestination.getAccountNumber()
                + "\",\"amountEgp\":100.00}";

        for (String path : new String[]{"/api/v1/transfers", "/api/v1/transfers/own", "/api/v1/transfers/quote"}) {
            mockMvc.perform(post(path)
                            .with(httpBasic(CUSTOMER_A_EMAIL, CUSTOMER_A_PASSWORD))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.error").value("ACCOUNT_NOT_FOUND"));
        }

        Account unchanged = accountRepository.findByAccountNumber(victimSource.getAccountNumber()).orElseThrow();
        assertEquals(0, unchanged.getBalance().compareTo(new BigDecimal("5000.00")));
    }

    @Test
    @DisplayName("SEC-02: customer cannot close another customer's zero-balance account (uniform 404)")
    void crossCustomerCloseReturns404() throws Exception {
        Account victimAccount = accountOpeningService.openCheckingAccount(
                customerB.getId(), BigDecimal.ZERO.setScale(2));

        mockMvc.perform(post("/api/v1/accounts/" + victimAccount.getAccountNumber() + "/close")
                        .with(httpBasic(CUSTOMER_A_EMAIL, CUSTOMER_A_PASSWORD)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("ACCOUNT_NOT_FOUND"));

        Account unchanged = accountRepository.findByAccountNumber(victimAccount.getAccountNumber()).orElseThrow();
        assertEquals("ACTIVE", unchanged.getStatus());
    }

    @Test
    @DisplayName("Idempotency-Key replay returns stored result and conflicting payload returns 409")
    void idempotencyKeyReplayAndConflict() throws Exception {
        Account source = accountOpeningService.openCheckingAccount(
                customerA.getId(), new BigDecimal("500.00"));
        Account destination = accountOpeningService.openCheckingAccount(
                customerA.getId(), BigDecimal.ZERO.setScale(2));
        String idempotencyKey = "idem-" + UUID.randomUUID();

        String firstRequest = "{\"sourceAccountNumber\":\"" + source.getAccountNumber()
                + "\",\"destinationAccountNumber\":\"" + destination.getAccountNumber()
                + "\",\"amountEgp\":25.00}";

        mockMvc.perform(post("/api/v1/transfers/own")
                        .with(httpBasic(CUSTOMER_A_EMAIL, CUSTOMER_A_PASSWORD))
                        .header("Idempotency-Key", idempotencyKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(firstRequest))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sourceBalanceAfter").value(475.00))
                .andExpect(jsonPath("$.destinationBalanceAfter").value(25.00));

        // Exact replay must return the original result and must not move money twice.
        mockMvc.perform(post("/api/v1/transfers/own")
                        .with(httpBasic(CUSTOMER_A_EMAIL, CUSTOMER_A_PASSWORD))
                        .header("Idempotency-Key", idempotencyKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(firstRequest))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sourceBalanceAfter").value(475.00))
                .andExpect(jsonPath("$.destinationBalanceAfter").value(25.00));

        Account sourceAfterReplay = accountRepository.findByAccountNumber(source.getAccountNumber()).orElseThrow();
        assertEquals(0, sourceAfterReplay.getBalance().compareTo(new BigDecimal("475.00")));

        // Reusing the same key for different parameters is a conflict and must not move money.
        String conflictingRequest = "{\"sourceAccountNumber\":\"" + source.getAccountNumber()
                + "\",\"destinationAccountNumber\":\"" + destination.getAccountNumber()
                + "\",\"amountEgp\":30.00}";

        mockMvc.perform(post("/api/v1/transfers/own")
                        .with(httpBasic(CUSTOMER_A_EMAIL, CUSTOMER_A_PASSWORD))
                        .header("Idempotency-Key", idempotencyKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(conflictingRequest))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("IDEMPOTENCY_CONFLICT"));

        Account finalSource = accountRepository.findByAccountNumber(source.getAccountNumber()).orElseThrow();
        assertEquals(0, finalSource.getBalance().compareTo(new BigDecimal("475.00")));
    }
}
