package bank.controller;

import bank.dao.CustomerDAO;
import bank.dao.StaffDAO;
import bank.model.Customer;
import bank.model.Staff;
import bank.util.BankException;
import bank.util.PasswordUtil;

/** Handles login and logout for customers and staff. */
public class LoginController {
    private final CustomerDAO customerDAO;
    private final StaffDAO staffDAO;
    private final Session session;

    public LoginController(CustomerDAO customerDAO, StaffDAO staffDAO, Session session) {
        this.customerDAO = customerDAO;
        this.staffDAO = staffDAO;
        this.session = session;
    }

    public Customer loginCustomer(String username, String password) {
        requireText(username, password);
        Customer customer = customerDAO.findByUsername(PasswordUtil.hashUsername(username)).orElse(null);
        if (customer == null || !customer.checkPassword(password)) {
            throw new BankException("Invalid username or password.");
        }
        session.setCustomer(customer);
        return customer;
    }

    public Staff loginStaff(String username, String password) {
        requireText(username, password);
        Staff staff = staffDAO.findByUsername(PasswordUtil.hashUsername(username)).orElse(null);
        if (staff == null || !staff.checkPassword(password)) {
            throw new BankException("Invalid username or password.");
        }
        session.setStaff(staff);
        return staff;
    }

    public void logout() {
        session.clear();
    }

    private void requireText(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isEmpty()) {
            throw new BankException("Please enter your username and password.");
        }
    }
}
