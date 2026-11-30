package bank.view;

import bank.controller.LoginController;
import bank.util.BankException;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/** Boundary class: shows the login form and passes what was typed to LoginController. */
public class LoginView extends StackPane {
    public LoginView(LoginController controller, Navigator navigator) {
        Label title = new Label("Banking System");
        title.getStyleClass().add("title");
        Label subtitle = new Label("Please log in to continue");
        subtitle.getStyleClass().add("muted");

        ToggleGroup role = new ToggleGroup();
        RadioButton customerRole = new RadioButton("Customer");
        RadioButton staffRole = new RadioButton("Bank staff");
        customerRole.setToggleGroup(role);
        staffRole.setToggleGroup(role);
        customerRole.setSelected(true);

        TextField username = new TextField();
        username.setPromptText("Username");
        PasswordField password = new PasswordField();
        password.setPromptText("Password");

        Label error = new Label();
        error.getStyleClass().add("error");
        error.setWrapText(true);

        Button login = new Button("Log in");
        login.getStyleClass().add("primary");
        login.setMaxWidth(Double.MAX_VALUE);
        login.setDefaultButton(true);
        login.setOnAction(e -> {
            try {
                if (staffRole.isSelected()) {
                    navigator.showStaffDashboard(controller.loginStaff(username.getText(), password.getText()).getFullName());
                } else {
                    navigator.showCustomerDashboard(controller.loginCustomer(username.getText(), password.getText()).getDisplayName());
                }
            } catch (BankException ex) {
                error.setText(ex.getMessage());
                password.clear();
            }
        });

        Hyperlink register = new Hyperlink("New customer? Register here");
        register.setOnAction(e -> navigator.showRegister());

        VBox card = new VBox(12, title, subtitle, new HBox(16, customerRole, staffRole), username, password,
                error, login, register);
        card.getStyleClass().add("card");
        card.setMaxWidth(360);
        card.setPadding(new Insets(28));
        card.setAlignment(Pos.CENTER_LEFT);

        getChildren().add(card);
        setAlignment(Pos.CENTER);
        getStyleClass().add("backdrop");
    }
}
