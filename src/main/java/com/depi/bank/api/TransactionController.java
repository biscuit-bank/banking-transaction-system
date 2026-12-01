package com.depi.bank.api;

import com.depi.bank.config.OwnershipGuard;
import com.depi.bank.domain.Account;
import com.depi.bank.domain.User;
import com.depi.bank.exception.BankException;
import com.depi.bank.exception.ErrorCode;
import com.depi.bank.repository.AccountRepository;
import com.depi.bank.repository.UserRepository;
import com.depi.bank.service.CheckingWithdrawalService;
import com.depi.bank.service.DepositService;
import com.depi.bank.service.FixedDepositWithdrawalService;
import com.depi.bank.service.OwnAccountTransferService;
import com.depi.bank.service.SavingsWithdrawalService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.math.RoundingMode;

@RestController
@RequestMapping("/api/v1/transactions")
public class TransactionController {

    private final DepositService depositService;
    private final CheckingWithdrawalService checkingWithdrawalService;
    private final SavingsWithdrawalService savingsWithdrawalService;
    private final FixedDepositWithdrawalService fixedDepositWithdrawalService;
    private final AccountRepository accountRepository;
    private final OwnAccountTransferService ownAccountTransferService;
    private final UserRepository userRepository;
    private final OwnershipGuard ownershipGuard;

    public TransactionController(DepositService depositService,
                                 CheckingWithdrawalService checkingWithdrawalService,
                                 SavingsWithdrawalService savingsWithdrawalService,
                                 FixedDepositWithdrawalService fixedDepositWithdrawalService,
                                 AccountRepository accountRepository,
                                 OwnAccountTransferService ownAccountTransferService,
                                 UserRepository userRepository,
                                 OwnershipGuard ownershipGuard) {
        this.depositService = depositService;
        this.checkingWithdrawalService = checkingWithdrawalService;
        this.savingsWithdrawalService = savingsWithdrawalService;
        this.fixedDepositWithdrawalService = fixedDepositWithdrawalService;
        this.accountRepository = accountRepository;
        this.ownAccountTransferService = ownAccountTransferService;
        this.userRepository = userRepository;
        this.ownershipGuard = ownershipGuard;
    }

    public record DepositRequest(
            @NotBlank String accountNumber,
            @NotNull @DecimalMin(value = "0.01") BigDecimal amountEgp
    ) {}

    public record DepositResponse(
            String accountNumber,
            BigDecimal amountEgp,
            BigDecimal balanceAfter,
            String currency
    ) {}

    public record WithdrawRequest(
            @NotBlank String accountNumber,
            @NotNull @DecimalMin(value = "0.01") BigDecimal amountEgp
    ) {}

    public record WithdrawResponse(
            String accountNumber,
            BigDecimal amountEgp,
            BigDecimal balanceAfter,
            String currency
    ) {}

    public record OwnTransferRequest(
            @NotBlank String sourceAccountNumber,
            @NotBlank String destinationAccountNumber,
            @NotNull @DecimalMin(value = "0.01") BigDecimal amountEgp
    ) {}

    public record OwnTransferResponse(
            String sourceAccountNumber,
            String destinationAccountNumber,
            BigDecimal amountEgp,
            BigDecimal feeEgp,
            BigDecimal sourceBalanceAfter,
            BigDecimal destinationBalanceAfter
    ) {}

    @PostMapping("/deposit")
    @ResponseStatus(HttpStatus.CREATED)
    public DepositResponse deposit(@Valid @RequestBody DepositRequest request,
                                   Authentication authentication,
                                   HttpServletRequest httpRequest) {
        requireOwnedAccount(request.accountNumber(), authentication, httpRequest);
        Account account = depositService.deposit(request.accountNumber(), request.amountEgp());
        return new DepositResponse(
                account.getAccountNumber(),
                request.amountEgp().setScale(2, RoundingMode.HALF_EVEN),
                account.getBalance(),
                "EGP"
        );
    }

    @PostMapping("/withdraw")
    @ResponseStatus(HttpStatus.CREATED)
    public WithdrawResponse withdraw(@Valid @RequestBody WithdrawRequest request,
                                     Authentication authentication,
                                     HttpServletRequest httpRequest) {
        Account existing = requireOwnedAccount(request.accountNumber(), authentication, httpRequest);
        Account account;
        if ("SAVINGS".equalsIgnoreCase(existing.getAccountType())) {
            account = savingsWithdrawalService.withdraw(request.accountNumber(), request.amountEgp());
        } else if ("FIXED_DEPOSIT".equalsIgnoreCase(existing.getAccountType())) {
            account = fixedDepositWithdrawalService.withdraw(request.accountNumber(), request.amountEgp());
        } else {
            account = checkingWithdrawalService.withdraw(request.accountNumber(), request.amountEgp());
        }
        return new WithdrawResponse(
                account.getAccountNumber(),
                request.amountEgp().setScale(2, RoundingMode.HALF_EVEN),
                account.getBalance(),
                "EGP"
        );
    }

    @PostMapping("/transfer-own")
    @ResponseStatus(HttpStatus.CREATED)
    public OwnTransferResponse transferOwn(@Valid @RequestBody OwnTransferRequest request,
                                           Authentication authentication,
                                           HttpServletRequest httpRequest) {
        requireOwnedAccount(request.sourceAccountNumber(), authentication, httpRequest);
        OwnAccountTransferService.TransferResult result = ownAccountTransferService.transfer(
                request.sourceAccountNumber(),
                request.destinationAccountNumber(),
                request.amountEgp()
        );
        return new OwnTransferResponse(
                request.sourceAccountNumber(),
                request.destinationAccountNumber(),
                request.amountEgp().setScale(2, RoundingMode.HALF_EVEN),
                result.feeEgp(),
                result.sourceBalanceAfter(),
                result.destinationBalanceAfter()
        );
    }

    private Account requireOwnedAccount(String accountNumber, Authentication authentication,
                                        HttpServletRequest httpRequest) {
        Account account = accountRepository.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new BankException(ErrorCode.ACCOUNT_NOT_FOUND));
        Long customerId = resolveCustomerId(authentication);
        Long ownerId = account.getUser() == null ? null : account.getUser().getId();
        ownershipGuard.verifyAccountOwnership(
                ownerId,
                customerId,
                authentication.getName(),
                accountNumber,
                httpRequest.getRemoteAddr());
        return account;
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