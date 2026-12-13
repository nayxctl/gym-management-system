package com.repkhata.ui;

import com.repkhata.model.User;
import com.repkhata.util.SessionManager;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/**
 * Main application shell with responsive content area, exact Figma floating Nav Bar,
 * and exact Figma 'Home IF add button pressed' (#28:168) dimmed overlay + floating pills.
 */
public class MainShell extends StackPane {

    public enum NavTab {
        HOME,
        MEMBERS,
        TRAINERS,
        MEMBERSHIP,
        SETTINGS,
        PROFILE
    }

    private final BorderPane layout = new BorderPane();
    private final StackPane contentArea = new StackPane();
    private final StackPane addOverlay;
    private final VBox addPillsBox;
    private final Runnable onLogout;

    private Button homeBtn;
    private Button membersBtn;
    private Button trainersBtn;
    private Button membershipBtn;
    private Button settingsBtn;
    private Button profileBtn;

    private DashboardView dashboardView;

    public MainShell(Runnable onLogout) {
        this.onLogout = onLogout;
        VBox.setVgrow(this, Priority.ALWAYS);

        addPillsBox = buildAddPills();
        addOverlay = buildAddOverlay();
        addOverlay.setVisible(false);
        addOverlay.setManaged(false);

        HBox navWrapper = new HBox(buildNavBar());
        navWrapper.setAlignment(Pos.CENTER);
        navWrapper.setPadding(new Insets(6, 24, 18, 24));

        layout.setCenter(contentArea);
        layout.setBottom(navWrapper);

        getChildren().addAll(layout, addOverlay);
        navigateTo(NavTab.HOME);
    }

    private HBox buildNavBar() {
        homeBtn = createNavPill("Home", "/svg/icon-home.svg", NavTab.HOME);
        membersBtn = createNavPill("Members", "/svg/icon-members.svg", NavTab.MEMBERS);
        trainersBtn = createNavPill("Trainers", "/svg/icon-trainers.svg", NavTab.TRAINERS);
        membershipBtn = createNavPill("Membership", "/svg/icon-membership.svg", NavTab.MEMBERSHIP);

        HBox leftGroup = new HBox(4, homeBtn, membersBtn, trainersBtn, membershipBtn);
        leftGroup.setAlignment(Pos.CENTER_LEFT);
        leftGroup.setStyle("-fx-background-color: #BCBCBC; -fx-background-radius: 121px; -fx-padding: 5px;");

        Button addBtn = new Button();
        addBtn.setGraphic(SvgUtil.loadSvg("/svg/icon-add.svg", 24, 24, "#212121"));
        addBtn.setStyle("-fx-background-color: #AFAFAF; -fx-background-radius: 123px; "
                + "-fx-min-width: 58px; -fx-min-height: 58px; -fx-max-width: 58px; -fx-max-height: 58px; -fx-cursor: hand;");
        addBtn.setOnAction(e -> toggleQuickAdd());

        settingsBtn = new Button();
        settingsBtn.setGraphic(SvgUtil.loadSvg("/svg/icon-settings.svg", 24, 24, "#FFFFFF"));
        settingsBtn.setStyle("-fx-background-color: #0998FF; -fx-background-radius: 123px; "
                + "-fx-min-width: 54px; -fx-min-height: 54px; -fx-max-width: 54px; -fx-max-height: 54px; -fx-cursor: hand;");
        settingsBtn.setOnAction(e -> navigateTo(NavTab.SETTINGS));

        profileBtn = new Button();
        profileBtn.setGraphic(SvgUtil.loadSvg("/svg/icon-members.svg", 24, 24, "#FFFFFF"));
        profileBtn.setStyle("-fx-background-color: #0998FF; -fx-background-radius: 123px; "
                + "-fx-min-width: 54px; -fx-min-height: 54px; -fx-max-width: 54px; -fx-max-height: 54px; -fx-cursor: hand;");
        profileBtn.setOnAction(e -> navigateTo(NavTab.PROFILE));

        HBox rightGroup = new HBox(4, settingsBtn, profileBtn);
        rightGroup.setAlignment(Pos.CENTER_RIGHT);
        rightGroup.setStyle("-fx-background-color: #93D2FF; -fx-background-radius: 120px; -fx-padding: 4px;");

        HBox navBar = new HBox(8, leftGroup, addBtn, rightGroup);
        navBar.setAlignment(Pos.CENTER);
        return navBar;
    }

    private Button createNavPill(String text, String svgPath, NavTab tab) {
        Button btn = new Button();
        btn.setUserData(new String[]{text, svgPath});
        btn.setOnAction(e -> navigateTo(tab));
        return btn;
    }

    private VBox buildAddPills() {
        Button addTrainer = new Button("Add Trainer");
        addTrainer.setGraphic(SvgUtil.loadSvg("/svg/icon-trainers.svg", 20, 20, "#000000"));
        addTrainer.setStyle("-fx-background-color: #AFAFAF; -fx-background-radius: 40px; "
                + "-fx-padding: 10px 18px; -fx-font-size: 14px; -fx-text-fill: #000000; -fx-cursor: hand;");
        addTrainer.setOnAction(e -> {
            hideQuickAdd();
            openAddTrainer();
        });

        Button addMember = new Button("Add Member");
        addMember.setGraphic(SvgUtil.loadSvg("/svg/icon-members.svg", 20, 20, "#000000"));
        addMember.setStyle("-fx-background-color: #AFAFAF; -fx-background-radius: 40px; "
                + "-fx-padding: 10px 18px; -fx-font-size: 14px; -fx-text-fill: #000000; -fx-cursor: hand;");
        addMember.setOnAction(e -> {
            hideQuickAdd();
            openAddMember();
        });

        VBox box = new VBox(8, addTrainer, addMember);
        box.setAlignment(Pos.BOTTOM_CENTER);
        return box;
    }

    private StackPane buildAddOverlay() {
        Region backdrop = new Region();
        backdrop.setStyle("-fx-background-color: rgba(0, 0, 0, 0.69); -fx-background-radius: 18px;");
        backdrop.setOnMouseClicked(e -> hideQuickAdd());

        StackPane overlay = new StackPane(backdrop, addPillsBox);
        StackPane.setAlignment(addPillsBox, Pos.BOTTOM_CENTER);
        StackPane.setMargin(addPillsBox, new Insets(0, 0, 92, 68));
        return overlay;
    }

    private void toggleQuickAdd() {
        boolean show = !addOverlay.isVisible();
        addOverlay.setVisible(show);
        addOverlay.setManaged(show);
        if (show) {
            Motion.enterUp(addPillsBox);
        }
    }

    private void hideQuickAdd() {
        addOverlay.setVisible(false);
        addOverlay.setManaged(false);
    }

    private void openAddMember() {
        hideQuickAdd();
        updateActiveNavStyles(NavTab.MEMBERS);
        MemberView mv = new MemberView(this::navigateTo, true);
        contentArea.getChildren().setAll(mv);
        Motion.enterUp(mv);
    }

    private void openAddTrainer() {
        hideQuickAdd();
        updateActiveNavStyles(NavTab.TRAINERS);
        TrainerView tv = new TrainerView(true);
        contentArea.getChildren().setAll(tv);
        Motion.enterUp(tv);
    }

    public void navigateTo(NavTab tab) {
        hideQuickAdd();
        updateActiveNavStyles(tab);

        Node view = switch (tab) {
            case HOME -> {
                if (dashboardView == null) {
                    dashboardView = new DashboardView(this::navigateTo);
                } else {
                    dashboardView.refresh();
                }
                yield dashboardView;
            }
            case MEMBERS -> new MemberView(this::navigateTo, false);
            case TRAINERS -> new TrainerView(false);
            case MEMBERSHIP -> buildComingSoon("Membership & Payments", "Step 6 will implement Membership plans, trainer selection, and payment processing.");
            case SETTINGS -> buildComingSoon("Settings", "Step 7 will implement Company settings, fees, VAT, currency, backup/restore, and password change.");
            case PROFILE -> buildComingSoonProfile();
        };

        contentArea.getChildren().setAll(view);
        Motion.enterUp(view);
    }

    private void updateActiveNavStyles(NavTab active) {
        setPillActive(homeBtn, active == NavTab.HOME);
        setPillActive(membersBtn, active == NavTab.MEMBERS);
        setPillActive(trainersBtn, active == NavTab.TRAINERS);
        setPillActive(membershipBtn, active == NavTab.MEMBERSHIP);

        settingsBtn.setStyle((active == NavTab.SETTINGS
                ? "-fx-background-color: #FFFFFF;"
                : "-fx-background-color: #0998FF;")
                + " -fx-background-radius: 123px; -fx-min-width: 54px; -fx-min-height: 54px; -fx-max-width: 54px; -fx-max-height: 54px; -fx-cursor: hand;");
        settingsBtn.setGraphic(SvgUtil.loadSvg("/svg/icon-settings.svg", 24, 24,
                active == NavTab.SETTINGS ? "#0998FF" : "#FFFFFF"));

        profileBtn.setStyle((active == NavTab.PROFILE
                ? "-fx-background-color: #FFFFFF;"
                : "-fx-background-color: #0998FF;")
                + " -fx-background-radius: 123px; -fx-min-width: 54px; -fx-min-height: 54px; -fx-max-width: 54px; -fx-max-height: 54px; -fx-cursor: hand;");
        profileBtn.setGraphic(SvgUtil.loadSvg("/svg/icon-members.svg", 24, 24,
                active == NavTab.PROFILE ? "#0998FF" : "#FFFFFF"));
    }

    private void setPillActive(Button btn, boolean isActive) {
        String[] meta = (String[]) btn.getUserData();
        String text = meta[0];
        String svgPath = meta[1];

        if (isActive) {
            btn.setText(text);
            btn.setGraphic(SvgUtil.loadSvg(svgPath, 20, 20, "#000000"));
            btn.setStyle("-fx-background-color: #FFFFFF; -fx-background-radius: 121px; "
                    + "-fx-text-fill: #000000; -fx-font-size: 13px; -fx-font-weight: 600; "
                    + "-fx-min-height: 50px; -fx-padding: 0 18px; -fx-cursor: hand;");
        } else {
            btn.setText("");
            btn.setGraphic(SvgUtil.loadSvg(svgPath, 22, 22, "#212121"));
            btn.setStyle("-fx-background-color: transparent; -fx-background-radius: 121px; "
                    + "-fx-min-width: 50px; -fx-min-height: 50px; -fx-max-width: 50px; -fx-max-height: 50px; -fx-cursor: hand;");
        }
    }

    private VBox buildComingSoon(String titleText, String descText) {
        Label title = new Label(titleText);
        title.getStyleClass().add("page-title");
        Label desc = new Label(descText);
        desc.getStyleClass().add("page-subtitle");
        desc.setWrapText(true);
        VBox card = new VBox(10, title, desc);
        card.getStyleClass().add("card");
        card.setMaxWidth(640);
        VBox wrap = new VBox(card);
        wrap.setAlignment(Pos.CENTER);
        wrap.setPadding(new Insets(24));
        return wrap;
    }

    private VBox buildComingSoonProfile() {
        User u = SessionManager.getCurrentUser();
        Label title = new Label(u != null ? u.getFullName() : "Profile");
        title.getStyleClass().add("page-title");
        Label sub = new Label(u != null ? "@" + u.getUsername() + " • " + u.getPosition() : "");
        sub.getStyleClass().add("page-subtitle");

        Button logoutBtn = new Button("Log out");
        logoutBtn.getStyleClass().add("btn-secondary");
        logoutBtn.setOnAction(e -> onLogout.run());

        VBox card = new VBox(12, title, sub, logoutBtn);
        card.getStyleClass().add("card");
        card.setMaxWidth(520);
        VBox wrap = new VBox(card);
        wrap.setAlignment(Pos.CENTER);
        wrap.setPadding(new Insets(24));
        return wrap;
    }
}
