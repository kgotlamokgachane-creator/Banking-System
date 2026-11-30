package bank.view;

import bank.model.Account;
import bank.util.Money;
import java.util.function.Function;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

/** Builds the account table used by both dashboards. Display only. */
public final class AccountTables {
    private AccountTables() {
    }

    public static TableView<Account> create(boolean showOwner) {
        TableView<Account> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new javafx.scene.control.Label("No accounts to show."));
        table.getColumns().add(column("Account No.", Account::getAccountNumber));
        if (showOwner) {
            table.getColumns().add(column("Customer", a -> a.getOwner().getDisplayName()));
            table.getColumns().add(column("ID Number", a -> a.getOwner().getIdNumber()));
        }
        table.getColumns().add(column("Type", Account::getAccountType));
        table.getColumns().add(column("Branch", Account::getBranch));
        table.getColumns().add(column("Status", a -> a.getStatus().name()));
        table.getColumns().add(column("Balance", a -> Money.format(a.getBalance())));
        return table;
    }

    private static TableColumn<Account, String> column(String title, Function<Account, String> value) {
        TableColumn<Account, String> col = new TableColumn<>(title);
        col.setCellValueFactory(cell -> new ReadOnlyStringWrapper(value.apply(cell.getValue())));
        return col;
    }
}
