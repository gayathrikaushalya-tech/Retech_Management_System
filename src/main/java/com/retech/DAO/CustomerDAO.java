package com.retech.DAO;

import com.retech.Model.Customer;
import com.retech.Util.DBConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class CustomerDAO {

    // 1. Add a new customer
    public boolean saveCustomer(Customer customer) throws SQLException {

        if (customer == null) {
            throw new IllegalArgumentException(
                    "Customer information is required.");
        }

        String sql = "INSERT INTO customers " +
                "(customer_code, full_name, email, phone, address) " +
                "VALUES (?, ?, ?, ?, ?)";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, customer.getCustomerCode());
            statement.setString(2, customer.getFullName());
            statement.setString(3, customer.getEmail());
            statement.setString(4, customer.getPhone());
            statement.setString(5, customer.getAddress());

            return statement.executeUpdate() == 1;
        }
    }

    // 2. Update customer details
    public boolean updateCustomer(Customer customer) throws SQLException {

        if (customer == null) {
            throw new IllegalArgumentException(
                    "Customer information is required.");
        }

        if (customer.getCustomerId() <= 0) {
            throw new IllegalArgumentException(
                    "Invalid customer ID.");
        }

        String sql = "UPDATE customers SET full_name=?, email=?, " +
                "phone=?, address=? WHERE customer_id=?";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, customer.getFullName());
            statement.setString(2, customer.getEmail());
            statement.setString(3, customer.getPhone());
            statement.setString(4, customer.getAddress());
            statement.setInt(5, customer.getCustomerId());

            return statement.executeUpdate() == 1;
        }
    }

    // 3. Delete a customer
    public boolean deleteCustomer(int customerId) throws SQLException {

        if (customerId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid customer ID.");
        }

        String sql = "DELETE FROM customers WHERE customer_id=?";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, customerId);

            return statement.executeUpdate() == 1;
        }
    }

    // 4. Get customer by ID
    public Customer getCustomerById(int customerId) throws SQLException {

        if (customerId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid customer ID.");
        }

        String sql = "SELECT customer_id, customer_code, full_name, " +
                "email, phone, address " +
                "FROM customers WHERE customer_id=?";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, customerId);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {
                    return mapCustomer(resultSet);
                }
            }
        }

        return null;
    }

    // 5. Get all customers
    public List<Customer> getAllCustomers() throws SQLException {

        List<Customer> customers = new ArrayList<>();

        String sql = "SELECT customer_id, customer_code, full_name, " +
                "email, phone, address " +
                "FROM customers ORDER BY customer_id DESC";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                customers.add(mapCustomer(resultSet));
            }
        }

        return customers;
    }

    // 6. Convert database records into Customer objects
    private Customer mapCustomer(ResultSet resultSet)
            throws SQLException {

        Customer customer = new Customer();

        customer.setCustomerId(
                resultSet.getInt("customer_id"));

        customer.setCustomerCode(
                resultSet.getString("customer_code"));

        customer.setFullName(
                resultSet.getString("full_name"));

        customer.setEmail(
                resultSet.getString("email"));

        customer.setPhone(
                resultSet.getString("phone"));

        customer.setAddress(
                resultSet.getString("address"));

        return customer;
    }
}
