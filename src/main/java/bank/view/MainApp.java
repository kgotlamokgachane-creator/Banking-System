package bank.view;

import bank.controller.Controllers;
import bank.util.DataSeeder;
import bank.util.Database;
import javafx.application.Application;
import javafx.stage.Stage;

/** Starts the application: opens the database, adds sample data on first run, shows the login screen. */
public class MainApp extends Application {
    @Override
    public void start(Stage stage) {
        Database db = Database.file();
        db.createSchema();
        DataSeeder.seedIfEmpty(db);

        Navigator navigator = new Navigator(stage, Controllers.create(db));
        stage.setMinWidth(900);
        stage.setMinHeight(620);
        navigator.showLogin();
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
