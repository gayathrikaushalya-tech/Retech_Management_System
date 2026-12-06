package com.retech.Controller;

import com.retech.Main;
import com.retech.Model.Repair;
import com.retech.Model.RepairPartAllocation;
import com.retech.Model.SparePart;
import com.retech.Service.RepairPartAllocationService;
import com.retech.Service.RepairService;
import com.retech.Service.SparePartService;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

public class RepairPartAllocationController {

    @FXML private ComboBox<Repair> repairComboBox;
    @FXML private ComboBox<SparePart> partComboBox;
    @FXML private TextField quantityField;

    @FXML private TableView<RepairPartAllocation> allocationTable;

    @FXML private TableColumn<RepairPartAllocation, String> allocationIdColumn;
    @FXML private TableColumn<RepairPartAllocation, String> repairIdColumn;
    @FXML private TableColumn<RepairPartAllocation, String> partIdColumn;
    @FXML private TableColumn<RepairPartAllocation, String> quantityColumn;
    @FXML private TableColumn<RepairPartAllocation, String> unitPriceColumn;
    @FXML private TableColumn<RepairPartAllocation, String> lineTotalColumn;

    @FXML private Label partsTotalLabel;

    private final RepairPartAllocationService allocationService =
            new RepairPartAllocationService();

    private final RepairService repairService =
            new RepairService();

    private final SparePartService sparePartService =
            new SparePartService();

    private final ObservableList<RepairPartAllocation> allocationList =
            FXCollections.observableArrayList();

    private final ObservableList<Repair> repairList =
            FXCollections.observableArrayList();

    private final ObservableList<SparePart> sparePartList =
            FXCollections.observableArrayList();


    // 1. Initialize page
    @FXML
    public void initialize() {

        configureTable();

        configureRepairComboBox();

        configurePartComboBox();

        allocationTable.setItems(allocationList);

        partsTotalLabel.setText("Parts Total: 0.00");

        loadRepairs();

        loadSpareParts();

        repairComboBox.valueProperty().addListener(
                (observable, oldValue, newValue) -> {

                    if (newValue != null) {
                        loadAllocations();
                    } else {
                        allocationList.clear();
                        partsTotalLabel.setText("Parts Total: 0.00");
                    }
                }
        );
    }


    // 2. Configure repair dropdown
    private void configureRepairComboBox() {

        repairComboBox.setItems(repairList);

        repairComboBox.setPromptText("Select a repair");

        repairComboBox.setCellFactory(listView ->
                new ListCell<Repair>() {

                    @Override
                    protected void updateItem(Repair repair, boolean empty) {

                        super.updateItem(repair, empty);

                        if (empty || repair == null) {
                            setText(null);
                        } else {
                            setText(formatRepair(repair));
                        }
                    }
                }
        );

        repairComboBox.setButtonCell(
                new ListCell<Repair>() {

                    @Override
                    protected void updateItem(Repair repair, boolean empty) {

                        super.updateItem(repair, empty);

                        if (empty || repair == null) {
                            setText(null);
                        } else {
                            setText(formatRepair(repair));
                        }
                    }
                }
        );
    }


    // 3. Format repair dropdown display
    private String formatRepair(Repair repair) {

        return repair.getRepairCode()
                + " - "
                + repair.getDeviceType()
                + " "
                + repair.getBrand()
                + " "
                + repair.getModel()
                + " ["
                + repair.getStatus()
                + "]";
    }


    // 4. Configure spare-part dropdown
    private void configurePartComboBox() {

        partComboBox.setItems(sparePartList);

        partComboBox.setPromptText("Select a spare part");

        partComboBox.setCellFactory(listView ->
                new ListCell<SparePart>() {

                    @Override
                    protected void updateItem(SparePart part, boolean empty) {

                        super.updateItem(part, empty);

                        if (empty || part == null) {
                            setText(null);
                        } else {
                            setText(formatSparePart(part));
                        }
                    }
                }
        );

        partComboBox.setButtonCell(
                new ListCell<SparePart>() {

                    @Override
                    protected void updateItem(SparePart part, boolean empty) {

                        super.updateItem(part, empty);

                        if (empty || part == null) {
                            setText(null);
                        } else {
                            setText(formatSparePart(part));
                        }
                    }
                }
        );
    }


    // 5. Format spare-part dropdown display
    private String formatSparePart(SparePart part) {

        return part.getPartCode()
                + " - "
                + part.getPartName()
                + " | "
                + formatAmount(part.getUnitPrice())
                + " | Stock: "
                + part.getStockQuantity();
    }


    // 6. Load repairs
    private void loadRepairs() {

        try {

            List<Repair> repairs =
                    repairService.getAllRepairs();

            repairList.setAll(repairs);

        } catch (SQLException e) {

            showAlert(
                    Alert.AlertType.ERROR,
                    "Repair Loading Error",
                    "Unable to load repairs.\n" + e.getMessage()
            );
        }
    }


    // 7. Load available spare parts
    private void loadSpareParts() {

        try {

            List<SparePart> parts =
                    sparePartService.getAllSpareParts();

            sparePartList.setAll(
                    parts.stream()
                            .filter(part -> part.getStockQuantity() > 0)
                            .toList()
            );

        } catch (SQLException e) {

            showAlert(
                    Alert.AlertType.ERROR,
                    "Spare Part Loading Error",
                    "Unable to load spare parts.\n" + e.getMessage()
            );
        }
    }


    // 8. Configure allocation table
    private void configureTable() {

        allocationIdColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        String.valueOf(
                                data.getValue().getAllocationId()
                        )
                )
        );

        repairIdColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        String.valueOf(
                                data.getValue().getRepairId()
                        )
                )
        );

        partIdColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        String.valueOf(
                                data.getValue().getPartId()
                        )
                )
        );

        quantityColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        String.valueOf(
                                data.getValue().getQuantity()
                        )
                )
        );

        unitPriceColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        formatAmount(
                                data.getValue().getRecordedUnitPrice()
                        )
                )
        );

        lineTotalColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        formatAmount(
                                data.getValue().getLineTotal()
                        )
                )
        );
    }


    // 9. Allocate a spare part
    @FXML
    private void handleAllocatePart() {

        Repair selectedRepair = repairComboBox.getValue();

        SparePart selectedPart = partComboBox.getValue();

        if (selectedRepair == null) {

            showAlert(
                    Alert.AlertType.WARNING,
                    "Repair Required",
                    "Please select a repair."
            );

            return;
        }

        if (selectedPart == null) {

            showAlert(
                    Alert.AlertType.WARNING,
                    "Spare Part Required",
                    "Please select a spare part."
            );

            return;
        }

        try {

            String quantityText = quantityField.getText();

            if (quantityText == null || quantityText.trim().isEmpty()) {
                throw new IllegalArgumentException(
                        "Please enter the allocation quantity."
                );
            }

            int quantity = Integer.parseInt(quantityText.trim());

            if (quantity <= 0) {
                throw new IllegalArgumentException(
                        "Quantity must be greater than zero."
                );
            }

            if (quantity > selectedPart.getStockQuantity()) {
                throw new IllegalArgumentException(
                        "Insufficient stock. Available quantity: "
                                + selectedPart.getStockQuantity()
                );
            }

            RepairPartAllocation allocation =
                    new RepairPartAllocation();

            allocation.setRepairId(selectedRepair.getRepairId());

            allocation.setPartId(selectedPart.getPartId());

            allocation.setQuantity(quantity);

            boolean success =
                    allocationService.allocatePart(allocation);

            if (success) {

                showAlert(
                        Alert.AlertType.INFORMATION,
                        "Success",
                        "Spare part allocated successfully. "
                                + "Stock has been updated."
                );

                quantityField.clear();

                loadSpareParts();

                loadAllocations();

            } else {

                showAlert(
                        Alert.AlertType.ERROR,
                        "Allocation Failed",
                        "Unable to allocate the spare part."
                );
            }

        } catch (NumberFormatException e) {

            showAlert(
                    Alert.AlertType.WARNING,
                    "Invalid Quantity",
                    "Please enter a valid whole number for quantity."
            );

        } catch (IllegalArgumentException e) {

            showAlert(
                    Alert.AlertType.WARNING,
                    "Validation Error",
                    e.getMessage()
            );

        } catch (SQLException e) {

            showAlert(
                    Alert.AlertType.ERROR,
                    "Database Error",
                    e.getMessage()
            );
        }
    }


    // 10. Load allocations button
    @FXML
    private void handleLoadAllocations() {

        if (repairComboBox.getValue() == null) {

            showAlert(
                    Alert.AlertType.WARNING,
                    "Repair Required",
                    "Please select a repair first."
            );

            return;
        }

        loadAllocations();
    }


    // 11. Load allocations for selected repair
    private void loadAllocations() {

        Repair selectedRepair = repairComboBox.getValue();

        if (selectedRepair == null) {

            allocationList.clear();

            partsTotalLabel.setText("Parts Total: 0.00");

            return;
        }

        try {

            int repairId = selectedRepair.getRepairId();

            allocationList.setAll(
                    allocationService.getAllocationsByRepairId(repairId)
            );

            BigDecimal total =
                    allocationService.getPartsTotal(repairId);

            partsTotalLabel.setText(
                    "Parts Total: " + formatAmount(total)
            );

        } catch (IllegalArgumentException e) {

            showAlert(
                    Alert.AlertType.WARNING,
                    "Validation Error",
                    e.getMessage()
            );

        } catch (SQLException e) {

            showAlert(
                    Alert.AlertType.ERROR,
                    "Database Error",
                    e.getMessage()
            );
        }
    }


    // 12. Remove allocation and restore stock
    @FXML
    private void handleRemoveAllocation() {

        RepairPartAllocation selected =
                allocationTable.getSelectionModel().getSelectedItem();

        if (selected == null) {

            showAlert(
                    Alert.AlertType.WARNING,
                    "No Selection",
                    "Please select an allocation from the table."
            );

            return;
        }

        try {

            boolean success =
                    allocationService.removeAllocation(
                            selected.getAllocationId()
                    );

            if (success) {

                showAlert(
                        Alert.AlertType.INFORMATION,
                        "Success",
                        "Allocation removed and stock restored successfully."
                );

                loadSpareParts();

                loadAllocations();

            } else {

                showAlert(
                        Alert.AlertType.WARNING,
                        "Operation Failed",
                        "The selected allocation could not be found."
                );
            }

        } catch (IllegalArgumentException e) {

            showAlert(
                    Alert.AlertType.WARNING,
                    "Validation Error",
                    e.getMessage()
            );

        } catch (SQLException e) {

            showAlert(
                    Alert.AlertType.ERROR,
                    "Database Error",
                    e.getMessage()
            );
        }
    }


    // 13. Clear fields
    @FXML
    private void handleClearFields() {

        repairComboBox.setValue(null);

        partComboBox.setValue(null);

        quantityField.clear();

        allocationList.clear();

        partsTotalLabel.setText("Parts Total: 0.00");
    }


    // 14. Return to dashboard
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


    // 15. Format monetary values
    private String formatAmount(BigDecimal amount) {

        if (amount == null) {
            return "0.00";
        }

        return amount.setScale(
                2,
                java.math.RoundingMode.HALF_UP
        ).toPlainString();
    }


    // 16. Display alert
    private void showAlert(
            Alert.AlertType type,
            String title,
            String message) {

        Alert alert = new Alert(type);

        alert.setTitle("ReTech - Repair Parts Allocation");

        alert.setHeaderText(title);

        alert.setContentText(message);

        alert.showAndWait();
    }
}
