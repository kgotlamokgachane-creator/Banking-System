package bank.controller;

/** The raw text from the registration screen. */
public record RegistrationRequest(boolean company, String firstName, String surname, String companyName,
                                  String idNumber, String address, String phone, boolean employed,
                                  String username, String password, String confirmPassword) {
}
