package bank.view;

import bank.controller.AccountController;
import bank.util.BankException;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

/** Boundary class: the "apply for an account" form. Result is true when an application was submitted. */
public class OpenAccountDialog extends Dialog<Boolean> {
    public OpenAccountDialog(AccountController controller) {
        setTitle("Open a new account");
        ButtonType submitType = new ButtonType("Submit application", ButtonBar.ButtonData.OK_DONE);
        getDialogPane().getButtonTypes().addAll(submitType, ButtonType.CANCEL);

        ComboBox<String> type = new ComboBox<>(FXCollections.observableArrayList("Savings", "Investment", "Cheque"));
        type.setValue("Savings");
        TextField deposit = new TextField();
        deposit.setPromptText("Opening deposit (BWP)");
        TextField branch = new TextField("Gaborone Main");
        TextField employer = new TextField();
        TextField employerAddress = new TextField();
        employer.disableProperty().bind(type.valueProperty().isNotEqualTo("Cheque"));
        employerAddress.disableProperty().bind(type.valueProperty().isNotEqualTo("Cheque"));

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.addRow(0, new Label("Account type"), type);
        grid.addRow(1, new Label("Opening deposit"), deposit);
        grid.addRow(2, new Label("Branch"), branch);
        grid.addRow(3, new Label("Employer name"), employer);
        grid.addRow(4, new Label("Employer address"), employerAddress);

        Label rules = new Label("Investment needs at least BWP500.00 to open. Cheque is for employed customers only. "
                + "Bank staff must approve every application.");
        rules.setWrapText(true);
        rules.getStyleClass().add("muted");
        rules.setMaxWidth(380);
        Label error = new Label();
        error.getStyleClass().add("error");
        error.setWrapText(true);
        error.setMaxWidth(380);

        VBox content = new VBox(12, rules, grid, error);
        content.setPadding(new Insets(10));
        getDialogPane().setContent(content);

        // Submit through the controller; if it refuses, show the reason and keep the dialog open.
        Button ok = (Button) getDialogPane().lookupButton(submitType);
        ok.addEventFilter(ActionEvent.ACTION, e -> {
            try {
                controller.applyForAccount(type.getValue(), deposit.getText(), branch.getText(),
                        employer.getText(), employerAddress.getText());
            } catch (BankException ex) {
                error.setText(ex.getMessage());
                e.consume();
            }
        });
        setResultConverter(button -> button == submitType);
    }
}
