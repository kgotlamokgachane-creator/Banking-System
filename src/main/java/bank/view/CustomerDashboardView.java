package bank.view;

import bank.controller.AccountController;
import bank.controller.LoginController;
import bank.model.Account;
import bank.util.BankException;
import bank.util.Money;
import java.util.Optional;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/** Boundary class: the customer dashboard (accounts, balances, search, deposit, withdraw, history). */
public class CustomerDashboardView extends BorderPane {
    private final AccountController accounts;
    private final TableView<Account> table = AccountTables.create(false);
    private final TextField search = new TextField();
    private final Label total = new Label();

    public CustomerDashboardView(AccountController accounts, LoginController login, Navigator navigator,
                                 String customerName) {
        this.accounts = accounts;

        Label welcome = new Label("Welcome, " + customerName);
        welcome.getStyleClass().add("header-title");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button logout = new Button("Log out");
        logout.setOnAction(e -> {
            login.logout();
            navigator.showLogin();
        });
        HBox header = new HBox(welcome, spacer, logout);
        header.getStyleClass().add("header");
        header.setAlignment(Pos.CENTER_LEFT);
        setTop(header);

        search.setPromptText("Search my accounts by account number");
        search.textProperty().addListener((obs, old, now) -> refresh());
        Button openAccount = new Button("Open new account");
        openAccount.getStyleClass().add("primary");
        openAccount.setOnAction(e -> {
            Optional<Boolean> submitted = new OpenAccountDialog(accounts).showAndWait();
            if (submitted.orElse(false)) {
                Dialogs.info("Application submitted. It will appear as PENDING until bank staff approve it.");
                refresh();
            }
        });
        HBox top = new HBox(10, search, openAccount);
        HBox.setHgrow(search, Priority.ALWAYS);

        Button deposit = new Button("Deposit");
        deposit.setOnAction(e -> transact("Deposit"));
        Button withdraw = new Button("Withdraw");
        withdraw.setOnAction(e -> transact("Withdraw"));
        Button history = new Button("View history");
        history.setOnAction(e -> showHistory());
        total.getStyleClass().add("total");
        Region spacer2 = new Region();
        HBox.setHgrow(spacer2, Priority.ALWAYS);
        HBox actions = new HBox(10, deposit, withdraw, history, spacer2, total);
        actions.setAlignment(Pos.CENTER_LEFT);

        VBox body = new VBox(12, top, table, actions);
        VBox.setVgrow(table, Priority.ALWAYS);
        body.setPadding(new Insets(18));
        setCenter(body);

        refresh();
    }

    private void refresh() {
        try {
            table.setItems(FXCollections.observableArrayList(accounts.findMyAccounts(search.getText())));
            total.setText("Total balance (approved accounts): " + Money.format(accounts.getMyTotalBalance()));
        } catch (BankException ex) {
            Dialogs.error(ex.getMessage());
        }
    }

    private Account selected() {
        Account a = table.getSelectionModel().getSelectedItem();
        if (a == null) {
            Dialogs.info("Please select an account in the table first.");
        }
        return a;
    }

    private void transact(String kind) {
        Account a = selected();
        if (a == null) {
            return;
        }
        Optional<String> amount = Dialogs.askText(kind, kind + " amount (BWP) for account " + a.getAccountNumber() + ":");
        if (amount.isEmpty()) {
            return;
        }
        try {
            double newBalance = kind.equals("Deposit")
                    ? accounts.deposit(a.getAccountNumber(), amount.get(), "")
                    : accounts.withdraw(a.getAccountNumber(), amount.get());
            Dialogs.info(kind + " successful. New balance: " + Money.format(newBalance));
        } catch (BankException ex) {
            Dialogs.error(ex.getMessage());
        }
        refresh();
    }

    private void showHistory() {
        Account a = selected();
        if (a == null) {
            return;
        }
        try {
            HistoryDialog.show(a.getAccountNumber(), accounts.getHistory(a.getAccountNumber()));
        } catch (BankException ex) {
            Dialogs.error(ex.getMessage());
        }
    }
}
