package bank.view;

import bank.controller.Controllers;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

/** Switches between screens. */
public class Navigator {
    private final Stage stage;
    private final Controllers controllers;

    public Navigator(Stage stage, Controllers controllers) {
        this.stage = stage;
        this.controllers = controllers;
    }

    public void showLogin() {
        show(new LoginView(controllers.login(), this), "Banking System - Login");
    }

    public void showRegister() {
        show(new RegisterView(controllers.customers(), this), "Banking System - Register");
    }

    public void showCustomerDashboard(String customerName) {
        show(new CustomerDashboardView(controllers.accounts(), controllers.login(), this, customerName),
                "Banking System - My Accounts");
    }

    public void showStaffDashboard(String staffName) {
        show(new StaffDashboardView(controllers.staff(), controllers.login(), this, staffName),
                "Banking System - Staff");
    }

    private void show(Parent root, String title) {
        if (stage.getScene() == null) {
            Scene scene = new Scene(root, 980, 660);
            scene.getStylesheets().add(Navigator.class.getResource("/styles.css").toExternalForm());
            stage.setScene(scene);
        } else {
            stage.getScene().setRoot(root);
        }
        stage.setTitle(title);
    }
}
