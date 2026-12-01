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
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

@Service
public class AccountOpeningService {

    private static final BigDecimal MIN_SAVINGS_DEPOSIT = new BigDecimal("1000.00");
    private static final BigDecimal MIN_FIXED_DEPOSIT = new BigDecimal("5000.00");
    private static final BigDecimal MAX_CHECKING_OPENING = new BigDecimal("100000.00");
    private static final BigDecimal SAVINGS_ANNUAL_RATE = new BigDecimal("0.1700");
    private static final BigDecimal FIXED_DEPOSIT_RATE_12 = new BigDecimal("0.1700");
    private static final BigDecimal FIXED_DEPOSIT_RATE_36 = new BigDecimal("0.1775");
    private static final BigDecimal CHECKING_ANNUAL_RATE = BigDecimal.ZERO;
    private static final int MAX_NON_CLOSED_ACCOUNTS = 5;

    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final LuhnAccountNumberService luhnService;
    private final UserRepository userRepository;
    private final Clock clock;
    private final SecureRandom secureRandom = new SecureRandom();

    public AccountOpeningService(
            AccountRepository accountRepository,
            TransactionRepository transactionRepository,
            LuhnAccountNumberService luhnService,
            UserRepository userRepository) {
        this(accountRepository, transactionRepository, luhnService, userRepository,
                Clock.system(ZoneId.of("Africa/Cairo")));
    }

    @Autowired
    public AccountOpeningService(
            AccountRepository accountRepository,
            TransactionRepository transactionRepository,
            LuhnAccountNumberService luhnService,
            UserRepository userRepository,
            Clock clock) {
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
        this.luhnService = luhnService;
        this.userRepository = userRepository;
        this.clock = clock;
    }

    @Transactional
    public Account openSavingsAccount(Object customerId, BigDecimal initialDeposit) {
        validateAmountScale(initialDeposit);
        if (initialDeposit == null || initialDeposit.compareTo(MIN_SAVINGS_DEPOSIT) < 0) {
            throw new BankException(ErrorCode.MIN_BALANCE_VIOLATION);
        }
        return openAccount(customerId, "SAVINGS", initialDeposit, SAVINGS_ANNUAL_RATE, true);
    }

    @Transactional
    public Account openSavingsAccount(Long customerId, BigDecimal initialDeposit) {
        return openSavingsAccount((Object) customerId, initialDeposit);
    }

    @Transactional
    public Account openSavingsAccount(java.util.UUID customerId, BigDecimal initialDeposit) {
        return openSavingsAccount((Object) customerId, initialDeposit);
    }

    @Transactional
    public Account openSavingsAccount(User customer, BigDecimal initialDeposit) {
        return openSavingsAccount((Object) customer, initialDeposit);
    }

    @Transactional
    public Account openCheckingAccount(Object customerId, BigDecimal initialDeposit) {
        validateAmountScale(initialDeposit);
        if (initialDeposit == null
                || initialDeposit.compareTo(BigDecimal.ZERO) < 0
                || initialDeposit.compareTo(MAX_CHECKING_OPENING) > 0) {
            throw new BankException(ErrorCode.INVALID_OPENING_AMOUNT);
        }
        return openAccount(customerId, "CHECKING", initialDeposit, CHECKING_ANNUAL_RATE,
                initialDeposit.compareTo(BigDecimal.ZERO) > 0);
    }

    @Transactional
    public Account openCheckingAccount(Long customerId, BigDecimal initialDeposit) {
        return openCheckingAccount((Object) customerId, initialDeposit);
    }

    @Transactional
    public Account openCheckingAccount(java.util.UUID customerId, BigDecimal initialDeposit) {
        return openCheckingAccount((Object) customerId, initialDeposit);
    }

    @Transactional
    public Account openCheckingAccount(User customer, BigDecimal initialDeposit) {
        return openCheckingAccount((Object) customer, initialDeposit);
    }

    @Transactional
    public Account openFixedDepositAccount(Object customerId, BigDecimal initialDeposit, int termMonths) {
        return openFixedDepositAccount(customerId, initialDeposit, Integer.valueOf(termMonths));
    }

    @Transactional
    public Account openFixedDepositAccount(Object customerId, BigDecimal initialDeposit, Integer termMonths) {
        validateAmountScale(initialDeposit);
        if (termMonths == null || (termMonths != 12 && termMonths != 36)) {
            throw new BankException(ErrorCode.INVALID_FD_TERM);
        }
        if (initialDeposit == null || initialDeposit.compareTo(MIN_FIXED_DEPOSIT) < 0) {
            throw new BankException(ErrorCode.MIN_OPENING_DEPOSIT_VIOLATION);
        }

        BigDecimal rate = (termMonths == 12) ? FIXED_DEPOSIT_RATE_12 : FIXED_DEPOSIT_RATE_36;
        long openAccountCount = countOpenAccounts(customerId);
        if (openAccountCount >= MAX_NON_CLOSED_ACCOUNTS) {
            throw new BankException(ErrorCode.MAX_ACCOUNTS_EXCEEDED);
        }

        String uniqueAccountNumber = generateUniqueAccountNumber();
        BigDecimal normalizedDeposit = initialDeposit.setScale(2, RoundingMode.HALF_EVEN);

        User user = resolveUser(customerId);
        Instant createdAt = Instant.now(clock);
        LocalDate maturityDate = createdAt.atZone(clock.getZone())
                .toLocalDate().plusMonths(termMonths);

        Account account = new Account(uniqueAccountNumber, user, "FIXED_DEPOSIT",
                normalizedDeposit, rate, termMonths, maturityDate);
        account.setStatus("ACTIVE");
        Account savedAccount = accountRepository.save(account);

        Transaction initialLedger = new Transaction(
                savedAccount.getAccountNumber(),
                generateReference(createdAt.atZone(clock.getZone()).toLocalDate()),
                "DEPOSIT",
                normalizedDeposit,
                normalizedDeposit,
                "Initial fixed deposit",
                createdAt);
        transactionRepository.save(initialLedger);

        return savedAccount;
    }

    @Transactional
    public Account openFixedDepositAccount(Long customerId, BigDecimal initialDeposit, int termMonths) {
        return openFixedDepositAccount((Object) customerId, initialDeposit, termMonths);
    }

    @Transactional
    public Account openFixedDepositAccount(java.util.UUID customerId, BigDecimal initialDeposit, int termMonths) {
        return openFixedDepositAccount((Object) customerId, initialDeposit, termMonths);
    }

    @Transactional
    public Account openFixedDepositAccount(Long customerId, BigDecimal initialDeposit, Integer termMonths) {
        return openFixedDepositAccount((Object) customerId, initialDeposit, termMonths);
    }

    @Transactional
    public Account openFixedDepositAccount(java.util.UUID customerId, BigDecimal initialDeposit, Integer termMonths) {
        return openFixedDepositAccount((Object) customerId, initialDeposit, termMonths);
    }

    @Transactional
    public Account openFixedDepositAccount(User customer, BigDecimal initialDeposit, int termMonths) {
        return openFixedDepositAccount((Object) customer, initialDeposit, termMonths);
    }

    @Transactional
    public Account openFixedDepositAccount(User customer, BigDecimal initialDeposit, Integer termMonths) {
        return openFixedDepositAccount((Object) customer, initialDeposit, termMonths);
    }

    // Compatibility aliases
    @Transactional
    public Account openFixedDeposit(Object customerId, BigDecimal initialDeposit, int termMonths) {
        return openFixedDepositAccount(customerId, initialDeposit, termMonths);
    }

    @Transactional
    public Account openFixedDeposit(Object customerId, BigDecimal initialDeposit, Integer termMonths) {
        return openFixedDepositAccount(customerId, initialDeposit, termMonths);
    }

    @Transactional
    public Account openFixedDeposit(Long customerId, BigDecimal initialDeposit, int termMonths) {
        return openFixedDepositAccount(customerId, initialDeposit, termMonths);
    }

    @Transactional
    public Account openFixedDeposit(java.util.UUID customerId, BigDecimal initialDeposit, int termMonths) {
        return openFixedDepositAccount(customerId, initialDeposit, termMonths);
    }

    @Transactional
    public Account openFixedDeposit(Long customerId, BigDecimal initialDeposit, Integer termMonths) {
        return openFixedDepositAccount(customerId, initialDeposit, termMonths);
    }

    @Transactional
    public Account openFixedDeposit(java.util.UUID customerId, BigDecimal initialDeposit, Integer termMonths) {
        return openFixedDepositAccount(customerId, initialDeposit, termMonths);
    }

    @Transactional
    public Account openFixedDeposit(User customer, BigDecimal initialDeposit, int termMonths) {
        return openFixedDepositAccount(customer, initialDeposit, termMonths);
    }

    @Transactional
    public Account openFdAccount(Object customerId, BigDecimal initialDeposit, int termMonths) {
        return openFixedDepositAccount(customerId, initialDeposit, termMonths);
    }

    @Transactional
    public Account openFdAccount(Object customerId, BigDecimal initialDeposit, Integer termMonths) {
        return openFixedDepositAccount(customerId, initialDeposit, termMonths);
    }

    private void validateAmountScale(BigDecimal amount) {
        if (amount != null && amount.scale() > 2) {
            throw new BankException(ErrorCode.INVALID_AMOUNT);
        }
    }

    private long countOpenAccounts(Object customerId) {
        Long userId = resolveUserId(customerId);
        return accountRepository.countByUser_IdAndStatusNot(userId, "CLOSED");
    }

    private Account openAccount(Object customerId, String type, BigDecimal initialDeposit,
                               BigDecimal annualInterestRate, boolean createInitialDepositLedger) {
        long openAccountCount = countOpenAccounts(customerId);
        if (openAccountCount >= MAX_NON_CLOSED_ACCOUNTS) {
            throw new BankException(ErrorCode.MAX_ACCOUNTS_EXCEEDED);
        }

        String uniqueAccountNumber = generateUniqueAccountNumber();
        BigDecimal normalizedDeposit = initialDeposit.setScale(2, RoundingMode.HALF_EVEN);

        User user = resolveUser(customerId);

        Account account = new Account(uniqueAccountNumber, user, type,
                normalizedDeposit, annualInterestRate, null, null);
        account.setStatus("ACTIVE");
        Account savedAccount = accountRepository.save(account);

        if (createInitialDepositLedger && normalizedDeposit.compareTo(BigDecimal.ZERO) > 0) {
            Instant createdAt = Instant.now(clock);
            Transaction initialLedger = new Transaction(
                    savedAccount.getAccountNumber(),
                    generateReference(createdAt.atZone(clock.getZone()).toLocalDate()),
                    "DEPOSIT",
                    normalizedDeposit,
                    normalizedDeposit,
                    "Initial deposit",
                    createdAt);
            transactionRepository.save(initialLedger);
        }

        return savedAccount;
    }

    private String generateUniqueAccountNumber() {
        for (int attempt = 0; attempt < 10; attempt++) {
            long seed = secureRandom.nextLong();
            String candidate = luhnService.generateDeterministic(seed);
            boolean exists = accountRepository.findByAccountNumber(candidate).isPresent();
            if (!exists) {
                return candidate;
            }
        }
        throw new IllegalStateException("Unable to generate a unique Luhn account number after 10 attempts.");
    }

    private User resolveUser(Object customerId) {
        if (customerId instanceof User user) {
            return user;
        }
        Long userId = resolveUserId(customerId);
        return userRepository.findById(userId)
                .orElseThrow(() -> new BankException(ErrorCode.INVALID_CREDENTIALS));
    }

    private Long resolveUserId(Object customerId) {
        if (customerId instanceof User user) {
            if (user.getId() == null) {
                throw new BankException(ErrorCode.INVALID_CREDENTIALS);
            }
            return user.getId();
        }
        Long userId = toLong(customerId);
        if (userId == null) {
            throw new BankException(ErrorCode.INVALID_CREDENTIALS);
        }
        return userId;
    }

    private Long toLong(Object o) {
        if (o instanceof Number n) return n.longValue();
        if (o instanceof String s) {
            try { return Long.parseLong(s); } catch (Exception e) { return null; }
        }
        return null;
    }

    private String generateReference(LocalDate date) {
        return "TXN-" + date.format(java.time.format.DateTimeFormatter.BASIC_ISO_DATE) + "-"
                + java.util.UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    }
}
