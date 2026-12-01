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
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class InterCustomerTransferServiceTest {

    private AccountRepository accountRepository;
    private TransactionRepository transactionRepository;
    private InterCustomerTransferService service;
    private Account source;
    private Account destination;

    @BeforeEach
    void setUp() {
        accountRepository = mock(AccountRepository.class);
        transactionRepository = mock(TransactionRepository.class);
        Clock fixedClock = Clock.fixed(Instant.parse("2026-11-13T02:00:00Z"), ZoneId.of("Africa/Cairo"));
        service = new InterCustomerTransferService(accountRepository, transactionRepository, fixedClock,
                new BigDecimal("70000.00"), new BigDecimal("120000.00"), new BigDecimal("400000.00"),
                new BigDecimal("-1000.00"));

        source = new Account("799273987130", null, "CURRENT", new BigDecimal("100000.00"), BigDecimal.ZERO, null, null);
        source.setStatus("ACTIVE");
        destination = new Account("799273987138", null, "SAVINGS", new BigDecimal("2000.00"), new BigDecimal("0.1700"), null, null);
        destination.setStatus("ACTIVE");

        when(accountRepository.findByAccountNumber("799273987130")).thenReturn(Optional.of(source));
        when(accountRepository.findByAccountNumber("799273987138")).thenReturn(Optional.of(destination));
        when(accountRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        when(transactionRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        when(transactionRepository.findByAccountNumberAndCreatedAtBetweenOrderByCreatedAtDesc(anyString(), any(), any())).thenReturn(List.of());
    }

    @Test
    void feeMin() {
        assertEquals(0, service.calculateFee(new BigDecimal("100.00")).compareTo(new BigDecimal("0.50")));
    }

    @Test
    void feeCap() {
        assertEquals(0, service.calculateFee(new BigDecimal("50000.00")).compareTo(new BigDecimal("20.00")));
    }

    @Test
    void feeRounding() {
        assertEquals(0, service.calculateFee(new BigDecimal("1235.00")).compareTo(new BigDecimal("1.24")));
    }

    @Test
    void threeLedgerEntries() {
        InterCustomerTransferService.TransferResult r = service.transfer("799273987130", "799273987138", new BigDecimal("1000.00"));
        assertEquals(0, r.feeEgp().compareTo(new BigDecimal("1.00")));
        ArgumentCaptor<Transaction> captor = ArgumentCaptor.forClass(Transaction.class);
        verify(transactionRepository, times(3)).save(captor.capture());
        assertEquals("TRANSFER_OUT", captor.getAllValues().get(0).getType());
        assertEquals("TRANSFER_IN", captor.getAllValues().get(1).getType());
        assertEquals("FEE", captor.getAllValues().get(2).getType());
    }

    @Test
    void transferOutAndFeeLedgerEntriesRecordTheirOwnBalanceAfter() {
        service.transfer("799273987130", "799273987138", new BigDecimal("1000.00"));

        ArgumentCaptor<Transaction> captor = ArgumentCaptor.forClass(Transaction.class);
        verify(transactionRepository, times(3)).save(captor.capture());

        Transaction transferOut = captor.getAllValues().get(0);
        Transaction fee = captor.getAllValues().get(2);
        assertEquals(0, transferOut.getBalanceAfter().compareTo(new BigDecimal("99000.00")));
        assertEquals(0, fee.getBalanceAfter().compareTo(new BigDecimal("98999.00")));
    }

    @Test
    void fixedDepositInterCustomerTransferCannotDropBalanceBelowZero() {
        Account fixedDeposit = new Account("799273987130", null, "FIXED_DEPOSIT",
                new BigDecimal("5850.00"), new BigDecimal("0.1775"), 12, LocalDate.parse("2026-10-01"));
        fixedDeposit.setStatus("ACTIVE");
        fixedDeposit.setInterestCredited(true);
        when(accountRepository.findByAccountNumber("799273987130")).thenReturn(Optional.of(fixedDeposit));

        BankException ex = assertThrows(BankException.class,
                () -> service.transfer("799273987130", "799273987138", new BigDecimal("5850.00")));

        assertEquals(ErrorCode.INSUFFICIENT_FUNDS, ex.getErrorCode());
        assertEquals(0, fixedDeposit.getBalance().compareTo(new BigDecimal("5850.00")));
        verify(accountRepository, never()).save(any(Account.class));
        verify(transactionRepository, never()).save(any(Transaction.class));
    }

    @Test
    void overPerTransactionLimit_fails() {
        BankException ex = assertThrows(BankException.class,
                () -> service.transfer("799273987130", "799273987138", new BigDecimal("70000.01")));
        assertEquals(ErrorCode.TXN_LIMIT_EXCEEDED, ex.getErrorCode());
    }

    @Test
    void dailyLimit_fails() {
        Transaction existing = new Transaction("799273987130", "TXN-1", "TRANSFER_OUT", new BigDecimal("119900.00"), new BigDecimal("0.00"), "transfer", java.time.Instant.now());
        when(transactionRepository.findByAccountNumberAndCreatedAtBetweenOrderByCreatedAtDesc(anyString(), any(), any()))
                .thenReturn(List.of(existing), List.of(existing));
        BankException ex = assertThrows(BankException.class,
                () -> service.transfer("799273987130", "799273987138", new BigDecimal("200.00")));
        assertEquals(ErrorCode.DAILY_LIMIT_EXCEEDED, ex.getErrorCode());
    }

    @Test
    void monthlyLimit_fails() {
        Transaction monthly = new Transaction("799273987130", "TXN-2", "TRANSFER_OUT", new BigDecimal("399900.00"), new BigDecimal("0.00"), "transfer", java.time.Instant.now());
        when(transactionRepository.findByAccountNumberAndCreatedAtBetweenOrderByCreatedAtDesc(anyString(), any(), any()))
                .thenReturn(List.of(), List.of(monthly));
        BankException ex = assertThrows(BankException.class,
                () -> service.transfer("799273987130", "799273987138", new BigDecimal("200.00")));
        assertEquals(ErrorCode.MONTHLY_LIMIT_EXCEEDED, ex.getErrorCode());
    }
}
