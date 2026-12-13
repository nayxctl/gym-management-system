package com.repkhata.db;

import com.repkhata.model.User;
import org.mindrot.jbcrypt.BCrypt;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.Optional;

/**
 * Data access object for user authentication and registration.
 */
public final class UserDao {

    public Optional<User> findByUsername(String username) throws SQLException {
        String sql = "SELECT id, username, password_hash, full_name, email, phone, date_of_birth, address, company, position, avatar_path "
                + "FROM users WHERE username = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        }
        return Optional.empty();
    }

    public Optional<User> authenticate(String username, String rawPassword) throws SQLException {
        Optional<User> userOpt = findByUsername(username);
        if (userOpt.isEmpty()) {
            return Optional.empty();
        }
        User user = userOpt.get();
        if (BCrypt.checkpw(rawPassword, user.getPasswordHash())) {
            return Optional.of(user);
        }
        return Optional.empty();
    }

    public User register(
            String username,
            String rawPassword,
            String fullName,
            LocalDate dob,
            String email,
            String address,
            String phone
    ) throws SQLException {
        String hash = BCrypt.hashpw(rawPassword, BCrypt.gensalt(12));
        String sql = "INSERT INTO users (username, password_hash, full_name, date_of_birth, email, address, phone) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, username.trim());
            ps.setString(2, hash);
            ps.setString(3, fullName.trim());
            if (dob != null) {
                ps.setDate(4, Date.valueOf(dob));
            } else {
                ps.setNull(4, java.sql.Types.DATE);
            }
            ps.setString(5, email != null ? email.trim() : null);
            ps.setString(6, address != null ? address.trim() : null);
            ps.setString(7, phone != null ? phone.trim() : null);
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return findByUsername(username).orElseThrow();
                }
            }
        }
        throw new SQLException("Failed to create user account.");
    }

    private User mapRow(ResultSet rs) throws SQLException {
        User u = new User();
        u.setId(rs.getInt("id"));
        u.setUsername(rs.getString("username"));
        u.setPasswordHash(rs.getString("password_hash"));
        u.setFullName(rs.getString("full_name"));
        u.setEmail(rs.getString("email"));
        u.setPhone(rs.getString("phone"));
        Date dob = rs.getDate("date_of_birth");
        u.setDateOfBirth(dob != null ? dob.toLocalDate() : null);
        u.setAddress(rs.getString("address"));
        u.setCompany(rs.getString("company"));
        u.setPosition(rs.getString("position"));
        u.setAvatarPath(rs.getString("avatar_path"));
        return u;
    }
}
