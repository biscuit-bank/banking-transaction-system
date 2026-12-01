package com.depi.bank.service;

import com.depi.bank.domain.LuhnAccountNumberService;
import com.depi.bank.domain.Account;
import com.depi.bank.domain.User;
import com.depi.bank.exception.BankException;
import com.depi.bank.exception.ErrorCode;
import com.depi.bank.repository.AccountRepository;
import com.depi.bank.repository.TransactionRepository;
import com.depi.bank.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AccountOpeningServiceFixedDepositTest {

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
        when(userRepository.findById(Mockito.anyLong())).thenReturn(Optional.of(customer));

        when(accountRepository.countByUser_IdAndStatusNot(Mockito.anyLong(), Mockito.anyString())).thenReturn(0L);
        when(accountRepository.existsByAccountNumber(Mockito.anyString())).thenReturn(false);
        when(luhnService.generateDeterministic(Mockito.anyLong())).thenReturn("799273987130");
        when(accountRepository.save(Mockito.any())).thenAnswer(i -> i.getArgument(0));
        when(transactionRepository.save(Mockito.any())).thenAnswer(i -> i.getArgument(0));
        service = new AccountOpeningService(accountRepository, transactionRepository, luhnService, userRepository);
    }

    @Test
    void openFixedDeposit_12Months() {
        Account a = service.openFixedDepositAccount(CUSTOMER_ID, new BigDecimal("5000.00"), 12);
        assertEquals("FIXED_DEPOSIT", a.getAccountType());
        assertEquals(0, a.getAnnualInterestRate().compareTo(new BigDecimal("0.1700")));
        assertEquals(12, a.getTermMonths());
        assertNotNull(a.getMaturityDate());
    }

    @Test
    void openFixedDeposit_36Months() {
        Account a = service.openFixedDepositAccount(CUSTOMER_ID, new BigDecimal("5000.00"), 36);
        assertEquals(0, a.getAnnualInterestRate().compareTo(new BigDecimal("0.1775")));
        assertEquals(36, a.getTermMonths());
    }

    @Test
    void minDepositViolation() {
        BankException ex = org.junit.jupiter.api.Assertions.assertThrows(BankException.class,
                () -> service.openFixedDepositAccount(CUSTOMER_ID, new BigDecimal("4999.99"), 12));
        assertEquals(ErrorCode.MIN_OPENING_DEPOSIT_VIOLATION, ex.getErrorCode());
    }

    @Test
    void invalidTerm() {
        BankException ex = org.junit.jupiter.api.Assertions.assertThrows(BankException.class,
                () -> service.openFixedDepositAccount(CUSTOMER_ID, new BigDecimal("5000.00"), 6));
        assertEquals(ErrorCode.INVALID_FD_TERM, ex.getErrorCode());
    }
}
