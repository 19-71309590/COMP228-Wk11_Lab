package ca.campusbank.atm.controller;

import ca.campusbank.atm.model.Account;
import ca.campusbank.atm.service.AtmService;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;

public class LoginController {
    private final Stage stage;
    private final AtmService service = new AtmService();

    public LoginController(Stage stage) { this.stage = stage; }

    public void show() {
        Label title = new Label("Campus Bank - ATM Login");
        title.setStyle("-fx-font-size: 24px; -fx-font-weight: bold;");
        TextField accountField = new TextField();
        PasswordField pinField = new PasswordField();
        accountField.setPromptText("Account number");
        pinField.setPromptText("PIN");
        Button loginButton = new Button("Login");
        loginButton.setDefaultButton(true);
        Label status = new Label("Enter your test credentials.");
        status.setWrapText(true);
        ProgressIndicator progress = new ProgressIndicator();
        progress.setPrefSize(25, 25);
        progress.setVisible(false);
        progress.setManaged(false);

        GridPane form = new GridPane();
        form.setHgap(12);
        form.setVgap(12);
        form.setAlignment(Pos.CENTER);
        form.addRow(0, new Label("Account Number:"), accountField);
        form.addRow(1, new Label("PIN:"), pinField);
        HBox actions = new HBox(10, loginButton, progress);
        actions.setAlignment(Pos.CENTER);
        VBox root = new VBox(20, title, form, actions, status);
        root.setAlignment(Pos.CENTER);
        root.setPadding(new Insets(25));

        loginButton.setOnAction(e -> {
            String accountNumber = accountField.getText().trim();
            String pin = pinField.getText();
            if (accountNumber.isEmpty() || pin.isBlank()) {
                status.setStyle("-fx-text-fill: #b00020;");
                status.setText("Enter both account number and PIN.");
                return;
            }
            status.setStyle("");
            status.setText("Processing...");
            loginButton.setDisable(true);
            accountField.setDisable(true);
            pinField.setDisable(true);
            progress.setManaged(true);
            progress.setVisible(true);

            Task<Account> task = new Task<>() {
                @Override
                protected Account call() throws Exception {
                    return service.login(accountNumber, pin);
                }
            };
            // Task handlers run on the JavaFX Application Thread.
            Runnable finish = () -> {
                loginButton.setDisable(false);
                accountField.setDisable(false);
                pinField.setDisable(false);
                progress.setVisible(false);
                progress.setManaged(false);
                pinField.clear();
            };
            task.setOnSucceeded(event -> {
                finish.run();
                Account account = task.getValue();
                if (account == null) {
                    status.setStyle("-fx-text-fill: #b00020;");
                    status.setText("Invalid account number or PIN.");
                } else {
                    new DashboardController(stage, account).show();
                }
            });
            task.setOnFailed(event -> {
                finish.run();
                status.setStyle("-fx-text-fill: #b00020;");
                status.setText("Database connection failed. Check MySQL and ATM_DB_PASSWORD.");
                task.getException().printStackTrace();
            });
            Thread worker = new Thread(task, "atm-login");
            worker.setDaemon(true);
            worker.start();
        });
        stage.setTitle("Campus Bank - ATM Login");
        stage.setScene(new Scene(root, 500, 340));
        stage.show();
    }
}
