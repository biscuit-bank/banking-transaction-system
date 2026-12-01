package com.depi.bank.service;

import com.depi.bank.domain.Account;
import com.depi.bank.domain.Transaction;
import com.depi.bank.exception.BankException;
import com.depi.bank.exception.ErrorCode;
import com.depi.bank.repository.AccountRepository;
import com.depi.bank.repository.TransactionRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

@Service
public class CheckingWithdrawalService {

    private static final java.util.Set<String> OUTGOING_TYPES =
            java.util.Set.of("WITHDRAWAL", "TRANSFER", "TRANSFER_OUT", "FEE");

    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final Clock clock;
    private final BigDecimal maxSingleTxnEgp;
    private final BigDecimal maxDailyDebitEgp;
    private final BigDecimal maxMonthlyDebitEgp;
    private final BigDecimal checkingOverdraftLimitEgp;

    public CheckingWithdrawalService(
            AccountRepository accountRepository,
            TransactionRepository transactionRepository,
            Clock clock,
            @Value("${bank.limits.max-single-txn-egp:70000.00}") BigDecimal maxSingleTxnEgp,
            @Value("${bank.limits.max-daily-debit-egp:120000.00}") BigDecimal maxDailyDebitEgp,
            @Value("${bank.limits.max-monthly-debit-egp:400000.00}") BigDecimal maxMonthlyDebitEgp,
            @Value("${bank.checking.overdraft-limit-egp:-1000.00}") BigDecimal checkingOverdraftLimitEgp) {
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
        this.clock = clock;
        this.maxSingleTxnEgp = maxSingleTxnEgp;
        this.maxDailyDebitEgp = maxDailyDebitEgp;
        this.maxMonthlyDebitEgp = maxMonthlyDebitEgp;
        this.checkingOverdraftLimitEgp = checkingOverdraftLimitEgp;
    }

    @Transactional
    public Account withdraw(String accountNumber, BigDecimal amountEgp) {
        if (amountEgp == null || amountEgp.scale() > 2 || amountEgp.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BankException(ErrorCode.INVALID_AMOUNT);
        }

        BigDecimal normalizedAmount = amountEgp.setScale(2, RoundingMode.HALF_EVEN);
        if (normalizedAmount.compareTo(maxSingleTxnEgp) > 0) {
            throw new BankException(ErrorCode.TXN_LIMIT_EXCEEDED);
        }

        Account account = accountRepository.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new BankException(ErrorCode.ACCOUNT_NOT_FOUND));

        if ("FROZEN".equalsIgnoreCase(account.getStatus())) {
            throw new BankException(ErrorCode.ACCOUNT_FROZEN);
        }
        if ("CLOSED".equalsIgnoreCase(account.getStatus())) {
            throw new BankException(ErrorCode.ACCOUNT_CLOSED);
        }
        if (!"ACTIVE".equalsIgnoreCase(account.getStatus())) {
            throw new BankException(ErrorCode.ACCOUNT_NOT_ACTIVE);
        }
        if (!"CURRENT".equalsIgnoreCase(account.getAccountType())
                && !"CHECKING".equalsIgnoreCase(account.getAccountType())) {
            throw new BankException(ErrorCode.VALIDATION_ERROR, "Withdrawals from this endpoint require a checking account.");
        }

        validateDailyAndMonthlyLimits(account, normalizedAmount);

        BigDecimal newBalance = account.getBalance().subtract(normalizedAmount).setScale(2, RoundingMode.HALF_EVEN);
        if (newBalance.compareTo(checkingOverdraftLimitEgp) < 0) {
            throw new BankException(ErrorCode.OVERDRAFT_LIMIT_EXCEEDED);
        }

        account.setBalance(newBalance);
        Account savedAccount = accountRepository.save(account);
        transactionRepository.save(new Transaction(
                savedAccount.getAccountNumber(),
                generateReference(Instant.now(clock)),
                "WITHDRAWAL",
                normalizedAmount,
                newBalance,
                "Checking withdrawal",
                Instant.now(clock)));

        return savedAccount;
    }

    private void validateDailyAndMonthlyLimits(Account account, BigDecimal amountEgp) {
        Instant now = Instant.now(clock);
        ZoneId zone = clock.getZone();
        LocalDate today = LocalDate.ofInstant(now, zone);

        Instant dayStart = today.atStartOfDay(zone).toInstant();
        Instant monthStart = today.withDayOfMonth(1).atStartOfDay(zone).toInstant();

        BigDecimal todayOutgoing = sumOutgoing(account.getAccountNumber(), dayStart, now);
        if (todayOutgoing.add(amountEgp).compareTo(maxDailyDebitEgp) > 0) {
            throw new BankException(ErrorCode.DAILY_LIMIT_EXCEEDED);
        }

        BigDecimal monthOutgoing = sumOutgoing(account.getAccountNumber(), monthStart, now);
        if (monthOutgoing.add(amountEgp).compareTo(maxMonthlyDebitEgp) > 0) {
            throw new BankException(ErrorCode.MONTHLY_LIMIT_EXCEEDED);
        }
    }

    private BigDecimal sumOutgoing(String accountNumber, Instant fromInclusive, Instant toInclusive) {
        List<Transaction> list = transactionRepository
                .findByAccountNumberAndCreatedAtBetweenOrderByCreatedAtDesc(
                        accountNumber, fromInclusive, toInclusive);
        BigDecimal sum = BigDecimal.ZERO;
        for (Transaction t : list) {
            if (OUTGOING_TYPES.contains(t.getType())) {
                sum = sum.add(t.getAmount());
            }
        }
        return sum;
    }

    private String generateReference(Instant instant) {
        LocalDate date = instant.atZone(clock.getZone()).toLocalDate();
        return "TXN-" + date.format(java.time.format.DateTimeFormatter.BASIC_ISO_DATE) + "-"
                + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    }
}
