package com.depi.bank.service;

import com.depi.bank.domain.LuhnAccountNumberService;
import com.depi.bank.domain.Account;
import com.depi.bank.domain.Transaction;
import com.depi.bank.domain.User;
import com.depi.bank.exception.BankException;
import com.depi.bank.exception.ErrorCode;
import com.depi.bank.repository.AccountRepository;
import com.depi.bank.repository.TransactionRepository;
import com.depi.bank.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AccountOpeningServiceTest {

    private static final Long CUSTOMER_ID = 1L;

    private AccountRepository accountRepository;
    private TransactionRepository transactionRepository;
    private LuhnAccountNumberService luhnService;
    private UserRepository userRepository;
    private AccountOpeningService service;

    @BeforeEach
    void setUp() {
        accountRepository = mock(AccountRepository.class);
        transactionRepository = mock(TransactionRepository.class);
        luhnService = mock(LuhnAccountNumberService.class);
        userRepository = mock(UserRepository.class);

        User customer = mock(User.class);
        when(customer.getId()).thenReturn(CUSTOMER_ID);
        when(userRepository.findById(anyLong())).thenReturn(Optional.of(customer));

        when(accountRepository.countByUser_IdAndStatusNot(anyLong(), anyString())).thenReturn(0L);
        when(accountRepository.existsByAccountNumber(anyString())).thenReturn(false);
        when(luhnService.generateDeterministic(anyLong())).thenReturn("799273987130");
        when(accountRepository.save(any(Account.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service = new AccountOpeningService(accountRepository, transactionRepository, luhnService, userRepository);
    }

    @Test
    void openCheckingAccount_withZeroBalance_createsActiveAccountWithoutTransaction() {
        Account account = service.openCheckingAccount(CUSTOMER_ID, BigDecimal.ZERO.setScale(2));

        assertEquals("CHECKING", account.getAccountType());
        assertEquals("ACTIVE", account.getStatus());
        assertEquals(0, account.getBalance().compareTo(BigDecimal.ZERO));
        assertEquals(0, account.getAnnualInterestRate().compareTo(BigDecimal.ZERO));
        assertEquals("799273987130", account.getAccountNumber());
        verify(transactionRepository, never()).save(any(Transaction.class));
    }

    @Test
    void openCheckingAccount_withPositiveBalance_recordsInitialDepositTransaction() {
        Account account = service.openCheckingAccount(CUSTOMER_ID, new BigDecimal("250.00"));

        assertEquals(new BigDecimal("250.00"), account.getBalance());
        assertEquals("CHECKING", account.getAccountType());

        ArgumentCaptor<Transaction> captor = ArgumentCaptor.forClass(Transaction.class);
        verify(transactionRepository).save(captor.capture());
        assertEquals(new BigDecimal("250.00"), captor.getValue().getAmount());
    }

    @Test
    void openCheckingAccount_atMaximumOpeningDeposit_succeeds() {
        Account account = service.openCheckingAccount(CUSTOMER_ID, new BigDecimal("100000.00"));

        assertEquals(0, account.getBalance().compareTo(new BigDecimal("100000.00")));
    }

    @Test
    void openCheckingAccount_overMaximumOpeningDeposit_fails() {
        BankException ex = assertThrows(BankException.class,
                () -> service.openCheckingAccount(CUSTOMER_ID, new BigDecimal("100000.01")));

        assertEquals(ErrorCode.INVALID_OPENING_AMOUNT, ex.getErrorCode());
        verify(accountRepository, never()).save(any(Account.class));
    }

    @Test
    void openCheckingAccount_withNegativeBalance_fails() {
        BankException ex = assertThrows(BankException.class,
                () -> service.openCheckingAccount(CUSTOMER_ID, new BigDecimal("-1.00")));

        assertEquals(ErrorCode.INVALID_OPENING_AMOUNT, ex.getErrorCode());
    }

    @Test
    void openCheckingAccount_withMoreThanTwoDecimalPlaces_fails() {
        BankException ex = assertThrows(BankException.class,
                () -> service.openCheckingAccount(CUSTOMER_ID, new BigDecimal("10.005")));

        assertEquals(ErrorCode.INVALID_AMOUNT, ex.getErrorCode());
    }

    @Test
    void openSavingsAccount_atMinimumDeposit_succeedsWithInterestRateAndTransaction() {
        Account account = service.openSavingsAccount(CUSTOMER_ID, new BigDecimal("1000.00"));

        assertEquals("SAVINGS", account.getAccountType());
        assertEquals("ACTIVE", account.getStatus());
        assertEquals(0, account.getBalance().compareTo(new BigDecimal("1000.00")));
        assertEquals(0, account.getAnnualInterestRate().compareTo(new BigDecimal("0.1700")));
        verify(transactionRepository).save(any(Transaction.class));
    }

    @Test
    void openSavingsAccount_belowMinimumDeposit_fails() {
        BankException ex = assertThrows(BankException.class,
                () -> service.openSavingsAccount(CUSTOMER_ID, new BigDecimal("999.99")));

        assertEquals(ErrorCode.MIN_BALANCE_VIOLATION, ex.getErrorCode());
        assertEquals(422, ex.getErrorCode().getHttpStatus().value());
        verify(accountRepository, never()).save(any(Account.class));
    }

    @Test
    void openAccount_whenCustomerAlreadyHasFiveNonClosedAccounts_fails() {
        when(accountRepository.countByUser_IdAndStatusNot(anyLong(), anyString())).thenReturn(5L);

        BankException ex = assertThrows(BankException.class,
                () -> service.openSavingsAccount(CUSTOMER_ID, new BigDecimal("1000.00")));

        assertEquals(ErrorCode.MAX_ACCOUNTS_EXCEEDED, ex.getErrorCode());
        verify(accountRepository, never()).save(any(Account.class));
    }

    @Test
    void generatedAccountNumberIsAlwaysTwelveDigitsAndLuhnValid() {
        LuhnAccountNumberService realLuhn = new LuhnAccountNumberService();
        AccountOpeningService realNumberService =
                new AccountOpeningService(accountRepository, transactionRepository, realLuhn, userRepository);

        for (int i = 0; i < 100; i++) {
            Account account = realNumberService.openCheckingAccount(
                    CUSTOMER_ID, BigDecimal.ZERO.setScale(2));
            assertNotNull(account.getAccountNumber());
            assertEquals(12, account.getAccountNumber().length());
            assertTrue(realLuhn.isValid(account.getAccountNumber()));
        }
    }
}
