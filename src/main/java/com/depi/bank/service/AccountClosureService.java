package com.depi.bank.service;

import com.depi.bank.domain.Account;
import com.depi.bank.exception.BankException;
import com.depi.bank.exception.ErrorCode;
import com.depi.bank.repository.AccountRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Service
public class AccountClosureService {

    private final AccountRepository accountRepository;
    private final AuditLogService auditLogService;

    public AccountClosureService(AccountRepository accountRepository) {
        this(accountRepository, null);
    }

    @Autowired
    public AccountClosureService(AccountRepository accountRepository, AuditLogService auditLogService) {
        this.accountRepository = accountRepository;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public Account closeAccount(String accountNumber) {
        return closeValidated(findAccount(accountNumber), null, null, null);
    }

    @Transactional
    public Account closeAccount(String accountNumber, Long ownerCustomerId) {
        return closeAccount(accountNumber, ownerCustomerId, null, null);
    }

    @Transactional
    public Account closeAccount(String accountNumber, String actorEmail, String clientIp) {
        Account closed = closeValidated(findAccount(accountNumber), null, actorEmail, clientIp);
        return closed;
    }

    @Transactional
    public Account closeAccount(String accountNumber, Long ownerCustomerId, String actorEmail, String clientIp) {
        Account account = findAccount(accountNumber);
        verifyOwnership(account, ownerCustomerId);
        Account closed = closeValidated(account, ownerCustomerId, actorEmail, clientIp);
        return closed;
    }

    private Account findAccount(String accountNumber) {
        if (accountNumber == null || accountNumber.isBlank()) {
            throw new BankException(ErrorCode.INVALID_ACCOUNT_NUMBER);
        }
        return accountRepository.findByAccountNumber(accountNumber.trim())
                .orElseThrow(() -> new BankException(ErrorCode.ACCOUNT_NOT_FOUND));
    }

    private void verifyOwnership(Account account, Long ownerCustomerId) {
        if (ownerCustomerId == null) {
            return;
        }
        Long accountId = account.getUser() == null ? null : account.getUser().getId();
        if (!ownerCustomerId.equals(accountId)) {
            throw new BankException(ErrorCode.ACCOUNT_NOT_FOUND);
        }
    }

    private Account closeValidated(Account account, Long ownerCustomerId, String actorEmail, String clientIp) {
        if ("FROZEN".equalsIgnoreCase(account.getStatus())) {
            throw new BankException(ErrorCode.ACCOUNT_FROZEN);
        }
        if ("CLOSED".equalsIgnoreCase(account.getStatus())) {
            throw new BankException(ErrorCode.ACCOUNT_CLOSED);
        }
        if (!"ACTIVE".equalsIgnoreCase(account.getStatus())) {
            throw new BankException(ErrorCode.ACCOUNT_NOT_ACTIVE);
        }
        if (account.getBalance() == null
                || account.getBalance().compareTo(BigDecimal.ZERO) != 0) {
            throw new BankException(ErrorCode.NON_ZERO_BALANCE);
        }

        account.setStatus("CLOSED");
        Account saved = accountRepository.save(account);
        recordClosure(saved, actorEmail, clientIp);
        return saved;
    }

    private void recordClosure(Account account, String actorEmail, String clientIp) {
        if (auditLogService == null) {
            return;
        }
        auditLogService.logSuccess(
                null,
                actorEmail != null ? actorEmail : "SYSTEM",
                "ACCOUNT_CLOSE",
                account.getAccountNumber(),
                "Account closed by owner with zero balance",
                clientIp);
    }
}
