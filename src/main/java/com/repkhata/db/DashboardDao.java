package com.repkhata.db;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Queries live Dashboard metrics and summaries from MySQL.
 */
public final class DashboardDao {

    public record TrainerSummary(String trainerCode, String name, String specialty, String shift, BigDecimal monthlyFee) {}

    public record ExpiredMemberSummary(int id, String memberCode, String name, String planId, LocalDate expiryDate) {}

    public record UnpaidDueSummary(String memberName, String memberCode, BigDecimal dueAmount) {}

    public record DashboardData(
            int activeMemberCount,
            int activeTrainerCount,
            BigDecimal totalRevenue,
            BigDecimal totalUnpaidDues,
            int unpaidCount,
            String currency,
            String companyName,
            List<TrainerSummary> trainers,
            List<ExpiredMemberSummary> expiredMembers,
            List<UnpaidDueSummary> unpaidDues,
            List<Double> revenueSeries,
            List<Double> memberSeries,
            List<Double> trainerSeries
    ) {}

    public DashboardData loadDashboard() throws SQLException {
        int activeMembers = 0;
        int activeTrainers = 0;
        BigDecimal totalRevenue = BigDecimal.ZERO;
        BigDecimal totalUnpaid = BigDecimal.ZERO;
        int unpaidCount = 0;
        String currency = "BDT";
        String companyName = "RepKhata Gym";
        List<TrainerSummary> trainers = new ArrayList<>();
        List<ExpiredMemberSummary> expired = new ArrayList<>();
        List<UnpaidDueSummary> dues = new ArrayList<>();
        List<Double> revenueSeries;
        List<Double> memberSeries;
        List<Double> trainerSeries;

        try (Connection conn = DatabaseManager.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement("SELECT company_name, currency FROM settings WHERE id = 1");
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    companyName = rs.getString("company_name");
                    currency = rs.getString("currency");
                }
            }

            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT COUNT(*) FROM members WHERE expiry_date IS NOT NULL AND expiry_date >= CURDATE()");
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    activeMembers = rs.getInt(1);
                }
            }

            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT COUNT(*) FROM trainers WHERE status = 'Active'");
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    activeTrainers = rs.getInt(1);
                }
            }

            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT COALESCE(SUM(amount_paid), 0) FROM payments");
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    BigDecimal rev = rs.getBigDecimal(1);
                    if (rev != null) {
                        totalRevenue = rev;
                    }
                }
            }

            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT COUNT(*), COALESCE(SUM(total_due - amount_paid), 0) FROM payments WHERE total_due > amount_paid");
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    unpaidCount = rs.getInt(1);
                    BigDecimal sum = rs.getBigDecimal(2);
                    if (sum != null) {
                        totalUnpaid = sum;
                    }
                }
            }

            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT m.name, m.member_code, (p.total_due - p.amount_paid) AS due "
                            + "FROM payments p JOIN members m ON p.member_id = m.id "
                            + "WHERE p.total_due > p.amount_paid ORDER BY p.payment_date DESC LIMIT 5");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    dues.add(new UnpaidDueSummary(
                            rs.getString("name"),
                            rs.getString("member_code"),
                            rs.getBigDecimal("due")
                    ));
                }
            }

            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT trainer_code, name, specialty, shift, monthly_fee FROM trainers "
                            + "WHERE status = 'Active' ORDER BY id DESC LIMIT 6");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    trainers.add(new TrainerSummary(
                            rs.getString("trainer_code"),
                            rs.getString("name"),
                            rs.getString("specialty"),
                            rs.getString("shift"),
                            rs.getBigDecimal("monthly_fee")
                    ));
                }
            }

            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT id, member_code, name, plan_id, expiry_date FROM members "
                            + "WHERE expiry_date IS NULL OR expiry_date < CURDATE() ORDER BY expiry_date ASC LIMIT 12");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Date d = rs.getDate("expiry_date");
                    expired.add(new ExpiredMemberSummary(
                            rs.getInt("id"),
                            rs.getString("member_code"),
                            rs.getString("name"),
                            rs.getString("plan_id"),
                            d != null ? d.toLocalDate() : null
                    ));
                }
            }
        revenueSeries = loadDailySeries(conn,
                "SELECT DATE(payment_date) AS d, COALESCE(SUM(amount_paid), 0) AS v "
                        + "FROM payments WHERE payment_date >= DATE_SUB(CURDATE(), INTERVAL 13 DAY) GROUP BY DATE(payment_date)");
        memberSeries = loadDailySeries(conn,
                "SELECT DATE(joining_date) AS d, COUNT(*) AS v "
                        + "FROM members WHERE joining_date >= DATE_SUB(CURDATE(), INTERVAL 13 DAY) GROUP BY DATE(joining_date)");
        trainerSeries = loadDailySeries(conn,
                "SELECT DATE(joining_date) AS d, COUNT(*) AS v "
                        + "FROM trainers WHERE joining_date >= DATE_SUB(CURDATE(), INTERVAL 13 DAY) GROUP BY DATE(joining_date)");
        }

        return new DashboardData(
                activeMembers,
                activeTrainers,
                totalRevenue,
                totalUnpaid,
                unpaidCount,
                currency,
                companyName,
                trainers,
                expired,
                dues,
                revenueSeries,
                memberSeries,
                trainerSeries
        );
    }

    private List<Double> loadDailySeries(Connection conn, String sql) throws SQLException {
        java.util.Map<LocalDate, Double> map = new java.util.HashMap<>();
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Date d = rs.getDate("d");
                if (d != null) {
                    map.put(d.toLocalDate(), rs.getDouble("v"));
                }
            }
        }
        List<Double> series = new ArrayList<>(14);
        LocalDate start = LocalDate.now().minusDays(13);
        for (int i = 0; i < 14; i++) {
            series.add(map.getOrDefault(start.plusDays(i), 0.0));
        }
        return series;
    }
}
