package bank.model;

/** Implemented only by the accounts that earn interest (Savings and Investment). */
public interface InterestBearing {
    double getInterestRate();

    double calculateInterest();

    void payInterest();
}
