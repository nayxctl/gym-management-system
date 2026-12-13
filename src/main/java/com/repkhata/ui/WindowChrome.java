package com.repkhata.ui;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/**
 * Custom undecorated window container with rounded corners, draggable titlebar,
 * Minimize / Maximize / Close controls, and responsive content area.
 */
public class WindowChrome extends BorderPane {
    private final Stage stage;
    private final HBox titleBar;
    private final Button maximizeBtn;

    public WindowChrome(Stage stage, String subtitle, boolean allowMaximize, Node content) {
        this.stage = stage;
        getStyleClass().add("app-window");

        Label brandLabel = new Label("RepKhata");
        brandLabel.getStyleClass().add("title-brand");

        VBox titleText = new VBox(2, brandLabel);
        if (subtitle != null && !subtitle.isBlank()) {
            Label subLabel = new Label(subtitle);
            subLabel.getStyleClass().add("title-subtitle");
            titleText.getChildren().add(subLabel);
        }

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button minBtn = new Button();
        minBtn.setGraphic(SvgUtil.loadSvg("/svg/icon-minimize.svg", 16, 16, "#161716"));
        minBtn.getStyleClass().add("win-btn");
        minBtn.setOnAction(e -> stage.setIconified(true));

        maximizeBtn = new Button("□");
        maximizeBtn.getStyleClass().add("win-btn");
        maximizeBtn.setVisible(allowMaximize);
        maximizeBtn.setManaged(allowMaximize);
        maximizeBtn.setOnAction(e -> toggleMaximize());

        Button closeBtn = new Button();
        closeBtn.setGraphic(SvgUtil.loadSvg("/svg/icon-close.svg", 16, 16, "#161716"));
        closeBtn.getStyleClass().addAll("win-btn", "win-btn-close");
        closeBtn.setOnAction(e -> stage.close());

        HBox controls = new HBox(8, minBtn, maximizeBtn, closeBtn);
        controls.setAlignment(Pos.CENTER_RIGHT);

        titleBar = new HBox(12, titleText, spacer, controls);
        titleBar.getStyleClass().add("title-bar");
        titleBar.setAlignment(Pos.CENTER_LEFT);

        ResizeHelper.makeDraggable(stage, titleBar, allowMaximize ? this::toggleMaximize : null);

        stage.maximizedProperty().addListener((obs, oldVal, isMax) -> updateMaximizedStyle(isMax || stage.isFullScreen()));
        stage.fullScreenProperty().addListener((obs, oldVal, isFs) -> updateMaximizedStyle(isFs || stage.isMaximized()));

        setTop(titleBar);
        setCenter(content);
    }

    private void toggleMaximize() {
        stage.setMaximized(!stage.isMaximized());
    }

    private void updateMaximizedStyle(boolean full) {
        if (full) {
            if (!getStyleClass().contains("app-window-maximized")) {
                getStyleClass().add("app-window-maximized");
            }
            maximizeBtn.setText("❐");
        } else {
            getStyleClass().remove("app-window-maximized");
            maximizeBtn.setText("□");
        }
    }
}
