package application;

import java.math.BigDecimal;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import java.util.function.Function;
import javafx.application.Application;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;

public class MainApp extends Application {
    private static final String TITLE = "Campus Bank ATM";
    private final AtmDao dao = new AtmDao();
    private Stage stage;

    public static void main(String[] args) { launch(args); }

    @Override public void start(Stage primary) {
        stage = primary;
        showLogin();
        stage.show();
    }

    private void showLogin() {
        TextField account = new TextField();
        account.setPromptText("Account number");
        PasswordField pin = new PasswordField();
        pin.setPromptText("PIN");
        Button login = new Button("Log in");
        login.setDefaultButton(true);
        Label status = new Label();
        VBox form = new VBox(8, account, pin, login);
        login.setOnAction(event -> {
            String number = account.getText().strip();
            String secret = pin.getText();
            if (number.isEmpty() || secret.isEmpty()) {
                status.setText("Enter both the account number and PIN.");
                return;
            }
            pin.clear();
            runTask(form, status, () -> dao.login(number, secret), this::showDashboard, "Login successful.");
        });
        display(new VBox(12, new Label(TITLE), form, status), 430, 250);
    }

    private void showDashboard(Account account) {
        int id = account.id();
        String number = account.number();
        String masked = "****" + number.substring(Math.max(0, number.length() - 4));
        Label balance = new Label(money(account.balance()));
        Label status = new Label("Login successful.");
        TextField amount = new TextField();
        amount.setPromptText("Amount, e.g. 20.00");
        Button deposit = new Button("Deposit");
        Button withdraw = new Button("Withdraw");
        Button refresh = new Button("Refresh Balance");
        Button history = new Button("Transaction History");
        Button logout = new Button("Logout");
        HBox buttons = new HBox(8, deposit, withdraw, refresh, history, logout);
        VBox controls = new VBox(8, amount, buttons);
        TableView<Entry> table = historyTable();
        deposit.setOnAction(e -> changeBalance(id, Kind.DEPOSIT, amount, balance, controls, status));
        withdraw.setOnAction(e -> changeBalance(id, Kind.WITHDRAWAL, amount, balance, controls, status));
        refresh.setOnAction(e -> runTask(controls, status, () -> dao.balance(id),
            value -> balance.setText(money(value)), "Balance refreshed."));
        history.setOnAction(e -> runTask(controls, status, () -> dao.history(id),
            entries -> table.getItems().setAll(entries), "History loaded."));
        logout.setOnAction(e -> showLogin());
        VBox root = new VBox(12, new Label(account.name() + " | Account " + masked), balance, controls, status, table);
        VBox.setVgrow(table, Priority.ALWAYS);
        display(root, 760, 470);
    }

    private void changeBalance(int id, Kind kind, TextField input, Label balance, VBox controls, Label status) {
        String text = input.getText().strip();
        if (!text.matches("[0-9]{1,10}(\\.[0-9]{1,2})?")) {
            status.setText("Enter an amount like 20 or 20.50 (up to two decimal places).");
            return;
        }
        BigDecimal amount = new BigDecimal(text);
        if (amount.signum() <= 0) {
            status.setText("Enter an amount greater than zero.");
            return;
        }
        runTask(controls, status, () -> dao.move(id, kind, amount), updated -> {
            balance.setText(money(updated));
            input.clear();
        }, kind == Kind.DEPOSIT ? "Deposit successful." : "Withdrawal successful.");
    }

    private <T> void runTask(Pane controls, Label status, Callable<T> work, Consumer<T> done, String message) {
        Task<T> task = new Task<>() {
            @Override protected T call() throws Exception { return work.call(); }
        };
        controls.setDisable(true);
        status.setText("Processing...");
        task.setOnSucceeded(e -> {
            controls.setDisable(false);
            status.setText(message);
            done.accept(task.getValue());
        });
        task.setOnFailed(e -> {
            controls.setDisable(false);
            Throwable error = task.getException();
            if (error instanceof IllegalArgumentException) {
                status.setText("Failed: " + error.getMessage());
            } else {
                status.setText("Failed: Check MySQL, Connector/J and your database settings.");
                error.printStackTrace();
            }
        });
        Thread worker = new Thread(task, "atm-db-worker");
        worker.setDaemon(true);
        worker.start();
    }

    private TableView<Entry> historyTable() {
        TableView<Entry> table = new TableView<>();
        table.getColumns().add(column("ID", 65, Entry::id));
        table.getColumns().add(column("Date / time", 215, Entry::time));
        table.getColumns().add(column("Type", 140, Entry::kind));
        table.getColumns().add(column("Amount", 135, Entry::amount));
        table.getColumns().add(column("Balance after", 140, Entry::balance));
        table.setPlaceholder(new Label("Click Transaction History to load records."));
        return table;
    }

    private <T> TableColumn<Entry, T> column(String title, double width, Function<Entry, T> value) {
        TableColumn<Entry, T> column = new TableColumn<>(title);
        column.setPrefWidth(width);
        column.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(value.apply(cell.getValue())));
        return column;
    }

    private String money(BigDecimal value) { return "Balance: CAD " + value.toPlainString(); }

    private void display(VBox root, int width, int height) {
        root.setPadding(new Insets(16));
        stage.setTitle(TITLE);
        stage.setScene(new Scene(root, width, height));
    }
}
