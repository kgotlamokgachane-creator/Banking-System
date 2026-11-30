package bank.util;

import java.security.SecureRandom;

/** Creates new account numbers (10 digits). The database primary key stops duplicates. */
public final class IdGenerator {
    private static final SecureRandom RANDOM = new SecureRandom();

    private IdGenerator() {
    }

    public static String newAccountNumber() {
        return String.valueOf(1_000_000_000L + RANDOM.nextInt(900_000_000));
    }
}
