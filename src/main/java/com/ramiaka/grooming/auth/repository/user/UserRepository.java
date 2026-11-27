package com.ramiaka.grooming.auth.repository.user;

import com.ramiaka.grooming.auth.model.user.User;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    long count();
}
