package bank.controller;

import bank.model.Customer;
import bank.model.Staff;

/** Remembers who is logged in. Shared by the controllers. */
public class Session {
    private Customer customer;
    private Staff staff;

    public void setCustomer(Customer customer) {
        this.customer = customer;
        this.staff = null;
    }

    public void setStaff(Staff staff) {
        this.staff = staff;
        this.customer = null;
    }

    public void clear() {
        customer = null;
        staff = null;
    }

    public Customer getCustomer() {
        return customer;
    }

    public Staff getStaff() {
        return staff;
    }
}
