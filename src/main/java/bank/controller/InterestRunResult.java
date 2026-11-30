package bank.controller;

import java.util.List;

/** Summary of one month-end interest run, shown to the staff member. */
public record InterestRunResult(int paid, int skipped, int alreadyPaid, double totalPaid,
                                List<String> cancelledAccounts) {
}
