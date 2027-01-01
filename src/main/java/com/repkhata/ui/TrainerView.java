package com.repkhata.ui;

import com.repkhata.db.TrainerDao;
import com.repkhata.model.Trainer;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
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
import java.util.Locale;

/**
 * Trainers table (#19:512) and Add/Edit Trainer Info matching Figma and CONTEXT.md.
 */
public class TrainerView extends StackPane {
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd-MMM-yyyy", Locale.ENGLISH);
    private final TrainerDao trainerDao = new TrainerDao();

    private TableView<Trainer> table;
    private TextField searchField;
    private String currentFilter = "All";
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
        Text boldPart = new Text("Trainer");
        boldPart.setStyle("-fx-font-family: 'Google Sans Flex SemiBold'; -fx-font-size: 64px; -fx-fill: #000000;");
        Text lightPart = new Text(" Table");
        lightPart.setStyle("-fx-font-family: 'Google Sans Flex ExtraLight'; -fx-font-size: 64px; -fx-fill: #000000;");
        TextFlow title = new TextFlow(boldPart, lightPart);

        searchField = new TextField();
        searchField.setPromptText("Search Trainer");
        searchField.getStyleClass().add("search-pill-input");
        HBox.setHgrow(searchField, Priority.ALWAYS);
        searchField.textProperty().addListener((obs, o, n) -> loadTrainers());

        HBox searchBox = new HBox(10,
                SvgUtil.loadSvg("/svg/icon-search.svg", 18, 18, "#000000"),
                searchField
        );
        searchBox.setAlignment(Pos.CENTER_LEFT);
        searchBox.getStyleClass().add("search-pill-box");
        searchBox.setPrefWidth(394);
        searchBox.setMaxWidth(394);

        Button filterBtn = new Button();
        filterBtn.setGraphic(SvgUtil.loadSvg("/svg/icon-filter.svg", 18, 18, "#000000"));
        filterBtn.getStyleClass().add("filter-pill-btn");

        ContextMenu filterMenu = new ContextMenu();
        for (String opt : List.of("All", "Active", "Inactive")) {
            MenuItem mi = new MenuItem("Filter: " + opt);
            mi.setOnAction(e -> {
                currentFilter = opt;
                loadTrainers();
            });
            filterMenu.getItems().add(mi);
        }
        filterBtn.setOnAction(e -> filterMenu.show(filterBtn, javafx.geometry.Side.BOTTOM, 0, 6));

        Button addBtn = new Button("+ Add Trainer");
        addBtn.getStyleClass().add("btn-primary");
        addBtn.setPrefHeight(36);
        addBtn.setStyle("-fx-background-color: #00C8FF; -fx-text-fill: #FFFFFF; -fx-background-radius: 68px; "
                + "-fx-font-family: 'Google Sans Flex'; -fx-font-size: 13px; -fx-padding: 6px 18px; -fx-cursor: hand;");
        addBtn.setOnAction(e -> showTrainerForm(null));

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox rightControls = new HBox(6, searchBox, filterBtn, addBtn);
        rightControls.setAlignment(Pos.CENTER_RIGHT);

        HBox toolbar = new HBox(12, title, spacer, rightControls);
        toolbar.setAlignment(Pos.BOTTOM_LEFT);

        feedbackLabel = new Label();
        feedbackLabel.setWrapText(true);

        table = buildTable();
        VBox.setVgrow(table, Priority.ALWAYS);

        VBox container = new VBox(8, toolbar, feedbackLabel, table);
        container.setPadding(new Insets(0, 48, 12, 43));
        getChildren().setAll(container);
        Motion.enterUp(container);
        loadTrainers();
    }

    private TableView<Trainer> buildTable() {
        TableView<Trainer> tv = new TableView<>();
        tv.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tv.setFixedCellSize(60);
        tv.getStyleClass().add("figma-table");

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
                trainerNameCol(),
                col("TRAINER ID", Trainer::getTrainerCode, 86),
                col("GENDER", t -> nvl(t.getGender()), 66),
                col("EMAIL", t -> nvl(t.getEmail()), 140),
                col("PHONE NUMBER", t -> nvl(t.getPhone()), 118),
                col("DATE OF BIRTH", t -> t.getDateOfBirth() != null ? t.getDateOfBirth().format(DATE_FMT).toUpperCase(Locale.ENGLISH) : "-", 96),
                col("SPECIALTY", t -> nvl(t.getSpecialty()), 104),
                col("SHIFT", t -> nvl(t.getShift()), 78),
                col("JOINING DATE", t -> t.getJoiningDate() != null ? t.getJoiningDate().format(DATE_FMT).toUpperCase(Locale.ENGLISH) : "-", 96),
                col("TRAINER FEE", t -> t.getMonthlyFee() != null ? t.getMonthlyFee().stripTrailingZeros().toPlainString() : "0", 88),
                statusCol(),
                actionsCol()
        );
        return tv;
    }

    private TableColumn<Trainer, String> trainerNameCol() {
        TableColumn<Trainer, String> c = new TableColumn<>("TRAINER NAME");
        c.setMinWidth(195);
        c.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getName()));
        c.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    setText(null);
                } else {
                    Trainer t = getTableView().getItems().get(getIndex());
                    StackPane avatar = avatarNode(t.getPhotoPath(), 37, "#FFFFFF");

                    TextFlow nameFlow = buildSplitName(t.getName(), 16);
                    nameFlow.setMaxHeight(Region.USE_PREF_SIZE);

                    HBox box = new HBox(9, avatar, nameFlow);
                    box.setAlignment(Pos.CENTER_LEFT);
                    box.setMaxHeight(Region.USE_PREF_SIZE);
                    setGraphic(box);
                    setText(null);
                }
            }
        });
        return c;
    }

    private TableColumn<Trainer, String> col(String header, java.util.function.Function<Trainer, String> extractor, double minW) {
        TableColumn<Trainer, String> c = new TableColumn<>(header);
        c.setMinWidth(minW);
        c.setCellValueFactory(cell -> new SimpleStringProperty(extractor.apply(cell.getValue())));
        return c;
    }

    private TableColumn<Trainer, String> statusCol() {
        TableColumn<Trainer, String> c = new TableColumn<>("STATUS");
        c.setMinWidth(76);
        c.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getStatus()));
        c.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    setText(null);
                } else {
                    Label lbl = new Label(item.toUpperCase(Locale.ENGLISH));
                    boolean active = "Active".equalsIgnoreCase(item);
                    lbl.setStyle("-fx-font-family: 'Google Sans Flex Light'; -fx-font-size: 14px; "
                            + "-fx-text-fill: " + (active ? "#0B8400" : "#FF0000") + ";");
                    setGraphic(lbl);
                    setText(null);
                }
            }
        });
        return c;
    }

    private TableColumn<Trainer, Void> actionsCol() {
        TableColumn<Trainer, Void> c = new TableColumn<>("ACTIONS");
        c.setMinWidth(105);
        c.setCellFactory(col -> new TableCell<>() {
            private final Button editBtn = new Button("Info");
            private final Button delBtn = new Button("Del");
            private final HBox box = new HBox(6, editBtn, delBtn);

            {
                editBtn.setStyle("-fx-background-color: #00C8FF; -fx-text-fill: #FFFFFF; -fx-background-radius: 12px; "
                        + "-fx-font-family: 'Google Sans Flex'; -fx-font-size: 11px; -fx-padding: 4px 10px; -fx-cursor: hand;");
                delBtn.setStyle("-fx-background-color: #DADADA; -fx-text-fill: #FF0000; -fx-background-radius: 12px; "
                        + "-fx-font-family: 'Google Sans Flex'; -fx-font-size: 11px; -fx-padding: 4px 10px; -fx-cursor: hand;");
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
            List<Trainer> all = trainerDao.findAll(query);
            List<Trainer> filtered = all.stream()
                    .filter(t -> "All".equals(currentFilter) || currentFilter.equalsIgnoreCase(t.getStatus()))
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

        Text t1 = new Text(isEdit ? "Trainer" : "Add");
        t1.setStyle("-fx-font-family: 'Google Sans Flex Light'; -fx-font-size: 64px; -fx-fill: #000000;");
        Text t2 = new Text(isEdit ? " Info" : " Trainer");
        t2.setStyle("-fx-font-family: 'Google Sans Flex SemiBold'; -fx-font-size: 64px; -fx-fill: #000000;");
        TextFlow heading = new TextFlow(t1, t2);

        Button backBtn = new Button("← Back to Table");
        backBtn.setStyle("-fx-background-color: #DADADA; -fx-text-fill: #000000; -fx-background-radius: 30px; "
                + "-fx-font-family: 'Google Sans Flex'; -fx-font-size: 14px; -fx-padding: 10px 20px; -fx-cursor: hand;");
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

        final String[] selectedPhotoPath = { isEdit ? existing.getPhotoPath() : null };
        StackPane bigAvatar = avatarNode(selectedPhotoPath[0], 85, "#DADADA");
        bigAvatar.setStyle(bigAvatar.getStyle() + " -fx-cursor: hand;");

        StackPane profileNameHolder = new StackPane(buildSplitName(isEdit ? existing.getName() : "New Trainer", 32));
        profileNameHolder.setAlignment(Pos.CENTER_LEFT);
        Label profileSub = new Label(isEdit ? nvl(existing.getEmail()) + " • " + trainerCode : trainerCode);
        profileSub.setStyle("-fx-font-family: 'Google Sans Flex Light'; -fx-font-size: 20px; -fx-text-fill: #000000;");

        Button uploadPhotoBtn = new Button("Upload Photo");
        uploadPhotoBtn.setGraphic(SvgUtil.loadSvg("/svg/icon-upload.svg", 16, 16, "#000000"));
        uploadPhotoBtn.setGraphicTextGap(6);
        uploadPhotoBtn.setStyle("-fx-background-color: #DADADA; -fx-text-fill: #000000; -fx-background-radius: 30px; "
                + "-fx-font-family: 'Google Sans Flex'; -fx-font-size: 12px; -fx-padding: 6px 14px; -fx-cursor: hand;");

        final String codeForPhoto = trainerCode;
        Runnable pickPhoto = () -> {
            javafx.stage.FileChooser fc = new javafx.stage.FileChooser();
            fc.setTitle("Select Trainer Photo");
            fc.getExtensionFilters().add(new javafx.stage.FileChooser.ExtensionFilter(
                    "Image Files", "*.png", "*.jpg", "*.jpeg", "*.webp", "*.gif"));
            java.io.File chosen = fc.showOpenDialog(getScene() != null ? getScene().getWindow() : null);
            if (chosen != null) {
                String stored = storeTrainerPhoto(chosen, codeForPhoto);
                if (stored != null) {
                    selectedPhotoPath[0] = stored;
                    StackPane updated = avatarNode(stored, 85, "#DADADA");
                    bigAvatar.getChildren().setAll(updated.getChildren());
                }
            }
        };
        bigAvatar.setOnMouseClicked(e -> pickPhoto.run());
        uploadPhotoBtn.setOnAction(e -> pickPhoto.run());

        VBox profileText = new VBox(4, profileNameHolder, profileSub, uploadPhotoBtn);
        profileText.setAlignment(Pos.CENTER_LEFT);

        HBox profileHeader = new HBox(14, bigAvatar, profileText);
        profileHeader.setAlignment(Pos.CENTER_LEFT);
        profileHeader.setPadding(new Insets(12, 0, 12, 0));

        TextField idField = pillField("Auto-generated", trainerCode);
        idField.setEditable(false);

        TextField nameField = pillField("Full name", isEdit ? existing.getName() : "");
        nameField.textProperty().addListener((obs, o, n) -> {
            String display = (n == null || n.isBlank()) ? "New Trainer" : n.trim();
            profileNameHolder.getChildren().setAll(buildSplitName(display, 32));
        });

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
        grid.setVgap(18);
        for (int i = 0; i < 3; i++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(100.0 / 3.0);
            cc.setHgrow(Priority.ALWAYS);
            grid.getColumnConstraints().add(cc);
        }

        grid.add(labeled("TRAINER NAME *", nameField), 0, 0);
        grid.add(labeled("TRAINER ID", idField), 1, 0);
        grid.add(labeled("PHONE NUMBER *", phoneField), 2, 0);

        grid.add(labeled("EMAIL", emailField), 0, 1);
        grid.add(labeled("GENDER *", genderBox), 1, 1);
        grid.add(labeled("SHIFT *", shiftBox), 2, 1);

        grid.add(labeled("SPECIALTY", specialtyField), 0, 2);
        grid.add(labeled("TRAINER FEE (MONTHLY) *", feeField), 1, 2);
        grid.add(labeled("STATUS *", statusBox), 2, 2);

        grid.add(labeled("DATE OF BIRTH", dobPicker), 0, 3);
        grid.add(labeled("JOINING DATE *", joinPicker), 1, 3);

        Label errorLbl = new Label();
        errorLbl.getStyleClass().add("auth-error");

        Button saveBtn = new Button(isEdit ? "Save Changes" : "Save Trainer");
        saveBtn.getStyleClass().add("btn-primary");
        saveBtn.setPrefHeight(43);

        Button cancelBtn = new Button("Cancel");
        cancelBtn.setStyle("-fx-background-color: #DADADA; -fx-text-fill: #000000; -fx-background-radius: 30px; "
                + "-fx-font-family: 'Google Sans Flex'; -fx-font-size: 14px; -fx-padding: 10px 24px; -fx-cursor: hand;");
        cancelBtn.setPrefHeight(43);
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
            t.setPhotoPath(selectedPhotoPath[0]);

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

        VBox wrapper = new VBox(10, header, profileHeader, grid, errorLbl, actions);
        wrapper.setPadding(new Insets(0, 48, 24, 43));

        ScrollPane scroll = new ScrollPane(wrapper);
        scroll.getStyleClass().add("scroll-pane-clean");
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);

        getChildren().setAll(scroll);
        Motion.enterUp(wrapper);
    }

    private StackPane avatarNode(String photoPath, double size, String bgHex) {
        StackPane box = new StackPane();
        box.setStyle("-fx-background-color: " + bgHex + "; -fx-background-radius: 999px; "
                + "-fx-min-width: " + size + "px; -fx-min-height: " + size + "px; "
                + "-fx-max-width: " + size + "px; -fx-max-height: " + size + "px;");

        if (photoPath != null && !photoPath.isBlank()) {
            java.io.File f = new java.io.File(photoPath);
            if (f.exists() && f.isFile()) {
                javafx.scene.image.Image img = new javafx.scene.image.Image(f.toURI().toString(), size, size, false, true);
                javafx.scene.image.ImageView iv = new javafx.scene.image.ImageView(img);
                iv.setFitWidth(size);
                iv.setFitHeight(size);
                iv.setPreserveRatio(false);
                iv.setClip(new javafx.scene.shape.Circle(size / 2.0, size / 2.0, size / 2.0));
                box.getChildren().add(iv);
                return box;
            }
        }

        double iconSize = Math.round(size * 0.48);
        box.getChildren().add(SvgUtil.loadSvg("/svg/icon-trainers.svg", iconSize, iconSize, "#7C7C7C"));
        return box;
    }

    private String storeTrainerPhoto(java.io.File source, String trainerCode) {
        try {
            java.nio.file.Path dir = java.nio.file.Path.of(System.getProperty("user.home"), ".repkhata", "uploads", "trainers");
            java.nio.file.Files.createDirectories(dir);
            String name = source.getName();
            int dot = name.lastIndexOf('.');
            String ext = dot >= 0 ? name.substring(dot) : ".png";
            java.nio.file.Path dest = dir.resolve(trainerCode + "-" + System.currentTimeMillis() + ext);
            java.nio.file.Files.copy(source.toPath(), dest, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            return dest.toAbsolutePath().toString();
        } catch (Exception ex) {
            return source.getAbsolutePath();
        }
    }

    private TextFlow buildSplitName(String fullName, int sizePx) {
        if (fullName == null || fullName.isBlank()) {
            return new TextFlow(new Text("Unknown"));
        }
        String[] parts = fullName.trim().split("\\s+", 2);
        Text first = new Text(parts[0]);
        first.setStyle("-fx-font-family: 'Google Sans Flex SemiBold'; -fx-font-size: " + sizePx + "px; -fx-fill: #000000;");
        if (parts.length == 1) {
            return new TextFlow(first);
        }
        Text rest = new Text(" " + parts[1]);
        rest.setStyle("-fx-font-family: 'Google Sans Flex Light'; -fx-font-size: " + sizePx + "px; -fx-fill: #000000;");
        return new TextFlow(first, rest);
    }

    private VBox labeled(String labelText, Node field) {
        Label lbl = new Label(labelText);
        lbl.getStyleClass().add("field-label-upper");
        lbl.setPadding(new Insets(0, 0, 0, 12));
        return new VBox(4, lbl, field);
    }

    private TextField pillField(String prompt, String value) {
        TextField tf = new TextField(value != null ? value : "");
        tf.setPromptText(prompt);
        tf.getStyleClass().add("pill-input-dadada");
        return tf;
    }

    private ComboBox<String> pillCombo(List<String> items, String selected) {
        ComboBox<String> cb = new ComboBox<>(FXCollections.observableArrayList(items));
        cb.setValue(selected);
        cb.setMaxWidth(Double.MAX_VALUE);
        cb.getStyleClass().add("pill-input-dadada");
        return cb;
    }

    private DatePicker pillDate(LocalDate value) {
        DatePicker dp = new DatePicker(value);
        dp.setMaxWidth(Double.MAX_VALUE);
        dp.getStyleClass().add("pill-input-dadada");
        return dp;
    }

    private String nvl(String s) {
        return (s == null || s.isBlank()) ? "-" : s;
    }

    private String nvlEmpty(String s) {
        return s == null ? "" : s;
    }
}
