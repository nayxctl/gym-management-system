package com.repkhata.db;

import com.repkhata.model.Plan;
import org.mindrot.jbcrypt.BCrypt;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Manages company settings, plan fees, password changes, and cross-platform SQL backup/restore.
 */
public final class SettingsDao {

    public record AppSettings(
            String companyName,
            String companyPhone,
            String companyAddress,
            String companyLogoPath,
            BigDecimal vatPercent,
            String currency
    ) {}

    public AppSettings loadSettings() throws SQLException {
        String sql = "SELECT company_name, company_phone, company_address, company_logo_path, vat_percent, currency "
                + "FROM settings WHERE id = 1";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return new AppSettings(
                        rs.getString("company_name"),
                        rs.getString("company_phone"),
                        rs.getString("company_address"),
                        rs.getString("company_logo_path"),
                        rs.getBigDecimal("vat_percent"),
                        rs.getString("currency")
                );
            }
        }
        return new AppSettings("RepKhata Gym", "", "", null, BigDecimal.ZERO, "BDT");
    }

    public void saveSettings(AppSettings s, List<Plan> plans) throws SQLException {
        String updateSettings = "UPDATE settings SET company_name=?, company_phone=?, company_address=?, "
                + "company_logo_path=?, vat_percent=?, currency=? WHERE id=1";
        String updatePlan = "UPDATE plans SET price=? WHERE plan_id=?";

        try (Connection conn = DatabaseManager.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement(updateSettings)) {
                    ps.setString(1, s.companyName());
                    ps.setString(2, s.companyPhone());
                    ps.setString(3, s.companyAddress());
                    ps.setString(4, s.companyLogoPath());
                    ps.setBigDecimal(5, s.vatPercent());
                    ps.setString(6, s.currency());
                    ps.executeUpdate();
                }

                try (PreparedStatement ps = conn.prepareStatement(updatePlan)) {
                    for (Plan p : plans) {
                        ps.setBigDecimal(1, p.getPrice());
                        ps.setString(2, p.getPlanId());
                        ps.addBatch();
                    }
                    ps.executeBatch();
                }

                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public boolean changePassword(int userId, String currentPassword, String newPassword) throws SQLException {
        String selectSql = "SELECT password_hash FROM users WHERE id = ?";
        String updateSql = "UPDATE users SET password_hash = ? WHERE id = ?";

        try (Connection conn = DatabaseManager.getConnection()) {
            String currentHash = null;
            try (PreparedStatement ps = conn.prepareStatement(selectSql)) {
                ps.setInt(1, userId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        currentHash = rs.getString("password_hash");
                    }
                }
            }
            if (currentHash == null || !BCrypt.checkpw(currentPassword, currentHash)) {
                return false;
            }

            String newHash = BCrypt.hashpw(newPassword, BCrypt.gensalt(12));
            try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
                ps.setString(1, newHash);
                ps.setInt(2, userId);
                ps.executeUpdate();
            }
            return true;
        }
    }

    /**
     * Exports all RepKhata tables to a portable SQL file without requiring external mysqldump.
     */
    public void backupToFile(Path targetFile) throws SQLException, IOException {
        List<String> tables = List.of("users", "trainers", "plans", "members", "payments", "settings");
        StringBuilder sb = new StringBuilder();
        sb.append("-- RepKhata Database Backup\n");
        sb.append("SET FOREIGN_KEY_CHECKS=0;\n");

        try (Connection conn = DatabaseManager.getConnection();
             Statement stmt = conn.createStatement()) {
            for (String table : tables) {
                sb.append("DELETE FROM `").append(table).append("`;\n");
                try (ResultSet rs = stmt.executeQuery("SELECT * FROM `" + table + "`")) {
                    ResultSetMetaData meta = rs.getMetaData();
                    int cols = meta.getColumnCount();
                    while (rs.next()) {
                        sb.append("INSERT INTO `").append(table).append("` (");
                        for (int i = 1; i <= cols; i++) {
                            if (i > 1) sb.append(", ");
                            sb.append("`").append(meta.getColumnName(i)).append("`");
                        }
                        sb.append(") VALUES (");
                        for (int i = 1; i <= cols; i++) {
                            if (i > 1) sb.append(", ");
                            Object val = rs.getObject(i);
                            if (val == null) {
                                sb.append("NULL");
                            } else if (val instanceof Number) {
                                sb.append(val);
                            } else {
                                String escaped = val.toString()
                                        .replace("\\", "\\\\")
                                        .replace("'", "\\'")
                                        .replace("\n", "\\n")
                                        .replace("\r", "\\r");
                                sb.append("'").append(escaped).append("'");
                            }
                        }
                        sb.append(");\n");
                    }
                }
            }
        }

        sb.append("SET FOREIGN_KEY_CHECKS=1;\n");
        Files.writeString(targetFile, sb.toString(), StandardCharsets.UTF_8);
    }

    /**
     * Restores a RepKhata SQL backup inside a transaction.
     */
    public void restoreFromFile(Path sourceFile) throws SQLException, IOException {
        String content = Files.readString(sourceFile, StandardCharsets.UTF_8);
        List<String> statements = new ArrayList<>();
        for (String raw : content.split(";\\s*\\R")) {
            String trimmed = raw.trim();
            if (!trimmed.isEmpty() && !trimmed.startsWith("--")) {
                statements.add(trimmed);
            }
        }

        try (Connection conn = DatabaseManager.getConnection()) {
            conn.setAutoCommit(false);
            try (Statement stmt = conn.createStatement()) {
                for (String sql : statements) {
                    stmt.execute(sql);
                }
                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }
}
