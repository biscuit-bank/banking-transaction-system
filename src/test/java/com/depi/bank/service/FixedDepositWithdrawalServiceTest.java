package com.depi.bank.service;

import com.depi.bank.domain.Account;
import com.depi.bank.domain.Transaction;
import com.depi.bank.exception.BankException;
import com.depi.bank.exception.ErrorCode;
import com.depi.bank.repository.AccountRepository;
import com.depi.bank.repository.TransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class FixedDepositWithdrawalServiceTest {

    private AccountRepository accountRepository;
    private TransactionRepository transactionRepository;
    private FixedDepositWithdrawalService service;
    private Account account;
    private Clock clock;

    @BeforeEach
    void setUp() {
        accountRepository = mock(AccountRepository.class);
        transactionRepository = mock(TransactionRepository.class);
        clock = Clock.fixed(Instant.parse("2026-11-13T02:00:00Z"), ZoneId.of("Africa/Cairo"));
        service = new FixedDepositWithdrawalService(accountRepository, transactionRepository, clock);

        account = new Account("799273987130", null, "FIXED_DEPOSIT", new BigDecimal("5850.00"), new BigDecimal("0.1775"), 12, LocalDate.parse("2026-10-01"));
        account.setStatus("ACTIVE");
        account.setInterestCredited(true);

        when(accountRepository.findByAccountNumber("799273987130")).thenReturn(Optional.of(account));
        when(accountRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        when(transactionRepository.save(any())).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void fullWithdrawal_succeeds() {
        Account updated = service.withdraw("799273987130", new BigDecimal("5850.00"));
        assertEquals(0, updated.getBalance().compareTo(BigDecimal.ZERO));
    }

    @Test
    void partialWithdrawal_fails() {
        BankException ex = assertThrows(BankException.class,
                () -> service.withdraw("799273987130", new BigDecimal("100.00")));
        assertEquals(ErrorCode.FD_PARTIAL_WITHDRAWAL_NOT_ALLOWED, ex.getErrorCode());
    }

    @Test
    void beforeMaturity_fails() {
        account = new Account("799273987130", null, "FIXED_DEPOSIT", new BigDecimal("5850.00"), new BigDecimal("0.1775"), 12, LocalDate.parse("2027-01-01"));
        account.setStatus("ACTIVE");
        account.setInterestCredited(false);
        when(accountRepository.findByAccountNumber("799273987130")).thenReturn(Optional.of(account));
        BankException ex = assertThrows(BankException.class,
                () -> service.withdraw("799273987130", new BigDecimal("5850.00")));
        assertEquals(ErrorCode.FD_NOT_MATURE, ex.getErrorCode());
    }
}
