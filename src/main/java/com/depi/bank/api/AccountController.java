package com.depi.bank.api;

import com.depi.bank.domain.Account;
import com.depi.bank.domain.User;
import com.depi.bank.domain.account.AccountType;
import com.depi.bank.exception.BankException;
import com.depi.bank.exception.ErrorCode;
import com.depi.bank.repository.UserRepository;
import com.depi.bank.service.AccountClosureService;
import com.depi.bank.service.AccountOpeningService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;

/**
 * Customer account opening (US-06 / US-07) and closure (US-09 / ACC-04).
 */
@RestController
@RequestMapping("/api/v1/accounts")
public class AccountController {

    private final AccountOpeningService accountOpeningService;
    private final AccountClosureService accountClosureService;
    private final UserRepository userRepository;

    public AccountController(AccountOpeningService accountOpeningService,
                             AccountClosureService accountClosureService,
                             UserRepository userRepository) {
        this.accountOpeningService = accountOpeningService;
        this.accountClosureService = accountClosureService;
        this.userRepository = userRepository;
    }

    public record OpenAccountRequest(
            @NotNull AccountType accountType,
            @NotNull @DecimalMin("0.00") BigDecimal openingDepositEgp,
            Integer termMonths
    ) {}

    public record AccountResponse(
            Long id,
            String accountNumber,
            String accountType,
            String status,
            BigDecimal balance,
            BigDecimal annualInterestRate,
            Integer termMonths,
            java.time.LocalDate maturityDate
    ) {}

    public record CloseAccountResponse(
            String accountNumber,
            String status,
            BigDecimal balance
    ) {}

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AccountResponse openAccount(@Valid @RequestBody OpenAccountRequest request,
                                       Authentication authentication) {
        Long customerId = resolveCustomerId(authentication);
        BigDecimal openingDeposit = request.openingDepositEgp();

        Account account;
        if (request.accountType() == AccountType.SAVINGS) {
            account = accountOpeningService.openSavingsAccount(customerId, openingDeposit);
        } else if (request.accountType() == AccountType.CURRENT
                || request.accountType() == AccountType.CHECKING) {
            account = accountOpeningService.openCheckingAccount(customerId, openingDeposit);
        } else if (request.accountType() == AccountType.FIXED_DEPOSIT) {
            account = accountOpeningService.openFixedDepositAccount(customerId, openingDeposit, request.termMonths());
        } else {
            throw new BankException(ErrorCode.VALIDATION_ERROR,
                    "Unsupported account type.");
        }

        return toResponse(account);
    }

    @PostMapping("/{accountNumber}/close")
    public ResponseEntity<CloseAccountResponse> closeAccount(
            @PathVariable String accountNumber,
            Authentication authentication,
            HttpServletRequest request) {

        Long customerId = resolveCustomerId(authentication);
        String actorEmail = authentication.getName();
        Account closed = accountClosureService.closeAccount(
                accountNumber, customerId, actorEmail, request.getRemoteAddr());

        return ResponseEntity.ok(new CloseAccountResponse(
                closed.getAccountNumber(),
                closed.getStatus(),
                closed.getBalance()));
    }

    private AccountResponse toResponse(Account account) {
        return new AccountResponse(
                account.getId(),
                account.getAccountNumber(),
                account.getAccountType(),
                account.getStatus(),
                account.getBalance(),
                account.getAnnualInterestRate(),
                account.getTermMonths(),
                account.getMaturityDate());
    }

    private Long resolveCustomerId(Authentication authentication) {
        if (authentication == null || authentication.getName() == null || authentication.getName().isBlank()) {
            throw new BankException(ErrorCode.INVALID_CREDENTIALS);
        }
        return userRepository.findByEmailIgnoreCase(authentication.getName().trim())
                .map(User::getId)
                .orElseThrow(() -> new BankException(ErrorCode.INVALID_CREDENTIALS));
    }
}

