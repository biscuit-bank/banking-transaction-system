package com.depi.bank.service;

import com.depi.bank.domain.Account;
import com.depi.bank.domain.Transaction;
import com.depi.bank.exception.BankException;
import com.depi.bank.exception.ErrorCode;
import com.depi.bank.repository.AccountRepository;
import com.depi.bank.repository.TransactionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Service
public class DepositService {

    private static final BigDecimal MIN_DEPOSIT_EGP = new BigDecimal("10.00");
    private static final BigDecimal MAX_DEPOSIT_EGP = new BigDecimal("70000.00");

    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final Clock clock;

    public DepositService(AccountRepository accountRepository, TransactionRepository transactionRepository, Clock clock) {
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
        this.clock = clock;
    }

    @Transactional
    public Account deposit(String accountNumber, BigDecimal amountEgp) {
        if (amountEgp == null || amountEgp.scale() > 2 || amountEgp.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BankException(ErrorCode.INVALID_AMOUNT);
        }

        BigDecimal amount = amountEgp.setScale(2, RoundingMode.HALF_EVEN);
        if (amount.compareTo(MIN_DEPOSIT_EGP) < 0) {
            throw new BankException(ErrorCode.DEPOSIT_LIMIT_EXCEEDED);
        }
        if (amount.compareTo(MAX_DEPOSIT_EGP) > 0) {
            throw new BankException(ErrorCode.TXN_LIMIT_EXCEEDED);
        }

        Account account = accountRepository.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new BankException(ErrorCode.ACCOUNT_NOT_FOUND));

        validateDepositable(account);

        BigDecimal newBalance = account.getBalance().add(amount).setScale(2, RoundingMode.HALF_EVEN);
        account.setBalance(newBalance);
        Account savedAccount = accountRepository.save(account);

        Instant postedAt = Instant.now(clock);
        transactionRepository.save(new Transaction(
                savedAccount.getAccountNumber(),
                generateReference(postedAt),
                "DEPOSIT",
                amount,
                newBalance,
                "Cash deposit",
                postedAt));

        return savedAccount;
    }

    private void validateDepositable(Account account) {
        if ("FROZEN".equalsIgnoreCase(account.getStatus())) {
            throw new BankException(ErrorCode.ACCOUNT_FROZEN);
        }
        if ("CLOSED".equalsIgnoreCase(account.getStatus())) {
            throw new BankException(ErrorCode.ACCOUNT_CLOSED);
        }
        if (!"ACTIVE".equalsIgnoreCase(account.getStatus())) {
            throw new BankException(ErrorCode.ACCOUNT_NOT_ACTIVE);
        }
        if ("FIXED_DEPOSIT".equalsIgnoreCase(account.getAccountType())) {
            throw new BankException(ErrorCode.FD_DEPOSIT_NOT_ALLOWED);
        }
        if (!"SAVINGS".equalsIgnoreCase(account.getAccountType())
                && !"CURRENT".equalsIgnoreCase(account.getAccountType())
                && !"CHECKING".equalsIgnoreCase(account.getAccountType())) {
            throw new BankException(ErrorCode.ACCOUNT_NOT_ACTIVE);
        }
    }

    private String generateReference(Instant instant) {
        LocalDate date = instant.atZone(clock.getZone()).toLocalDate();
        return "TXN-" + date.format(java.time.format.DateTimeFormatter.BASIC_ISO_DATE) + "-"
                + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    }
}
