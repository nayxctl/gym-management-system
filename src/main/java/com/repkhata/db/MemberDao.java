package com.repkhata.db;

import com.repkhata.model.Member;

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
 * Data access object for gym members.
 */
public final class MemberDao {

    public List<Member> findAll(String search) throws SQLException {
        List<Member> list = new ArrayList<>();
        String baseSql = "SELECT m.*, t.name AS trainer_name "
                + "FROM members m LEFT JOIN trainers t ON m.trainer_id = t.id ";
        boolean hasSearch = search != null && !search.isBlank();
        String sql = hasSearch
                ? baseSql + "WHERE m.member_code LIKE ? OR m.name LIKE ? OR m.phone LIKE ? ORDER BY m.id DESC"
                : baseSql + "ORDER BY m.id DESC";

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (hasSearch) {
                String q = "%" + search.trim() + "%";
                ps.setString(1, q);
                ps.setString(2, q);
                ps.setString(3, q);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public String generateNextMemberCode() throws SQLException {
        String sql = "SELECT COALESCE(MAX(id), 0) + 1 FROM members";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            int next = rs.next() ? rs.getInt(1) : 1;
            return String.format("M%05d", next);
        }
    }

    public void insert(Member m) throws SQLException {
        String sql = "INSERT INTO members (member_code, name, gender, date_of_birth, phone, blood_group, height, weight, shift, joining_date, photo_path) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, m.getMemberCode());
            ps.setString(2, m.getName());
            ps.setString(3, m.getGender());
            if (m.getDateOfBirth() != null) {
                ps.setDate(4, Date.valueOf(m.getDateOfBirth()));
            } else {
                ps.setNull(4, Types.DATE);
            }
            ps.setString(5, m.getPhone());
            ps.setString(6, m.getBloodGroup());
            ps.setString(7, m.getHeight());
            ps.setString(8, m.getWeight());
            ps.setString(9, m.getShift());
            ps.setDate(10, Date.valueOf(m.getJoiningDate()));
            ps.setString(11, m.getPhotoPath());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    m.setId(keys.getInt(1));
                }
            }
        }
    }

    public void update(Member m) throws SQLException {
        String sql = "UPDATE members SET name=?, gender=?, date_of_birth=?, phone=?, blood_group=?, height=?, weight=?, shift=?, joining_date=?, photo_path=? "
                + "WHERE id=?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, m.getName());
            ps.setString(2, m.getGender());
            if (m.getDateOfBirth() != null) {
                ps.setDate(3, Date.valueOf(m.getDateOfBirth()));
            } else {
                ps.setNull(3, Types.DATE);
            }
            ps.setString(4, m.getPhone());
            ps.setString(5, m.getBloodGroup());
            ps.setString(6, m.getHeight());
            ps.setString(7, m.getWeight());
            ps.setString(8, m.getShift());
            ps.setDate(9, Date.valueOf(m.getJoiningDate()));
            ps.setString(10, m.getPhotoPath());
            ps.setInt(11, m.getId());
            ps.executeUpdate();
        }
    }

    public void delete(int id) throws SQLException {
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM members WHERE id=?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    private Member mapRow(ResultSet rs) throws SQLException {
        Member m = new Member();
        m.setId(rs.getInt("id"));
        m.setMemberCode(rs.getString("member_code"));
        m.setName(rs.getString("name"));
        m.setGender(rs.getString("gender"));
        Date dob = rs.getDate("date_of_birth");
        m.setDateOfBirth(dob != null ? dob.toLocalDate() : null);
        m.setPhone(rs.getString("phone"));
        m.setBloodGroup(rs.getString("blood_group"));
        m.setHeight(rs.getString("height"));
        m.setWeight(rs.getString("weight"));
        m.setShift(rs.getString("shift"));
        Date join = rs.getDate("joining_date");
        m.setJoiningDate(join != null ? join.toLocalDate() : null);
        m.setPlanId(rs.getString("plan_id"));
        int tid = rs.getInt("trainer_id");
        m.setTrainerId(rs.wasNull() ? null : tid);
        m.setTrainerName(rs.getString("trainer_name"));
        Date exp = rs.getDate("expiry_date");
        m.setExpiryDate(exp != null ? exp.toLocalDate() : null);
        m.setPhotoPath(rs.getString("photo_path"));
        return m;
    }
}
