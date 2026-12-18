package com.repkhata.ui;

import com.repkhata.db.DashboardDao;
import com.repkhata.db.DashboardDao.DashboardData;
import com.repkhata.db.DashboardDao.ExpiredMemberSummary;
import com.repkhata.db.DashboardDao.UnpaidDueSummary;
import com.repkhata.model.User;
import com.repkhata.util.SessionManager;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.RowConstraints;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.function.Consumer;

/**
 * Dashboard (Home) screen matching Figma Home (#2:81) with live MySQL data and SVG frequency curves.
 */
public class DashboardView extends ScrollPane {
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy");
    private final DashboardDao dashboardDao = new DashboardDao();
    private final Consumer<MainShell.NavTab> onNavigate;
    private final VBox rootBox;

    public DashboardView(Consumer<MainShell.NavTab> onNavigate) {
        this.onNavigate = onNavigate;
        getStyleClass().add("scroll-pane-clean");
        setFitToWidth(true);
        setFitToHeight(true);
        setHbarPolicy(ScrollBarPolicy.NEVER);

        rootBox = new VBox(20);
        rootBox.setPadding(new Insets(10, 42, 16, 42));
        setContent(rootBox);

        refresh();
    }

    public void refresh() {
        rootBox.getChildren().clear();

        User user = SessionManager.getCurrentUser();
        String username = user != null ? user.getUsername() : "Manager";

        Text welcomePart = new Text("Welcome back, ");
        welcomePart.setStyle("-fx-font-size: 52px; -fx-font-weight: 200; -fx-fill: #000000;");
        Text userPart = new Text(username);
        userPart.setStyle("-fx-font-size: 52px; -fx-font-weight: 700; -fx-fill: #000000;");
        TextFlow greeting = new TextFlow(welcomePart, userPart);

        rootBox.getChildren().add(greeting);

        DashboardData data;
        try {
            data = dashboardDao.loadDashboard();
        } catch (SQLException e) {
            Label err = new Label("Failed to load dashboard data: " + e.getMessage());
            err.getStyleClass().add("auth-error");
            VBox errCard = new VBox(err);
            errCard.getStyleClass().add("card");
            rootBox.getChildren().add(errCard);
            return;
        }

        GridPane bento = new GridPane();
        bento.setHgap(18);
        bento.setVgap(18);
        VBox.setVgrow(bento, Priority.ALWAYS);

        ColumnConstraints col0 = new ColumnConstraints();
        col0.setPercentWidth(24);
        col0.setHgrow(Priority.ALWAYS);

        ColumnConstraints col1 = new ColumnConstraints();
        col1.setPercentWidth(26);
        col1.setHgrow(Priority.ALWAYS);

        ColumnConstraints col2 = new ColumnConstraints();
        col2.setPercentWidth(50);
        col2.setHgrow(Priority.ALWAYS);

        bento.getColumnConstraints().addAll(col0, col1, col2);

        RowConstraints row0 = new RowConstraints();
        row0.setPercentHeight(52);
        row0.setVgrow(Priority.ALWAYS);

        RowConstraints row1 = new RowConstraints();
        row1.setPercentHeight(48);
        row1.setVgrow(Priority.ALWAYS);

        bento.getRowConstraints().addAll(row0, row1);

        VBox revenueCard = buildCurveCard(
                "Finance",
                "Revenue",
                data.currency() + " " + formatNum(data.totalRevenue()),
                computePercentBadge(data.revenueSeries()),
                "#449F3C",
                "#0B8400",
                data.revenueSeries(),
                () -> onNavigate.accept(MainShell.NavTab.MEMBERSHIP)
        );

        VBox trainersCard = buildCurveCard(
                "Member",
                "Trainers",
                String.valueOf(data.activeTrainerCount()),
                computePercentBadge(data.trainerSeries()),
                "#00AAFF",
                "#00AAFF",
                data.trainerSeries(),
                () -> onNavigate.accept(MainShell.NavTab.TRAINERS)
        );

        VBox activeMemberCard = buildCurveCard(
                "Member",
                "Active Member",
                String.valueOf(data.activeMemberCount()),
                computePercentBadge(data.memberSeries()),
                "#FF9D00",
                "#FF9D00",
                data.memberSeries(),
                () -> onNavigate.accept(MainShell.NavTab.MEMBERS)
        );

        VBox unpaidDuesCard = buildUnpaidDuesCard(data);
        VBox expiredMembersCard = buildExpiredMemberCard(data);

        bento.add(revenueCard, 0, 0);
        bento.add(trainersCard, 0, 1);
        bento.add(activeMemberCard, 1, 0);
        bento.add(unpaidDuesCard, 1, 1);
        bento.add(expiredMembersCard, 2, 0, 1, 2);

        rootBox.getChildren().add(bento);
    }

    private VBox buildCurveCard(
            String category,
            String title,
            String value,
            String badgeText,
            String badgeColor,
            String strokeColor,
            java.util.List<Double> series,
            Runnable onClick
    ) {
        Label catLbl = new Label(category);
        catLbl.setStyle("-fx-font-size: 11px; -fx-font-weight: 300; -fx-text-fill: #000000;");

        Label titleLbl = new Label(title);
        titleLbl.setStyle("-fx-font-size: 24px; -fx-font-weight: 700; -fx-text-fill: #000000;");

        Label valLbl = new Label(value);
        valLbl.setStyle("-fx-font-size: 42px; -fx-font-weight: 700; -fx-text-fill: #000000;");

        Label badge = new Label(badgeText);
        badge.setStyle("-fx-background-color: " + badgeColor + "; -fx-background-radius: 54px; "
                + "-fx-text-fill: #FFFFFF; -fx-font-size: 13px; -fx-font-weight: 700; -fx-padding: 6px 12px;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox valueRow = new HBox(10, valLbl, spacer, badge);
        valueRow.setAlignment(Pos.CENTER_LEFT);

        javafx.scene.layout.Pane curvePane = buildRealCurvePane(series, strokeColor);
        VBox.setVgrow(curvePane, Priority.ALWAYS);

        VBox card = new VBox(4, catLbl, titleLbl, valueRow, curvePane);
        card.setStyle("-fx-background-color: #F2F2F2; -fx-background-radius: 20px; "
                + "-fx-effect: dropshadow(gaussian, rgba(0, 0, 0, 0.25), 12, 0, 0, 0); "
                + "-fx-padding: 20px 22px 14px 22px; -fx-cursor: hand;");
        card.setOnMouseClicked(e -> onClick.run());
        return card;
    }

    private javafx.scene.layout.Pane buildRealCurvePane(java.util.List<Double> series, String strokeColor) {
        javafx.scene.canvas.Canvas canvas = new javafx.scene.canvas.Canvas();
        javafx.scene.layout.Pane pane = new javafx.scene.layout.Pane(canvas);
        pane.setMinHeight(56);
        canvas.widthProperty().bind(pane.widthProperty());
        canvas.heightProperty().bind(pane.heightProperty());

        Runnable redraw = () -> {
            double w = canvas.getWidth();
            double h = canvas.getHeight();
            if (w <= 4 || h <= 4 || series == null || series.isEmpty()) {
                return;
            }
            var gc = canvas.getGraphicsContext2D();
            gc.clearRect(0, 0, w, h);

            double max = series.stream().mapToDouble(Double::doubleValue).max().orElse(0.0);
            double pad = 6.0;
            double usableH = Math.max(10.0, h - pad * 2);
            double stepX = series.size() > 1 ? (w - pad * 2) / (series.size() - 1) : w;

            gc.setStroke(javafx.scene.paint.Color.web(strokeColor));
            gc.setLineWidth(3.0);
            gc.setLineCap(javafx.scene.shape.StrokeLineCap.ROUND);
            gc.setLineJoin(javafx.scene.shape.StrokeLineJoin.ROUND);

            gc.beginPath();
            for (int i = 0; i < series.size(); i++) {
                double x = pad + i * stepX;
                double ratio = max > 0 ? (series.get(i) / max) : 0.0;
                double y = (h - pad) - ratio * usableH;
                if (i == 0) {
                    gc.moveTo(x, y);
                } else {
                    gc.lineTo(x, y);
                }
            }
            gc.stroke();
        };

        canvas.widthProperty().addListener((o, a, b) -> redraw.run());
        canvas.heightProperty().addListener((o, a, b) -> redraw.run());
        return pane;
    }

    private String computePercentBadge(java.util.List<Double> series) {
        if (series == null || series.size() < 14) {
            return "+0%";
        }
        double prev = 0;
        double curr = 0;
        for (int i = 0; i < 7; i++) {
            prev += series.get(i);
            curr += series.get(i + 7);
        }
        if (prev == 0) {
            return curr > 0 ? "+100%" : "+0%";
        }
        long pct = Math.round(((curr - prev) / prev) * 100.0);
        return (pct >= 0 ? "+" : "") + pct + "%";
    }

    private VBox buildUnpaidDuesCard(DashboardData data) {
        Label catLbl = new Label("Finance");
        catLbl.setStyle("-fx-font-size: 11px; -fx-font-weight: 300; -fx-text-fill: #000000;");

        Label titleLbl = new Label("Unpaid Dues");
        titleLbl.setStyle("-fx-font-size: 24px; -fx-font-weight: 700; -fx-text-fill: #000000;");

        Label valLbl = new Label(data.currency() + " " + formatNum(data.totalUnpaidDues()));
        valLbl.setStyle("-fx-font-size: 42px; -fx-font-weight: 700; -fx-text-fill: #000000;");

        VBox rows = new VBox(6);
        if (data.unpaidDues().isEmpty()) {
            Label none = new Label("No unpaid dues recorded");
            none.setStyle("-fx-font-size: 14px; -fx-text-fill: #7C7C7C;");
            rows.getChildren().add(none);
        } else {
            int limit = Math.min(3, data.unpaidDues().size());
            for (int i = 0; i < limit; i++) {
                UnpaidDueSummary d = data.unpaidDues().get(i);
                Label left = new Label(d.memberName() + " (" + d.memberCode() + ")");
                left.setStyle("-fx-font-size: 14px; -fx-text-fill: #000000;");
                Region r = new Region();
                HBox.setHgrow(r, Priority.ALWAYS);
                Label right = new Label(data.currency() + " " + formatNum(d.dueAmount()));
                right.setStyle("-fx-font-size: 14px; -fx-font-weight: 600; -fx-text-fill: #000000;");
                rows.getChildren().add(new HBox(8, left, r, right));
            }
        }

        VBox card = new VBox(6, catLbl, titleLbl, valLbl, rows);
        card.setStyle("-fx-background-color: #F2F2F2; -fx-background-radius: 18px; "
                + "-fx-effect: dropshadow(gaussian, rgba(0, 0, 0, 0.25), 10.3, 0, 0, 0); "
                + "-fx-padding: 20px 22px; -fx-cursor: hand;");
        card.setOnMouseClicked(e -> onNavigate.accept(MainShell.NavTab.MEMBERSHIP));
        return card;
    }

    private VBox buildExpiredMemberCard(DashboardData data) {
        Label catLbl = new Label("Member Tables");
        catLbl.setStyle("-fx-font-size: 11px; -fx-font-weight: 300; -fx-text-fill: #000000;");

        Label titleLbl = new Label("Expired Member");
        titleLbl.setStyle("-fx-font-size: 24px; -fx-font-weight: 700; -fx-text-fill: #000000;");

        VBox list = new VBox(5);
        if (data.expiredMembers().isEmpty()) {
            Label empty = new Label("No expired memberships right now.");
            empty.setStyle("-fx-font-size: 14px; -fx-text-fill: #7C7C7C;");
            empty.setPadding(new Insets(12, 0, 0, 0));
            list.getChildren().add(empty);
        } else {
            for (ExpiredMemberSummary m : data.expiredMembers()) {
                StackPane avatar = new StackPane(SvgUtil.loadSvg("/svg/icon-members.svg", 18, 18, "#7C7C7C"));
                avatar.setStyle("-fx-background-color: #FFFFFF; -fx-background-radius: 999px; "
                        + "-fx-min-width: 36px; -fx-min-height: 36px;");

                Label name = new Label(m.name());
                name.setStyle("-fx-font-size: 14px; -fx-font-weight: 600; -fx-text-fill: #000000;");
                Label code = new Label(m.memberCode());
                code.setStyle("-fx-font-size: 11px; -fx-text-fill: #5C5C5C;");

                Region r = new Region();
                HBox.setHgrow(r, Priority.ALWAYS);

                Label plan = new Label(m.planId() != null ? m.planId() : "No Plan");
                plan.setStyle("-fx-font-size: 12px; -fx-text-fill: #161716;");

                Label exp = new Label(m.expiryDate() != null ? m.expiryDate().format(DATE_FMT) : "Unassigned");
                exp.setStyle("-fx-font-size: 12px; -fx-font-weight: 600; -fx-text-fill: #FF0000;");

                HBox row = new HBox(12, avatar, new VBox(1, name, code), r, plan, exp);
                row.setAlignment(Pos.CENTER_LEFT);
                row.setMinHeight(56);
                row.setPadding(new Insets(8, 14, 8, 14));
                row.setStyle("-fx-background-color: #E6E6E6; -fx-background-radius: 4px; -fx-cursor: hand;");
                row.setOnMouseClicked(e -> onNavigate.accept(MainShell.NavTab.MEMBERSHIP));
                list.getChildren().add(row);
            }
        }

        ScrollPane listScroll = new ScrollPane(list);
        listScroll.getStyleClass().add("scroll-pane-clean");
        listScroll.setFitToWidth(true);
        listScroll.setHbarPolicy(ScrollBarPolicy.NEVER);
        VBox.setVgrow(listScroll, Priority.ALWAYS);

        VBox card = new VBox(8, catLbl, titleLbl, listScroll);
        card.setStyle("-fx-background-color: #F1F1F1; -fx-background-radius: 20px; "
                + "-fx-effect: dropshadow(gaussian, rgba(0, 0, 0, 0.25), 20, 0, 0, 0); "
                + "-fx-padding: 20px 22px;");
        return card;
    }

    private String formatNum(BigDecimal val) {
        if (val == null) {
            return "0";
        }
        return val.stripTrailingZeros().toPlainString();
    }
}
