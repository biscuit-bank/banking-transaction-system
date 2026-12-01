package com.depi.bank.service;

import com.depi.bank.domain.Account;
import com.depi.bank.domain.Transaction;
import com.depi.bank.exception.BankException;
import com.depi.bank.exception.ErrorCode;
import com.depi.bank.repository.AccountRepository;
import com.depi.bank.repository.TransactionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;

@Service
public class OwnAccountTransferService {

    private static final BigDecimal MIN_SAVINGS_BALANCE = new BigDecimal("1000.00");
    private static final BigDecimal CHECKING_OVERDRAFT_LIMIT = new BigDecimal("-1000.00");

    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final Clock clock;

    public OwnAccountTransferService(AccountRepository accountRepository, TransactionRepository transactionRepository) {
        this(accountRepository, transactionRepository, Clock.system(ZoneId.of("Africa/Cairo")));
    }

    @Autowired
    public OwnAccountTransferService(AccountRepository accountRepository, TransactionRepository transactionRepository,
                                     Clock clock) {
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
        this.clock = clock;
    }

    @Transactional
    public TransferResult transfer(String sourceAccountNumber, String destinationAccountNumber, BigDecimal amountEgp) {
        if (sourceAccountNumber == null || destinationAccountNumber == null
                || sourceAccountNumber.isBlank() || destinationAccountNumber.isBlank()) {
            throw new BankException(ErrorCode.INVALID_ACCOUNT_NUMBER);
        }
        if (sourceAccountNumber.equals(destinationAccountNumber)) {
            throw new BankException(ErrorCode.SAME_ACCOUNT_TRANSFER);
        }
        if (amountEgp == null || amountEgp.scale() > 2 || amountEgp.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BankException(ErrorCode.INVALID_AMOUNT);
        }

        BigDecimal amount = amountEgp.setScale(2, RoundingMode.HALF_EVEN);
        Account source = accountRepository.findByAccountNumber(sourceAccountNumber)
                .orElseThrow(() -> new BankException(ErrorCode.ACCOUNT_NOT_FOUND));
        Account destination = accountRepository.findByAccountNumber(destinationAccountNumber)
                .orElseThrow(() -> new BankException(ErrorCode.ACCOUNT_NOT_FOUND));

        Long sourceUser = source.getUser() == null ? null : source.getUser().getId();
        Long destUser = destination.getUser() == null ? null : destination.getUser().getId();
        if (!java.util.Objects.equals(sourceUser, destUser)) {
            throw new BankException(ErrorCode.ACCOUNT_NOT_FOUND);
        }
        validateActive(source);
        validateActive(destination);

        validateFixedDepositSource(source, amount);

        BigDecimal sourceAfter = source.getBalance().subtract(amount).setScale(2, RoundingMode.HALF_EVEN);
        validateSourceBalance(source, sourceAfter);

        BigDecimal destinationAfter = destination.getBalance().add(amount).setScale(2, RoundingMode.HALF_EVEN);

        source.setBalance(sourceAfter);
        destination.setBalance(destinationAfter);

        accountRepository.save(source);
        accountRepository.save(destination);
        Instant now = Instant.now(clock);
        transactionRepository.save(new Transaction(
                source.getAccountNumber(),
                generateReference(now),
                "TRANSFER_OUT",
                amount,
                sourceAfter,
                "Own account transfer out",
                now));
        transactionRepository.save(new Transaction(
                destination.getAccountNumber(),
                generateReference(now),
                "TRANSFER_IN",
                amount,
                destinationAfter,
                "Own account transfer in",
                now));

        return new TransferResult(sourceAfter, destinationAfter, BigDecimal.ZERO.setScale(2, RoundingMode.HALF_EVEN));
    }

    private void validateActive(Account account) {
        if ("FROZEN".equalsIgnoreCase(account.getStatus())) {
            throw new BankException(ErrorCode.ACCOUNT_FROZEN);
        }
        if ("CLOSED".equalsIgnoreCase(account.getStatus())) {
            throw new BankException(ErrorCode.ACCOUNT_CLOSED);
        }
        if (!"ACTIVE".equalsIgnoreCase(account.getStatus())) {
            throw new BankException(ErrorCode.ACCOUNT_NOT_ACTIVE);
        }
    }

    private void validateFixedDepositSource(Account source, BigDecimal amount) {
        if (!"FIXED_DEPOSIT".equalsIgnoreCase(source.getAccountType())) {
            return;
        }
        LocalDate today = LocalDate.now(clock);
        if (source.getMaturityDate() == null || today.isBefore(source.getMaturityDate())
                || !source.isInterestCredited()) {
            throw new BankException(ErrorCode.FD_NOT_MATURE);
        }
        if (amount.compareTo(source.getBalance()) != 0) {
            throw new BankException(ErrorCode.FD_PARTIAL_WITHDRAWAL_NOT_ALLOWED);
        }
    }

    private void validateSourceBalance(Account source, BigDecimal sourceAfter) {
        if ("SAVINGS".equalsIgnoreCase(source.getAccountType()) && sourceAfter.compareTo(MIN_SAVINGS_BALANCE) < 0) {
            throw new BankException(ErrorCode.MIN_BALANCE_VIOLATION);
        }
        if (("CURRENT".equalsIgnoreCase(source.getAccountType()) || "CHECKING".equalsIgnoreCase(source.getAccountType()))
                && sourceAfter.compareTo(CHECKING_OVERDRAFT_LIMIT) < 0) {
            throw new BankException(ErrorCode.OVERDRAFT_LIMIT_EXCEEDED);
        }
    }

    private String generateReference(Instant instant) {
        LocalDate date = instant.atZone(clock.getZone()).toLocalDate();
        return "TXN-" + date.format(java.time.format.DateTimeFormatter.BASIC_ISO_DATE) + "-"
                + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    }

    public record TransferResult(BigDecimal sourceBalanceAfter, BigDecimal destinationBalanceAfter, BigDecimal feeEgp) {
    }
}
