package com.depi.bank.repository;

import com.depi.bank.domain.Account;
import com.depi.bank.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface AccountRepository extends JpaRepository<Account, Long> {
    Optional<Account> findByAccountNumber(String accountNumber);
    List<Account> findByStatus(String status);
    List<Account> findByStatusNot(String status);

    boolean existsByAccountNumber(String accountNumber);

    long countByUser_IdAndStatusNot(Long userId, String status);

    List<Account> findByUser_Id(Long userId);

    List<Account> findByUser(User user);

    default boolean existsByUserId(Long userId) {
        return findByUser_Id(userId) != null && !findByUser_Id(userId).isEmpty();
    }
}
