package ca.campusbank.atm.controller;

import ca.campusbank.atm.model.Account;
import ca.campusbank.atm.model.BankTransaction;
import ca.campusbank.atm.service.AtmService;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;

public class DashboardController {
    private final Stage stage;
    private final Account account;
    private final AtmService service = new AtmService();
    private final Label balanceLabel = new Label();
    private final Label status = new Label("Ready.");
    private final TextField amountField = new TextField();
    private final TableView<BankTransaction> table = new TableView<>();
    private final Button deposit = new Button("Deposit");
    private final Button withdraw = new Button("Withdraw");
    private final Button refresh = new Button("Refresh Balance");
    private final Button history = new Button("Transaction History");
    private final Button logout = new Button("Logout");
    private final Button secondAtm = new Button("Open Second ATM (Demo)");
    private final ProgressIndicator progress = new ProgressIndicator();

    public DashboardController(Stage stage, Account account) {
        this.stage = stage;
        this.account = account;
    }

    public void show() {
        Label title = new Label("Campus Bank - ATM Dashboard");
        title.setStyle("-fx-font-size: 24px; -fx-font-weight: bold;");
        String number = account.getAccountNumber();
        String masked = "****" + number.substring(Math.max(0, number.length() - 4));
        Label customer = new Label("Welcome, " + account.getCustomerName());
        Label accountNumber = new Label("Account: " + masked);
        balanceLabel.setStyle("-fx-font-size: 25px; -fx-font-weight: bold;");
        setBalance(account.getBalance());
        VBox header = new VBox(8, title, customer, accountNumber, balanceLabel);
        amountField.setPromptText("e.g. 50.00");
        amountField.setPrefWidth(160);
        HBox amountRow = new HBox(10, new Label("Amount ($):"), amountField, deposit, withdraw);
        amountRow.setAlignment(Pos.CENTER_LEFT);
        HBox navigation = new HBox(10, refresh, history, logout, secondAtm);
        navigation.setAlignment(Pos.CENTER_LEFT);
        configureTable();
        VBox center = new VBox(12, amountRow, navigation, new Label("Transaction History"), table);
        VBox.setVgrow(table, Priority.ALWAYS);
        progress.setPrefSize(25, 25);
        progress.setVisible(false);
        progress.setManaged(false);
        status.setWrapText(true);
        HBox bottom = new HBox(10, progress, status);
        bottom.setAlignment(Pos.CENTER_LEFT);
        BorderPane root = new BorderPane();
        root.setPadding(new Insets(20));
        root.setTop(header);
        root.setCenter(center);
        root.setBottom(bottom);
        BorderPane.setMargin(center, new Insets(20, 0, 15, 0));
        deposit.setOnAction(e -> processAmount(false));
        withdraw.setOnAction(e -> processAmount(true));
        refresh.setOnAction(e -> runTask(() -> service.getBalance(account.getAccountId()), value -> {
            setBalance(value);
            setStatus("Balance refreshed successfully.", false);
        }));
        history.setOnAction(e -> runTask(() -> service.getHistory(account.getAccountId()), this::showHistory));
        logout.setOnAction(e -> new LoginController(stage).show());
        // A second independent login/session for the required concurrency demo.
        secondAtm.setOnAction(e -> new LoginController(new Stage()).show());
        stage.setTitle("Campus Bank - ATM Dashboard");
        stage.setScene(new Scene(root, 850, 540));
        stage.show();
    }

    private void configureTable() {
        TableColumn<BankTransaction, Long> id = new TableColumn<>("ID");
        id.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getTransactionId()));
        TableColumn<BankTransaction, String> date = new TableColumn<>("Date / Time");
        DateTimeFormatter format = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        date.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTransactionTime().format(format)));
        TableColumn<BankTransaction, String> type = new TableColumn<>("Type");
        type.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTransactionType()));
        TableColumn<BankTransaction, String> amount = new TableColumn<>("Amount ($)");
        amount.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getAmount().toPlainString()));
        TableColumn<BankTransaction, String> after = new TableColumn<>("Balance After ($)");
        after.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getBalanceAfter().toPlainString()));
        table.getColumns().add(id);
        table.getColumns().add(date);
        table.getColumns().add(type);
        table.getColumns().add(amount);
        table.getColumns().add(after);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("Select Transaction History to load records."));
    }

    private void processAmount(boolean withdrawal) {
        final BigDecimal amount;
        try {
            amount = service.parseAmount(amountField.getText());
        } catch (IllegalArgumentException ex) {
            setStatus(ex.getMessage(), true);
            return;
        }
        int id = account.getAccountId();
        runTask(() -> withdrawal ? service.withdraw(id, amount) : service.deposit(id, amount), value -> {
            setBalance(value);
            amountField.clear();
            // The previous history view is now stale. Reload using History.
            table.getItems().clear();
            setStatus((withdrawal ? "Withdrawal" : "Deposit") + " successful! New balance: $"
                    + value.toPlainString(), false);
        });
    }

    private void showHistory(List<BankTransaction> records) {
        table.setItems(FXCollections.observableArrayList(records));
        setStatus("Loaded " + records.size() + " transaction(s).", false);
    }

    private void setBalance(BigDecimal value) {
        balanceLabel.setText("Balance: $" + value.toPlainString());
    }

    private void setStatus(String message, boolean error) {
        status.setText(message);
        status.setStyle(error ? "-fx-text-fill: #b00020;" : "-fx-text-fill: #167545;");
    }

    private void setBusy(boolean busy) {
        for (Button button : new Button[]{deposit, withdraw, refresh, history, logout, secondAtm}) {
            button.setDisable(busy);
        }
        amountField.setDisable(busy);
        progress.setVisible(busy);
        progress.setManaged(busy);
    }

    // Every JDBC operation runs off the JavaFX Application Thread.
    private <T> void runTask(Callable<T> operation, Consumer<T> onSuccess) {
        setBusy(true);
        status.setStyle("");
        status.setText("Processing...");
        Task<T> task = new Task<>() {
            @Override
            protected T call() throws Exception {
                return operation.call();
            }
        };
        task.setOnSucceeded(event -> {
            setBusy(false);
            onSuccess.accept(task.getValue());
        });
        task.setOnFailed(event -> {
            setBusy(false);
            Throwable ex = task.getException();
            if (ex instanceof IllegalArgumentException) {
                setStatus(ex.getMessage(), true);
            } else {
                setStatus("Database operation failed. Check MySQL and try Refresh Balance.", true);
                ex.printStackTrace();
            }
        });
        Thread worker = new Thread(task, "atm-operation");
        worker.setDaemon(true);
        worker.start();
    }
}
