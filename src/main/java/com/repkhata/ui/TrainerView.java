package com.repkhata.ui;

import com.repkhata.db.TrainerDao;
import com.repkhata.model.Trainer;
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

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Trainers table + Add/Edit Trainer screen matching Figma (#19:512) and CONTEXT.md.
 */
public class TrainerView extends StackPane {
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd-MMM-yyyy");
    private final TrainerDao trainerDao = new TrainerDao();

    private TableView<Trainer> table;
    private TextField searchField;
    private ComboBox<String> statusFilter;
    private Label feedbackLabel;

    public TrainerView(boolean startInAddMode) {
        VBox.setVgrow(this, Priority.ALWAYS);
        if (startInAddMode) {
            showTrainerForm(null);
        } else {
            showTable();
        }
    }

    public void showTable() {
        Text boldPart = new Text("Trainer ");
        boldPart.setStyle("-fx-font-size: 48px; -fx-font-weight: 700; -fx-fill: #000000;");
        Text lightPart = new Text("Table");
        lightPart.setStyle("-fx-font-size: 48px; -fx-font-weight: 200; -fx-fill: #000000;");
        TextFlow title = new TextFlow(boldPart, lightPart);

        searchField = new TextField();
        searchField.setPromptText("Search by Trainer ID, name, specialty, or phone...");
        searchField.setStyle("-fx-background-color: #FFFFFF; -fx-background-radius: 30px; "
                + "-fx-padding: 10px 18px; -fx-font-size: 13px; -fx-min-width: 260px;");
        searchField.textProperty().addListener((obs, o, n) -> loadTrainers());

        statusFilter = new ComboBox<>(FXCollections.observableArrayList("All", "Active", "Inactive"));
        statusFilter.setValue("All");
        statusFilter.setStyle("-fx-background-color: #FFFFFF; -fx-background-radius: 30px; -fx-padding: 4px 10px;");
        statusFilter.setOnAction(e -> loadTrainers());

        Button addBtn = new Button("+ Add Trainer");
        addBtn.getStyleClass().add("btn-primary");
        addBtn.setOnAction(e -> showTrainerForm(null));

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
        loadTrainers();
    }

    private TableView<Trainer> buildTable() {
        TableView<Trainer> tv = new TableView<>();
        tv.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tv.setStyle("-fx-background-color: transparent; -fx-border-color: transparent;");

        tv.setRowFactory(t -> {
            TableRow<Trainer> row = new TableRow<>();
            row.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !row.isEmpty()) {
                    showTrainerForm(row.getItem());
                }
            });
            return row;
        });

        tv.getColumns().addAll(
                col("Trainer ID", t -> t.getTrainerCode(), 90),
                col("Name", t -> t.getName(), 140),
                col("Gender", t -> nvl(t.getGender()), 70),
                col("Email", t -> nvl(t.getEmail()), 150),
                col("Phone", t -> nvl(t.getPhone()), 115),
                col("DOB", t -> t.getDateOfBirth() != null ? t.getDateOfBirth().format(DATE_FMT) : "-", 95),
                col("Specialty", t -> nvl(t.getSpecialty()), 110),
                col("Shift", t -> nvl(t.getShift()), 85),
                col("Joined", t -> t.getJoiningDate() != null ? t.getJoiningDate().format(DATE_FMT) : "-", 95),
                col("Monthly Fee", t -> t.getMonthlyFee() != null ? t.getMonthlyFee().stripTrailingZeros().toPlainString() : "0", 90),
                statusCol(),
                actionsCol()
        );
        return tv;
    }

    private TableColumn<Trainer, String> col(String header, java.util.function.Function<Trainer, String> extractor, double minW) {
        TableColumn<Trainer, String> c = new TableColumn<>(header);
        c.setMinWidth(minW);
        c.setCellValueFactory(cell -> new SimpleStringProperty(extractor.apply(cell.getValue())));
        return c;
    }

    private TableColumn<Trainer, String> statusCol() {
        TableColumn<Trainer, String> c = new TableColumn<>("Status");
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
                    badge.getStyleClass().add("Active".equalsIgnoreCase(item) ? "badge-ok" : "badge-danger");
                    setGraphic(badge);
                    setText(null);
                }
            }
        });
        return c;
    }

    private TableColumn<Trainer, Void> actionsCol() {
        TableColumn<Trainer, Void> c = new TableColumn<>("Actions");
        c.setMinWidth(130);
        c.setCellFactory(col -> new TableCell<>() {
            private final Button editBtn = new Button("Edit");
            private final Button delBtn = new Button("Del");
            private final HBox box = new HBox(6, editBtn, delBtn);

            {
                editBtn.setStyle("-fx-background-color: #00C8FF; -fx-text-fill: #FFFFFF; -fx-background-radius: 12px; -fx-font-size: 11px; -fx-padding: 4px 10px; -fx-cursor: hand;");
                delBtn.setStyle("-fx-background-color: #E6E6E6; -fx-text-fill: #FF0000; -fx-background-radius: 12px; -fx-font-size: 11px; -fx-padding: 4px 10px; -fx-cursor: hand;");
                box.setAlignment(Pos.CENTER_LEFT);

                editBtn.setOnAction(e -> {
                    Trainer t = getTableView().getItems().get(getIndex());
                    showTrainerForm(t);
                });
                delBtn.setOnAction(e -> {
                    Trainer t = getTableView().getItems().get(getIndex());
                    confirmDelete(t);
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

    private void loadTrainers() {
        try {
            String query = searchField != null ? searchField.getText() : "";
            String filter = statusFilter != null ? statusFilter.getValue() : "All";
            List<Trainer> all = trainerDao.findAll(query);
            List<Trainer> filtered = all.stream()
                    .filter(t -> "All".equals(filter) || filter.equalsIgnoreCase(t.getStatus()))
                    .toList();
            table.setItems(FXCollections.observableArrayList(filtered));
            feedbackLabel.setText("");
        } catch (SQLException e) {
            feedbackLabel.setText("Error loading trainers: " + e.getMessage());
            feedbackLabel.getStyleClass().add("auth-error");
        }
    }

    private void confirmDelete(Trainer t) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete trainer " + t.getName() + " (" + t.getTrainerCode() + ")?",
                ButtonType.YES, ButtonType.NO);
        alert.setHeaderText("Confirm Delete");
        alert.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.YES) {
                try {
                    trainerDao.delete(t.getId());
                    loadTrainers();
                } catch (SQLException e) {
                    feedbackLabel.setText("Failed to delete trainer: " + e.getMessage());
                    feedbackLabel.getStyleClass().add("auth-error");
                }
            }
        });
    }

    public void showTrainerForm(Trainer existing) {
        boolean isEdit = existing != null;

        Text t1 = new Text(isEdit ? "Trainer " : "Add ");
        t1.setStyle("-fx-font-size: 46px; -fx-font-weight: 700; -fx-fill: #000000;");
        Text t2 = new Text(isEdit ? "Info" : "Trainer");
        t2.setStyle("-fx-font-size: 46px; -fx-font-weight: 200; -fx-fill: #000000;");
        TextFlow heading = new TextFlow(t1, t2);

        Button backBtn = new Button("← Back to Table");
        backBtn.getStyleClass().add("btn-secondary");
        backBtn.setOnAction(e -> showTable());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox header = new HBox(12, heading, spacer, backBtn);
        header.setAlignment(Pos.CENTER_LEFT);

        String trainerCode;
        if (isEdit) {
            trainerCode = existing.getTrainerCode();
        } else {
            try {
                trainerCode = trainerDao.generateNextTrainerCode();
            } catch (SQLException e) {
                trainerCode = "T00001";
            }
        }

        TextField idField = pillField("Auto-generated", trainerCode);
        idField.setEditable(false);

        TextField nameField = pillField("Full name", isEdit ? existing.getName() : "");
        ComboBox<String> genderBox = pillCombo(List.of("Male", "Female", "Other"), isEdit ? existing.getGender() : "Male");
        TextField emailField = pillField("trainer@example.com", isEdit ? nvlEmpty(existing.getEmail()) : "");
        TextField phoneField = pillField("+880 1...", isEdit ? existing.getPhone() : "");
        DatePicker dobPicker = pillDate(isEdit ? existing.getDateOfBirth() : null);
        TextField specialtyField = pillField("e.g. Strength, Cardio, CrossFit", isEdit ? nvlEmpty(existing.getSpecialty()) : "");
        ComboBox<String> shiftBox = pillCombo(List.of("Morning", "Afternoon", "Evening", "Night"),
                isEdit && existing.getShift() != null ? existing.getShift() : "Morning");
        DatePicker joinPicker = pillDate(isEdit && existing.getJoiningDate() != null ? existing.getJoiningDate() : LocalDate.now());
        TextField feeField = pillField("e.g. 500",
                isEdit && existing.getMonthlyFee() != null ? existing.getMonthlyFee().stripTrailingZeros().toPlainString() : "");
        ComboBox<String> statusBox = pillCombo(List.of("Active", "Inactive"),
                isEdit && existing.getStatus() != null ? existing.getStatus() : "Active");

        GridPane grid = new GridPane();
        grid.setHgap(18);
        grid.setVgap(14);
        for (int i = 0; i < 3; i++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(100.0 / 3.0);
            cc.setHgrow(Priority.ALWAYS);
            grid.getColumnConstraints().add(cc);
        }

        grid.add(labeled("TRAINER ID", idField), 0, 0);
        grid.add(labeled("NAME *", nameField), 1, 0);
        grid.add(labeled("GENDER *", genderBox), 2, 0);

        grid.add(labeled("EMAIL", emailField), 0, 1);
        grid.add(labeled("PHONE NUMBER *", phoneField), 1, 1);
        grid.add(labeled("DATE OF BIRTH", dobPicker), 2, 1);

        grid.add(labeled("SPECIALTY", specialtyField), 0, 2);
        grid.add(labeled("SHIFT *", shiftBox), 1, 2);
        grid.add(labeled("JOINING DATE *", joinPicker), 2, 2);

        grid.add(labeled("TRAINER FEE (MONTHLY) *", feeField), 0, 3);
        grid.add(labeled("STATUS *", statusBox), 1, 3);

        Label errorLbl = new Label();
        errorLbl.getStyleClass().add("auth-error");

        Button saveBtn = new Button(isEdit ? "Save Changes" : "Save Trainer");
        saveBtn.getStyleClass().add("btn-primary");

        Button cancelBtn = new Button("Cancel");
        cancelBtn.getStyleClass().add("btn-secondary");
        cancelBtn.setOnAction(e -> showTable());

        saveBtn.setOnAction(e -> {
            String name = nameField.getText() != null ? nameField.getText().trim() : "";
            String phone = phoneField.getText() != null ? phoneField.getText().trim() : "";
            String feeTxt = feeField.getText() != null ? feeField.getText().trim() : "";

            if (name.isEmpty() || phone.isEmpty() || joinPicker.getValue() == null || feeTxt.isEmpty()) {
                errorLbl.setText("Name, phone number, joining date, and monthly trainer fee are required.");
                return;
            }
            BigDecimal fee;
            try {
                fee = new BigDecimal(feeTxt);
                if (fee.compareTo(BigDecimal.ZERO) < 0) {
                    errorLbl.setText("Trainer fee cannot be negative.");
                    return;
                }
            } catch (NumberFormatException ex) {
                errorLbl.setText("Trainer fee must be a valid number.");
                return;
            }

            Trainer t = isEdit ? existing : new Trainer();
            t.setTrainerCode(idField.getText());
            t.setName(name);
            t.setGender(genderBox.getValue());
            t.setEmail(emailField.getText() != null ? emailField.getText().trim() : "");
            t.setPhone(phone);
            t.setDateOfBirth(dobPicker.getValue());
            t.setSpecialty(specialtyField.getText() != null ? specialtyField.getText().trim() : "");
            t.setShift(shiftBox.getValue());
            t.setJoiningDate(joinPicker.getValue());
            t.setMonthlyFee(fee);
            t.setStatus(statusBox.getValue());

            try {
                if (isEdit) {
                    trainerDao.update(t);
                } else {
                    trainerDao.insert(t);
                }
                showTable();
            } catch (SQLException ex) {
                errorLbl.setText("Database error: " + ex.getMessage());
            }
        });

        HBox actions = new HBox(12, saveBtn, cancelBtn);
        actions.setAlignment(Pos.CENTER_LEFT);

        VBox formCard = new VBox(16, grid, errorLbl, actions);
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
