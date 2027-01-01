package com.repkhata.db;

import com.repkhata.model.Trainer;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/**
 * Data access object for gym trainers.
 */
public final class TrainerDao {

    public List<Trainer> findAll(String search) throws SQLException {
        List<Trainer> list = new ArrayList<>();
        boolean hasSearch = search != null && !search.isBlank();
        String sql = hasSearch
                ? "SELECT * FROM trainers WHERE trainer_code LIKE ? OR name LIKE ? OR specialty LIKE ? OR phone LIKE ? ORDER BY id DESC"
                : "SELECT * FROM trainers ORDER BY id DESC";

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (hasSearch) {
                String q = "%" + search.trim() + "%";
                ps.setString(1, q);
                ps.setString(2, q);
                ps.setString(3, q);
                ps.setString(4, q);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public List<Trainer> findAllActive() throws SQLException {
        List<Trainer> list = new ArrayList<>();
        String sql = "SELECT * FROM trainers WHERE status = 'Active' ORDER BY name ASC";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    public String generateNextTrainerCode() throws SQLException {
        String sql = "SELECT COALESCE(MAX(id), 0) + 1 FROM trainers";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            int next = rs.next() ? rs.getInt(1) : 1;
            return String.format("T%05d", next);
        }
    }

    public void insert(Trainer t) throws SQLException {
        String sql = "INSERT INTO trainers (trainer_code, name, gender, email, phone, date_of_birth, specialty, shift, joining_date, monthly_fee, status, photo_path) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, t.getTrainerCode());
            ps.setString(2, t.getName());
            ps.setString(3, t.getGender());
            ps.setString(4, t.getEmail());
            ps.setString(5, t.getPhone());
            if (t.getDateOfBirth() != null) {
                ps.setDate(6, Date.valueOf(t.getDateOfBirth()));
            } else {
                ps.setNull(6, Types.DATE);
            }
            ps.setString(7, t.getSpecialty());
            ps.setString(8, t.getShift());
            ps.setDate(9, Date.valueOf(t.getJoiningDate()));
            ps.setBigDecimal(10, t.getMonthlyFee());
            ps.setString(11, t.getStatus());
            ps.setString(12, t.getPhotoPath());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    t.setId(keys.getInt(1));
                }
            }
        }
    }

    public void update(Trainer t) throws SQLException {
        String sql = "UPDATE trainers SET name=?, gender=?, email=?, phone=?, date_of_birth=?, specialty=?, shift=?, joining_date=?, monthly_fee=?, status=?, photo_path=? "
                + "WHERE id=?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, t.getName());
            ps.setString(2, t.getGender());
            ps.setString(3, t.getEmail());
            ps.setString(4, t.getPhone());
            if (t.getDateOfBirth() != null) {
                ps.setDate(5, Date.valueOf(t.getDateOfBirth()));
            } else {
                ps.setNull(5, Types.DATE);
            }
            ps.setString(6, t.getSpecialty());
            ps.setString(7, t.getShift());
            ps.setDate(8, Date.valueOf(t.getJoiningDate()));
            ps.setBigDecimal(9, t.getMonthlyFee());
            ps.setString(10, t.getStatus());
            ps.setString(11, t.getPhotoPath());
            ps.setInt(12, t.getId());
            ps.executeUpdate();
        }
    }

    public void delete(int id) throws SQLException {
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM trainers WHERE id=?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    private Trainer mapRow(ResultSet rs) throws SQLException {
        Trainer t = new Trainer();
        t.setId(rs.getInt("id"));
        t.setTrainerCode(rs.getString("trainer_code"));
        t.setName(rs.getString("name"));
        t.setGender(rs.getString("gender"));
        t.setEmail(rs.getString("email"));
        t.setPhone(rs.getString("phone"));
        Date dob = rs.getDate("date_of_birth");
        t.setDateOfBirth(dob != null ? dob.toLocalDate() : null);
        t.setSpecialty(rs.getString("specialty"));
        t.setShift(rs.getString("shift"));
        Date join = rs.getDate("joining_date");
        t.setJoiningDate(join != null ? join.toLocalDate() : null);
        t.setMonthlyFee(rs.getBigDecimal("monthly_fee"));
        t.setStatus(rs.getString("status"));
        t.setPhotoPath(rs.getString("photo_path"));
        return t;
    }
}
