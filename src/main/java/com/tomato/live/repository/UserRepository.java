package com.tomato.live.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.tomato.live.entity.User;
import com.tomato.live.entity.UserRole;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
public interface UserRepository extends JpaRepository<User, String> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);
    Optional<User> findByIdAndRole(String id, UserRole role);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM User u WHERE u.id = :id")
    Optional<User> findByIdWithLock(@Param("id") String id);
}