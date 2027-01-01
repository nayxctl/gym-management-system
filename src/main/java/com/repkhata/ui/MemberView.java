package com.repkhata.ui;

import com.repkhata.db.MemberDao;
import com.repkhata.model.Member;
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

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * Members table (#19:29) and Add/Edit Member Info (#28:751) matching Figma and CONTEXT.md.
 */
public class MemberView extends StackPane {
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd-MMM-yyyy", Locale.ENGLISH);
    private final MemberDao memberDao = new MemberDao();
    private final Consumer<MainShell.NavTab> onNavigate;

    private TableView<Member> table;
    private TextField searchField;
    private String currentFilter = "All";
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
        Text boldPart = new Text("Member");
        boldPart.setStyle("-fx-font-family: 'Google Sans Flex SemiBold'; -fx-font-size: 64px; -fx-fill: #000000;");
        Text lightPart = new Text(" Table");
        lightPart.setStyle("-fx-font-family: 'Google Sans Flex ExtraLight'; -fx-font-size: 64px; -fx-fill: #000000;");
        TextFlow title = new TextFlow(boldPart, lightPart);

        // Figma #26:2 Search Pill (394x36, #DEDEDE, radius 68px)
        searchField = new TextField();
        searchField.setPromptText("Search Member");
        searchField.getStyleClass().add("search-pill-input");
        HBox.setHgrow(searchField, Priority.ALWAYS);
        searchField.textProperty().addListener((obs, o, n) -> loadMembers());

        HBox searchBox = new HBox(10,
                SvgUtil.loadSvg("/svg/icon-search.svg", 18, 18, "#000000"),
                searchField
        );
        searchBox.setAlignment(Pos.CENTER_LEFT);
        searchBox.getStyleClass().add("search-pill-box");
        searchBox.setPrefWidth(394);
        searchBox.setMaxWidth(394);

        // Figma #26:3 Filter Button (36x36, #DEDEDE, radius 43px)
        Button filterBtn = new Button();
        filterBtn.setGraphic(SvgUtil.loadSvg("/svg/icon-filter.svg", 18, 18, "#000000"));
        filterBtn.getStyleClass().add("filter-pill-btn");

        ContextMenu filterMenu = new ContextMenu();
        for (String opt : List.of("All", "Active", "Expired")) {
            MenuItem mi = new MenuItem("Filter: " + opt);
            mi.setOnAction(e -> {
                currentFilter = opt;
                loadMembers();
            });
            filterMenu.getItems().add(mi);
        }
        filterBtn.setOnAction(e -> filterMenu.show(filterBtn, javafx.geometry.Side.BOTTOM, 0, 6));

        Button addBtn = new Button("+ Add Member");
        addBtn.getStyleClass().add("btn-primary");
        addBtn.setPrefHeight(36);
        addBtn.setStyle("-fx-background-color: #00C8FF; -fx-text-fill: #FFFFFF; -fx-background-radius: 68px; "
                + "-fx-font-family: 'Google Sans Flex'; -fx-font-size: 13px; -fx-padding: 6px 18px; -fx-cursor: hand;");
        addBtn.setOnAction(e -> showMemberForm(null));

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

        // Figma #19:29 has no outer card around the table — rows sit directly on #EDEDED
        VBox container = new VBox(8, toolbar, feedbackLabel, table);
        container.setPadding(new Insets(0, 48, 12, 43));
        getChildren().setAll(container);
        Motion.enterUp(container);
        loadMembers();
    }

    private TableView<Member> buildTable() {
        TableView<Member> tv = new TableView<>();
        tv.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tv.setFixedCellSize(60);
        tv.getStyleClass().add("figma-table");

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
                memberNameCol(),
                col("MEMBER ID", Member::getMemberCode, 86),
                col("GENDER", m -> nvl(m.getGender()), 66),
                col("DATE OF BIRTH", m -> m.getDateOfBirth() != null ? m.getDateOfBirth().format(DATE_FMT).toUpperCase(Locale.ENGLISH) : "-", 96),
                col("PHONE NUMBER", m -> nvl(m.getPhone()), 120),
                col("BLOOD G", m -> nvl(m.getBloodGroup()), 62),
                col("HEIGHT", m -> nvl(m.getHeight()), 58),
                col("WEIGHT", m -> nvl(m.getWeight()), 64),
                col("SHIFT", m -> nvl(m.getShift()), 78),
                col("JOINING DATE", m -> m.getJoiningDate() != null ? m.getJoiningDate().format(DATE_FMT).toUpperCase(Locale.ENGLISH) : "-", 96),
                col("PLAN ID", m -> m.getPlanId() != null ? m.getPlanId() : "-", 102),
                col("TRAINER", m -> m.getTrainerName() != null ? m.getTrainerName() : "-", 100),
                col("EXPIRY DATE", m -> m.getExpiryDate() != null ? m.getExpiryDate().format(DATE_FMT).toUpperCase(Locale.ENGLISH) : "-", 96),
                statusCol(),
                actionsCol()
        );
        return tv;
    }

    private TableColumn<Member, String> memberNameCol() {
        TableColumn<Member, String> c = new TableColumn<>("MEMBER NAME");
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
                    Member m = getTableView().getItems().get(getIndex());
                    StackPane avatar = avatarNode(m.getPhotoPath(), 37, "#FFFFFF");

                    TextFlow nameFlow = buildSplitName(m.getName(), 16);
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

    private TableColumn<Member, String> col(String header, java.util.function.Function<Member, String> extractor, double minW) {
        TableColumn<Member, String> c = new TableColumn<>(header);
        c.setMinWidth(minW);
        c.setCellValueFactory(cell -> new SimpleStringProperty(extractor.apply(cell.getValue())));
        return c;
    }

    private TableColumn<Member, String> statusCol() {
        TableColumn<Member, String> c = new TableColumn<>("STATUS");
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

    private TableColumn<Member, Void> actionsCol() {
        TableColumn<Member, Void> c = new TableColumn<>("ACTIONS");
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
            List<Member> all = memberDao.findAll(query);
            List<Member> filtered = all.stream()
                    .filter(m -> "All".equals(currentFilter) || currentFilter.equalsIgnoreCase(m.getStatus()))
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

        Text t1 = new Text(isEdit ? "Member" : "Add");
        t1.setStyle("-fx-font-family: 'Google Sans Flex Light'; -fx-font-size: 64px; -fx-fill: #000000;");
        Text t2 = new Text(isEdit ? " Info" : " Member");
        t2.setStyle("-fx-font-family: 'Google Sans Flex SemiBold'; -fx-font-size: 64px; -fx-fill: #000000;");
        TextFlow heading = new TextFlow(t1, t2);

        Button backBtn = new Button("← Back to Table");
        backBtn.getStyleClass().add("btn-secondary");
        backBtn.setStyle("-fx-background-color: #DADADA; -fx-text-fill: #000000; -fx-background-radius: 30px; "
                + "-fx-font-family: 'Google Sans Flex'; -fx-font-size: 14px; -fx-padding: 10px 20px; -fx-cursor: hand;");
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

        // Figma #28:762 Member Profile Header (85x85 avatar + 32px split SemiBold/Light name + 20px Light subtitle)
        final String[] selectedPhotoPath = { isEdit ? existing.getPhotoPath() : null };
        StackPane bigAvatar = avatarNode(selectedPhotoPath[0], 85, "#DADADA");
        bigAvatar.setStyle(bigAvatar.getStyle() + " -fx-cursor: hand;");

        StackPane profileNameHolder = new StackPane(buildSplitName(isEdit ? existing.getName() : "New Member", 32));
        profileNameHolder.setAlignment(Pos.CENTER_LEFT);
        Label profileSub = new Label(isEdit ? nvl(existing.getPhone()) + " • " + memberCode : memberCode);
        profileSub.setStyle("-fx-font-family: 'Google Sans Flex Light'; -fx-font-size: 20px; -fx-text-fill: #000000;");

        Button uploadPhotoBtn = new Button("Upload Photo");
        uploadPhotoBtn.setGraphic(SvgUtil.loadSvg("/svg/icon-upload.svg", 16, 16, "#000000"));
        uploadPhotoBtn.setGraphicTextGap(6);
        uploadPhotoBtn.setStyle("-fx-background-color: #DADADA; -fx-text-fill: #000000; -fx-background-radius: 30px; "
                + "-fx-font-family: 'Google Sans Flex'; -fx-font-size: 12px; -fx-padding: 6px 14px; -fx-cursor: hand;");

        final String codeForPhoto = memberCode;
        Runnable pickPhoto = () -> {
            javafx.stage.FileChooser fc = new javafx.stage.FileChooser();
            fc.setTitle("Select Member Photo");
            fc.getExtensionFilters().add(new javafx.stage.FileChooser.ExtensionFilter(
                    "Image Files", "*.png", "*.jpg", "*.jpeg", "*.webp", "*.gif"));
            java.io.File chosen = fc.showOpenDialog(getScene() != null ? getScene().getWindow() : null);
            if (chosen != null) {
                String stored = storeMemberPhoto(chosen, codeForPhoto);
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

        TextField idField = pillField("Auto-generated", memberCode);
        idField.setEditable(false);

        TextField nameField = pillField("Full name", isEdit ? existing.getName() : "");
        nameField.textProperty().addListener((obs, o, n) -> {
            String display = (n == null || n.isBlank()) ? "New Member" : n.trim();
            profileNameHolder.getChildren().setAll(buildSplitName(display, 32));
        });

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

        // Figma #28:751 — pill inputs sit directly on #EDEDED canvas (no outer card)
        GridPane grid = new GridPane();
        grid.setHgap(18);
        grid.setVgap(18);
        for (int i = 0; i < 3; i++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(100.0 / 3.0);
            cc.setHgrow(Priority.ALWAYS);
            grid.getColumnConstraints().add(cc);
        }

        grid.add(labeled("MEMBER NAME *", nameField), 0, 0);
        grid.add(labeled("MEMBER ID", idField), 1, 0);
        grid.add(labeled("PHONE NUMBER *", phoneField), 2, 0);

        grid.add(labeled("GENDER *", genderBox), 0, 1);
        grid.add(labeled("BLOOD GROUP", bloodBox), 1, 1);
        grid.add(labeled("SHIFT *", shiftBox), 2, 1);

        grid.add(labeled("HEIGHT", heightField), 0, 2);
        grid.add(labeled("WEIGHT", weightField), 1, 2);
        grid.add(labeled("DATE OF BIRTH", dobPicker), 2, 2);

        grid.add(labeled("JOINING DATE *", joinPicker), 0, 3);

        if (isEdit) {
            TextField planField = pillField("-", existing.getPlanId() != null ? existing.getPlanId() : "None");
            planField.setEditable(false);
            TextField trainerField = pillField("-", existing.getTrainerName() != null ? existing.getTrainerName() : "None");
            trainerField.setEditable(false);
            TextField expiryField = pillField("-", existing.getExpiryDate() != null ? existing.getExpiryDate().format(DATE_FMT).toUpperCase(Locale.ENGLISH) : "N/A");
            expiryField.setEditable(false);
            TextField statusField = pillField("-", existing.getStatus().toUpperCase(Locale.ENGLISH));
            statusField.setEditable(false);

            grid.add(labeled("PLAN ID", planField), 1, 3);
            grid.add(labeled("EXPIRY DATE", expiryField), 2, 3);
            grid.add(labeled("STATUS", statusField), 0, 4);
            grid.add(labeled("TRAINER", trainerField), 1, 4);
        }

        Label errorLbl = new Label();
        errorLbl.getStyleClass().add("auth-error");

        Button saveBtn = new Button(isEdit ? "Save Changes" : "Save Member");
        saveBtn.getStyleClass().add("btn-primary");
        saveBtn.setPrefHeight(43);

        Button cancelBtn = new Button("Cancel");
        cancelBtn.setStyle("-fx-background-color: #DADADA; -fx-text-fill: #000000; -fx-background-radius: 30px; "
                + "-fx-font-family: 'Google Sans Flex'; -fx-font-size: 14px; -fx-padding: 10px 24px; -fx-cursor: hand;");
        cancelBtn.setPrefHeight(43);
        cancelBtn.setOnAction(e -> showTable());

        HBox actions = new HBox(12, saveBtn, cancelBtn);
        actions.setAlignment(Pos.CENTER_LEFT);
        if (isEdit) {
            Button payBtn = new Button("Manage Membership / Payment");
            payBtn.setStyle("-fx-background-color: #DADADA; -fx-text-fill: #000000; -fx-background-radius: 30px; "
                    + "-fx-font-family: 'Google Sans Flex'; -fx-font-size: 14px; -fx-padding: 10px 20px; -fx-cursor: hand;");
            payBtn.setPrefHeight(43);
            payBtn.setOnAction(e -> onNavigate.accept(MainShell.NavTab.MEMBERSHIP));
            actions.getChildren().add(payBtn);
        }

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
            m.setPhotoPath(selectedPhotoPath[0]);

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
        box.getChildren().add(SvgUtil.loadSvg("/svg/icon-members.svg", iconSize, iconSize, "#7C7C7C"));
        return box;
    }

    private String storeMemberPhoto(java.io.File source, String memberCode) {
        try {
            java.nio.file.Path dir = java.nio.file.Path.of(System.getProperty("user.home"), ".repkhata", "uploads", "members");
            java.nio.file.Files.createDirectories(dir);
            String name = source.getName();
            int dot = name.lastIndexOf('.');
            String ext = dot >= 0 ? name.substring(dot) : ".png";
            java.nio.file.Path dest = dir.resolve(memberCode + "-" + System.currentTimeMillis() + ext);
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
