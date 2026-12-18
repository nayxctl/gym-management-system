package com.repkhata.db;

import com.repkhata.model.Member;
import com.repkhata.model.Payment;
import com.repkhata.model.Plan;
import com.repkhata.model.Trainer;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Handles plans, payment history, and transactional membership renewals.
 */
public final class MembershipDao {

    public record BillingSettings(BigDecimal vatPercent, String currency) {}

    public List<Plan> findAllPlans() throws SQLException {
        List<Plan> list = new ArrayList<>();
        String sql = "SELECT plan_id, name, duration_days, months, price FROM plans ORDER BY duration_days ASC";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Plan p = new Plan();
                p.setPlanId(rs.getString("plan_id"));
                p.setName(rs.getString("name"));
                p.setDurationDays(rs.getInt("duration_days"));
                p.setMonths(rs.getInt("months"));
                p.setPrice(rs.getBigDecimal("price"));
                list.add(p);
            }
        }
        return list;
    }

    public BillingSettings getBillingSettings() throws SQLException {
        String sql = "SELECT vat_percent, currency FROM settings WHERE id = 1";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return new BillingSettings(rs.getBigDecimal("vat_percent"), rs.getString("currency"));
            }
        }
        return new BillingSettings(BigDecimal.ZERO, "BDT");
    }

    public BigDecimal getTotalPaidForMember(int memberId) throws SQLException {
        String sql = "SELECT COALESCE(SUM(amount_paid), 0) FROM payments WHERE member_id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, memberId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    BigDecimal sum = rs.getBigDecimal(1);
                    return sum != null ? sum : BigDecimal.ZERO;
                }
            }
        }
        return BigDecimal.ZERO;
    }

    public List<Payment> findPaymentsByMember(int memberId) throws SQLException {
        List<Payment> list = new ArrayList<>();
        String sql = "SELECT * FROM payments WHERE member_id = ? ORDER BY payment_date DESC, id DESC LIMIT 15";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, memberId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Payment p = new Payment();
                    p.setId(rs.getInt("id"));
                    p.setMemberId(rs.getInt("member_id"));
                    p.setPlanId(rs.getString("plan_id"));
                    int tid = rs.getInt("trainer_id");
                    p.setTrainerId(rs.wasNull() ? null : tid);
                    p.setPlanPrice(rs.getBigDecimal("plan_price"));
                    p.setTrainerFeeTotal(rs.getBigDecimal("trainer_fee_total"));
                    p.setVatPercent(rs.getBigDecimal("vat_percent"));
                    p.setVatAmount(rs.getBigDecimal("vat_amount"));
                    p.setTotalDue(rs.getBigDecimal("total_due"));
                    p.setAmountPaid(rs.getBigDecimal("amount_paid"));
                    p.setPaymentMethod(rs.getString("payment_method"));
                    p.setTransactionRef(rs.getString("transaction_ref"));
                    p.setCardLast4(rs.getString("card_last4"));
                    p.setPaymentDate(rs.getDate("payment_date").toLocalDate());
                    p.setNewExpiryDate(rs.getDate("new_expiry_date").toLocalDate());
                    list.add(p);
                }
            }
        }
        return list;
    }

    /**
     * Calculates new expiry date per CONTEXT.md:
     * Active membership adds days to current expiry; expired/none counts from payment date.
     */
    public static LocalDate calculateNewExpiry(LocalDate currentExpiry, LocalDate paymentDate, int durationDays) {
        LocalDate base = (currentExpiry != null && !currentExpiry.isBefore(paymentDate))
                ? currentExpiry
                : paymentDate;
        return base.plusDays(durationDays);
    }

    /**
     * Confirms a payment and updates the member's plan, trainer, and expiry inside a single transaction.
     */
    public LocalDate confirmPayment(
            Member member,
            Plan plan,
            Trainer trainer,
            BigDecimal amountPaid,
            String paymentMethod,
            String transactionRef,
            String cardLast4,
            BillingSettings billing
    ) throws SQLException {
        LocalDate paymentDate = LocalDate.now();
        LocalDate newExpiry = calculateNewExpiry(member.getExpiryDate(), paymentDate, plan.getDurationDays());

        BigDecimal planPrice = plan.getPrice();
        BigDecimal trainerFeeTotal = trainer != null
                ? trainer.getMonthlyFee().multiply(BigDecimal.valueOf(plan.getMonths()))
                : BigDecimal.ZERO;
        BigDecimal subtotal = planPrice.add(trainerFeeTotal);
        BigDecimal vatPercent = billing.vatPercent() != null ? billing.vatPercent() : BigDecimal.ZERO;
        BigDecimal vatAmount = subtotal.multiply(vatPercent).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        BigDecimal totalDue = subtotal.add(vatAmount);

        String insertPaymentSql = "INSERT INTO payments "
                + "(member_id, plan_id, trainer_id, plan_price, trainer_fee_total, vat_percent, vat_amount, total_due, "
                + "amount_paid, payment_method, transaction_ref, card_last4, payment_date, new_expiry_date) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        String updateMemberSql = "UPDATE members SET plan_id = ?, trainer_id = ?, expiry_date = ? WHERE id = ?";

        try (Connection conn = DatabaseManager.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement(insertPaymentSql)) {
                    ps.setInt(1, member.getId());
                    ps.setString(2, plan.getPlanId());
                    if (trainer != null) {
                        ps.setInt(3, trainer.getId());
                    } else {
                        ps.setNull(3, Types.INTEGER);
                    }
                    ps.setBigDecimal(4, planPrice);
                    ps.setBigDecimal(5, trainerFeeTotal);
                    ps.setBigDecimal(6, vatPercent);
                    ps.setBigDecimal(7, vatAmount);
                    ps.setBigDecimal(8, totalDue);
                    ps.setBigDecimal(9, amountPaid);
                    ps.setString(10, paymentMethod);
                    ps.setString(11, transactionRef);
                    ps.setString(12, cardLast4);
                    ps.setDate(13, Date.valueOf(paymentDate));
                    ps.setDate(14, Date.valueOf(newExpiry));
                    ps.executeUpdate();
                }

                try (PreparedStatement ps = conn.prepareStatement(updateMemberSql)) {
                    ps.setString(1, plan.getPlanId());
                    if (trainer != null) {
                        ps.setInt(2, trainer.getId());
                    } else {
                        ps.setNull(2, Types.INTEGER);
                    }
                    ps.setDate(3, Date.valueOf(newExpiry));
                    ps.setInt(4, member.getId());
                    ps.executeUpdate();
                }

                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }

        member.setPlanId(plan.getPlanId());
        member.setTrainerId(trainer != null ? trainer.getId() : null);
        member.setTrainerName(trainer != null ? trainer.getName() : null);
        member.setExpiryDate(newExpiry);
        return newExpiry;
    }
}
