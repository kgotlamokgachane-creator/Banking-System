package bank.view;

import bank.controller.CustomerController;
import bank.controller.RegistrationRequest;
import bank.util.BankException;
import java.util.ArrayList;
import java.util.List;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/** Boundary class: the customer registration form (individual or company). */
public class RegisterView extends StackPane {
    private final GridPane grid = new GridPane();
    private int row = 0;

    public RegisterView(CustomerController controller, Navigator navigator) {
        Label title = new Label("Register as a customer");
        title.getStyleClass().add("title");

        ComboBox<String> kind = new ComboBox<>(FXCollections.observableArrayList("Individual", "Company"));
        kind.setValue("Individual");
        TextField firstName = new TextField();
        TextField surname = new TextField();
        TextField companyName = new TextField();
        TextField idNumber = new TextField();
        TextField address = new TextField();
        TextField phone = new TextField();
        CheckBox employed = new CheckBox("I am currently employed");
        TextField username = new TextField();
        PasswordField password = new PasswordField();
        PasswordField confirm = new PasswordField();

        grid.setHgap(12);
        grid.setVgap(10);
        addRow("Registering as", kind);
        List<Node> personOnly = new ArrayList<>(addRow("First name", firstName));
        personOnly.addAll(addRow("Surname", surname));
        List<Node> companyOnly = new ArrayList<>(addRow("Company name", companyName));
        Label idLabel = new Label("ID number");
        grid.add(idLabel, 0, row);
        grid.add(idNumber, 1, row++);
        addRow("Address", address);
        addRow("Phone", phone);
        personOnly.addAll(addRow("Employment", employed));
        addRow("Username", username);
        addRow("Password", password);
        addRow("Confirm password", confirm);

        Runnable refresh = () -> {
            boolean company = "Company".equals(kind.getValue());
            personOnly.forEach(n -> show(n, !company));
            companyOnly.forEach(n -> show(n, company));
            idLabel.setText(company ? "Registration number" : "ID number");
        };
        kind.setOnAction(e -> refresh.run());
        refresh.run();

        Label error = new Label();
        error.getStyleClass().add("error");
        error.setWrapText(true);

        Button submit = new Button("Register");
        submit.getStyleClass().add("primary");
        submit.setOnAction(e -> {
            try {
                controller.register(new RegistrationRequest("Company".equals(kind.getValue()),
                        firstName.getText(), surname.getText(), companyName.getText(), idNumber.getText(),
                        address.getText(), phone.getText(), employed.isSelected(),
                        username.getText(), password.getText(), confirm.getText()));
                Dialogs.info("Registration successful. You can now log in.");
                navigator.showLogin();
            } catch (BankException ex) {
                error.setText(ex.getMessage());
            }
        });
        Button back = new Button("Back to login");
        back.setOnAction(e -> navigator.showLogin());

        VBox card = new VBox(14, title, grid, error, new HBox(10, submit, back));
        card.getStyleClass().add("card");
        card.setMaxWidth(520);
        card.setPadding(new Insets(28));

        getChildren().add(card);
        setAlignment(Pos.CENTER);
        getStyleClass().add("backdrop");
    }

    private List<Node> addRow(String label, Node field) {
        Label l = new Label(label);
        grid.add(l, 0, row);
        grid.add(field, 1, row++);
        if (field instanceof TextField tf) {
            tf.setPrefWidth(280);
        }
        return List.of(l, field);
    }

    private static void show(Node node, boolean visible) {
        node.setVisible(visible);
        node.setManaged(visible);
    }
}
