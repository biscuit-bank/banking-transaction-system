package com.depi.bank.repository;

import com.depi.bank.domain.IdempotencyKey;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface IdempotencyKeyRepository extends JpaRepository<IdempotencyKey, UUID> {
    Optional<IdempotencyKey> findByKey(String key);

    Optional<IdempotencyKey> findByKeyAndCustomerId(String key, Long customerId);
}
