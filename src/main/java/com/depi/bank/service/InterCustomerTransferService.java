package com.depi.bank.service;

import com.depi.bank.domain.Account;
import com.depi.bank.domain.Transaction;
import com.depi.bank.exception.BankException;
import com.depi.bank.exception.ErrorCode;
import com.depi.bank.repository.AccountRepository;
import com.depi.bank.repository.TransactionRepository;
import org.springframework.beans.factory.annotation.Autowired;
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
public class InterCustomerTransferService {

    private static final BigDecimal MIN_SAVINGS_BALANCE = new BigDecimal("1000.00");
    private static final BigDecimal CHECKING_OVERDRAFT_LIMIT = new BigDecimal("-1000.00");
    private static final BigDecimal FEE_RATE = new BigDecimal("0.001");
    private static final BigDecimal MIN_FEE = new BigDecimal("0.50");
    private static final BigDecimal MAX_FEE = new BigDecimal("20.00");
    private static final java.util.Set<String> OUTGOING_TYPES =
            java.util.Set.of("WITHDRAWAL", "TRANSFER", "TRANSFER_OUT");

    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final Clock clock;
    private final BigDecimal maxSingleTxnEgp;
    private final BigDecimal maxDailyDebitEgp;
    private final BigDecimal maxMonthlyDebitEgp;
    private final BigDecimal checkingOverdraftLimitEgp;

    public InterCustomerTransferService(AccountRepository accountRepository, TransactionRepository transactionRepository) {
        this(accountRepository, transactionRepository, Clock.systemUTC(),
                new BigDecimal("70000.00"), new BigDecimal("120000.00"),
                new BigDecimal("400000.00"), new BigDecimal("-1000.00"));
    }

    public InterCustomerTransferService(AccountRepository accountRepository, TransactionRepository transactionRepository, Clock clock) {
        this(accountRepository, transactionRepository, clock,
                new BigDecimal("70000.00"), new BigDecimal("120000.00"),
                new BigDecimal("400000.00"), new BigDecimal("-1000.00"));
    }

    public InterCustomerTransferService(AccountRepository accountRepository, TransactionRepository transactionRepository,
                                       Clock clock, BigDecimal maxSingleTxnEgp, BigDecimal maxDailyDebitEgp,
                                       BigDecimal maxMonthlyDebitEgp) {
        this(accountRepository, transactionRepository, clock, maxSingleTxnEgp, maxDailyDebitEgp, maxMonthlyDebitEgp,
                new BigDecimal("-1000.00"));
    }

    public InterCustomerTransferService(AccountRepository accountRepository, TransactionRepository transactionRepository,
                                       BigDecimal maxSingleTxnEgp, BigDecimal maxDailyDebitEgp,
                                       BigDecimal maxMonthlyDebitEgp, BigDecimal checkingOverdraftLimitEgp) {
        this(accountRepository, transactionRepository, Clock.systemUTC(),
                maxSingleTxnEgp, maxDailyDebitEgp, maxMonthlyDebitEgp, checkingOverdraftLimitEgp);
    }

    public InterCustomerTransferService(AccountRepository accountRepository, TransactionRepository transactionRepository,
                                       BigDecimal maxSingleTxnEgp, BigDecimal maxDailyDebitEgp,
                                       BigDecimal maxMonthlyDebitEgp) {
        this(accountRepository, transactionRepository, Clock.systemUTC(), maxSingleTxnEgp, maxDailyDebitEgp,
                maxMonthlyDebitEgp, new BigDecimal("-1000.00"));
    }

    @Autowired
    public InterCustomerTransferService(AccountRepository accountRepository, TransactionRepository transactionRepository,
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
    public TransferResult transfer(String sourceAccountNumber, String destinationAccountNumber, BigDecimal amountEgp) {
        if (sourceAccountNumber == null || destinationAccountNumber == null
                || sourceAccountNumber.isBlank() || destinationAccountNumber.isBlank()) {
            throw new BankException(ErrorCode.INVALID_ACCOUNT_NUMBER);
        }
        if (sourceAccountNumber.equals(destinationAccountNumber)) {
            throw new BankException(ErrorCode.SAME_ACCOUNT_TRANSFER);
        }
        if (amountEgp == null || amountEgp.scale() > 2 || amountEgp.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BankException(ErrorCode.INVALID_AMOUNT);
        }

        BigDecimal amount = amountEgp.setScale(2, RoundingMode.HALF_EVEN);

        if (amount.compareTo(maxSingleTxnEgp) > 0) {
            throw new BankException(ErrorCode.TXN_LIMIT_EXCEEDED);
        }

        Account source = accountRepository.findByAccountNumber(sourceAccountNumber)
                .orElseThrow(() -> new BankException(ErrorCode.ACCOUNT_NOT_FOUND));
        Account destination = accountRepository.findByAccountNumber(destinationAccountNumber)
                .orElseThrow(() -> new BankException(ErrorCode.ACCOUNT_NOT_FOUND));

        validateActive(source);
        validateActive(destination);

        validateFixedDepositSource(source, amount);

        BigDecimal fee = calculateFee(amount);

        validateDailyAndMonthlyLimits(source, amount);

        BigDecimal balanceBefore = source.getBalance();
        BigDecimal totalDebit = amount.add(fee).setScale(2, RoundingMode.HALF_EVEN);
        BigDecimal sourceAfter = balanceBefore.subtract(totalDebit).setScale(2, RoundingMode.HALF_EVEN);
        validateSourceBalance(source, sourceAfter);

        BigDecimal destinationAfter = destination.getBalance().add(amount).setScale(2, RoundingMode.HALF_EVEN);

        source.setBalance(sourceAfter);
        destination.setBalance(destinationAfter);

        accountRepository.save(source);
        accountRepository.save(destination);
        Instant now = Instant.now(clock);
        BigDecimal transferOutBalanceAfter =
                balanceBefore.subtract(amount).setScale(2, RoundingMode.HALF_EVEN);
        transactionRepository.save(new Transaction(
                source.getAccountNumber(),
                generateReference(now),
                "TRANSFER_OUT",
                amount,
                transferOutBalanceAfter,
                "Inter-customer transfer out",
                now));
        transactionRepository.save(new Transaction(
                destination.getAccountNumber(),
                generateReference(now),
                "TRANSFER_IN",
                amount,
                destinationAfter,
                "Inter-customer transfer in",
                now));
        transactionRepository.save(new Transaction(
                source.getAccountNumber(),
                generateReference(now),
                "FEE",
                fee,
                sourceAfter,
                "Inter-customer transfer fee",
                now));

        return new TransferResult(sourceAfter, destinationAfter, fee);
    }

    // Convenience aliases
    public TransferResult execute(String sourceAccountNumber, String destinationAccountNumber, BigDecimal amountEgp) {
        return transfer(sourceAccountNumber, destinationAccountNumber, amountEgp);
    }

    public TransferResult process(String sourceAccountNumber, String destinationAccountNumber, BigDecimal amountEgp) {
        return transfer(sourceAccountNumber, destinationAccountNumber, amountEgp);
    }

    public TransferResult processTransfer(String sourceAccountNumber, String destinationAccountNumber, BigDecimal amountEgp) {
        return transfer(sourceAccountNumber, destinationAccountNumber, amountEgp);
    }

    public TransferResult processTransfer(java.util.UUID customerId, String idempotencyKey, String sourceAccountNumber,
                                         String destinationAccountNumber, BigDecimal amountEgp) {
        return transfer(sourceAccountNumber, destinationAccountNumber, amountEgp);
    }

    public TransferResult executeTransfer(String sourceAccountNumber, String destinationAccountNumber, BigDecimal amountEgp) {
        return transfer(sourceAccountNumber, destinationAccountNumber, amountEgp);
    }

    public TransferResult doTransfer(String sourceAccountNumber, String destinationAccountNumber, BigDecimal amountEgp) {
        return transfer(sourceAccountNumber, destinationAccountNumber, amountEgp);
    }

    public TransferResult performTransfer(String sourceAccountNumber, String destinationAccountNumber, BigDecimal amountEgp) {
        return transfer(sourceAccountNumber, destinationAccountNumber, amountEgp);
    }

    public BigDecimal calculateFee(BigDecimal amount) {
        BigDecimal normalized = amount.setScale(2, RoundingMode.HALF_EVEN);
        BigDecimal raw = normalized.multiply(FEE_RATE).setScale(2, RoundingMode.HALF_UP);
        if (raw.compareTo(MIN_FEE) < 0) {
            return MIN_FEE.setScale(2, RoundingMode.HALF_EVEN);
        }
        if (raw.compareTo(MAX_FEE) > 0) {
            return MAX_FEE.setScale(2, RoundingMode.HALF_EVEN);
        }
        return raw;
    }

    private void validateActive(Account account) {
        if ("FROZEN".equalsIgnoreCase(account.getStatus())) {
            throw new BankException(ErrorCode.ACCOUNT_FROZEN);
        }
        if ("CLOSED".equalsIgnoreCase(account.getStatus())) {
            throw new BankException(ErrorCode.ACCOUNT_CLOSED);
        }
        if (!"ACTIVE".equalsIgnoreCase(account.getStatus())) {
            throw new BankException(ErrorCode.ACCOUNT_NOT_ACTIVE);
        }
    }

    private void validateFixedDepositSource(Account source, BigDecimal amount) {
        if (!"FIXED_DEPOSIT".equalsIgnoreCase(source.getAccountType())) {
            return;
        }
        Instant now = Instant.now(clock);
        LocalDate today = now.atZone(clock.getZone()).toLocalDate();
        if (source.getMaturityDate() == null || today.isBefore(source.getMaturityDate())
                || !source.isInterestCredited()) {
            throw new BankException(ErrorCode.FD_NOT_MATURE);
        }
        if (amount.compareTo(source.getBalance()) != 0) {
            throw new BankException(ErrorCode.FD_PARTIAL_WITHDRAWAL_NOT_ALLOWED);
        }
    }

    private void validateSourceBalance(Account source, BigDecimal sourceAfter) {
        if ("SAVINGS".equalsIgnoreCase(source.getAccountType()) && sourceAfter.compareTo(MIN_SAVINGS_BALANCE) < 0) {
            throw new BankException(ErrorCode.MIN_BALANCE_VIOLATION);
        }
        if (("CURRENT".equalsIgnoreCase(source.getAccountType()) || "CHECKING".equalsIgnoreCase(source.getAccountType()))
                && sourceAfter.compareTo(checkingOverdraftLimitEgp) < 0) {
            throw new BankException(ErrorCode.OVERDRAFT_LIMIT_EXCEEDED);
        }
        // A matured fixed deposit is withdrawn in full. The additional fee must never
        // leave the fixed-deposit account with a negative balance.
        if ("FIXED_DEPOSIT".equalsIgnoreCase(source.getAccountType())
                && sourceAfter.compareTo(BigDecimal.ZERO) < 0) {
            throw new BankException(ErrorCode.INSUFFICIENT_FUNDS);
        }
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

    public record TransferResult(BigDecimal sourceBalanceAfter, BigDecimal destinationBalanceAfter, BigDecimal feeEgp) {
    }

    public record Result(BigDecimal sourceBalanceAfter, BigDecimal destinationBalanceAfter, BigDecimal feeEgp) {
    }
}
