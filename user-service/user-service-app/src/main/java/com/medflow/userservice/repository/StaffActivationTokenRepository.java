package com.medflow.userservice.repository;

import com.medflow.userservice.entity.StaffActivationToken;
import com.medflow.userservice.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StaffActivationTokenRepository extends JpaRepository<StaffActivationToken, UUID> {

    Optional<StaffActivationToken> findByToken(String token);

    Optional<StaffActivationToken> findFirstByUserAndUsedFalseAndExpiresAtAfterOrderByCreatedAtDesc(
            User user,
            LocalDateTime now);

    List<StaffActivationToken> findByUserAndUsedFalse(User user);
}
