package ca.campusbank.atm.dao;

import ca.campusbank.atm.model.Account;
import java.math.BigDecimal;
import java.sql.*;

public class AccountDao {
    public Account login(String accountNumber, String pin) throws SQLException {
        String sql = "SELECT account_id, account_number, customer_name, balance "
                + "FROM accounts WHERE account_number = ? AND pin_hash = SHA2(?, 256)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, accountNumber);
            stmt.setString(2, pin);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return new Account(rs.getInt("account_id"),
                            rs.getString("account_number"), rs.getString("customer_name"),
                            rs.getBigDecimal("balance"));
                }
            }
        }
        return null;
    }

    public BigDecimal getBalance(int accountId) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                     "SELECT balance FROM accounts WHERE account_id = ?")) {
            stmt.setInt(1, accountId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) return rs.getBigDecimal("balance");
                throw new SQLException("Account not found.");
            }
        }
    }

    // The caller owns the connection and transaction.
    public BigDecimal lockBalance(Connection conn, int accountId) throws SQLException {
        String sql = "SELECT balance FROM accounts WHERE account_id = ? FOR UPDATE";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, accountId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) return rs.getBigDecimal("balance");
                throw new SQLException("Account not found.");
            }
        }
    }

    public void updateBalance(Connection conn, int accountId, BigDecimal balance)
            throws SQLException {
        String sql = "UPDATE accounts SET balance = ? WHERE account_id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setBigDecimal(1, balance);
            stmt.setInt(2, accountId);
            if (stmt.executeUpdate() != 1) throw new SQLException("Balance update failed.");
        }
    }
}
