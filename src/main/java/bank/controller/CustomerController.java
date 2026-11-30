package bank.controller;

import bank.dao.CustomerDAO;
import bank.model.Customer;
import bank.util.BankException;
import bank.util.PasswordUtil;

/** Registers new customers: validates the form, then hands a Customer to the DAO. */
public class CustomerController {
    private final CustomerDAO customerDAO;

    public CustomerController(CustomerDAO customerDAO) {
        this.customerDAO = customerDAO;
    }

    public Customer register(RegistrationRequest r) {
        String first = clean(r.firstName());
        String surname = clean(r.surname());
        String company = clean(r.companyName());
        String idNumber = clean(r.idNumber());
        String address = clean(r.address());
        String phone = clean(r.phone());
        String username = clean(r.username());

        if (r.company()) {
            require(company, "Please enter the company name.");
        } else {
            require(first, "Please enter the first name.");
            require(surname, "Please enter the surname.");
        }
        require(idNumber, r.company() ? "Please enter the company registration number." : "Please enter the ID number.");
        if (!idNumber.matches("[A-Za-z0-9]{5,20}")) {
            throw new BankException("The ID number must be 5-20 letters or digits.");
        }
        require(address, "Please enter the address.");
        require(phone, "Please enter the phone number.");
        if (!phone.matches("[+0-9 ]{7,16}")) {
            throw new BankException("The phone number may only contain digits, spaces and +.");
        }
        if (username.length() < 4) {
            throw new BankException("The username must be at least 4 characters.");
        }
        String password = r.password() == null ? "" : r.password();
        if (password.length() < 6) {
            throw new BankException("The password must be at least 6 characters.");
        }
        if (!password.equals(r.confirmPassword())) {
            throw new BankException("The two passwords do not match.");
        }

        String hashedUsername = PasswordUtil.hashUsername(username);
        if (customerDAO.findByUsername(hashedUsername).isPresent()) {
            throw new BankException("That username is already taken.");
        }
        if (customerDAO.findByIdNumber(idNumber).isPresent()) {
            throw new BankException("A customer with that ID number is already registered.");
        }

        // a company is treated as employed, so it may open a Cheque account
        boolean employed = r.company() || r.employed();
        Customer customer = new Customer(customerDAO.nextCustomerId(), idNumber,
                r.company() ? null : first, r.company() ? null : surname, r.company() ? company : null,
                address, phone, hashedUsername, PasswordUtil.hashPassword(password), employed);
        customerDAO.create(customer);
        return customer;
    }

    private static String clean(String s) {
        return s == null ? "" : s.trim();
    }

    private static void require(String value, String message) {
        if (value.isEmpty()) {
            throw new BankException(message);
        }
    }
}
