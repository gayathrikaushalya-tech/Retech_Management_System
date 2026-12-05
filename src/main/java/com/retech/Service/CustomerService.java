package com.retech.Service;

import com.retech.DAO.CustomerDAO;
import com.retech.Model.Customer;

import java.sql.SQLException;
import java.util.List;

public class CustomerService {

    private final CustomerDAO customerDAO = new CustomerDAO();

    // 1. Register a new customer
    public boolean addCustomer(Customer customer) throws SQLException {

        validateCustomer(customer);

        if (customer.getCustomerCode() == null ||
                customer.getCustomerCode().trim().isEmpty()) {

            customer.setCustomerCode(generateCustomerCode());
        }

        customer.setCustomerCode(
                customer.getCustomerCode().trim());

        return customerDAO.saveCustomer(customer);
    }

    // 2. Update customer
    public boolean updateCustomer(Customer customer) throws SQLException {

        if (customer == null || customer.getCustomerId() <= 0) {
            throw new IllegalArgumentException(
                    "Invalid customer information.");
        }

        validateCustomer(customer);

        return customerDAO.updateCustomer(customer);
    }

    // 3. Delete customer
    public boolean deleteCustomer(int customerId) throws SQLException {

        if (customerId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid customer ID.");
        }

        Customer existing = customerDAO.getCustomerById(customerId);

        if (existing == null) {
            throw new IllegalArgumentException(
                    "Customer not found.");
        }

        try {
            boolean deleted = customerDAO.deleteCustomer(customerId);

            if (!deleted) {
                throw new SQLException(
                        "Customer could not be deleted.");
            }

            return true;

        } catch (SQLException e) {

            if (isForeignKeyViolation(e)) {
                throw new IllegalArgumentException(
                        "This customer cannot be deleted because " +
                                "they have existing repair records. " +
                                "Keep the customer record for repair history.", e);
            }

            throw e;
        }
    }

    // 4. Get customer by ID
    public Customer getCustomerById(int customerId) throws SQLException {

        if (customerId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid customer ID.");
        }

        return customerDAO.getCustomerById(customerId);
    }

    // 5. Get all customers
    public List<Customer> getAllCustomers() throws SQLException {

        return customerDAO.getAllCustomers();
    }

    // 6. Validate customer information
    private void validateCustomer(Customer customer) {

        if (customer == null) {
            throw new IllegalArgumentException(
                    "Customer information is required.");
        }

        if (customer.getFullName() == null ||
                customer.getFullName().trim().isEmpty()) {

            throw new IllegalArgumentException(
                    "Customer name is required.");
        }

        if (customer.getPhone() == null ||
                customer.getPhone().trim().isEmpty()) {

            throw new IllegalArgumentException(
                    "Customer phone number is required.");
        }

        String email = customer.getEmail();

        if (email != null && !email.trim().isEmpty() &&
                !email.trim().matches(
                        "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")) {

            throw new IllegalArgumentException(
                    "Please enter a valid email address.");
        }
    }

    // 7. Check whether an error is a foreign-key violation
    private boolean isForeignKeyViolation(SQLException e) {

        SQLException current = e;

        while (current != null) {

            if ("23000".equals(current.getSQLState()) &&
                    current.getErrorCode() == 1451) {
                return true;
            }

            current = current.getNextException();
        }

        return false;
    }

    // 8. Generate customer code
    private String generateCustomerCode() {

        return "CUS-" + System.currentTimeMillis();
    }
}
