package com.depi.bank.api;

import com.depi.bank.config.OwnershipGuard;
import com.depi.bank.domain.Account;
import com.depi.bank.domain.LuhnAccountNumberService;
import com.depi.bank.domain.User;
import com.depi.bank.exception.BankException;
import com.depi.bank.exception.ErrorCode;
import com.depi.bank.repository.AccountRepository;
import com.depi.bank.repository.UserRepository;
import com.depi.bank.service.InterCustomerTransferService;
import com.depi.bank.service.OwnAccountTransferService;
import com.depi.bank.service.TransferExecutionService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

@RestController
@RequestMapping("/api/v1/transfers")
public class TransferController {

    private final TransferExecutionService transferExecutionService;
    private final InterCustomerTransferService interCustomerTransferService;
    private final AccountRepository accountRepository;
    private final UserRepository userRepository;
    private final OwnershipGuard ownershipGuard;
    private final LuhnAccountNumberService luhnService;

    public TransferController(TransferExecutionService transferExecutionService,
                              InterCustomerTransferService interCustomerTransferService,
                              AccountRepository accountRepository,
                              UserRepository userRepository,
                              OwnershipGuard ownershipGuard,
                              LuhnAccountNumberService luhnService) {
        this.transferExecutionService = transferExecutionService;
        this.interCustomerTransferService = interCustomerTransferService;
        this.accountRepository = accountRepository;
        this.userRepository = userRepository;
        this.ownershipGuard = ownershipGuard;
        this.luhnService = luhnService;
    }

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

    public record QuoteResponse(
            String sourceAccountNumber,
            String destinationAccountNumber,
            BigDecimal amountEgp,
            BigDecimal principalEgp,
            BigDecimal feeEgp,
            BigDecimal totalDebitEgp,
            BigDecimal totalDebit
    ) {}

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OwnTransferResponse transfer(@Valid @RequestBody OwnTransferRequest request,
                                       @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
                                       Authentication authentication,
                                       HttpServletRequest httpRequest) {
        Long customerId = requireOwnedSource(request.sourceAccountNumber(), authentication, httpRequest);
        return execute(request, idempotencyKey, customerId, false);
    }

    @PostMapping("/own")
    @ResponseStatus(HttpStatus.CREATED)
    public OwnTransferResponse transferOwn(@Valid @RequestBody OwnTransferRequest request,
                                          @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
                                          Authentication authentication,
                                          HttpServletRequest httpRequest) {
        Long customerId = requireOwnedSource(request.sourceAccountNumber(), authentication, httpRequest);
        return execute(request, idempotencyKey, customerId, true);
    }

    @PostMapping("/quote")
    @ResponseStatus(HttpStatus.OK)
    public QuoteResponse quote(@Valid @RequestBody OwnTransferRequest request,
                               Authentication authentication,
                               HttpServletRequest httpRequest) {
        if (!luhnService.isValid(request.sourceAccountNumber()) || !luhnService.isValid(request.destinationAccountNumber())) {
            throw new BankException(ErrorCode.INVALID_ACCOUNT_NUMBER);
        }
        requireOwnedSource(request.sourceAccountNumber(), authentication, httpRequest);
        Account source = accountRepository.findByAccountNumber(request.sourceAccountNumber())
                .orElseThrow(() -> new BankException(ErrorCode.INVALID_ACCOUNT_NUMBER));
        Account destination = accountRepository.findByAccountNumber(request.destinationAccountNumber())
                .orElseThrow(() -> new BankException(ErrorCode.INVALID_ACCOUNT_NUMBER));

        BigDecimal amount = request.amountEgp().setScale(2, RoundingMode.HALF_EVEN);
        BigDecimal fee;
        Long srcUser = source.getUser() == null ? null : source.getUser().getId();
        Long dstUser = destination.getUser() == null ? null : destination.getUser().getId();
        if (Objects.equals(srcUser, dstUser)) {
            fee = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_EVEN);
        } else {
            fee = interCustomerTransferService.calculateFee(amount);
        }
        BigDecimal totalDebit = amount.add(fee).setScale(2, RoundingMode.HALF_EVEN);

        return new QuoteResponse(
                request.sourceAccountNumber(),
                request.destinationAccountNumber(),
                amount,
                amount,
                fee,
                totalDebit,
                totalDebit
        );
    }

    private OwnTransferResponse execute(OwnTransferRequest request, String idempotencyKey,
                                        Long customerId, boolean ownAccountOnly) {
        OwnAccountTransferService.TransferResult result = transferExecutionService.execute(
                request.sourceAccountNumber(),
                request.destinationAccountNumber(),
                request.amountEgp(),
                customerId,
                idempotencyKey,
                ownAccountOnly);

        return new OwnTransferResponse(
                request.sourceAccountNumber(),
                request.destinationAccountNumber(),
                request.amountEgp().setScale(2, RoundingMode.HALF_EVEN),
                result.feeEgp(),
                result.sourceBalanceAfter(),
                result.destinationBalanceAfter());
    }

    private Long requireOwnedSource(String sourceAccountNumber, Authentication authentication,
                                    HttpServletRequest httpRequest) {
        Account source = accountRepository.findByAccountNumber(sourceAccountNumber)
                .orElseThrow(() -> new BankException(ErrorCode.ACCOUNT_NOT_FOUND));
        Long customerId = resolveCustomerId(authentication);
        Long ownerId = source.getUser() == null ? null : source.getUser().getId();
        ownershipGuard.verifyAccountOwnership(
                ownerId,
                customerId,
                authentication.getName(),
                sourceAccountNumber,
                httpRequest.getRemoteAddr());
        return customerId;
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
