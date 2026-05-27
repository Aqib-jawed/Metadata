package com.autorabit.metatrack.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Represents an application user with BCrypt-hashed password and a simple
 * two-tier role model (ADMIN / USER).
 */
@Entity
@Table(name = "app_users")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AppUser {

    /** Surrogate primary key. */
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(updatable = false, nullable = false)
    private UUID id;

    /** Unique login handle. */
    @Column(unique = true, nullable = false, length = 100)
    private String username;

    /** Unique email address. */
    @Column(unique = true, nullable = false, length = 255)
    private String email;

    /** BCrypt-hashed password; never stored in plain text. */
    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    /**
     * Role grant; either {@code "ADMIN"} or {@code "USER"}.
     * Used as the {@code role} claim in the JWT and evaluated by Spring Security.
     */
    @Column(nullable = false, length = 20)
    @Builder.Default
    private String role = "USER";

    /** Timestamp of account creation; immutable after first persist. */
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /**
     * Sets the {@code createdAt} timestamp before the entity is persisted.
     */
    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }
}
