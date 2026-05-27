package com.autorabit.metatrack.repository;

import com.autorabit.metatrack.entity.AppUser;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

/**
 * Spring Data JPA repository for {@link AppUser} entities.
 */
@Repository
public interface AppUserRepository extends JpaRepository<AppUser, UUID> {

    /**
     * Finds a user by their unique username.
     *
     * @param username the login handle to search for
     * @return an {@link Optional} containing the user, or empty if not found
     */
    Optional<AppUser> findByUsername(String username);

    /**
     * Checks whether a username is already registered.
     *
     * @param username the username to check
     * @return {@code true} if the username already exists
     */
    boolean existsByUsername(String username);

    /**
     * Checks whether an email address is already registered.
     *
     * @param email the email address to check
     * @return {@code true} if the email is already in use
     */
    boolean existsByEmail(String email);
}
