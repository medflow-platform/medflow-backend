package com.medflow.userservice.repository;

import com.medflow.userservice.entity.Role;
import com.medflow.userservice.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import com.medflow.userservice.entity.UserStatus;
import org.springframework.data.jpa.repository.EntityGraph;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);
    List<User> findAllByRole(Role role);

    @EntityGraph(attributePaths = {"doctorProfile"})
    List<User> findByRole(Role role);

    @EntityGraph(attributePaths = {"doctorProfile"})
    List<User> findByRoleAndStatus(Role role, UserStatus status);
}
