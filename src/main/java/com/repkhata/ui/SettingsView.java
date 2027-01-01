package com.repkhata.ui;

import com.repkhata.db.MembershipDao;
import com.repkhata.db.SettingsDao;
import com.repkhata.db.SettingsDao.AppSettings;
import com.repkhata.model.Plan;
import com.repkhata.model.User;
import com.repkhata.util.SessionManager;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import javafx.stage.FileChooser;

import java.io.File;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Settings screen for company info/logo, membership fees, VAT, currency, backup/restore, and password change.
 */
public class SettingsView extends ScrollPane {
    private final SettingsDao settingsDao = new SettingsDao();
    private final MembershipDao membershipDao = new MembershipDao();

    private TextField companyNameField;
    private TextField companyPhoneField;
    private TextField companyAddressField;
    private TextField vatField;
    private TextField currencyField;
    private String logoPath;
    private ImageView logoPreview;
    private Label logoPathLabel;

    private List<Plan> plans;
    private final Map<String, TextField> planPriceFields = new HashMap<>();
    private Label generalStatusLabel;
    private Label securityStatusLabel;

    public SettingsView() {
        getStyleClass().add("scroll-pane-clean");
        setFitToWidth(true);
        setHbarPolicy(ScrollBarPolicy.NEVER);

        Text t1 = new Text("App");
        t1.setStyle("-fx-font-family: 'Google Sans Flex SemiBold'; -fx-font-size: 64px; -fx-fill: #000000;");
        Text t2 = new Text(" Settings");
        t2.setStyle("-fx-font-family: 'Google Sans Flex ExtraLight'; -fx-font-size: 64px; -fx-fill: #000000;");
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

        VBox leftCard = buildCompanyAndFeesCard();
        VBox rightCard = buildSecurityAndBackupCard();

        layout.add(leftCard, 0, 0);
        layout.add(rightCard, 1, 0);

        VBox root = new VBox(16, heading, layout);
        root.setPadding(new Insets(0, 48, 24, 43));
        setContent(root);

        loadData();
    }

    private VBox buildCompanyAndFeesCard() {
        Label secTitle = new Label("Company & Billing");
        secTitle.setStyle("-fx-font-family: 'Google Sans Flex'; -fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: #000000;");

        logoPreview = new ImageView();
        logoPreview.setFitWidth(56);
        logoPreview.setFitHeight(56);
        logoPreview.setPreserveRatio(true);

        StackPane logoBox = new StackPane(logoPreview);
        logoBox.setStyle("-fx-background-color: #FFFFFF; -fx-background-radius: 14px; "
                + "-fx-min-width: 64px; -fx-min-height: 64px;");

        logoPathLabel = new Label("No logo selected");
        logoPathLabel.setStyle("-fx-font-family: 'Google Sans Flex Light'; -fx-font-size: 12px; -fx-text-fill: #5C5C5C;");

        Button uploadLogoBtn = new Button("Upload Logo");
        uploadLogoBtn.setGraphic(SvgUtil.loadSvg("/svg/icon-upload.svg", 16, 16, "#000000"));
        uploadLogoBtn.setGraphicTextGap(6);
        uploadLogoBtn.setStyle("-fx-background-color: #DADADA; -fx-text-fill: #000000; -fx-background-radius: 30px; "
                + "-fx-font-family: 'Google Sans Flex'; -fx-font-size: 13px; -fx-padding: 8px 16px; -fx-cursor: hand;");
        uploadLogoBtn.setOnAction(e -> chooseLogo());

        HBox logoRow = new HBox(12, logoBox, new VBox(4, uploadLogoBtn, logoPathLabel));
        logoRow.setAlignment(Pos.CENTER_LEFT);

        companyNameField = pillField("Company name");
        companyPhoneField = pillField("Phone number");
        companyAddressField = pillField("Address");
        vatField = pillField("e.g. 5");
        currencyField = pillField("e.g. BDT");

        GridPane companyGrid = new GridPane();
        companyGrid.setHgap(12);
        companyGrid.setVgap(12);
        for (int i = 0; i < 2; i++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(50);
            cc.setHgrow(Priority.ALWAYS);
            companyGrid.getColumnConstraints().add(cc);
        }
        companyGrid.add(labeled("COMPANY NAME", companyNameField), 0, 0);
        companyGrid.add(labeled("PHONE NUMBER", companyPhoneField), 1, 0);
        companyGrid.add(labeled("ADDRESS", companyAddressField), 0, 1, 2, 1);
        companyGrid.add(labeled("VAT (%)", vatField), 0, 2);
        companyGrid.add(labeled("CURRENCY", currencyField), 1, 2);

        Label feesTitle = new Label("Membership Fees");
        feesTitle.setStyle("-fx-font-family: 'Google Sans Flex SemiBold'; -fx-font-size: 16px; -fx-text-fill: #000000;");

        GridPane feesGrid = new GridPane();
        feesGrid.setHgap(12);
        feesGrid.setVgap(12);
        for (int i = 0; i < 2; i++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(50);
            cc.setHgrow(Priority.ALWAYS);
            feesGrid.getColumnConstraints().add(cc);
        }

        List<String> planIds = List.of("MONTHLY-30", "QUARTERLY-90", "HALF-YEARLY-180", "YEARLY-365");
        for (int i = 0; i < planIds.size(); i++) {
            String pid = planIds.get(i);
            TextField tf = pillField("Price");
            planPriceFields.put(pid, tf);
            feesGrid.add(labeled(pid, tf), i % 2, i / 2);
        }

        generalStatusLabel = new Label();
        generalStatusLabel.setWrapText(true);

        Button saveBtn = new Button("Save Settings");
        saveBtn.getStyleClass().add("btn-primary");
        saveBtn.setPrefHeight(43);
        saveBtn.setOnAction(e -> saveAll());

        VBox card = new VBox(14, secTitle, logoRow, companyGrid, feesTitle, feesGrid, generalStatusLabel, saveBtn);
        card.setStyle("-fx-background-color: #F2F2F2; -fx-background-radius: 20px; "
                + "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.25), 11, 0, 0, 0); -fx-padding: 24px 27px;");
        return card;
    }

    private VBox buildSecurityAndBackupCard() {
        Label backupTitle = new Label("Backup & Restore");
        backupTitle.setStyle("-fx-font-family: 'Google Sans Flex'; -fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: #000000;");

        Button backupBtn = new Button("Back up Data (.sql)");
        backupBtn.getStyleClass().add("btn-primary");
        backupBtn.setPrefHeight(43);
        backupBtn.setMaxWidth(Double.MAX_VALUE);
        backupBtn.setOnAction(e -> handleBackup());

        Button restoreBtn = new Button("Restore Data (.sql)");
        restoreBtn.setStyle("-fx-background-color: #DADADA; -fx-text-fill: #000000; -fx-background-radius: 30px; "
                + "-fx-font-family: 'Google Sans Flex'; -fx-font-size: 14px; -fx-padding: 10px 20px; -fx-cursor: hand;");
        restoreBtn.setPrefHeight(43);
        restoreBtn.setMaxWidth(Double.MAX_VALUE);
        restoreBtn.setOnAction(e -> handleRestore());

        Label pwTitle = new Label("Change Password");
        pwTitle.setStyle("-fx-font-family: 'Google Sans Flex'; -fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: #000000; -fx-padding: 10 0 0 0;");

        PasswordField currentPw = new PasswordField();
        currentPw.setPromptText("Current password");
        currentPw.getStyleClass().add("pill-input-dadada");

        PasswordField newPw = new PasswordField();
        newPw.setPromptText("New password");
        newPw.getStyleClass().add("pill-input-dadada");

        PasswordField confirmPw = new PasswordField();
        confirmPw.setPromptText("Confirm new password");
        confirmPw.getStyleClass().add("pill-input-dadada");

        securityStatusLabel = new Label();
        securityStatusLabel.setWrapText(true);

        Button changePwBtn = new Button("Update Password");
        changePwBtn.getStyleClass().add("btn-primary");
        changePwBtn.setPrefHeight(43);
        changePwBtn.setMaxWidth(Double.MAX_VALUE);
        changePwBtn.setOnAction(e -> handleChangePassword(currentPw, newPw, confirmPw));

        VBox card = new VBox(12,
                backupTitle,
                backupBtn,
                restoreBtn,
                pwTitle,
                labeled("CURRENT PASSWORD", currentPw),
                labeled("NEW PASSWORD", newPw),
                labeled("CONFIRM PASSWORD", confirmPw),
                securityStatusLabel,
                changePwBtn
        );
        card.setStyle("-fx-background-color: #F2F2F2; -fx-background-radius: 20px; "
                + "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.25), 11, 0, 0, 0); -fx-padding: 24px 27px;");
        return card;
    }

    private void loadData() {
        try {
            AppSettings s = settingsDao.loadSettings();
            companyNameField.setText(s.companyName());
            companyPhoneField.setText(s.companyPhone());
            companyAddressField.setText(s.companyAddress());
            vatField.setText(s.vatPercent() != null ? s.vatPercent().stripTrailingZeros().toPlainString() : "0");
            currencyField.setText(s.currency());
            logoPath = s.companyLogoPath();
            updateLogoPreview();

            plans = membershipDao.findAllPlans();
            for (Plan p : plans) {
                TextField tf = planPriceFields.get(p.getPlanId());
                if (tf != null) {
                    tf.setText(p.getPrice().stripTrailingZeros().toPlainString());
                }
            }
        } catch (SQLException e) {
            generalStatusLabel.setText("Error loading settings: " + e.getMessage());
            generalStatusLabel.getStyleClass().add("auth-error");
        }
    }

    private void chooseLogo() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Select Company Logo");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Images", "*.png", "*.jpg", "*.jpeg", "*.gif"));
        File file = fc.showOpenDialog(getScene().getWindow());
        if (file != null) {
            logoPath = file.getAbsolutePath();
            updateLogoPreview();
        }
    }

    private void updateLogoPreview() {
        if (logoPath != null && !logoPath.isBlank()) {
            File f = new File(logoPath);
            if (f.exists()) {
                logoPreview.setImage(new Image(f.toURI().toString()));
                logoPathLabel.setText(f.getName());
                return;
            }
        }
        logoPreview.setImage(null);
        logoPathLabel.setText("No logo selected");
    }

    private void saveAll() {
        generalStatusLabel.getStyleClass().removeAll("auth-error", "auth-success");
        try {
            BigDecimal vat = new BigDecimal(vatField.getText().trim());
            if (vat.compareTo(BigDecimal.ZERO) < 0) {
                generalStatusLabel.setText("VAT percentage cannot be negative.");
                generalStatusLabel.getStyleClass().add("auth-error");
                return;
            }
            for (Plan p : plans) {
                TextField tf = planPriceFields.get(p.getPlanId());
                if (tf != null) {
                    BigDecimal price = new BigDecimal(tf.getText().trim());
                    if (price.compareTo(BigDecimal.ZERO) < 0) {
                        generalStatusLabel.setText("Plan prices cannot be negative.");
                        generalStatusLabel.getStyleClass().add("auth-error");
                        return;
                    }
                    p.setPrice(price);
                }
            }

            AppSettings updated = new AppSettings(
                    companyNameField.getText().trim(),
                    companyPhoneField.getText().trim(),
                    companyAddressField.getText().trim(),
                    logoPath,
                    vat,
                    currencyField.getText().trim().isEmpty() ? "BDT" : currencyField.getText().trim()
            );
            settingsDao.saveSettings(updated, plans);
            generalStatusLabel.setText("Settings and membership fees saved!");
            generalStatusLabel.getStyleClass().add("auth-success");
        } catch (Exception ex) {
            generalStatusLabel.setText("Failed to save settings: " + ex.getMessage());
            generalStatusLabel.getStyleClass().add("auth-error");
        }
    }

    private void handleBackup() {
        securityStatusLabel.getStyleClass().removeAll("auth-error", "auth-success");
        FileChooser fc = new FileChooser();
        fc.setTitle("Save Database Backup");
        fc.setInitialFileName("repkhata-backup.sql");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("SQL Backup", "*.sql"));
        File file = fc.showSaveDialog(getScene().getWindow());
        if (file == null) {
            return;
        }
        try {
            settingsDao.backupToFile(Path.of(file.getAbsolutePath()));
            securityStatusLabel.setText("Backup saved to " + file.getName());
            securityStatusLabel.getStyleClass().add("auth-success");
        } catch (Exception ex) {
            securityStatusLabel.setText("Backup failed: " + ex.getMessage());
            securityStatusLabel.getStyleClass().add("auth-error");
        }
    }

    private void handleRestore() {
        securityStatusLabel.getStyleClass().removeAll("auth-error", "auth-success");
        FileChooser fc = new FileChooser();
        fc.setTitle("Restore Database Backup");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("SQL Backup", "*.sql"));
        File file = fc.showOpenDialog(getScene().getWindow());
        if (file == null) {
            return;
        }
        try {
            settingsDao.restoreFromFile(Path.of(file.getAbsolutePath()));
            loadData();
            securityStatusLabel.setText("Database restored from " + file.getName());
            securityStatusLabel.getStyleClass().add("auth-success");
        } catch (Exception ex) {
            securityStatusLabel.setText("Restore failed: " + ex.getMessage());
            securityStatusLabel.getStyleClass().add("auth-error");
        }
    }

    private void handleChangePassword(PasswordField currentPw, PasswordField newPw, PasswordField confirmPw) {
        securityStatusLabel.getStyleClass().removeAll("auth-error", "auth-success");
        User u = SessionManager.getCurrentUser();
        if (u == null) {
            return;
        }
        String cur = currentPw.getText() != null ? currentPw.getText() : "";
        String nw = newPw.getText() != null ? newPw.getText() : "";
        String cf = confirmPw.getText() != null ? confirmPw.getText() : "";

        if (cur.isEmpty() || nw.length() < 4) {
            securityStatusLabel.setText("Enter current password and a new password (min 4 chars).");
            securityStatusLabel.getStyleClass().add("auth-error");
            return;
        }
        if (!nw.equals(cf)) {
            securityStatusLabel.setText("New passwords do not match.");
            securityStatusLabel.getStyleClass().add("auth-error");
            return;
        }

        try {
            boolean ok = settingsDao.changePassword(u.getId(), cur, nw);
            if (ok) {
                currentPw.clear();
                newPw.clear();
                confirmPw.clear();
                securityStatusLabel.setText("Password updated successfully!");
                securityStatusLabel.getStyleClass().add("auth-success");
            } else {
                securityStatusLabel.setText("Current password is incorrect.");
                securityStatusLabel.getStyleClass().add("auth-error");
            }
        } catch (SQLException ex) {
            securityStatusLabel.setText("Error updating password: " + ex.getMessage());
            securityStatusLabel.getStyleClass().add("auth-error");
        }
    }

    private VBox labeled(String labelText, javafx.scene.Node field) {
        Label lbl = new Label(labelText);
        lbl.getStyleClass().add("field-label-upper");
        lbl.setPadding(new Insets(0, 0, 0, 12));
        return new VBox(4, lbl, field);
    }

    private TextField pillField(String prompt) {
        TextField tf = new TextField();
        tf.setPromptText(prompt);
        tf.getStyleClass().add("pill-input-dadada");
        return tf;
    }
}
