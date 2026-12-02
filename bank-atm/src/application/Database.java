package application;

import java.sql.*;

final class Database {
    private static final String URL = "jdbc:mysql://localhost:3306/campus_atm_db?connectTimeout=5000&socketTimeout=10000";

    static Connection open() throws SQLException {
        String user = System.getenv("ATM_DB_USER");
        String password = System.getenv("ATM_DB_PASSWORD");
        if (user == null || password == null) {
            throw new SQLException("Set ATM_DB_USER and ATM_DB_PASSWORD in the run configuration.");
        }
        return DriverManager.getConnection(URL, user, password);
    }
}
