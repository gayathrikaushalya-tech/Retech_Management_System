package com.retech.Controller;

import com.retech.Main;
import com.retech.Model.SparePart;
import com.retech.Service.SparePartService;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class SparePartController {

    @FXML private TextField partCodeField;
    @FXML private TextField partNameField;
    @FXML private TextField categoryField;
    @FXML private TextField compatibleDeviceField;
    @FXML private TextField unitPriceField;
    @FXML private TextField stockQuantityField;
    @FXML private TextField reorderLevelField;
    @FXML private TextField searchField;

    // Restock quantity input
    @FXML private TextField restockQuantityField;

    @FXML private TableView<SparePart> sparePartTable;

    @FXML private TableColumn<SparePart, Integer> idColumn;
    @FXML private TableColumn<SparePart, String> codeColumn;
    @FXML private TableColumn<SparePart, String> nameColumn;
    @FXML private TableColumn<SparePart, String> categoryColumn;
    @FXML private TableColumn<SparePart, String> compatibleDeviceColumn;
    @FXML private TableColumn<SparePart, BigDecimal> priceColumn;
    @FXML private TableColumn<SparePart, Integer> stockColumn;
    @FXML private TableColumn<SparePart, Integer> reorderLevelColumn;

    private final SparePartService sparePartService =
            new SparePartService();

    private final ObservableList<SparePart> sparePartList =
            FXCollections.observableArrayList();

    @FXML
    public void initialize() {

        configureTable();

        // Highlight spare parts with low stock
        configureLowStockHighlight();

        loadSpareParts();

        sparePartTable.getSelectionModel()
                .selectedItemProperty()
                .addListener((observable, oldValue, newValue) -> {

                    if (newValue != null) {
                        displaySparePartDetails(newValue);
                    }
                });

        searchField.textProperty()
                .addListener((observable, oldValue, newValue) ->
                        searchSpareParts());
    }

    // Configure table columns
    private void configureTable() {

        idColumn.setCellValueFactory(
                new PropertyValueFactory<>("partId")
        );

        codeColumn.setCellValueFactory(
                new PropertyValueFactory<>("partCode")
        );

        nameColumn.setCellValueFactory(
                new PropertyValueFactory<>("partName")
        );

        categoryColumn.setCellValueFactory(
                new PropertyValueFactory<>("category")
        );

        compatibleDeviceColumn.setCellValueFactory(
                new PropertyValueFactory<>("compatibleDevice")
        );

        priceColumn.setCellValueFactory(
                new PropertyValueFactory<>("unitPrice")
        );

        stockColumn.setCellValueFactory(
                new PropertyValueFactory<>("stockQuantity")
        );

        reorderLevelColumn.setCellValueFactory(
                new PropertyValueFactory<>("reorderLevel")
        );
    }

    // Highlight rows when stock is at or below reorder level
    private void configureLowStockHighlight() {

        sparePartTable.setRowFactory(table -> new TableRow<>() {

            @Override
            protected void updateItem(SparePart part, boolean empty) {

                super.updateItem(part, empty);

                if (empty || part == null) {

                    setStyle("");

                } else if (part.isLowStock()) {

                    setStyle("-fx-background-color: #ffe0e0;");

                } else {

                    setStyle("");
                }
            }
        });
    }

    // Add spare part
    @FXML
    private void handleAddPart() {

        try {

            SparePart part = readPartForm();

            boolean success =
                    sparePartService.addSparePart(part);

            if (success) {

                showAlert(
                        Alert.AlertType.INFORMATION,
                        "Success",
                        "Spare part added successfully."
                );

                clearFields();
                loadSpareParts();

            } else {

                showAlert(
                        Alert.AlertType.ERROR,
                        "Failed",
                        "Unable to add spare part."
                );
            }

        } catch (SQLException e) {

            showAlert(
                    Alert.AlertType.ERROR,
                    "Spare Part Error",
                    e.getMessage()
            );

        } catch (NumberFormatException e) {

            showAlert(
                    Alert.AlertType.ERROR,
                    "Invalid Input",
                    "Please enter valid numeric values."
            );
        }
    }

    // Update spare part
    @FXML
    private void handleUpdatePart() {

        SparePart selectedPart =
                sparePartTable.getSelectionModel().getSelectedItem();

        if (selectedPart == null) {

            showAlert(
                    Alert.AlertType.WARNING,
                    "No Selection",
                    "Please select a spare part to update."
            );

            return;
        }

        try {

            SparePart updatedPart = readPartForm();

            updatedPart.setPartId(selectedPart.getPartId());
            updatedPart.setPartCode(selectedPart.getPartCode());

            boolean success =
                    sparePartService.updateSparePart(updatedPart);

            if (success) {

                showAlert(
                        Alert.AlertType.INFORMATION,
                        "Success",
                        "Spare part updated successfully."
                );

                clearFields();
                loadSpareParts();

            } else {

                showAlert(
                        Alert.AlertType.ERROR,
                        "Failed",
                        "Unable to update spare part."
                );
            }

        } catch (SQLException e) {

            showAlert(
                    Alert.AlertType.ERROR,
                    "Update Error",
                    e.getMessage()
            );

        } catch (NumberFormatException e) {

            showAlert(
                    Alert.AlertType.ERROR,
                    "Invalid Input",
                    "Please enter valid numeric values."
            );
        }
    }

    // Restock spare part
    @FXML
    private void handleRestockPart() {

        SparePart selectedPart =
                sparePartTable.getSelectionModel().getSelectedItem();

        if (selectedPart == null) {

            showAlert(
                    Alert.AlertType.WARNING,
                    "No Selection",
                    "Please select a spare part to restock."
            );

            return;
        }

        try {

            int quantity = Integer.parseInt(
                    restockQuantityField.getText().trim()
            );

            if (quantity <= 0) {
                throw new IllegalArgumentException(
                        "Restock quantity must be greater than zero."
                );
            }

            boolean success =
                    sparePartService.restockSparePart(
                            selectedPart.getPartId(),
                            quantity
                    );

            if (success) {

                showAlert(
                        Alert.AlertType.INFORMATION,
                        "Restock Successful",
                        quantity + " units added to " +
                                selectedPart.getPartName() + "."
                );

                restockQuantityField.clear();

                loadSpareParts();

                sparePartTable.getSelectionModel().clearSelection();

                clearFields();
            }

        } catch (NumberFormatException e) {

            showAlert(
                    Alert.AlertType.ERROR,
                    "Invalid Quantity",
                    "Please enter a valid whole number."
            );

        } catch (IllegalArgumentException | SQLException e) {

            showAlert(
                    Alert.AlertType.ERROR,
                    "Restock Error",
                    e.getMessage()
            );
        }
    }

    // Delete spare part
    @FXML
    private void handleDeletePart() {

        SparePart selectedPart =
                sparePartTable.getSelectionModel().getSelectedItem();

        if (selectedPart == null) {

            showAlert(
                    Alert.AlertType.WARNING,
                    "No Selection",
                    "Please select a spare part to delete."
            );

            return;
        }

        Alert confirmation =
                new Alert(Alert.AlertType.CONFIRMATION);

        confirmation.setTitle("Confirm Delete");
        confirmation.setHeaderText("Delete Spare Part");
        confirmation.setContentText(
                "Are you sure you want to delete " +
                        selectedPart.getPartName() + "?"
        );

        Optional<ButtonType> result = confirmation.showAndWait();

        if (result.isEmpty() ||
                result.get() != ButtonType.OK) {

            return;
        }

        try {

            boolean success =
                    sparePartService.deleteSparePart(
                            selectedPart.getPartId()
                    );

            if (success) {

                showAlert(
                        Alert.AlertType.INFORMATION,
                        "Success",
                        "Spare part deleted successfully."
                );

                clearFields();
                loadSpareParts();

            } else {

                showAlert(
                        Alert.AlertType.ERROR,
                        "Failed",
                        "Unable to delete spare part."
                );
            }

        } catch (SQLException e) {

            showAlert(
                    Alert.AlertType.ERROR,
                    "Delete Error",
                    "This spare part may be used in an existing repair.\n" +
                            e.getMessage()
            );

        } catch (IllegalArgumentException e) {

            showAlert(
                    Alert.AlertType.ERROR,
                    "Delete Error",
                    e.getMessage()
            );
        }
    }

    // Read form details
    private SparePart readPartForm() {

        SparePart part = new SparePart();

        part.setPartName(partNameField.getText().trim());
        part.setCategory(categoryField.getText().trim());

        part.setCompatibleDevice(
                compatibleDeviceField.getText().trim()
        );

        part.setUnitPrice(
                new BigDecimal(unitPriceField.getText().trim())
        );

        part.setStockQuantity(
                Integer.parseInt(stockQuantityField.getText().trim())
        );

        part.setReorderLevel(
                Integer.parseInt(reorderLevelField.getText().trim())
        );

        return part;
    }

    // Clear button
    @FXML
    private void handleClearFields() {

        clearFields();
    }

    private void clearFields() {

        partCodeField.clear();
        partNameField.clear();
        categoryField.clear();
        compatibleDeviceField.clear();
        unitPriceField.clear();
        stockQuantityField.clear();
        reorderLevelField.clear();

        if (restockQuantityField != null) {
            restockQuantityField.clear();
        }

        sparePartTable.getSelectionModel().clearSelection();
    }

    // Load spare parts
    private void loadSpareParts() {

        try {

            List<SparePart> parts =
                    sparePartService.getAllSpareParts();

            sparePartList.setAll(parts);

            sparePartTable.setItems(sparePartList);

            // Refresh row styling after stock changes
            sparePartTable.refresh();

        } catch (SQLException e) {

            showAlert(
                    Alert.AlertType.ERROR,
                    "Loading Error",
                    e.getMessage()
            );
        }
    }

    // Search spare parts
    private void searchSpareParts() {

        String keyword = searchField.getText();

        if (keyword == null || keyword.trim().isEmpty()) {

            sparePartTable.setItems(sparePartList);
            return;
        }

        String searchText = keyword.trim().toLowerCase();

        ObservableList<SparePart> filteredList =
                FXCollections.observableArrayList();

        for (SparePart part : sparePartList) {

            if (contains(part.getPartCode(), searchText)
                    || contains(part.getPartName(), searchText)
                    || contains(part.getCategory(), searchText)
                    || contains(part.getCompatibleDevice(), searchText)
                    || String.valueOf(part.getPartId()).contains(searchText)) {

                filteredList.add(part);
            }
        }

        sparePartTable.setItems(filteredList);
    }

    private boolean contains(String value, String keyword) {

        return value != null &&
                value.toLowerCase().contains(keyword);
    }

    // Display selected spare part details
    private void displaySparePartDetails(SparePart part) {

        partCodeField.setText(safeText(part.getPartCode()));
        partNameField.setText(safeText(part.getPartName()));
        categoryField.setText(safeText(part.getCategory()));

        compatibleDeviceField.setText(
                safeText(part.getCompatibleDevice())
        );

        unitPriceField.setText(
                part.getUnitPrice() == null
                        ? ""
                        : part.getUnitPrice().toPlainString()
        );

        stockQuantityField.setText(
                String.valueOf(part.getStockQuantity())
        );

        reorderLevelField.setText(
                String.valueOf(part.getReorderLevel())
        );
    }

    private String safeText(String value) {

        return value == null ? "" : value;
    }

    // Back to dashboard
    @FXML
    private void handleBackToDashboard() {

        try {

            Main.showDashboard();

        } catch (IOException e) {

            showAlert(
                    Alert.AlertType.ERROR,
                    "Navigation Error",
                    e.getMessage()
            );
        }
    }

    // Display alerts
    private void showAlert(
            Alert.AlertType type,
            String title,
            String message) {

        Alert alert = new Alert(type);

        alert.setTitle("ReTech - " + title);
        alert.setHeaderText(title);
        alert.setContentText(message);

        alert.showAndWait();
    }
}