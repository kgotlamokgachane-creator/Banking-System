package bank.view;

import bank.controller.InterestRunResult;
import bank.controller.LoginController;
import bank.controller.StaffController;
import bank.model.Account;
import bank.util.BankException;
import bank.util.Money;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/** Boundary class: staff screens (search accounts, approve applications, month-end interest). */
public class StaffDashboardView extends BorderPane {
    private final StaffController staff;
    private final TableView<Account> searchTable = AccountTables.create(true);
    private final TableView<Account> pendingTable = AccountTables.create(true);

    public StaffDashboardView(StaffController staff, LoginController login, Navigator navigator, String staffName) {
        this.staff = staff;

        Label welcome = new Label("Staff: " + staffName);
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

        TabPane tabs = new TabPane(searchTab(), pendingTab(), interestTab());
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        setCenter(tabs);
        refreshPending();
    }

    private Tab searchTab() {
        TextField query = new TextField();
        query.setPromptText("ID number, account number or customer name");
        HBox.setHgrow(query, Priority.ALWAYS);
        Button go = new Button("Search");
        go.getStyleClass().add("primary");
        Runnable run = () -> {
            try {
                searchTable.setItems(FXCollections.observableArrayList(staff.search(query.getText())));
            } catch (BankException ex) {
                Dialogs.error(ex.getMessage());
            }
        };
        go.setOnAction(e -> run.run());
        query.setOnAction(e -> run.run());

        Button history = new Button("View history of selected account");
        history.setOnAction(e -> showHistory(searchTable.getSelectionModel().getSelectedItem()));

        VBox box = new VBox(12, new HBox(10, query, go), searchTable, history);
        VBox.setVgrow(searchTable, Priority.ALWAYS);
        box.setPadding(new Insets(18));
        return new Tab("Search accounts", box);
    }

    private Tab pendingTab() {
        Button approve = new Button("Approve");
        approve.getStyleClass().add("primary");
        approve.setOnAction(e -> decide(true));
        Button reject = new Button("Reject");
        reject.setOnAction(e -> decide(false));
        Button reload = new Button("Refresh");
        reload.setOnAction(e -> refreshPending());
        Label note = new Label("A rejected customer has to submit a new application.");
        note.getStyleClass().add("muted");

        VBox box = new VBox(12, pendingTable, new HBox(10, approve, reject, reload), note);
        VBox.setVgrow(pendingTable, Priority.ALWAYS);
        box.setPadding(new Insets(18));
        return new Tab("Pending applications", box);
    }

    private Tab interestTab() {
        Label info = new Label("Pays 5% (Investment) and 0.05% (Savings) of each balance. "
                + "Accounts that already received interest this month are skipped.");
        info.setWrapText(true);
        TextArea result = new TextArea();
        result.setEditable(false);
        result.setPrefRowCount(8);
        Button run = new Button("Run month-end interest");
        run.getStyleClass().add("primary");
        run.setOnAction(e -> {
            if (!Dialogs.confirm("Pay this month's interest into all eligible accounts?")) {
                return;
            }
            try {
                InterestRunResult r = staff.payMonthlyInterest();
                result.setText("Accounts paid: " + r.paid() + "\nTotal interest paid: " + Money.format(r.totalPaid())
                        + "\nSkipped (nothing to pay): " + r.skipped()
                        + "\nAlready paid this month: " + r.alreadyPaid()
                        + "\nCancelled after 3 failed attempts: " + r.cancelledAccounts().size()
                        + (r.cancelledAccounts().isEmpty() ? "" : "  " + r.cancelledAccounts()));
            } catch (BankException ex) {
                Dialogs.error(ex.getMessage());
            }
        });
        VBox box = new VBox(12, info, run, result);
        box.setPadding(new Insets(18));
        return new Tab("Month-end interest", box);
    }

    private void refreshPending() {
        try {
            pendingTable.setItems(FXCollections.observableArrayList(staff.getPendingApplications()));
        } catch (BankException ex) {
            Dialogs.error(ex.getMessage());
        }
    }

    private void decide(boolean approve) {
        Account a = pendingTable.getSelectionModel().getSelectedItem();
        if (a == null) {
            Dialogs.info("Please select an application first.");
            return;
        }
        try {
            if (approve) {
                staff.approve(a.getAccountNumber());
            } else {
                staff.reject(a.getAccountNumber());
            }
        } catch (BankException ex) {
            Dialogs.error(ex.getMessage());
        }
        refreshPending();
    }

    private void showHistory(Account a) {
        if (a == null) {
            Dialogs.info("Please select an account first.");
            return;
        }
        try {
            HistoryDialog.show(a.getAccountNumber(), staff.getHistory(a.getAccountNumber()));
        } catch (BankException ex) {
            Dialogs.error(ex.getMessage());
        }
    }
}
