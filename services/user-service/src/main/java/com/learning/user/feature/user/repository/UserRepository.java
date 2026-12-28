package com.learning.user.feature.user.repository;

import com.learning.user.feature.user.entity.User;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface UserRepository extends JpaRepository<User, UUID>, JpaSpecificationExecutor<User> {

  Optional<User> findByKeycloakUserId(UUID keycloakUserId);

  boolean existsByEmail(String email);
}
