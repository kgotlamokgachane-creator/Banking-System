package bank.view;

import bank.model.Transaction;
import bank.util.Money;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.Function;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

/** Shows the transaction history of one account: account, date, time, type, amount. */
public final class HistoryDialog {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

    private HistoryDialog() {
    }

    public static void show(String accountNumber, List<Transaction> history) {
        TableView<Transaction> table = new TableView<>(FXCollections.observableArrayList(history));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new javafx.scene.control.Label("No transactions yet."));
        table.getColumns().add(column("Account", Transaction::getAccountNumber));
        table.getColumns().add(column("Date", t -> t.getTimestamp().format(DATE)));
        table.getColumns().add(column("Time", t -> t.getTimestamp().format(TIME)));
        table.getColumns().add(column("Type", t -> t.getType().name()));
        table.getColumns().add(column("Amount", t -> Money.format(t.getAmount())));
        table.getColumns().add(column("Balance after", t -> Money.format(t.getBalanceAfter())));
        table.getColumns().add(column("Note", Transaction::getNote));
        table.setPrefSize(760, 380);

        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("History - account " + accountNumber);
        dialog.getDialogPane().setContent(table);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.showAndWait();
    }

    private static TableColumn<Transaction, String> column(String title, Function<Transaction, String> value) {
        TableColumn<Transaction, String> col = new TableColumn<>(title);
        col.setCellValueFactory(cell -> new ReadOnlyStringWrapper(value.apply(cell.getValue())));
        return col;
    }
}
