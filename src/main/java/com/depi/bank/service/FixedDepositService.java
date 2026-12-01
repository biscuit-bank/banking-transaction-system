package com.depi.bank.service;

import com.depi.bank.repository.AccountRepository;
import com.depi.bank.repository.TransactionRepository;
import java.time.Clock;

public class FixedDepositService extends FixedDepositWithdrawalService {
    public FixedDepositService(AccountRepository accountRepository, TransactionRepository transactionRepository) {
        super(accountRepository, transactionRepository);
    }
    public FixedDepositService(AccountRepository accountRepository, TransactionRepository transactionRepository, Clock clock) {
        super(accountRepository, transactionRepository, clock);
    }
}
