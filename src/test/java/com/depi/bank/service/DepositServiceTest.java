package com.depi.bank.service;

import com.depi.bank.domain.Account;
import com.depi.bank.domain.Transaction;
import com.depi.bank.exception.BankException;
import com.depi.bank.exception.ErrorCode;
import com.depi.bank.repository.AccountRepository;
import com.depi.bank.repository.TransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DepositServiceTest {

    private AccountRepository accountRepository;
    private TransactionRepository transactionRepository;
    private DepositService depositService;
    private Account account;

    @BeforeEach
    void setUp() {
        accountRepository = mock(AccountRepository.class);
        transactionRepository = mock(TransactionRepository.class);
        Clock fixedClock = Clock.fixed(Instant.parse("2026-11-13T10:00:00Z"), ZoneId.of("Africa/Cairo"));
        depositService = new DepositService(accountRepository, transactionRepository, fixedClock);

        account = new Account("799273987138", null, "SAVINGS", new BigDecimal("1000.00"), new BigDecimal("0.1700"), null, null);
        account.setStatus("ACTIVE");

        when(accountRepository.findByAccountNumber("799273987138")).thenReturn(Optional.of(account));
        when(accountRepository.save(any(Account.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void depositIntoActiveSavingsAccount_increasesBalanceAndWritesDepositTransaction() {
        Account updated = depositService.deposit("799273987138", new BigDecimal("250.50"));

        assertEquals(0, updated.getBalance().compareTo(new BigDecimal("1250.50")));

        ArgumentCaptor<Transaction> captor = ArgumentCaptor.forClass(Transaction.class);
        verify(transactionRepository).save(captor.capture());
        Transaction entry = captor.getValue();
        assertEquals("DEPOSIT", entry.getType());
        assertEquals(new BigDecimal("250.50"), entry.getAmount());
        assertEquals(new BigDecimal("1250.50"), entry.getBalanceAfter());
    }

    @Test
    void depositAtMaximumPerTransactionLimit_succeeds() {
        Account updated = depositService.deposit("799273987138", new BigDecimal("70000.00"));

        assertEquals(0, updated.getBalance().compareTo(new BigDecimal("71000.00")));
    }

    @Test
    void depositOverPerTransactionLimit_failsWithTxnLimitExceeded() {
        BankException ex = assertThrows(BankException.class,
                () -> depositService.deposit("799273987138", new BigDecimal("70000.01")));

        assertEquals(ErrorCode.TXN_LIMIT_EXCEEDED, ex.getErrorCode());
        assertEquals(422, ex.getErrorCode().getHttpStatus().value());
        verify(accountRepository, never()).save(any(Account.class));
        verify(transactionRepository, never()).save(any(Transaction.class));
    }

    @Test
    void depositIntoFixedDeposit_failsWithFdDepositNotAllowed() {
        account = new Account("799273987138", null, "FIXED_DEPOSIT", new BigDecimal("1000.00"), new BigDecimal("0.1700"), null, null);
        account.setStatus("ACTIVE");
        when(accountRepository.findByAccountNumber("799273987138")).thenReturn(Optional.of(account));

        BankException ex = assertThrows(BankException.class,
                () -> depositService.deposit("799273987138", new BigDecimal("100.00")));

        assertEquals(ErrorCode.FD_DEPOSIT_NOT_ALLOWED, ex.getErrorCode());
        assertEquals(422, ex.getErrorCode().getHttpStatus().value());
        verify(transactionRepository, never()).save(any(Transaction.class));
    }

    @Test
    void depositIntoFrozenAccount_failsWithAccountFrozen() {
        account.setStatus("FROZEN");

        BankException ex = assertThrows(BankException.class,
                () -> depositService.deposit("799273987138", new BigDecimal("100.00")));

        assertEquals(ErrorCode.ACCOUNT_FROZEN, ex.getErrorCode());
        assertEquals(423, ex.getErrorCode().getHttpStatus().value());
        verify(transactionRepository, never()).save(any(Transaction.class));
    }

    @Test
    void depositIntoClosedAccount_failsWithAccountClosed() {
        account.setStatus("CLOSED");

        BankException ex = assertThrows(BankException.class,
                () -> depositService.deposit("799273987138", new BigDecimal("100.00")));

        assertEquals(ErrorCode.ACCOUNT_CLOSED, ex.getErrorCode());
        assertEquals(422, ex.getErrorCode().getHttpStatus().value());
    }

    @Test
    void depositWithZeroNegativeOrTooManyDecimals_failsWithInvalidAmount() {
        assertEquals(ErrorCode.INVALID_AMOUNT, assertThrows(BankException.class,
                () -> depositService.deposit("799273987138", BigDecimal.ZERO)).getErrorCode());
        assertEquals(ErrorCode.INVALID_AMOUNT, assertThrows(BankException.class,
                () -> depositService.deposit("799273987138", new BigDecimal("-1.00"))).getErrorCode());
        assertEquals(ErrorCode.INVALID_AMOUNT, assertThrows(BankException.class,
                () -> depositService.deposit("799273987138", new BigDecimal("10.005"))).getErrorCode());
    }

    @Test
    void depositIntoUnknownAccount_failsWithAccountNotFound() {
        when(accountRepository.findByAccountNumber("000000000000")).thenReturn(Optional.empty());

        BankException ex = assertThrows(BankException.class,
                () -> depositService.deposit("000000000000", new BigDecimal("100.00")));

        assertEquals(ErrorCode.ACCOUNT_NOT_FOUND, ex.getErrorCode());
    }
}
