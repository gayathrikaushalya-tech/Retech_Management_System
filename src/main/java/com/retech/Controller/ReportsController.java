package com.retech.Controller;

import com.retech.Main;
import com.retech.DAO.PaymentDAO;
import com.retech.Model.Customer;
import com.retech.Model.Repair;
import com.retech.Model.SparePart;
import com.retech.Service.CustomerService;
import com.retech.Service.RepairService;
import com.retech.Service.SparePartService;

import javafx.fxml.FXML;
import javafx.geometry.Side;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Alert;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.util.StringConverter;

import java.io.IOException;
import java.math.BigDecimal;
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
    private Label dateRangeRepairsLabel;

    @FXML
    private Label collectedRepairsLabel;

    @FXML
    private Label revenueLabel;

    @FXML
    private DatePicker startDatePicker;

    @FXML
    private DatePicker endDatePicker;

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

    private final PaymentDAO paymentDAO =
            new PaymentDAO();

    private List<Repair> allRepairs;

    @FXML
    public void initialize() {

        // Configure chart animations and minimum sizes
        statusPieChart.setAnimated(false);
        monthlyRepairBarChart.setAnimated(false);

        statusPieChart.setLabelsVisible(false);
        statusPieChart.setLegendVisible(true);
        statusPieChart.setLegendSide(Side.BOTTOM);
        statusPieChart.setMinHeight(320);
        statusPieChart.setPrefHeight(350);

        monthlyRepairBarChart.setMinHeight(320);
        monthlyRepairBarChart.setPrefHeight(350);

        // Configure whole-number Y-axis values
        NumberAxis yAxis =
                (NumberAxis) monthlyRepairBarChart.getYAxis();

        yAxis.setForceZeroInRange(true);
        yAxis.setTickUnit(1);
        yAxis.setMinorTickVisible(false);

        yAxis.setTickLabelFormatter(
                new StringConverter<Number>() {

                    @Override
                    public String toString(Number number) {

                        return number.doubleValue() % 1 == 0
                                ? String.valueOf(number.intValue())
                                : "";
                    }

                    @Override
                    public Number fromString(String string) {

                        return Double.valueOf(string);
                    }
                });

        // Default reporting period: first day of this month to today
        LocalDate today = LocalDate.now();

        startDatePicker.setValue(
                today.withDayOfMonth(1));

        endDatePicker.setValue(today);

        loadReports();
    }

    // Load all report information
    private void loadReports() {

        try {

            List<Customer> customers =
                    customerService.getAllCustomers();

            allRepairs =
                    repairService.getAllRepairs();

            List<SparePart> lowStockParts =
                    sparePartService.getLowStockParts();

            totalCustomersLabel.setText(
                    String.valueOf(customers.size()));

            totalRepairsLabel.setText(
                    String.valueOf(allRepairs.size()));

            long pendingRepairs = allRepairs.stream()
                    .filter(repair -> repair.getStatus() != null)
                    .filter(repair ->
                            !"Collected".equalsIgnoreCase(
                                    repair.getStatus())
                                    && !"Cancelled".equalsIgnoreCase(
                                    repair.getStatus()))
                    .count();

            pendingRepairsLabel.setText(
                    String.valueOf(pendingRepairs));

            lowStockLabel.setText(
                    String.valueOf(lowStockParts.size()));

            loadRepairStatusChart(allRepairs);
            loadMonthlyRepairChart(allRepairs);

            applyDateFilter();

        } catch (SQLException e) {

            e.printStackTrace();

            showAlert(
                    Alert.AlertType.ERROR,
                    "Database Error",
                    "Unable to load reports. Please check your database connection.\n\n"
                            + e.getMessage());

        } catch (Exception e) {

            e.printStackTrace();

            showAlert(
                    Alert.AlertType.ERROR,
                    "Reports Error",
                    "An unexpected error occurred while loading reports.\n\n"
                            + e.getMessage());
        }
    }

    // Apply selected date range
    @FXML
    private void handleApplyDateFilter() {

        applyDateFilter();
    }

    private void applyDateFilter() {

        if (allRepairs == null) {
            return;
        }

        LocalDate startDate =
                startDatePicker.getValue();

        LocalDate endDate =
                endDatePicker.getValue();

        if (startDate == null || endDate == null) {

            showAlert(
                    Alert.AlertType.WARNING,
                    "Date Required",
                    "Please select both a start date and an end date.");

            return;
        }

        if (startDate.isAfter(endDate)) {

            showAlert(
                    Alert.AlertType.WARNING,
                    "Invalid Date Range",
                    "The start date cannot be later than the end date.");

            return;
        }

        try {

            // Count repairs received during selected period
            long receivedCount = allRepairs.stream()
                    .filter(repair ->
                            repair.getReceivedDate() != null)
                    .filter(repair -> {
                        LocalDate receivedDate =
                                repair.getReceivedDate();

                        return !receivedDate.isBefore(startDate)
                                && !receivedDate.isAfter(endDate);
                    })
                    .count();

            // Count repairs currently marked Collected
            // that were received during selected period
            long collectedCount = allRepairs.stream()
                    .filter(repair ->
                            repair.getReceivedDate() != null)
                    .filter(repair ->
                            "Collected".equalsIgnoreCase(
                                    repair.getStatus()))
                    .filter(repair -> {
                        LocalDate receivedDate =
                                repair.getReceivedDate();

                        return !receivedDate.isBefore(startDate)
                                && !receivedDate.isAfter(endDate);
                    })
                    .count();

            // Calculate actual payments received during period
            BigDecimal revenue =
                    paymentDAO.getRevenueBetweenDates(
                            startDate, endDate);

            dateRangeRepairsLabel.setText(
                    String.valueOf(receivedCount));

            collectedRepairsLabel.setText(
                    String.valueOf(collectedCount));

            revenueLabel.setText(
                    "LKR " + revenue.toPlainString());

        } catch (SQLException e) {

            e.printStackTrace();

            showAlert(
                    Alert.AlertType.ERROR,
                    "Revenue Report Error",
                    "Unable to calculate revenue for the selected period.\n\n"
                            + e.getMessage());

        } catch (Exception e) {

            e.printStackTrace();

            showAlert(
                    Alert.AlertType.ERROR,
                    "Report Error",
                    "Unable to apply the selected date range.\n\n"
                            + e.getMessage());
        }
    }

    // Reset date filters to current month
    @FXML
    private void handleClearDateFilter() {

        LocalDate today = LocalDate.now();

        startDatePicker.setValue(
                today.withDayOfMonth(1));

        endDatePicker.setValue(today);

        applyDateFilter();
    }

    // Repair status pie chart
    private void loadRepairStatusChart(
            List<Repair> repairs) {

        Map<String, Integer> statusCounts =
                new LinkedHashMap<>();

        for (Repair repair : repairs) {

            String status = repair.getStatus();

            if (status == null || status.trim().isEmpty()) {
                status = "Unknown";
            }

            statusCounts.put(
                    status,
                    statusCounts.getOrDefault(status, 0) + 1);
        }

        statusPieChart.getData().clear();

        for (Map.Entry<String, Integer> entry :
                statusCounts.entrySet()) {

            PieChart.Data data =
                    new PieChart.Data(
                            entry.getKey()
                                    + " (" + entry.getValue() + ")",
                            entry.getValue());

            statusPieChart.getData().add(data);
        }

        statusPieChart.setTitle(null);
        statusPieChart.setLabelsVisible(false);
        statusPieChart.setLegendVisible(true);
        statusPieChart.setLegendSide(Side.BOTTOM);
        statusPieChart.setStartAngle(90);
    }

    // Monthly repair bar chart
    private void loadMonthlyRepairChart(
            List<Repair> repairs) {

        monthlyRepairBarChart.getData().clear();

        XYChart.Series<String, Number> series =
                new XYChart.Series<>();

        series.setName("Repairs");

        DateTimeFormatter formatter =
                DateTimeFormatter.ofPattern("MMM yyyy");

        YearMonth currentMonth = YearMonth.now();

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
                            repairCount));
        }

        monthlyRepairBarChart.getData().add(series);

        monthlyRepairBarChart.setTitle(null);
    }

    @FXML
    private void handleRefresh() {

        loadReports();

        showAlert(
                Alert.AlertType.INFORMATION,
                "Refresh Complete",
                "Reports have been refreshed successfully."
        );
    }
    // Return to dashboard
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
                            + e.getMessage());
        }
    }

    // Display alert messages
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