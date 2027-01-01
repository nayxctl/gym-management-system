package com.repkhata;

import com.repkhata.db.DatabaseManager;
import com.repkhata.model.User;
import com.repkhata.ui.AuthView;
import com.repkhata.ui.MainShell;
import com.repkhata.ui.Motion;
import com.repkhata.ui.ResizeHelper;
import com.repkhata.ui.WindowChrome;
import com.repkhata.util.SessionManager;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

import java.io.InputStream;
import java.util.List;

/**
 * Main JavaFX entry point for RepKhata.
 */
public class App extends Application {

    private static final List<String> BUNDLED_FONTS = List.of(
            "/fonts/GoogleSansFlex-Thin.ttf",
            "/fonts/GoogleSansFlex-ExtraLight.ttf",
            "/fonts/GoogleSansFlex-Light.ttf",
            "/fonts/GoogleSansFlex-Regular.ttf",
            "/fonts/GoogleSansFlex-SemiBold.ttf",
            "/fonts/GoogleSansFlex-Bold.ttf",
            "/fonts/MaterialSymbolsRounded.ttf"
    );

    private Stage primaryStage;

    @Override
    public void start(Stage stage) {
        this.primaryStage = stage;
        loadBundledFonts();
        DatabaseManager.initialize();

        stage.initStyle(StageStyle.TRANSPARENT);
        stage.setTitle("RepKhata");

        showAuthStage();
        stage.show();
    }

    private void showAuthStage() {
        primaryStage.setMaximized(false);
        primaryStage.setMinWidth(348);
        primaryStage.setMinHeight(500);

        AuthView authView = new AuthView(
                this::showMainApp,
                () -> {
                    if (!primaryStage.isMaximized()) {
                        primaryStage.setWidth(380);
                        primaryStage.setHeight(560);
                    }
                },
                () -> {
                    if (!primaryStage.isMaximized()) {
                        primaryStage.setWidth(380);
                        primaryStage.setHeight(710);
                    }
                }
        );

        WindowChrome chrome = new WindowChrome(primaryStage, null, false, authView);
        applyScene(chrome, 380, 560);
        primaryStage.centerOnScreen();
    }

    private void showMainApp(User user) {
        primaryStage.setMinWidth(960);
        primaryStage.setMinHeight(640);

        MainShell shell = new MainShell(() -> {
            SessionManager.clear();
            showAuthStage();
        });

        WindowChrome chrome = new WindowChrome(primaryStage, "Gym Management System", true, shell);
        applyScene(chrome, 1280, 800);
        primaryStage.centerOnScreen();
        Motion.enterUp(shell);
    }

    private void applyScene(WindowChrome root, double width, double height) {
        Scene scene = new Scene(root, width, height);
        scene.setFill(Color.TRANSPARENT);
        var cssUrl = getClass().getResource("/styles/app.css");
        if (cssUrl != null) {
            scene.getStylesheets().add(cssUrl.toExternalForm());
        }
        primaryStage.setScene(scene);
        ResizeHelper.addResizeListener(primaryStage);
    }

    private void loadBundledFonts() {
        for (String path : BUNDLED_FONTS) {
            try (InputStream in = getClass().getResourceAsStream(path)) {
                if (in != null) {
                    Font.loadFont(in, 14);
                }
            } catch (Exception ignored) {
            }
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
