package com.example.hogwarts.view;

import com.example.hogwarts.controller.ArtifactController;
import com.example.hogwarts.controller.WizardController;
import com.example.hogwarts.data.DataStore;
import com.example.hogwarts.model.Artifact;
import com.example.hogwarts.model.TransferHistory;
import com.example.hogwarts.model.Wizard;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class ArtifactView extends VBox{
    private final ArtifactController controller;
    private final TableView<Artifact> artifactTable;
    private final ObservableList<Artifact> artifactData;
    private final FilteredList<Artifact> filteredData;
    private final TextField searchField;

    public ArtifactView() {
        this.controller = new ArtifactController();
        this.artifactTable = new TableView<>();
        this.artifactData = FXCollections.observableArrayList(controller.findAllArtifacts());
        this.filteredData = new FilteredList<>(artifactData, p -> true);
        this.searchField = new TextField();

        setSpacing(10);
        setPadding(new Insets(10));
        getChildren().addAll(createSearchBar(), createTable(), createButtons());
    }

    private HBox createSearchBar() {
        Label searchLabel = new Label("Search:");
        searchField.setPromptText("Filter artifacts by name...");
        searchField.textProperty().addListener((observable, oldValue, newValue) -> {
            filteredData.setPredicate(artifact -> {
                if (newValue == null || newValue.isEmpty()) {
                    return true;
                }
                String lowerCaseFilter = newValue.toLowerCase();
                return artifact.getName().toLowerCase().contains(lowerCaseFilter);
            });
        });

        HBox searchBox = new HBox(10, searchLabel, searchField);
        searchField.setPrefWidth(200);
        return searchBox;
    }

    private TableView<Artifact> createTable() {
        TableColumn<Artifact, Number> idCol = new TableColumn<>("ID");
        idCol.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().getId()));
        idCol.setPrefWidth(50);

        TableColumn<Artifact, String> nameCol = new TableColumn<>("Name");
        nameCol.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getName()));
        nameCol.setPrefWidth(150);

        TableColumn<Artifact, String> ownerCol = new TableColumn<>("Owner");
        ownerCol.setCellValueFactory(cell -> {
            Artifact artifact = cell.getValue();
            String ownerName = artifact.getOwner() != null ? artifact.getOwner().getName() : "—";
            return new ReadOnlyStringWrapper(ownerName);
        });
        ownerCol.setPrefWidth(120);

        // Sort unowned artifacts last
        ownerCol.setComparator((owner1, owner2) -> {
            if ("—".equals(owner1) && !"—".equals(owner2)) return 1;
            if (!"—".equals(owner1) && "—".equals(owner2)) return -1;
            return owner1.compareTo(owner2);
        });

        TableColumn<Artifact, Number> conditionCol = new TableColumn<>("Condition");
        conditionCol.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().getCondition()));
        conditionCol.setPrefWidth(80);

        TableColumn<Artifact, Void> actionCol = new TableColumn<>("Actions");
        actionCol.setCellFactory(col -> new TableCell<>() {
            private final Button viewButton = new Button("View");
            private final Button editButton = new Button("Edit");
            private final Button deleteButton = new Button("Delete");
            private final Button unassignButton = new Button("Unassign");
            private final Button assignButton = new Button("Assign");
            private final Button repairButton = new Button("Repair");
            private final Button historyButton = new Button("History");
            private final HBox buttons = new HBox(5);

            {
                viewButton.setOnAction(e -> {
                    Artifact artifact = getTableView().getItems().get(getIndex());
                    showViewArtifactDialog(artifact);
                });

                editButton.setOnAction(e -> {
                    Artifact artifact = getTableView().getItems().get(getIndex());
                    showEditArtifactDialog(artifact);
                });

                deleteButton.setOnAction(e -> {
                    Artifact artifact = getTableView().getItems().get(getIndex());
                    Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
                    confirm.setTitle("Confirm Deletion");
                    confirm.setHeaderText("Delete Artifact");
                    confirm.setContentText("Are you sure you want to delete \"" + artifact.getName() + "\"?");

                    confirm.showAndWait().ifPresent(response -> {
                        if (response == ButtonType.OK) {
                            controller.deleteArtifact(artifact.getId());
                            refreshTable();
                        }
                    });
                });

                assignButton.setOnAction(e -> {
                    Artifact artifact = getTableView().getItems().get(getIndex());
                    showAssignWizardDialog(artifact);
                });

                unassignButton.setOnAction(e -> {
                    Artifact artifact = getTableView().getItems().get(getIndex());
                    Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
                    confirm.setTitle("Confirm Unassignment");
                    confirm.setHeaderText("Unassign Artifact");
                    confirm.setContentText("Are you sure you want to unassign \"" + artifact.getName() +
                            "\" from " + artifact.getOwner().getName() + "?");

                    confirm.showAndWait().ifPresent(response -> {
                        if (response == ButtonType.OK) {
                            controller.unassignArtifact(artifact.getId());
                            refreshTable();
                        }
                    });
                });

                repairButton.setOnAction(e -> {
                    Artifact artifact = getTableView().getItems().get(getIndex());
                    showRepairDialog(artifact);
                });

                historyButton.setOnAction(e -> {
                    Artifact artifact = getTableView().getItems().get(getIndex());
                    showHistoryDialog(artifact);
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getIndex() >= getTableView().getItems().size()) {
                    setGraphic(null);
                } else {
                    Artifact artifact = getTableView().getItems().get(getIndex());
                    buttons.getChildren().clear();

                    // Always show view and history
                    buttons.getChildren().addAll(viewButton, historyButton);

                    if (DataStore.getInstance().getCurrentUser().isAdmin()) {
                        buttons.getChildren().addAll(editButton, deleteButton);

                        // Show unassign button only if artifact has an owner, otherwise show assign
                        if (artifact.getOwner() != null) {
                            buttons.getChildren().add(unassignButton);
                        } else {
                            buttons.getChildren().add(assignButton);
                        }

                        // Always show repair button for admins
                        buttons.getChildren().add(repairButton);
                    }

                    setGraphic(buttons);
                }
            }
        });
        actionCol.setPrefWidth(600);

        artifactTable.getColumns().setAll(idCol, nameCol, ownerCol, conditionCol, actionCol);
        artifactTable.setItems(filteredData);
        artifactTable.setPrefHeight(400);
        return artifactTable;
    }

    private HBox createButtons() {
        Button addBtn = new Button("Add");
        HBox box = new HBox(10);
        if (DataStore.getInstance().getCurrentUser().isAdmin()) {
            addBtn.setOnAction(e -> showAddArtifactDialog());
            box.getChildren().add(addBtn);
        }
        return box;
    }

    public void refreshTable() {
        artifactData.setAll(controller.findAllArtifacts());
    }

    private void showAddArtifactDialog() {
        Dialog<Artifact> dialog = new Dialog<>();
        dialog.setTitle("Add Artifact");
        dialog.setHeaderText("Enter artifact details:");
        dialog.setResizable(true);

        TextField nameField = new TextField();
        TextArea descField = new TextArea();

        VBox content = new VBox(10, new Label("Name:"), nameField, new Label("Description:"), descField);
        content.setPadding(new Insets(10));

        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        dialog.setResultConverter(button -> {
            if (button == ButtonType.OK) {
                return controller.addArtifact(nameField.getText(), descField.getText());
            }
            return null;
        });

        dialog.showAndWait().ifPresent(artifact -> {
            refreshTable();
            artifactTable.getSelectionModel().select(artifact);
        });
    }

    private void showEditArtifactDialog(Artifact artifact) {
        if (artifact == null) return;

        Dialog<Void> dialog = new Dialog<>();
        dialog.setResizable(true);
        dialog.setTitle("Edit Artifact");
        dialog.setHeaderText("Edit artifact details:");

        TextField nameField = new TextField(artifact.getName());
        TextArea descField = new TextArea(artifact.getDescription());

        VBox content = new VBox(10, new Label("Name:"), nameField, new Label("Description:"), descField);
        content.setPadding(new Insets(10));

        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        dialog.setResultConverter(button -> {
            if (button == ButtonType.OK) {
                controller.updateArtifact(artifact.getId(), nameField.getText(), descField.getText());
                refreshTable();
            }
            return null;
        });

        dialog.showAndWait();
    }

    private void showViewArtifactDialog(Artifact artifact) {
        if (artifact == null) return;

        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Artifact Details");
        dialog.setHeaderText("Viewing: " + artifact.getName());

        String ownerName = artifact.getOwner() != null ? artifact.getOwner().getName() : "Unassigned";
        TextArea details = new TextArea(
                "ID: " + artifact.getId() + "\n" +
                        "Name: " + artifact.getName() + "\n" +
                        "Description: " + artifact.getDescription() + "\n" +
                        "Owner: " + ownerName + "\n" +
                        "Condition: " + artifact.getCondition() + "/100"
        );
        details.setEditable(false);
        details.setWrapText(true);

        VBox content = new VBox(details);
        content.setPadding(new Insets(10));

        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.showAndWait();
    }

    private void showAssignWizardDialog(Artifact artifact) {
        if (artifact == null) return;

        WizardController wizardController = new WizardController();
        List<Wizard> wizards = new ArrayList<>(wizardController.findAllWizards());

        if (wizards.isEmpty()) {
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("No Wizards Available");
            alert.setHeaderText("No wizards to assign to");
            alert.setContentText("There are no wizards in the system to assign this artifact to.");
            alert.showAndWait();
            return;
        }

        ChoiceDialog<Wizard> dialog = new ChoiceDialog<>(wizards.get(0), wizards);
        dialog.setTitle("Assign Artifact");
        dialog.setHeaderText("Assign " + artifact.getName() + " to a wizard");
        dialog.setContentText("Select a wizard:");
        dialog.setResizable(true);

        dialog.showAndWait().ifPresent(wizard -> {
            String error = wizardController.assignArtifactToWizard(wizard, artifact);
            if (error != null) {
                Alert errorAlert = new Alert(Alert.AlertType.ERROR);
                errorAlert.setTitle("Assignment Failed");
                errorAlert.setHeaderText("Cannot Assign Artifact");
                errorAlert.setContentText(error);
                errorAlert.showAndWait();
            } else {
                refreshTable();

                Alert success = new Alert(Alert.AlertType.INFORMATION);
                success.setTitle("Assignment Successful");
                success.setHeaderText("Artifact Assigned");
                success.setContentText(artifact.getName() + " has been assigned to " + wizard.getName() +
                        ". Artifact condition reduced to " + artifact.getCondition() + "/100.");
                success.showAndWait();
            }
        });
    }

    private void showRepairDialog(Artifact artifact) {
        if (artifact == null) return;

        Dialog<Void> dialog = new Dialog<>();
        dialog.setResizable(true);
        dialog.setTitle("Repair Artifact");
        dialog.setHeaderText("Repair: " + artifact.getName());

        Label currentConditionLabel = new Label("Current Condition: " + artifact.getCondition() + "/100");
        TextField repairAmountField = new TextField();
        repairAmountField.setPromptText("Enter repair amount (1-100)");

        VBox content = new VBox(10, currentConditionLabel,
                new Label("Repair Amount:"), repairAmountField);
        content.setPadding(new Insets(10));

        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        dialog.setResultConverter(button -> {
            if (button == ButtonType.OK) {
                try {
                    int repairAmount = Integer.parseInt(repairAmountField.getText());
                    if (repairAmount > 0 && repairAmount <= 100) {
                        controller.repairArtifact(artifact.getId(), repairAmount);
                        refreshTable();

                        Alert success = new Alert(Alert.AlertType.INFORMATION);
                        success.setTitle("Repair Successful");
                        success.setHeaderText("Artifact Repaired");
                        success.setContentText(artifact.getName() + " has been repaired. New condition: " +
                                artifact.getCondition() + "/100");
                        success.showAndWait();
                    } else {
                        Alert error = new Alert(Alert.AlertType.ERROR);
                        error.setTitle("Invalid Input");
                        error.setHeaderText("Invalid Repair Amount");
                        error.setContentText("Repair amount must be between 1 and 100.");
                        error.showAndWait();
                    }
                } catch (NumberFormatException e) {
                    Alert error = new Alert(Alert.AlertType.ERROR);
                    error.setTitle("Invalid Input");
                    error.setHeaderText("Invalid Number");
                    error.setContentText("Please enter a valid number for repair amount.");
                    error.showAndWait();
                }
            }
            return null;
        });

        dialog.showAndWait();
    }

    private void showHistoryDialog(Artifact artifact) {
        if (artifact == null) return;

        Dialog<Void> dialog = new Dialog<>();
        dialog.setResizable(true);
        dialog.setTitle("Transfer History");
        dialog.setHeaderText("History for: " + artifact.getName());

        List<TransferHistory> history = controller.getArtifactHistory(artifact.getName());

        if (history.isEmpty()) {
            Label noHistory = new Label("No transfer history available for this artifact.");
            VBox content = new VBox(noHistory);
            content.setPadding(new Insets(10));
            dialog.getDialogPane().setContent(content);
        } else {
            TableView<TransferHistory> historyTable = new TableView<>();

            TableColumn<TransferHistory, String> fromCol = new TableColumn<>("From");
            fromCol.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                    cell.getValue().getFromWizard() != null ? cell.getValue().getFromWizard() : "Unassigned"));

            TableColumn<TransferHistory, String> toCol = new TableColumn<>("To");
            toCol.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                    cell.getValue().getToWizard() != null ? cell.getValue().getToWizard() : "Unassigned"));

            TableColumn<TransferHistory, String> timestampCol = new TableColumn<>("Date/Time");
            timestampCol.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                    cell.getValue().getTimestamp().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))));

            historyTable.getColumns().setAll(fromCol, toCol, timestampCol);
            historyTable.setItems(FXCollections.observableArrayList(history));
            historyTable.setPrefHeight(200);

            VBox content = new VBox(historyTable);
            content.setPadding(new Insets(10));
            dialog.getDialogPane().setContent(content);
        }

        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.showAndWait();
    }
}