package com.depi.bank.service;

import com.depi.bank.domain.Account;
import com.depi.bank.domain.Role;
import com.depi.bank.domain.User;
import com.depi.bank.domain.Transaction;
import com.depi.bank.exception.BankException;
import com.depi.bank.exception.ErrorCode;
import com.depi.bank.repository.AccountRepository;
import com.depi.bank.repository.TransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OwnAccountTransferServiceTest {

    private AccountRepository accountRepository;
    private TransactionRepository transactionRepository;
    private OwnAccountTransferService ownAccountTransferService;
    private Account source;
    private Account destination;

    @BeforeEach
    void setUp() {
        accountRepository = mock(AccountRepository.class);
        transactionRepository = mock(TransactionRepository.class);
        ownAccountTransferService = new OwnAccountTransferService(accountRepository, transactionRepository);


        source = new Account("799273987130", null, "CURRENT", new BigDecimal("500.00"), BigDecimal.ZERO, null, null);
        source.setStatus("ACTIVE");

        destination = new Account("799273987138", null, "SAVINGS", new BigDecimal("2000.00"), new BigDecimal("0.1700"), null, null);
        destination.setStatus("ACTIVE");

        when(accountRepository.findByAccountNumber("799273987130")).thenReturn(Optional.of(source));
        when(accountRepository.findByAccountNumber("799273987138")).thenReturn(Optional.of(destination));
        when(accountRepository.save(any(Account.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void validOwnTransfer_createsTransferOutAndInLedgerEntriesWithZeroFee() {
        OwnAccountTransferService.TransferResult result =
                ownAccountTransferService.transfer("799273987130", "799273987138", new BigDecimal("125.50"));

        assertEquals(0, result.feeEgp().compareTo(new BigDecimal("0.00")));
        assertEquals(0, result.sourceBalanceAfter().compareTo(new BigDecimal("374.50")));
        assertEquals(0, result.destinationBalanceAfter().compareTo(new BigDecimal("2125.50")));

        ArgumentCaptor<Transaction> ledgerCaptor = ArgumentCaptor.forClass(Transaction.class);
        verify(transactionRepository, times(2)).save(ledgerCaptor.capture());

        List<Transaction> entries = ledgerCaptor.getAllValues();
        assertEquals("TRANSFER_OUT", entries.get(0).getType());
        assertEquals("TRANSFER_IN", entries.get(1).getType());
    }

    @Test
    void sourceEqualsDestination_failsWithSameAccountTransfer() {
        BankException ex = assertThrows(BankException.class,
                () -> ownAccountTransferService.transfer("799273987130", "799273987130", new BigDecimal("10.00")));

        assertEquals(ErrorCode.SAME_ACCOUNT_TRANSFER, ex.getErrorCode());
        verify(accountRepository, never()).save(any(Account.class));
        verify(transactionRepository, never()).save(any(Transaction.class));
    }

    @Test
    void validationFailure_doesNotMutateAnyAccountBalance() {
        BigDecimal sourceBefore = source.getBalance();
        BigDecimal destinationBefore = destination.getBalance();

        BankException ex = assertThrows(BankException.class,
                () -> ownAccountTransferService.transfer("799273987130", "799273987138", new BigDecimal("2000.00")));

        assertEquals(ErrorCode.OVERDRAFT_LIMIT_EXCEEDED, ex.getErrorCode());
        assertEquals(0, source.getBalance().compareTo(sourceBefore));
        assertEquals(0, destination.getBalance().compareTo(destinationBefore));
        verify(accountRepository, never()).save(any(Account.class));
        verify(transactionRepository, never()).save(any(Transaction.class));
    }

    @Test
    void transferringFromSavingsBelowMinimumBalance_failsWithMinBalanceViolation() {
        source = new Account("799273987130", null, "SAVINGS", new BigDecimal("1500.00"), new BigDecimal("0.1700"), null, null);
        source.setStatus("ACTIVE");
        when(accountRepository.findByAccountNumber("799273987130")).thenReturn(java.util.Optional.of(source));

        BankException ex = assertThrows(BankException.class,
                () -> ownAccountTransferService.transfer(
                        "799273987130", "799273987138", new BigDecimal("500.01")));

        assertEquals(ErrorCode.MIN_BALANCE_VIOLATION, ex.getErrorCode());
        verify(accountRepository, never()).save(any(Account.class));
    }

    @Test
    void transferFromFrozenSource_failsWithAccountFrozen() {
        source.setStatus("FROZEN");

        BankException ex = assertThrows(BankException.class,
                () -> ownAccountTransferService.transfer(
                        "799273987130", "799273987138", new BigDecimal("10.00")));

        assertEquals(ErrorCode.ACCOUNT_FROZEN, ex.getErrorCode());
        verify(transactionRepository, never()).save(any(Transaction.class));
    }

    @Test
    void transferBetweenDifferentCustomers_failsAsNotFound() {
        User other = new User("Other", "other@example.com", null, "password", Role.CUSTOMER, java.time.Instant.now());
        try { java.lang.reflect.Field f = User.class.getDeclaredField("id"); f.setAccessible(true); f.set(other, 2L); } catch (Exception ignored) {}
        destination = new Account("799273987138", other, "SAVINGS", new BigDecimal("2000.00"), new BigDecimal("0.1700"), null, null);
        destination.setStatus("ACTIVE");
        when(accountRepository.findByAccountNumber("799273987138")).thenReturn(java.util.Optional.of(destination));

        BankException ex = assertThrows(BankException.class,
                () -> ownAccountTransferService.transfer(
                        "799273987130", "799273987138", new BigDecimal("10.00")));

        assertEquals(ErrorCode.ACCOUNT_NOT_FOUND, ex.getErrorCode());
        verify(transactionRepository, never()).save(any(Transaction.class));
    }
}
