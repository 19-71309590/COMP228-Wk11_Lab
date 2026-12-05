package ca.campusbank.atm.service;

import ca.campusbank.atm.dao.AccountDao;
import ca.campusbank.atm.dao.DatabaseConnection;
import ca.campusbank.atm.dao.TransactionDao;
import ca.campusbank.atm.model.Account;
import ca.campusbank.atm.model.BankTransaction;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

public class AtmService {
    private final AccountDao accounts = new AccountDao();
    private final TransactionDao transactions = new TransactionDao();
    private static final BigDecimal MAX_BALANCE = new BigDecimal("9999999999.99");

    public Account login(String accountNumber, String pin) throws SQLException {
        return accounts.login(accountNumber, pin);
    }

    public BigDecimal getBalance(int accountId) throws SQLException {
        return accounts.getBalance(accountId);
    }

    public List<BankTransaction> getHistory(int accountId) throws SQLException {
        return transactions.findByAccount(accountId);
    }

    public BigDecimal parseAmount(String text) {
        if (text == null || !text.trim().matches("[0-9]+(\\.[0-9]{1,2})?")) {
            throw new IllegalArgumentException("Enter a positive amount with up to two decimal places.");
        }
        BigDecimal amount = new BigDecimal(text.trim());
        validateAmount(amount);
        return amount.setScale(2);
    }

    private void validateAmount(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0 || amount.scale() > 2
                || amount.compareTo(MAX_BALANCE) > 0) {
            throw new IllegalArgumentException("Invalid amount. Enter a positive amount with up to two decimal places.");
        }
    }

    public BigDecimal deposit(int accountId, BigDecimal amount) throws SQLException {
        return process(accountId, amount, false);
    }

    public BigDecimal withdraw(int accountId, BigDecimal amount) throws SQLException {
        return process(accountId, amount, true);
    }

    private BigDecimal process(int accountId, BigDecimal amount, boolean withdrawal)
            throws SQLException {
        validateAmount(amount);
        amount = amount.setScale(2);
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                // Lock the account row until COMMIT or ROLLBACK.
                BigDecimal current = accounts.lockBalance(conn, accountId);
                if (withdrawal && amount.compareTo(current) > 0) {
                    throw new IllegalArgumentException("Insufficient funds.");
                }
                BigDecimal updated = withdrawal ? current.subtract(amount) : current.add(amount);
                if (updated.compareTo(MAX_BALANCE) > 0) {
                    throw new IllegalArgumentException("Balance exceeds the database limit.");
                }
                accounts.updateBalance(conn, accountId, updated);
                transactions.insert(conn, accountId,
                        withdrawal ? "WITHDRAWAL" : "DEPOSIT", amount, updated);
                conn.commit();
                return updated;
            } catch (SQLException | RuntimeException ex) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackError) {
                    ex.addSuppressed(rollbackError);
                }
                throw ex;
            }
        }
    }
}
