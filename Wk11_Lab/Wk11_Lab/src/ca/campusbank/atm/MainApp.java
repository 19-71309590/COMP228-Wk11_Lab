package ca.campusbank.atm;

import ca.campusbank.atm.controller.LoginController;
import javafx.application.Application;
import javafx.stage.Stage;

public class MainApp extends Application {
    @Override
    public void start(Stage stage) {
        new LoginController(stage).show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
