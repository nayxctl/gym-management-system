package com.repkhata.ui;

import com.repkhata.db.MemberDao;
import com.repkhata.db.MembershipDao;
import com.repkhata.db.MembershipDao.BillingSettings;
import com.repkhata.db.TrainerDao;
import com.repkhata.model.Member;
import com.repkhata.model.Payment;
import com.repkhata.model.Plan;
import com.repkhata.model.Trainer;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import javafx.util.StringConverter;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Membership & Payments screen matching Figma (#21:754) and CONTEXT.md payment rules.
 */
public class MembershipView extends ScrollPane {
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd-MMM-yyyy");

    private final MemberDao memberDao = new MemberDao();
    private final TrainerDao trainerDao = new TrainerDao();
    private final MembershipDao membershipDao = new MembershipDao();

    private ComboBox<Member> memberBox;
    private ComboBox<Plan> planBox;
    private CheckBox addTrainerCheck;
    private ComboBox<Trainer> trainerBox;
    private TextField amountPaidField;
    private ToggleGroup methodGroup;
    private TextField extraRefField;
    private VBox extraRefBox;
    private Label extraRefLabel;

    private Label memberStatusBadge;
    private Label currentExpiryLabel;
    private Label totalPaidLabel;
    private Label feedbackLabel;

    private Label ovPlanLabel;
    private Label ovPlanPriceLabel;
    private Label ovTrainerFeeLabel;
    private Label ovSubtotalLabel;
    private Label ovVatLabel;
    private Label ovTotalDueLabel;
    private Label ovNewExpiryLabel;
    private VBox historyListBox;

    private BillingSettings billing = new BillingSettings(BigDecimal.ZERO, "BDT");

    public MembershipView() {
        getStyleClass().add("scroll-pane-clean");
        setFitToWidth(true);
        setHbarPolicy(ScrollBarPolicy.NEVER);

        VBox root = new VBox(18);
        root.setPadding(new Insets(10, 42, 24, 42));

        Text t1 = new Text("Membership ");
        t1.setStyle("-fx-font-size: 48px; -fx-font-weight: 700; -fx-fill: #000000;");
        Text t2 = new Text("& Payments");
        t2.setStyle("-fx-font-size: 48px; -fx-font-weight: 200; -fx-fill: #000000;");
        TextFlow heading = new TextFlow(t1, t2);

        GridPane layout = new GridPane();
        layout.setHgap(20);
        layout.setVgap(20);

        ColumnConstraints leftCol = new ColumnConstraints();
        leftCol.setPercentWidth(58);
        leftCol.setHgrow(Priority.ALWAYS);

        ColumnConstraints rightCol = new ColumnConstraints();
        rightCol.setPercentWidth(42);
        rightCol.setHgrow(Priority.ALWAYS);

        layout.getColumnConstraints().addAll(leftCol, rightCol);

        VBox leftCard = buildLeftPaymentForm();
        VBox rightCard = buildRightPriceOverview();

        layout.add(leftCard, 0, 0);
        layout.add(rightCard, 1, 0);

        root.getChildren().addAll(heading, layout);
        setContent(root);

        loadInitialData();
    }

    private VBox buildLeftPaymentForm() {
        memberBox = new ComboBox<>();
        memberBox.setMaxWidth(Double.MAX_VALUE);
        memberBox.setStyle("-fx-background-color: #E6E6E6; -fx-background-radius: 30px; -fx-padding: 6px 12px; -fx-font-size: 13px;");
        memberBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(Member m) {
                return m == null ? "" : m.getName() + " (" + m.getMemberCode() + ")";
            }

            @Override
            public Member fromString(String s) {
                return null;
            }
        });
        memberBox.setOnAction(e -> onMemberChanged());

        memberStatusBadge = new Label("-");
        currentExpiryLabel = new Label("Expiry: -");
        currentExpiryLabel.setStyle("-fx-font-size: 13px; -fx-text-fill: #161716;");
        totalPaidLabel = new Label("Total Paid: -");
        totalPaidLabel.setStyle("-fx-font-size: 13px; -fx-font-weight: 600; -fx-text-fill: #000000;");

        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        HBox memberSummaryBar = new HBox(12, memberStatusBadge, currentExpiryLabel, sp, totalPaidLabel);
        memberSummaryBar.setAlignment(Pos.CENTER_LEFT);
        memberSummaryBar.setStyle("-fx-background-color: #FFFFFF; -fx-background-radius: 14px; -fx-padding: 12px 16px;");

        planBox = new ComboBox<>();
        planBox.setMaxWidth(Double.MAX_VALUE);
        planBox.setStyle("-fx-background-color: #E6E6E6; -fx-background-radius: 30px; -fx-padding: 6px 12px; -fx-font-size: 13px;");
        planBox.setOnAction(e -> recalculateOverview(true));

        addTrainerCheck = new CheckBox("Add Personal Trainer");
        addTrainerCheck.setStyle("-fx-font-size: 13px; -fx-font-weight: 600; -fx-text-fill: #000000;");
        addTrainerCheck.setOnAction(e -> {
            trainerBox.setDisable(!addTrainerCheck.isSelected());
            recalculateOverview(true);
        });

        trainerBox = new ComboBox<>();
        trainerBox.setMaxWidth(Double.MAX_VALUE);
        trainerBox.setDisable(true);
        trainerBox.setPromptText("Select Trainer");
        trainerBox.setStyle("-fx-background-color: #E6E6E6; -fx-background-radius: 30px; -fx-padding: 6px 12px; -fx-font-size: 13px;");
        trainerBox.setOnAction(e -> recalculateOverview(true));

        methodGroup = new ToggleGroup();
        ToggleButton cashBtn = methodToggle("Cash", "#00C8FF");
        ToggleButton bkashBtn = methodToggle("bKash", "#DE166E");
        ToggleButton nagadBtn = methodToggle("Nagad", "#EA1D25");
        ToggleButton cardBtn = methodToggle("Debit/Credit card", "#161716");
        cashBtn.setSelected(true);

        HBox methodRow = new HBox(8, cashBtn, bkashBtn, nagadBtn, cardBtn);
        methodRow.setAlignment(Pos.CENTER_LEFT);

        extraRefLabel = new Label("TRANSACTION ID");
        extraRefLabel.setStyle("-fx-font-size: 10px; -fx-font-weight: 600; -fx-text-fill: #5C5C5C; -fx-padding: 0 0 0 12px;");
        extraRefField = new TextField();
        extraRefField.setStyle("-fx-background-color: #E6E6E6; -fx-background-radius: 30px; -fx-padding: 11px 16px; -fx-font-size: 13px;");
        extraRefBox = new VBox(4, extraRefLabel, extraRefField);
        extraRefBox.setVisible(false);
        extraRefBox.setManaged(false);

        methodGroup.selectedToggleProperty().addListener((obs, oldT, newT) -> {
            if (newT == null) {
                cashBtn.setSelected(true);
                return;
            }
            String method = ((ToggleButton) newT).getText();
            updateMethodExtraField(method);
        });

        amountPaidField = new TextField();
        amountPaidField.setPromptText("Enter amount paid");
        amountPaidField.setStyle("-fx-background-color: #E6E6E6; -fx-background-radius: 30px; -fx-padding: 11px 16px; -fx-font-size: 13px;");

        feedbackLabel = new Label();
        feedbackLabel.setWrapText(true);

        Button confirmBtn = new Button("Confirm Payment");
        confirmBtn.getStyleClass().add("btn-primary");
        confirmBtn.setMaxWidth(Double.MAX_VALUE);
        confirmBtn.setOnAction(e -> handleConfirmPayment());

        VBox card = new VBox(14,
                labeled("SELECT MEMBER *", memberBox),
                memberSummaryBar,
                labeled("MEMBERSHIP DURATION *", planBox),
                addTrainerCheck,
                labeled("TRAINER (OPTIONAL)", trainerBox),
                labeled("PAYMENT METHOD *", methodRow),
                extraRefBox,
                labeled("AMOUNT PAID *", amountPaidField),
                feedbackLabel,
                confirmBtn
        );
        card.setStyle("-fx-background-color: #F2F2F2; -fx-background-radius: 20px; "
                + "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.18), 14, 0, 0, 2); -fx-padding: 24px;");
        return card;
    }

    private ToggleButton methodToggle(String label, String activeColor) {
        ToggleButton tb = new ToggleButton(label);
        tb.setToggleGroup(methodGroup);
        tb.setUserData(activeColor);
        tb.setStyle(styleToggle(false, activeColor));
        tb.selectedProperty().addListener((obs, o, sel) -> tb.setStyle(styleToggle(sel, activeColor)));
        return tb;
    }

    private String styleToggle(boolean selected, String activeColor) {
        if (selected) {
            return "-fx-background-color: " + activeColor + "; -fx-text-fill: #FFFFFF; -fx-background-radius: 20px; "
                    + "-fx-font-size: 12px; -fx-font-weight: 700; -fx-padding: 8px 14px; -fx-cursor: hand;";
        }
        return "-fx-background-color: #E6E6E6; -fx-text-fill: #161716; -fx-background-radius: 20px; "
                + "-fx-font-size: 12px; -fx-font-weight: 600; -fx-padding: 8px 14px; -fx-cursor: hand;";
    }

    private void updateMethodExtraField(String method) {
        extraRefField.clear();
        if ("bKash".equals(method) || "Nagad".equals(method)) {
            extraRefLabel.setText(method.toUpperCase() + " TRANSACTION ID *");
            extraRefField.setPromptText("Enter " + method + " TrxID");
            extraRefBox.setVisible(true);
            extraRefBox.setManaged(true);
        } else if ("Debit/Credit card".equals(method)) {
            extraRefLabel.setText("CARD LAST 4 DIGITS ONLY *");
            extraRefField.setPromptText("e.g. 4242");
            extraRefBox.setVisible(true);
            extraRefBox.setManaged(true);
        } else {
            extraRefBox.setVisible(false);
            extraRefBox.setManaged(false);
        }
    }

    private VBox buildRightPriceOverview() {
        Label ovHeading = new Label("Price Overview");
        ovHeading.setStyle("-fx-font-size: 22px; -fx-font-weight: 700; -fx-text-fill: #000000;");

        ovPlanLabel = new Label("-");
        ovPlanPriceLabel = new Label("-");
        ovTrainerFeeLabel = new Label("-");
        ovSubtotalLabel = new Label("-");
        ovVatLabel = new Label("-");
        ovTotalDueLabel = new Label("-");
        ovTotalDueLabel.setStyle("-fx-font-size: 28px; -fx-font-weight: 700; -fx-text-fill: #00AAFF;");
        ovNewExpiryLabel = new Label("-");
        ovNewExpiryLabel.setStyle("-fx-font-size: 14px; -fx-font-weight: 700; -fx-text-fill: #000000;");

        VBox rows = new VBox(10,
                overviewRow("Plan ID", ovPlanLabel),
                overviewRow("Plan Price", ovPlanPriceLabel),
                overviewRow("Trainer Fee", ovTrainerFeeLabel),
                overviewRow("Subtotal", ovSubtotalLabel),
                overviewRow("VAT", ovVatLabel),
                new Region(),
                overviewRow("Total Due", ovTotalDueLabel),
                overviewRow("New Expiry Date", ovNewExpiryLabel)
        );
        rows.setStyle("-fx-background-color: #FFFFFF; -fx-background-radius: 16px; -fx-padding: 18px;");

        Label histHeading = new Label("Payment History");
        histHeading.setStyle("-fx-font-size: 16px; -fx-font-weight: 700; -fx-text-fill: #000000;");

        historyListBox = new VBox(8);

        VBox card = new VBox(14, ovHeading, rows, histHeading, historyListBox);
        card.setStyle("-fx-background-color: #F2F2F2; -fx-background-radius: 20px; "
                + "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.18), 14, 0, 0, 2); -fx-padding: 24px;");
        return card;
    }

    private HBox overviewRow(String key, Label valLabel) {
        Label k = new Label(key);
        k.setStyle("-fx-font-size: 13px; -fx-text-fill: #5C5C5C;");
        if (valLabel != ovTotalDueLabel && valLabel != ovNewExpiryLabel) {
            valLabel.setStyle("-fx-font-size: 14px; -fx-font-weight: 600; -fx-text-fill: #000000;");
        }
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        HBox row = new HBox(8, k, sp, valLabel);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private void loadInitialData() {
        try {
            billing = membershipDao.getBillingSettings();
            List<Member> members = memberDao.findAll("");
            List<Plan> plans = membershipDao.findAllPlans();
            List<Trainer> trainers = trainerDao.findAllActive();

            memberBox.setItems(FXCollections.observableArrayList(members));
            planBox.setItems(FXCollections.observableArrayList(plans));
            trainerBox.setItems(FXCollections.observableArrayList(trainers));

            if (!plans.isEmpty()) {
                planBox.setValue(plans.get(0));
            }
            if (!trainers.isEmpty()) {
                trainerBox.setValue(trainers.get(0));
            }
            if (!members.isEmpty()) {
                memberBox.setValue(members.get(0));
                onMemberChanged();
            } else {
                recalculateOverview(true);
            }
        } catch (SQLException e) {
            feedbackLabel.setText("Error loading membership data: " + e.getMessage());
            feedbackLabel.getStyleClass().add("auth-error");
        }
    }

    private void onMemberChanged() {
        Member m = memberBox.getValue();
        if (m == null) {
            return;
        }
        String status = m.getStatus();
        memberStatusBadge.setText(status);
        memberStatusBadge.getStyleClass().removeAll("badge-ok", "badge-danger");
        memberStatusBadge.getStyleClass().add("Active".equals(status) ? "badge-ok" : "badge-danger");

        currentExpiryLabel.setText("Expiry: " + (m.getExpiryDate() != null ? m.getExpiryDate().format(DATE_FMT) : "None"));

        try {
            BigDecimal totalPaid = membershipDao.getTotalPaidForMember(m.getId());
            totalPaidLabel.setText("Total Paid: " + billing.currency() + " " + formatNum(totalPaid));
            loadMemberHistory(m.getId());
        } catch (SQLException e) {
            totalPaidLabel.setText("Total Paid: Error");
        }
        recalculateOverview(true);
    }

    private void loadMemberHistory(int memberId) throws SQLException {
        historyListBox.getChildren().clear();
        List<Payment> payments = membershipDao.findPaymentsByMember(memberId);
        if (payments.isEmpty()) {
            Label empty = new Label("No payments recorded for this member yet.");
            empty.setStyle("-fx-font-size: 12px; -fx-text-fill: #7C7C7C;");
            historyListBox.getChildren().add(empty);
            return;
        }
        for (Payment p : payments) {
            Label top = new Label(p.getPlanId() + " • " + p.getPaymentMethod());
            top.setStyle("-fx-font-size: 13px; -fx-font-weight: 600; -fx-text-fill: #000000;");
            Label sub = new Label("Paid " + p.getPaymentDate().format(DATE_FMT) + " → Exp " + p.getNewExpiryDate().format(DATE_FMT));
            sub.setStyle("-fx-font-size: 11px; -fx-text-fill: #5C5C5C;");

            Region r = new Region();
            HBox.setHgrow(r, Priority.ALWAYS);

            Label amt = new Label(billing.currency() + " " + formatNum(p.getAmountPaid()));
            amt.getStyleClass().add("badge-ok");

            HBox row = new HBox(10, new VBox(2, top, sub), r, amt);
            row.setAlignment(Pos.CENTER_LEFT);
            row.setStyle("-fx-background-color: #FFFFFF; -fx-background-radius: 12px; -fx-padding: 10px 14px;");
            historyListBox.getChildren().add(row);
        }
    }

    private void recalculateOverview(boolean updateAmountInput) {
        Plan plan = planBox.getValue();
        if (plan == null) {
            return;
        }
        Trainer trainer = addTrainerCheck.isSelected() ? trainerBox.getValue() : null;
        BigDecimal planPrice = plan.getPrice();
        BigDecimal trainerFeeTotal = trainer != null
                ? trainer.getMonthlyFee().multiply(BigDecimal.valueOf(plan.getMonths()))
                : BigDecimal.ZERO;
        BigDecimal subtotal = planPrice.add(trainerFeeTotal);
        BigDecimal vatPct = billing.vatPercent() != null ? billing.vatPercent() : BigDecimal.ZERO;
        BigDecimal vatAmt = subtotal.multiply(vatPct).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        BigDecimal totalDue = subtotal.add(vatAmt);

        String cur = billing.currency();
        ovPlanLabel.setText(plan.getPlanId());
        ovPlanPriceLabel.setText(cur + " " + formatNum(planPrice));
        ovTrainerFeeLabel.setText(trainer != null
                ? cur + " " + formatNum(trainerFeeTotal) + " (" + formatNum(trainer.getMonthlyFee()) + " × " + plan.getMonths() + " mo)"
                : cur + " 0");
        ovSubtotalLabel.setText(cur + " " + formatNum(subtotal));
        ovVatLabel.setText(cur + " " + formatNum(vatAmt) + " (" + formatNum(vatPct) + "%)");
        ovTotalDueLabel.setText(cur + " " + formatNum(totalDue));

        Member m = memberBox.getValue();
        LocalDate projectedExpiry = MembershipDao.calculateNewExpiry(
                m != null ? m.getExpiryDate() : null,
                LocalDate.now(),
                plan.getDurationDays()
        );
        ovNewExpiryLabel.setText(projectedExpiry.format(DATE_FMT));

        if (updateAmountInput) {
            amountPaidField.setText(totalDue.stripTrailingZeros().toPlainString());
        }
    }

    private void handleConfirmPayment() {
        feedbackLabel.getStyleClass().removeAll("auth-error", "auth-success");
        Member member = memberBox.getValue();
        Plan plan = planBox.getValue();
        if (member == null || plan == null) {
            feedbackLabel.setText("Please select both a member and a membership duration.");
            feedbackLabel.getStyleClass().add("auth-error");
            return;
        }
        Trainer trainer = addTrainerCheck.isSelected() ? trainerBox.getValue() : null;
        if (addTrainerCheck.isSelected() && trainer == null) {
            feedbackLabel.setText("Please select a trainer or uncheck Add Personal Trainer.");
            feedbackLabel.getStyleClass().add("auth-error");
            return;
        }

        BigDecimal amountPaid;
        try {
            amountPaid = new BigDecimal(amountPaidField.getText().trim());
            if (amountPaid.compareTo(BigDecimal.ZERO) <= 0) {
                feedbackLabel.setText("Amount paid must be greater than zero.");
                feedbackLabel.getStyleClass().add("auth-error");
                return;
            }
        } catch (Exception ex) {
            feedbackLabel.setText("Please enter a valid numeric amount paid.");
            feedbackLabel.getStyleClass().add("auth-error");
            return;
        }

        String method = ((ToggleButton) methodGroup.getSelectedToggle()).getText();
        String trxRef = null;
        String cardLast4 = null;
        String extra = extraRefField.getText() != null ? extraRefField.getText().trim() : "";

        if ("bKash".equals(method) || "Nagad".equals(method)) {
            if (extra.isEmpty()) {
                feedbackLabel.setText("Please enter the " + method + " transaction ID.");
                feedbackLabel.getStyleClass().add("auth-error");
                return;
            }
            trxRef = extra;
        } else if ("Debit/Credit card".equals(method)) {
            if (!extra.matches("\\d{4}")) {
                feedbackLabel.setText("Please enter only the last 4 digits of the card.");
                feedbackLabel.getStyleClass().add("auth-error");
                return;
            }
            cardLast4 = extra;
        }

        try {
            LocalDate newExpiry = membershipDao.confirmPayment(
                    member, plan, trainer, amountPaid, method, trxRef, cardLast4, billing
            );
            feedbackLabel.setText("Payment confirmed! New expiry date: " + newExpiry.format(DATE_FMT));
            feedbackLabel.getStyleClass().add("auth-success");
            onMemberChanged();
        } catch (SQLException ex) {
            feedbackLabel.setText("Payment failed: " + ex.getMessage());
            feedbackLabel.getStyleClass().add("auth-error");
        }
    }

    private VBox labeled(String labelText, javafx.scene.Node field) {
        Label lbl = new Label(labelText);
        lbl.setStyle("-fx-font-size: 10px; -fx-font-weight: 600; -fx-text-fill: #5C5C5C; -fx-padding: 0 0 0 12px;");
        return new VBox(4, lbl, field);
    }

    private String formatNum(BigDecimal val) {
        if (val == null) {
            return "0";
        }
        return val.stripTrailingZeros().toPlainString();
    }
}
