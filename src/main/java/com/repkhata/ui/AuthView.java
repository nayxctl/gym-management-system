package com.repkhata.ui;

import com.repkhata.db.DatabaseManager;
import com.repkhata.db.UserDao;
import com.repkhata.model.User;
import com.repkhata.util.SessionManager;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.sql.SQLException;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Provides the Login and Sign Up screens matching the RepKhata Figma design.
 */
public class AuthView extends StackPane {
    private final UserDao userDao = new UserDao();
    private final Consumer<User> onAuthenticated;
    private final Runnable onSwitchToSignUpSize;
    private final Runnable onSwitchToLoginSize;

    public AuthView(
            Consumer<User> onAuthenticated,
            Runnable onSwitchToLoginSize,
            Runnable onSwitchToSignUpSize
    ) {
        this.onAuthenticated = onAuthenticated;
        this.onSwitchToLoginSize = onSwitchToLoginSize;
        this.onSwitchToSignUpSize = onSwitchToSignUpSize;

        VBox.setVgrow(this, Priority.ALWAYS);
        showLogin(null);
    }

    public void showLogin(String infoMessage) {
        if (onSwitchToLoginSize != null) {
            onSwitchToLoginSize.run();
        }

        Label heading = new Label("Sign in with your account");
        heading.getStyleClass().add("auth-heading");

        TextField usernameField = new TextField();
        usernameField.setPromptText("Username");
        usernameField.getStyleClass().add("input-field");

        PasswordField passwordField = new PasswordField();
        passwordField.setPromptText("Password");
        passwordField.getStyleClass().add("input-field");

        Label statusLabel = new Label();
        statusLabel.setWrapText(true);
        if (infoMessage != null && !infoMessage.isBlank()) {
            statusLabel.setText(infoMessage);
            statusLabel.getStyleClass().add("auth-success");
        } else if (!DatabaseManager.isConnected()) {
            statusLabel.setText("Database offline: " + DatabaseManager.getLastError());
            statusLabel.getStyleClass().add("auth-error");
        }

        Button loginBtn = new Button("Login");
        loginBtn.getStyleClass().add("btn-primary");
        loginBtn.setMaxWidth(Double.MAX_VALUE);
        loginBtn.setDefaultButton(true);

        Runnable doLogin = () -> {
            statusLabel.getStyleClass().removeAll("auth-error", "auth-success");
            String username = usernameField.getText() != null ? usernameField.getText().trim() : "";
            String password = passwordField.getText() != null ? passwordField.getText() : "";
            if (username.isEmpty() || password.isEmpty()) {
                statusLabel.setText("Please enter both username and password.");
                statusLabel.getStyleClass().add("auth-error");
                return;
            }
            try {
                Optional<User> userOpt = userDao.authenticate(username, password);
                if (userOpt.isPresent()) {
                    SessionManager.setCurrentUser(userOpt.get());
                    onAuthenticated.accept(userOpt.get());
                } else {
                    statusLabel.setText("Invalid username or password.");
                    statusLabel.getStyleClass().add("auth-error");
                }
            } catch (SQLException ex) {
                statusLabel.setText("Database error: " + ex.getMessage());
                statusLabel.getStyleClass().add("auth-error");
            }
        };

        loginBtn.setOnAction(e -> doLogin.run());
        passwordField.setOnAction(e -> doLogin.run());

        Label noAccountLabel = new Label("No account?");
        noAccountLabel.getStyleClass().add("auth-muted");
        Hyperlink createAccountLink = new Hyperlink("Create a new account");
        createAccountLink.getStyleClass().add("auth-link");
        createAccountLink.setOnAction(e -> showSignUp());

        HBox switchRow = new HBox(4, noAccountLabel, createAccountLink);
        switchRow.setAlignment(Pos.CENTER);

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        Hyperlink termsLink = new Hyperlink("Terms and Condition");
        termsLink.getStyleClass().add("auth-link");
        termsLink.setOnAction(e -> showLegalDialog("Terms and Conditions",
                "RepKhata Gym Management System is provided for local gym operations. "
                        + "Managers are responsible for safeguarding member records and database backups."));

        Hyperlink privacyLink = new Hyperlink("Privacy Policy");
        privacyLink.getStyleClass().add("auth-link");
        privacyLink.setOnAction(e -> showLegalDialog("Privacy Policy",
                "All member, trainer, and payment records are stored locally in your configured MySQL database. "
                        + "Full card numbers are never stored."));

        VBox footerLinks = new VBox(4, termsLink, privacyLink);
        footerLinks.setAlignment(Pos.CENTER_LEFT);

        VBox form = new VBox(12,
                heading,
                usernameField,
                passwordField,
                statusLabel,
                loginBtn,
                switchRow,
                spacer,
                footerLinks
        );
        form.setMaxWidth(340);
        form.setPadding(new Insets(20, 24, 20, 24));
        form.setFillWidth(true);

        VBox container = new VBox(form);
        container.setAlignment(Pos.CENTER);
        VBox.setVgrow(form, Priority.ALWAYS);

        getChildren().setAll(container);
        Motion.enterUp(form);
    }

    public void showSignUp() {
        if (onSwitchToSignUpSize != null) {
            onSwitchToSignUpSize.run();
        }

        Label heading = new Label("Create a new account");
        heading.getStyleClass().add("auth-heading");

        TextField usernameField = new TextField();
        usernameField.setPromptText("Username");
        usernameField.getStyleClass().add("input-field");

        PasswordField passwordField = new PasswordField();
        passwordField.setPromptText("Password");
        passwordField.getStyleClass().add("input-field");

        PasswordField confirmField = new PasswordField();
        confirmField.setPromptText("Confirm Password");
        confirmField.getStyleClass().add("input-field");

        TextField fullNameField = new TextField();
        fullNameField.setPromptText("Full Name");
        fullNameField.getStyleClass().add("input-field");

        DatePicker dobPicker = new DatePicker();
        dobPicker.setPromptText("Date of birth");
        dobPicker.getStyleClass().add("input-field");
        dobPicker.setMaxWidth(Double.MAX_VALUE);

        TextField emailField = new TextField();
        emailField.setPromptText("Email");
        emailField.getStyleClass().add("input-field");

        TextField addressField = new TextField();
        addressField.setPromptText("Address");
        addressField.getStyleClass().add("input-field");

        TextField phoneField = new TextField();
        phoneField.setPromptText("Phone Number");
        phoneField.getStyleClass().add("input-field");

        CheckBox termsCheck = new CheckBox("I read and agree with Terms of Condition and Privacy Policy");
        termsCheck.getStyleClass().add("auth-checkbox");
        termsCheck.setWrapText(true);

        Label statusLabel = new Label();
        statusLabel.setWrapText(true);

        Button signUpBtn = new Button("Sign up");
        signUpBtn.getStyleClass().add("btn-primary");
        signUpBtn.setMaxWidth(Double.MAX_VALUE);
        signUpBtn.setDefaultButton(true);

        signUpBtn.setOnAction(e -> {
            statusLabel.getStyleClass().removeAll("auth-error", "auth-success");
            String username = textOf(usernameField);
            String pass = passwordField.getText() != null ? passwordField.getText() : "";
            String confirm = confirmField.getText() != null ? confirmField.getText() : "";
            String fullName = textOf(fullNameField);

            if (username.isEmpty() || pass.isEmpty() || fullName.isEmpty()) {
                statusLabel.setText("Username, password, and full name are required.");
                statusLabel.getStyleClass().add("auth-error");
                return;
            }
            if (pass.length() < 4) {
                statusLabel.setText("Password must be at least 4 characters.");
                statusLabel.getStyleClass().add("auth-error");
                return;
            }
            if (!pass.equals(confirm)) {
                statusLabel.setText("Passwords do not match.");
                statusLabel.getStyleClass().add("auth-error");
                return;
            }
            if (!termsCheck.isSelected()) {
                statusLabel.setText("Please agree to the Terms and Privacy Policy.");
                statusLabel.getStyleClass().add("auth-error");
                return;
            }

            try {
                if (userDao.findByUsername(username).isPresent()) {
                    statusLabel.setText("Username is already taken.");
                    statusLabel.getStyleClass().add("auth-error");
                    return;
                }
                userDao.register(
                        username,
                        pass,
                        fullName,
                        dobPicker.getValue(),
                        textOf(emailField),
                        textOf(addressField),
                        textOf(phoneField)
                );
                showLogin("Account created! You can now sign in.");
            } catch (SQLException ex) {
                statusLabel.setText("Database error: " + ex.getMessage());
                statusLabel.getStyleClass().add("auth-error");
            }
        });

        Label haveAccount = new Label("Already have an account?");
        haveAccount.getStyleClass().add("auth-muted");
        Hyperlink loginLink = new Hyperlink("Sign in");
        loginLink.getStyleClass().add("auth-link");
        loginLink.setOnAction(e -> showLogin(null));

        HBox switchRow = new HBox(4, haveAccount, loginLink);
        switchRow.setAlignment(Pos.CENTER);

        VBox form = new VBox(9,
                heading,
                usernameField,
                passwordField,
                confirmField,
                fullNameField,
                dobPicker,
                emailField,
                addressField,
                phoneField,
                termsCheck,
                statusLabel,
                signUpBtn,
                switchRow
        );
        form.setMaxWidth(340);
        form.setPadding(new Insets(12, 24, 20, 24));
        form.setFillWidth(true);

        ScrollPane scrollPane = new ScrollPane(form);
        scrollPane.setFitToWidth(true);
        scrollPane.getStyleClass().add("scroll-pane-clean");
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);

        getChildren().setAll(scrollPane);
        Motion.enterUp(form);
    }

    private String textOf(TextField tf) {
        return tf.getText() != null ? tf.getText().trim() : "";
    }

    private void showLegalDialog(String title, String body) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(title);
        alert.setContentText(body);
        alert.showAndWait();
    }
}
