package com.depi.bank.integration;

import com.depi.bank.domain.Account;
import com.depi.bank.domain.Role;
import com.depi.bank.domain.User;
import com.depi.bank.repository.UserRepository;
import com.depi.bank.service.AccountOpeningService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Regression tests locking QA defects BUG-04, BUG-10, and BUG-11 against relapse.
 */
@SpringBootTest(properties =
        "spring.datasource.url=jdbc:sqlite:target/test-bugfix-regression.db?journal_mode=WAL&busy_timeout=5000&foreign_keys=ON")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class BugFixRegressionTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AccountOpeningService accountOpeningService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private String adminEmail;
    private String customerEmail;
    private final String rawPass = "StrongPass123";
    private Account customerAccount;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        adminEmail = "admin-reg-" + suffix + "@biscuitbank.eg";
        customerEmail = "cust-reg-" + suffix + "@example.com";

        userRepository.save(new User("Regression Admin", adminEmail, null,
                passwordEncoder.encode(rawPass), Role.ADMIN, Instant.now()));
        User customer = userRepository.save(new User("Regression Customer", customerEmail, null,
                passwordEncoder.encode(rawPass), Role.CUSTOMER, Instant.now()));

        customerAccount = accountOpeningService.openCheckingAccount(customer.getId(), new BigDecimal("100.00"));
    }

    @Test
    @DisplayName("BUG-10: Admin account search must never expose passwordHash or lockout fields")
    void adminAccountSearch_neverExposesPasswordHash() throws Exception {
        mockMvc.perform(get("/api/v1/admin/accounts/search")
                        .with(httpBasic(adminEmail, rawPass)))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("passwordHash"))))
                .andExpect(content().string(not(containsString("$2a$"))))
                .andExpect(content().string(not(containsString("failedAttempts"))))
                .andExpect(content().string(not(containsString("lockedUntil"))));
    }

    @Test
    @DisplayName("BUG-04: Non-numeric deposit amount returns HTTP 400 VALIDATION_ERROR instead of 500")
    void depositNonNumericAmount_returns400ValidationError() throws Exception {
        String body = "{\"accountNumber\":\"" + customerAccount.getAccountNumber() + "\",\"amountEgp\":\"abc\"}";

        mockMvc.perform(post("/api/v1/transactions/deposit")
                        .with(httpBasic(customerEmail, rawPass))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"));
    }

    @Test
    @DisplayName("BUG-11: Deposit below 10.00 EGP minimum is rejected with 422 DEPOSIT_LIMIT_EXCEEDED")
    void depositBelowTenEgp_returns422DepositLimitExceeded() throws Exception {
        String body = "{\"accountNumber\":\"" + customerAccount.getAccountNumber() + "\",\"amountEgp\":5.00}";

        mockMvc.perform(post("/api/v1/transactions/deposit")
                        .with(httpBasic(customerEmail, rawPass))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.error").value("DEPOSIT_LIMIT_EXCEEDED"));
    }
}
