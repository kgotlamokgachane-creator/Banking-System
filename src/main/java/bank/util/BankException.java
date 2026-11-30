package bank.util;

/** One exception type for every business-rule or data problem. The message is safe to show to the user. */
public class BankException extends RuntimeException {
    public BankException(String message) {
        super(message);
    }

    public BankException(String message, Throwable cause) {
        super(message, cause);
    }
}
