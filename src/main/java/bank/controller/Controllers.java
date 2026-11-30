package bank.controller;

import bank.dao.AccountDAO;
import bank.dao.CustomerDAO;
import bank.dao.StaffDAO;
import bank.util.Database;

/** Wires the DAOs and the controllers together once, so the views just ask for what they need. */
public record Controllers(LoginController login, CustomerController customers,
                          AccountController accounts, StaffController staff) {

    public static Controllers create(Database db) {
        Session session = new Session();
        CustomerDAO customerDAO = new CustomerDAO(db);
        AccountDAO accountDAO = new AccountDAO(db);
        StaffDAO staffDAO = new StaffDAO(db);
        return new Controllers(
                new LoginController(customerDAO, staffDAO, session),
                new CustomerController(customerDAO),
                new AccountController(accountDAO, session),
                new StaffController(accountDAO, session));
    }
}
