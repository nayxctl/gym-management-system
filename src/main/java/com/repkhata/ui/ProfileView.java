package com.repkhata.ui;

import com.repkhata.model.User;
import com.repkhata.util.SessionManager;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;

/**
 * User Profile screen showing manager account details and Log out button.
 */
public class ProfileView extends ScrollPane {

    public ProfileView(Runnable onLogout) {
        getStyleClass().add("scroll-pane-clean");
        setFitToWidth(true);
        setHbarPolicy(ScrollBarPolicy.NEVER);

        User user = SessionManager.getCurrentUser();

        Text t1 = new Text("Manager ");
        t1.setStyle("-fx-font-size: 48px; -fx-font-weight: 700; -fx-fill: #000000;");
        Text t2 = new Text("Profile");
        t2.setStyle("-fx-font-size: 48px; -fx-font-weight: 200; -fx-fill: #000000;");
        TextFlow heading = new TextFlow(t1, t2);

        StackPane avatar = new StackPane(SvgUtil.loadSvg("/svg/icon-members.svg", 44, 44, "#FFFFFF"));
        avatar.setStyle("-fx-background-color: #0998FF; -fx-background-radius: 999px; "
                + "-fx-min-width: 88px; -fx-min-height: 88px; -fx-max-width: 88px; -fx-max-height: 88px;");

        String fullName = user != null ? nvl(user.getFullName()) : "Manager";
        String username = user != null ? "@" + nvl(user.getUsername()) : "@manager";
        String position = user != null ? nvl(user.getPosition()) : "Manager";
        String company = user != null ? nvl(user.getCompany()) : "RepKhata Gym";

        Label nameLbl = new Label(fullName);
        nameLbl.setStyle("-fx-font-size: 26px; -fx-font-weight: 700; -fx-text-fill: #000000;");
        Label roleLbl = new Label(username + "  •  " + position + " at " + company);
        roleLbl.setStyle("-fx-font-size: 14px; -fx-text-fill: #5C5C5C;");

        Button logoutBtn = new Button("Log out");
        logoutBtn.setStyle("-fx-background-color: #FF0000; -fx-text-fill: #FFFFFF; -fx-background-radius: 17px; "
                + "-fx-font-size: 14px; -fx-font-weight: 600; -fx-padding: 10px 24px; -fx-cursor: hand;");
        logoutBtn.setOnAction(e -> onLogout.run());

        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);

        HBox topProfile = new HBox(18, avatar, new VBox(4, nameLbl, roleLbl), sp, logoutBtn);
        topProfile.setAlignment(Pos.CENTER_LEFT);

        GridPane details = new GridPane();
        details.setHgap(18);
        details.setVgap(14);
        for (int i = 0; i < 2; i++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(50);
            cc.setHgrow(Priority.ALWAYS);
            details.getColumnConstraints().add(cc);
        }

        details.add(infoTile("FULL NAME", fullName), 0, 0);
        details.add(infoTile("USERNAME", user != null ? nvl(user.getUsername()) : "-"), 1, 0);
        details.add(infoTile("EMAIL", user != null ? nvl(user.getEmail()) : "-"), 0, 1);
        details.add(infoTile("PHONE NUMBER", user != null ? nvl(user.getPhone()) : "-"), 1, 1);
        details.add(infoTile("COMPANY", company), 0, 2);
        details.add(infoTile("POSITION IN COMPANY", position), 1, 2);

        VBox card = new VBox(22, topProfile, details);
        card.setStyle("-fx-background-color: #F2F2F2; -fx-background-radius: 20px; "
                + "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.18), 14, 0, 0, 2); -fx-padding: 28px;");
        card.setMaxWidth(900);

        VBox root = new VBox(18, heading, card);
        root.setPadding(new Insets(10, 42, 24, 42));
        setContent(root);
    }

    private VBox infoTile(String label, String value) {
        Label k = new Label(label);
        k.setStyle("-fx-font-size: 10px; -fx-font-weight: 600; -fx-text-fill: #5C5C5C;");
        Label v = new Label(value);
        v.setStyle("-fx-font-size: 15px; -fx-font-weight: 600; -fx-text-fill: #000000;");
        VBox box = new VBox(4, k, v);
        box.setStyle("-fx-background-color: #FFFFFF; -fx-background-radius: 14px; -fx-padding: 14px 18px;");
        return box;
    }

    private String nvl(String s) {
        return (s == null || s.isBlank()) ? "-" : s;
    }
}
