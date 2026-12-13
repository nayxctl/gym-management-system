package com.repkhata.ui;

import com.repkhata.db.MemberDao;
import com.repkhata.model.Member;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.Consumer;

/**
 * Members table + Add/Edit Member Info screen matching Figma (#19:29, #28:751) and CONTEXT.md.
 */
public class MemberView extends StackPane {
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd-MMM-yyyy");
    private final MemberDao memberDao = new MemberDao();
    private final Consumer<MainShell.NavTab> onNavigate;

    private TableView<Member> table;
    private TextField searchField;
    private ComboBox<String> statusFilter;
    private Label feedbackLabel;

    public MemberView(Consumer<MainShell.NavTab> onNavigate, boolean startInAddMode) {
        this.onNavigate = onNavigate;
        VBox.setVgrow(this, Priority.ALWAYS);
        if (startInAddMode) {
            showMemberForm(null);
        } else {
            showTable();
        }
    }

    public void showTable() {
        Text boldPart = new Text("Member ");
        boldPart.setStyle("-fx-font-size: 48px; -fx-font-weight: 700; -fx-fill: #000000;");
        Text lightPart = new Text("Table");
        lightPart.setStyle("-fx-font-size: 48px; -fx-font-weight: 200; -fx-fill: #000000;");
        TextFlow title = new TextFlow(boldPart, lightPart);

        searchField = new TextField();
        searchField.setPromptText("Search by Member ID, name, or phone...");
        searchField.setStyle("-fx-background-color: #FFFFFF; -fx-background-radius: 30px; "
                + "-fx-padding: 10px 18px; -fx-font-size: 13px; -fx-min-width: 260px;");
        searchField.textProperty().addListener((obs, o, n) -> loadMembers());

        statusFilter = new ComboBox<>(FXCollections.observableArrayList("All", "Active", "Expired"));
        statusFilter.setValue("All");
        statusFilter.setStyle("-fx-background-color: #FFFFFF; -fx-background-radius: 30px; -fx-padding: 4px 10px;");
        statusFilter.setOnAction(e -> loadMembers());

        Button addBtn = new Button("+ Add Member");
        addBtn.getStyleClass().add("btn-primary");
        addBtn.setOnAction(e -> showMemberForm(null));

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox toolbar = new HBox(12, title, spacer, searchField, statusFilter, addBtn);
        toolbar.setAlignment(Pos.CENTER_LEFT);

        feedbackLabel = new Label();
        feedbackLabel.setWrapText(true);

        table = buildTable();
        VBox.setVgrow(table, Priority.ALWAYS);

        VBox tableCard = new VBox(table);
        tableCard.setStyle("-fx-background-color: #F2F2F2; -fx-background-radius: 20px; "
                + "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.18), 14, 0, 0, 2); -fx-padding: 14px;");
        VBox.setVgrow(tableCard, Priority.ALWAYS);

        VBox container = new VBox(14, toolbar, feedbackLabel, tableCard);
        container.setPadding(new Insets(10, 42, 16, 42));
        getChildren().setAll(container);
        Motion.enterUp(container);
        loadMembers();
    }

    private TableView<Member> buildTable() {
        TableView<Member> tv = new TableView<>();
        tv.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tv.setStyle("-fx-background-color: transparent; -fx-border-color: transparent;");

        tv.setRowFactory(t -> {
            TableRow<Member> row = new TableRow<>();
            row.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !row.isEmpty()) {
                    showMemberForm(row.getItem());
                }
            });
            return row;
        });

        tv.getColumns().addAll(
                col("Member ID", m -> m.getMemberCode(), 90),
                col("Name", m -> m.getName(), 140),
                col("Gender", m -> nvl(m.getGender()), 70),
                col("DOB", m -> m.getDateOfBirth() != null ? m.getDateOfBirth().format(DATE_FMT) : "-", 95),
                col("Phone", m -> nvl(m.getPhone()), 115),
                col("Blood", m -> nvl(m.getBloodGroup()), 60),
                col("Height", m -> nvl(m.getHeight()), 65),
                col("Weight", m -> nvl(m.getWeight()), 70),
                col("Shift", m -> nvl(m.getShift()), 85),
                col("Joined", m -> m.getJoiningDate() != null ? m.getJoiningDate().format(DATE_FMT) : "-", 95),
                col("Plan ID", m -> m.getPlanId() != null ? m.getPlanId() : "-", 110),
                col("Trainer", m -> m.getTrainerName() != null ? m.getTrainerName() : "-", 105),
                col("Expiry", m -> m.getExpiryDate() != null ? m.getExpiryDate().format(DATE_FMT) : "-", 95),
                statusCol(),
                actionsCol()
        );
        return tv;
    }

    private TableColumn<Member, String> col(String header, java.util.function.Function<Member, String> extractor, double minW) {
        TableColumn<Member, String> c = new TableColumn<>(header);
        c.setMinWidth(minW);
        c.setCellValueFactory(cell -> new SimpleStringProperty(extractor.apply(cell.getValue())));
        return c;
    }

    private TableColumn<Member, String> statusCol() {
        TableColumn<Member, String> c = new TableColumn<>("Status");
        c.setMinWidth(82);
        c.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getStatus()));
        c.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    setText(null);
                } else {
                    Label badge = new Label(item);
                    badge.getStyleClass().add("Active".equals(item) ? "badge-ok" : "badge-danger");
                    setGraphic(badge);
                    setText(null);
                }
            }
        });
        return c;
    }

    private TableColumn<Member, Void> actionsCol() {
        TableColumn<Member, Void> c = new TableColumn<>("Actions");
        c.setMinWidth(130);
        c.setCellFactory(col -> new TableCell<>() {
            private final Button editBtn = new Button("Info");
            private final Button delBtn = new Button("Del");
            private final HBox box = new HBox(6, editBtn, delBtn);

            {
                editBtn.setStyle("-fx-background-color: #00C8FF; -fx-text-fill: #FFFFFF; -fx-background-radius: 12px; -fx-font-size: 11px; -fx-padding: 4px 10px; -fx-cursor: hand;");
                delBtn.setStyle("-fx-background-color: #E6E6E6; -fx-text-fill: #FF0000; -fx-background-radius: 12px; -fx-font-size: 11px; -fx-padding: 4px 10px; -fx-cursor: hand;");
                box.setAlignment(Pos.CENTER_LEFT);

                editBtn.setOnAction(e -> {
                    Member m = getTableView().getItems().get(getIndex());
                    showMemberForm(m);
                });
                delBtn.setOnAction(e -> {
                    Member m = getTableView().getItems().get(getIndex());
                    confirmDelete(m);
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : box);
            }
        });
        return c;
    }

    private void loadMembers() {
        try {
            String query = searchField != null ? searchField.getText() : "";
            String filter = statusFilter != null ? statusFilter.getValue() : "All";
            List<Member> all = memberDao.findAll(query);
            List<Member> filtered = all.stream()
                    .filter(m -> "All".equals(filter) || filter.equalsIgnoreCase(m.getStatus()))
                    .toList();
            table.setItems(FXCollections.observableArrayList(filtered));
            feedbackLabel.setText("");
        } catch (SQLException e) {
            feedbackLabel.setText("Error loading members: " + e.getMessage());
            feedbackLabel.getStyleClass().add("auth-error");
        }
    }

    private void confirmDelete(Member m) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete member " + m.getName() + " (" + m.getMemberCode() + ")? This will also remove their payment history.",
                ButtonType.YES, ButtonType.NO);
        alert.setHeaderText("Confirm Delete");
        alert.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.YES) {
                try {
                    memberDao.delete(m.getId());
                    loadMembers();
                } catch (SQLException e) {
                    feedbackLabel.setText("Failed to delete member: " + e.getMessage());
                    feedbackLabel.getStyleClass().add("auth-error");
                }
            }
        });
    }

    public void showMemberForm(Member existing) {
        boolean isEdit = existing != null;

        Text t1 = new Text(isEdit ? "Member " : "Add ");
        t1.setStyle("-fx-font-size: 46px; -fx-font-weight: 700; -fx-fill: #000000;");
        Text t2 = new Text(isEdit ? "Info" : "Member");
        t2.setStyle("-fx-font-size: 46px; -fx-font-weight: 200; -fx-fill: #000000;");
        TextFlow heading = new TextFlow(t1, t2);

        Button backBtn = new Button("← Back to Table");
        backBtn.getStyleClass().add("btn-secondary");
        backBtn.setOnAction(e -> showTable());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox header = new HBox(12, heading, spacer, backBtn);
        header.setAlignment(Pos.CENTER_LEFT);

        String memberCode;
        if (isEdit) {
            memberCode = existing.getMemberCode();
        } else {
            try {
                memberCode = memberDao.generateNextMemberCode();
            } catch (SQLException e) {
                memberCode = "M00001";
            }
        }

        TextField idField = pillField("Auto-generated", memberCode);
        idField.setEditable(false);

        TextField nameField = pillField("Full name", isEdit ? existing.getName() : "");
        ComboBox<String> genderBox = pillCombo(List.of("Male", "Female", "Other"), isEdit ? existing.getGender() : "Male");
        DatePicker dobPicker = pillDate(isEdit ? existing.getDateOfBirth() : null);
        TextField phoneField = pillField("+880 1...", isEdit ? existing.getPhone() : "");
        ComboBox<String> bloodBox = pillCombo(List.of("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-"),
                isEdit && existing.getBloodGroup() != null ? existing.getBloodGroup() : "O+");
        TextField heightField = pillField("e.g. 5'8\"", isEdit ? nvlEmpty(existing.getHeight()) : "");
        TextField weightField = pillField("e.g. 70 kg", isEdit ? nvlEmpty(existing.getWeight()) : "");
        ComboBox<String> shiftBox = pillCombo(List.of("Morning", "Afternoon", "Evening", "Night"),
                isEdit && existing.getShift() != null ? existing.getShift() : "Morning");
        DatePicker joinPicker = pillDate(isEdit && existing.getJoiningDate() != null ? existing.getJoiningDate() : LocalDate.now());

        GridPane grid = new GridPane();
        grid.setHgap(18);
        grid.setVgap(14);
        for (int i = 0; i < 3; i++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(100.0 / 3.0);
            cc.setHgrow(Priority.ALWAYS);
            grid.getColumnConstraints().add(cc);
        }

        grid.add(labeled("MEMBER ID", idField), 0, 0);
        grid.add(labeled("NAME *", nameField), 1, 0);
        grid.add(labeled("GENDER *", genderBox), 2, 0);

        grid.add(labeled("DATE OF BIRTH", dobPicker), 0, 1);
        grid.add(labeled("PHONE NUMBER *", phoneField), 1, 1);
        grid.add(labeled("BLOOD GROUP", bloodBox), 2, 1);

        grid.add(labeled("HEIGHT", heightField), 0, 2);
        grid.add(labeled("WEIGHT", weightField), 1, 2);
        grid.add(labeled("SHIFT *", shiftBox), 2, 2);

        grid.add(labeled("JOINING DATE *", joinPicker), 0, 3);

        VBox membershipSummary = new VBox(8);
        if (isEdit) {
            Label mTitle = new Label("Current Membership Summary");
            mTitle.setStyle("-fx-font-size: 14px; -fx-font-weight: 700; -fx-text-fill: #000000;");
            String planTxt = existing.getPlanId() != null ? existing.getPlanId() : "None";
            String trainerTxt = existing.getTrainerName() != null ? existing.getTrainerName() : "None";
            String expTxt = existing.getExpiryDate() != null ? existing.getExpiryDate().format(DATE_FMT) : "N/A";
            Label mInfo = new Label("Plan ID: " + planTxt + "   •   Trainer: " + trainerTxt
                    + "   •   Expiry: " + expTxt + "   •   Status: " + existing.getStatus());
            mInfo.setStyle("-fx-font-size: 13px; -fx-text-fill: #5C5C5C;");

            Button payBtn = new Button("Manage Membership / Payment");
            payBtn.getStyleClass().add("btn-secondary");
            payBtn.setOnAction(e -> onNavigate.accept(MainShell.NavTab.MEMBERSHIP));

            membershipSummary.getChildren().addAll(mTitle, mInfo, payBtn);
            membershipSummary.setStyle("-fx-background-color: #E6E6E6; -fx-background-radius: 16px; -fx-padding: 14px;");
        }

        Label errorLbl = new Label();
        errorLbl.getStyleClass().add("auth-error");

        Button saveBtn = new Button(isEdit ? "Save Changes" : "Save Member");
        saveBtn.getStyleClass().add("btn-primary");

        Button cancelBtn = new Button("Cancel");
        cancelBtn.getStyleClass().add("btn-secondary");
        cancelBtn.setOnAction(e -> showTable());

        saveBtn.setOnAction(e -> {
            String name = nameField.getText() != null ? nameField.getText().trim() : "";
            String phone = phoneField.getText() != null ? phoneField.getText().trim() : "";
            if (name.isEmpty() || phone.isEmpty() || joinPicker.getValue() == null) {
                errorLbl.setText("Name, phone number, and joining date are required.");
                return;
            }
            Member m = isEdit ? existing : new Member();
            m.setMemberCode(idField.getText());
            m.setName(name);
            m.setGender(genderBox.getValue());
            m.setDateOfBirth(dobPicker.getValue());
            m.setPhone(phone);
            m.setBloodGroup(bloodBox.getValue());
            m.setHeight(heightField.getText() != null ? heightField.getText().trim() : "");
            m.setWeight(weightField.getText() != null ? weightField.getText().trim() : "");
            m.setShift(shiftBox.getValue());
            m.setJoiningDate(joinPicker.getValue());

            try {
                if (isEdit) {
                    memberDao.update(m);
                } else {
                    memberDao.insert(m);
                }
                showTable();
            } catch (SQLException ex) {
                errorLbl.setText("Database error: " + ex.getMessage());
            }
        });

        HBox actions = new HBox(12, saveBtn, cancelBtn);
        actions.setAlignment(Pos.CENTER_LEFT);

        VBox formCard = new VBox(16, grid);
        if (isEdit) {
            formCard.getChildren().add(membershipSummary);
        }
        formCard.getChildren().addAll(errorLbl, actions);
        formCard.setStyle("-fx-background-color: #F2F2F2; -fx-background-radius: 20px; "
                + "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.18), 14, 0, 0, 2); -fx-padding: 24px;");

        VBox wrapper = new VBox(16, header, formCard);
        wrapper.setPadding(new Insets(10, 42, 24, 42));

        ScrollPane scroll = new ScrollPane(wrapper);
        scroll.getStyleClass().add("scroll-pane-clean");
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);

        getChildren().setAll(scroll);
        Motion.enterUp(wrapper);
    }

    private VBox labeled(String labelText, javafx.scene.Node field) {
        Label lbl = new Label(labelText);
        lbl.setStyle("-fx-font-size: 10px; -fx-font-weight: 600; -fx-text-fill: #5C5C5C; -fx-padding: 0 0 0 12px;");
        return new VBox(4, lbl, field);
    }

    private TextField pillField(String prompt, String value) {
        TextField tf = new TextField(value != null ? value : "");
        tf.setPromptText(prompt);
        tf.setStyle("-fx-background-color: #E6E6E6; -fx-background-radius: 30px; "
                + "-fx-padding: 11px 16px; -fx-font-size: 13px; -fx-text-fill: #000000;");
        return tf;
    }

    private ComboBox<String> pillCombo(List<String> items, String selected) {
        ComboBox<String> cb = new ComboBox<>(FXCollections.observableArrayList(items));
        cb.setValue(selected);
        cb.setMaxWidth(Double.MAX_VALUE);
        cb.setStyle("-fx-background-color: #E6E6E6; -fx-background-radius: 30px; -fx-padding: 5px 10px; -fx-font-size: 13px;");
        return cb;
    }

    private DatePicker pillDate(LocalDate value) {
        DatePicker dp = new DatePicker(value);
        dp.setMaxWidth(Double.MAX_VALUE);
        dp.setStyle("-fx-background-color: #E6E6E6; -fx-background-radius: 30px; -fx-padding: 5px 10px; -fx-font-size: 13px;");
        return dp;
    }

    private String nvl(String s) {
        return (s == null || s.isBlank()) ? "-" : s;
    }

    private String nvlEmpty(String s) {
        return s == null ? "" : s;
    }
}
