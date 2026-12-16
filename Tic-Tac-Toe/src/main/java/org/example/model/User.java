package org.example.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Represents a user in the system.
 * <p>
 * This class contains user-related information, including their unique identifier, username, password,
 * online status, email, admin rights, and the last activity timestamp. It also contains methods to manage
 * the user state, such as checking the user's online status and administrative privileges.
 * </p>
 */

@Entity
@Table(name = "users", uniqueConstraints = @UniqueConstraint(columnNames = "username"))
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String username;

    @Column(nullable = false)
    private String password;

    @Column(name = "online_status", nullable = false)
    private boolean onlineStatus;

    @Column(name = "last_active_at")
    private LocalDateTime lastActiveAt; // Speichert den letzten Aktivitätszeitpunkt


    private String email;  // Add this line

    private boolean isAdmin;

    // Getters and Setters

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public boolean isOnlineStatus() {
        return onlineStatus;
    }

    public void setOnlineStatus(boolean onlineStatus) {
        this.onlineStatus = onlineStatus;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public void setAdmin(boolean admin) {
        this.isAdmin = admin;
    }

    public boolean isAdmin() {
        return isAdmin;
    }

    public LocalDateTime getLastActiveAt() {
        return lastActiveAt;
    }

    public void setLastActiveAt(LocalDateTime lastActiveAt) {
        this.lastActiveAt = lastActiveAt;
    }

    /**
     * Determines if two users are equal based on their unique IDs.
     *
     * @param o the object to compare
     * @return true if the users are equal, false otherwise
     */

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        User user = (User) o;
        return Objects.equals(id, user.id);
    }

    /**
     * Generates a hash code based on the user's ID.
     *
     * @return the hash code of the user
     */

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }


}
