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
import java.util.UUID;

@Service
public class FixedDepositWithdrawalService {

    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final Clock clock;

    @Autowired
    public FixedDepositWithdrawalService(AccountRepository accountRepository, TransactionRepository transactionRepository) {
        this(accountRepository, transactionRepository, java.time.Clock.systemUTC());
    }

    public FixedDepositWithdrawalService(AccountRepository accountRepository, TransactionRepository transactionRepository, Clock clock) {
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
        this.clock = clock;
    }

    @Transactional
    public Account withdraw(String accountNumber, BigDecimal amountEgp) {
        if (amountEgp == null || amountEgp.scale() > 2 || amountEgp.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BankException(ErrorCode.INVALID_AMOUNT);
        }

        BigDecimal normalizedAmount = amountEgp.setScale(2, RoundingMode.HALF_EVEN);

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
        if (!"FIXED_DEPOSIT".equalsIgnoreCase(account.getAccountType())) {
            throw new BankException(ErrorCode.VALIDATION_ERROR, "Withdrawals from this endpoint require a fixed deposit account.");
        }

        LocalDate today = LocalDate.now(clock);
        if (account.getMaturityDate() == null || today.isBefore(account.getMaturityDate())) {
            throw new BankException(ErrorCode.FD_NOT_MATURE);
        }
        if (!account.isInterestCredited()) {
            throw new BankException(ErrorCode.FD_NOT_MATURE);
        }

        if (normalizedAmount.compareTo(account.getBalance()) != 0) {
            throw new BankException(ErrorCode.FD_PARTIAL_WITHDRAWAL_NOT_ALLOWED);
        }

        BigDecimal newBalance = account.getBalance().subtract(normalizedAmount).setScale(2, RoundingMode.HALF_EVEN);
        account.setBalance(newBalance);
        Account savedAccount = accountRepository.save(account);
        transactionRepository.save(new Transaction(
                savedAccount.getAccountNumber(),
                generateReference(Instant.now(clock)),
                "WITHDRAWAL",
                normalizedAmount,
                newBalance,
                "Fixed deposit withdrawal",
                Instant.now(clock)));

        return savedAccount;
    }

    public static boolean isMature(Account account, Clock clock) {
        LocalDate today = LocalDate.now(clock);
        return account.getMaturityDate() != null
                && !today.isBefore(account.getMaturityDate())
                && account.isInterestCredited();
    }

    private String generateReference(Instant instant) {
        LocalDate date = instant.atZone(clock.getZone()).toLocalDate();
        return "TXN-" + date.format(java.time.format.DateTimeFormatter.BASIC_ISO_DATE) + "-"
                + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    }
}
