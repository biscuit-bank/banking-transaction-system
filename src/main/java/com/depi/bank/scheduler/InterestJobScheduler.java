package com.depi.bank.scheduler;

import com.depi.bank.service.InterestJobService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class InterestJobScheduler {

    private static final Logger log = LoggerFactory.getLogger(InterestJobScheduler.class);

    private final InterestJobService interestJobService;

    public InterestJobScheduler(InterestJobService interestJobService) {
        this.interestJobService = interestJobService;
    }

    @Scheduled(
            cron = "${bank.jobs.savings-interest-cron:0 0 0 1 * *}",
            zone = "${bank.jobs.zone:Africa/Cairo}")
    public void runMonthlySavingsInterestJob() {
        try {
            interestJobService.runMonthlyInterestAndFdMaturity("SYSTEM_SCHEDULER", "127.0.0.1");
            log.info("JOB-01 monthly savings interest completed");
        } catch (RuntimeException ex) {
            log.error("JOB-01 monthly savings interest failed; transaction rolled back", ex);
        }
    }

    @Scheduled(
            cron = "${bank.jobs.fixed-deposit-maturity-cron:0 5 0 * * *}",
            zone = "${bank.jobs.zone:Africa/Cairo}")
    public void runFixedDepositMaturityJob() {
        try {
            interestJobService.runMonthlyInterestAndFdMaturity("SYSTEM_SCHEDULER", "127.0.0.1");
            log.info("JOB-02 Fixed Deposit maturity completed");
        } catch (RuntimeException ex) {
            log.error("JOB-02 Fixed Deposit maturity failed; transaction rolled back", ex);
        }
    }
}
