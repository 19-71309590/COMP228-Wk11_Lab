package ca.campusbank.atm.dao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DatabaseConnection {
    private static final String URL =
            "jdbc:mysql://localhost:3306/campus_atm_db?connectTimeout=5000&socketTimeout=15000";
    private static final String USER = "root";
    private static final String PASSWORD = System.getenv("ATM_DB_PASSWORD");

    public static Connection getConnection() throws SQLException {
        if (PASSWORD == null) {
            throw new SQLException("Set ATM_DB_PASSWORD in the run configuration.");
        }
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}
