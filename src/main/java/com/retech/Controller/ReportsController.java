package com.retech.Controller;

import com.retech.Main;
import com.retech.Model.Customer;
import com.retech.Model.Repair;
import com.retech.Model.SparePart;
import com.retech.Service.CustomerService;
import com.retech.Service.RepairService;
import com.retech.Service.SparePartService;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;

import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ReportsController {

    @FXML
    private Label totalCustomersLabel;

    @FXML
    private Label totalRepairsLabel;

    @FXML
    private Label pendingRepairsLabel;

    @FXML
    private Label lowStockLabel;

    @FXML
    private PieChart statusPieChart;

    @FXML
    private BarChart<String, Number> monthlyRepairBarChart;

    private final CustomerService customerService =
            new CustomerService();

    private final RepairService repairService =
            new RepairService();

    private final SparePartService sparePartService =
            new SparePartService();

    @FXML
    public void initialize() {

        statusPieChart.setAnimated(false);
        monthlyRepairBarChart.setAnimated(false);

        loadReports();
    }

    private void loadReports() {

        try {

            List<Customer> customers =
                    customerService.getAllCustomers();

            List<Repair> repairs =
                    repairService.getAllRepairs();

            List<SparePart> lowStockParts =
                    sparePartService.getLowStockParts();

            // Update dashboard statistics
            totalCustomersLabel.setText(
                    String.valueOf(customers.size())
            );

            totalRepairsLabel.setText(
                    String.valueOf(repairs.size())
            );

            long pendingRepairs = repairs.stream()
                    .filter(repair -> repair.getStatus() != null)
                    .filter(repair ->
                            !"Collected".equalsIgnoreCase(
                                    repair.getStatus()
                            )
                                    && !"Cancelled".equalsIgnoreCase(
                                    repair.getStatus()
                            )
                    )
                    .count();

            pendingRepairsLabel.setText(
                    String.valueOf(pendingRepairs)
            );

            lowStockLabel.setText(
                    String.valueOf(lowStockParts.size())
            );

            // Update charts
            loadRepairStatusChart(repairs);
            loadMonthlyRepairChart(repairs);

        } catch (SQLException e) {

            e.printStackTrace();

            showAlert(
                    Alert.AlertType.ERROR,
                    "Database Error",
                    "Unable to load reports. Please check your database connection.\n\n"
                            + e.getMessage()
            );

        } catch (Exception e) {

            e.printStackTrace();

            showAlert(
                    Alert.AlertType.ERROR,
                    "Reports Error",
                    "An unexpected error occurred while loading reports.\n\n"
                            + e.getMessage()
            );
        }
    }

    private void loadRepairStatusChart(List<Repair> repairs) {

        Map<String, Integer> statusCounts =
                new LinkedHashMap<>();

        for (Repair repair : repairs) {

            String status = repair.getStatus();

            if (status == null || status.trim().isEmpty()) {
                status = "Unknown";
            }

            statusCounts.put(
                    status,
                    statusCounts.getOrDefault(status, 0) + 1
            );
        }

        statusPieChart.getData().clear();

        for (Map.Entry<String, Integer> entry :
                statusCounts.entrySet()) {

            PieChart.Data data = new PieChart.Data(
                    entry.getKey(),
                    entry.getValue()
            );

            statusPieChart.getData().add(data);
        }

        statusPieChart.setTitle("Repairs by Status");

        statusPieChart.setLabelsVisible(true);
        statusPieChart.setLegendVisible(true);
    }

    private void loadMonthlyRepairChart(List<Repair> repairs) {

        monthlyRepairBarChart.getData().clear();

        XYChart.Series<String, Number> series =
                new XYChart.Series<>();

        series.setName("Repairs");

        DateTimeFormatter formatter =
                DateTimeFormatter.ofPattern("MMM yyyy");

        YearMonth currentMonth =
                YearMonth.now();

        // Current month and previous five months
        for (int i = 5; i >= 0; i--) {

            YearMonth month =
                    currentMonth.minusMonths(i);

            int repairCount = 0;

            for (Repair repair : repairs) {

                LocalDate receivedDate =
                        repair.getReceivedDate();

                if (receivedDate != null
                        && YearMonth.from(receivedDate).equals(month)) {

                    repairCount++;
                }
            }

            series.getData().add(
                    new XYChart.Data<>(
                            month.format(formatter),
                            repairCount
                    )
            );
        }

        monthlyRepairBarChart.getData().add(series);

        monthlyRepairBarChart.setTitle(
                "Repairs Received During the Last Six Months"
        );
    }

    @FXML
    private void handleRefresh() {

        loadReports();
    }

    @FXML
    private void handleBackToDashboard() {

        try {

            Main.showDashboard();

        } catch (IOException e) {

            e.printStackTrace();

            showAlert(
                    Alert.AlertType.ERROR,
                    "Navigation Error",
                    "Unable to return to the dashboard.\n\n"
                            + e.getMessage()
            );
        }
    }

    private void showAlert(
            Alert.AlertType type,
            String title,
            String message) {

        Alert alert = new Alert(type);

        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);

        alert.showAndWait();
    }
}
