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

        // Validate customer name
        if (customer.getFullName() == null ||
                customer.getFullName().trim().isEmpty()) {

            throw new IllegalArgumentException(
                    "Customer name is required.");
        }

        customer.setFullName(
                customer.getFullName().trim());

        // Validate phone number
        if (customer.getPhone() == null ||
                customer.getPhone().trim().isEmpty()) {

            throw new IllegalArgumentException(
                    "Customer phone number is required.");
        }

        String phone = customer.getPhone().trim();

        if (!isValidPhoneNumber(phone)) {
            throw new IllegalArgumentException(
                    "Please enter a valid phone number. " +
                            "Example: 0771234567 or +94771234567.");
        }

        customer.setPhone(phone);

        // Validate email address
        // Email is optional and stored in lowercase
        String email = customer.getEmail();

        if (email != null && !email.trim().isEmpty()) {

            email = email.trim().toLowerCase();

            if (!email.matches(
                    "^[a-z0-9._%+-]+@[a-z0-9.-]+\\.[a-z]{2,}$")) {

                throw new IllegalArgumentException(
                        "Please enter a valid email address.");
            }

            customer.setEmail(email);

        } else {
            customer.setEmail("");
        }

        // Validate physical address (required)
        String address = customer.getAddress();

        if (address == null || address.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Customer address is required.");
        }

        address = address.trim();

        // Reject numbers alone
        if (address.matches("^[0-9\\s./,-]+$")) {
            throw new IllegalArgumentException(
                    "Please enter a proper physical address, " +
                            "not numbers alone.");
        }

        // Reject an email address entered as the entire address
        if (address.matches(
                "(?i)^[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,}$")) {

            throw new IllegalArgumentException(
                    "Please enter a physical address, " +
                            "not an email address.");
        }

        customer.setAddress(address);
    }

    // 7. Validate Sri Lankan and international phone numbers
    private boolean isValidPhoneNumber(String phone) {

        // Remove spaces, hyphens and brackets
        String normalized = phone.replaceAll("[\\s()-]", "");

        // Sri Lankan mobile: 07XXXXXXXX
        if (normalized.matches("^07[0-9]{8}$")) {
            return true;
        }

        // Sri Lankan mobile with country code: +947XXXXXXXX
        if (normalized.matches("^\\+947[0-9]{8}$")) {
            return true;
        }

        // Sri Lankan mobile with country code without +
        if (normalized.matches("^947[0-9]{8}$")) {
            return true;
        }

        // International number: + followed by 8 to 15 digits
        return normalized.matches("^\\+[1-9][0-9]{7,14}$");
    }

    // 8. Check whether an error is a foreign-key violation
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

    // 9. Generate customer code
    private String generateCustomerCode() {

        return "CUS-" + System.currentTimeMillis();
    }
}