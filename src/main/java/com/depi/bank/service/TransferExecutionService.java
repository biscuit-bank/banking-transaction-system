package com.depi.bank.service;

import com.depi.bank.domain.Account;
import com.depi.bank.domain.IdempotencyKey;
import com.depi.bank.exception.BankException;
import com.depi.bank.exception.ErrorCode;
import com.depi.bank.repository.AccountRepository;
import com.depi.bank.repository.IdempotencyKeyRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Executes customer transfers atomically together with their idempotency record.
 * The idempotency check, funds movement and key persistence all share one transaction,
 * so a replay can never observe a partially-applied transfer.
 */
@Service
public class TransferExecutionService {

    private static final long IDEMPOTENCY_TTL_SECONDS = 24 * 3600;

    private final OwnAccountTransferService ownAccountTransferService;
    private final InterCustomerTransferService interCustomerTransferService;
    private final AccountRepository accountRepository;
    private final IdempotencyKeyRepository idempotencyKeyRepository;
    private final Clock clock;

    public TransferExecutionService(OwnAccountTransferService ownAccountTransferService,
                                    InterCustomerTransferService interCustomerTransferService,
                                    AccountRepository accountRepository,
                                    IdempotencyKeyRepository idempotencyKeyRepository,
                                    Clock clock) {
        this.ownAccountTransferService = ownAccountTransferService;
        this.interCustomerTransferService = interCustomerTransferService;
        this.accountRepository = accountRepository;
        this.idempotencyKeyRepository = idempotencyKeyRepository;
        this.clock = clock;
    }

    @Transactional
    public OwnAccountTransferService.TransferResult execute(String sourceAccountNumber,
                                                            String destinationAccountNumber,
                                                            BigDecimal amountEgp,
                                                            Long customerId,
                                                            String idempotencyKey,
                                                            boolean ownAccountOnly) {
        BigDecimal normalizedAmount = amountEgp == null
                ? null
                : amountEgp.setScale(2, RoundingMode.HALF_EVEN);
        boolean hasIdempotencyKey = idempotencyKey != null && !idempotencyKey.isBlank();

        if (hasIdempotencyKey) {
            Optional<IdempotencyKey> existing =
                    idempotencyKeyRepository.findByKeyAndCustomerId(idempotencyKey, customerId);
            if (existing.isPresent()) {
                IdempotencyKey stored = existing.get();
                if (!isExpired(stored)) {
                    assertSameRequest(stored, sourceAccountNumber, destinationAccountNumber, normalizedAmount);
                    return new OwnAccountTransferService.TransferResult(
                            stored.getSourceBalanceAfter(),
                            stored.getDestinationBalanceAfter(),
                            stored.getFeeEgp());
                }
                idempotencyKeyRepository.delete(stored);
                idempotencyKeyRepository.flush();
            }
        }

        Account source = accountRepository.findByAccountNumber(sourceAccountNumber)
                .orElseThrow(() -> new BankException(ErrorCode.ACCOUNT_NOT_FOUND));
        Account destination = accountRepository.findByAccountNumber(destinationAccountNumber)
                .orElseThrow(() -> new BankException(ErrorCode.ACCOUNT_NOT_FOUND));

        Long sourceOwnerId = source.getUser() == null ? null : source.getUser().getId();
        Long destinationOwnerId = destination.getUser() == null ? null : destination.getUser().getId();
        boolean sameOwner = Objects.equals(sourceOwnerId, destinationOwnerId);

        if (ownAccountOnly && !sameOwner) {
            throw new BankException(ErrorCode.ACCOUNT_NOT_FOUND);
        }

        OwnAccountTransferService.TransferResult result;
        if (sameOwner) {
            result = ownAccountTransferService.transfer(
                    sourceAccountNumber, destinationAccountNumber, amountEgp);
        } else {
            InterCustomerTransferService.TransferResult interResult = interCustomerTransferService.transfer(
                    sourceAccountNumber, destinationAccountNumber, amountEgp);
            result = new OwnAccountTransferService.TransferResult(
                    interResult.sourceBalanceAfter(),
                    interResult.destinationBalanceAfter(),
                    interResult.feeEgp());
        }

        if (hasIdempotencyKey) {
            persistIdempotencyKey(idempotencyKey, customerId, sourceAccountNumber,
                    destinationAccountNumber, normalizedAmount, result);
        }

        return result;
    }

    private void assertSameRequest(IdempotencyKey stored, String sourceAccountNumber,
                                   String destinationAccountNumber, BigDecimal normalizedAmount) {
        boolean sameSource = Objects.equals(stored.getSourceAccountNumber(), sourceAccountNumber);
        boolean sameDestination = Objects.equals(stored.getDestinationAccountNumber(), destinationAccountNumber);
        boolean sameAmount = normalizedAmount != null
                && stored.getAmountEgp() != null
                && stored.getAmountEgp().compareTo(normalizedAmount) == 0;
        if (!sameSource || !sameDestination || !sameAmount) {
            throw new BankException(ErrorCode.IDEMPOTENCY_CONFLICT);
        }
    }

    private boolean isExpired(IdempotencyKey stored) {
        return stored.getExpiresAt() == null || !Instant.now(clock).isBefore(stored.getExpiresAt());
    }

    private void persistIdempotencyKey(String idempotencyKey, Long customerId,
                                       String sourceAccountNumber, String destinationAccountNumber,
                                       BigDecimal amount, OwnAccountTransferService.TransferResult result) {
        Instant now = Instant.now(clock);
        IdempotencyKey stored = new IdempotencyKey();
        stored.setKey(idempotencyKey);
        stored.setCustomerId(customerId);
        stored.setSourceAccountNumber(sourceAccountNumber);
        stored.setDestinationAccountNumber(destinationAccountNumber);
        stored.setAmountEgp(amount);
        stored.setFeeEgp(result.feeEgp());
        stored.setSourceBalanceAfter(result.sourceBalanceAfter());
        stored.setDestinationBalanceAfter(result.destinationBalanceAfter());
        stored.setCreatedAt(now);
        stored.setExpiresAt(now.plusSeconds(IDEMPOTENCY_TTL_SECONDS));
        idempotencyKeyRepository.save(stored);
    }
}
