package application;

import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

final class AtmDao {
    private static final BigDecimal MAX_BALANCE = new BigDecimal("9999999999.99");

    Account login(String number, String pin) throws SQLException {
        String sql = "SELECT account_id, customer_name, balance FROM accounts "
                   + "WHERE account_number = ? AND pin_hash = SHA2(?, 256)";
        try (Connection c = Database.open(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setString(1, number);
            p.setString(2, pin);
            try (ResultSet r = p.executeQuery()) {
                if (!r.next()) throw new IllegalArgumentException("Incorrect account number or PIN.");
                return new Account(r.getInt("account_id"), number,
                    r.getString("customer_name"), r.getBigDecimal("balance"));
            }
        }
    }

    BigDecimal balance(int id) throws SQLException {
        try (Connection c = Database.open()) { return readBalance(c, id, false); }
    }

    private BigDecimal readBalance(Connection c, int id, boolean lock) throws SQLException {
        String sql = "SELECT balance FROM accounts WHERE account_id = ?";
        if (lock) sql += " FOR UPDATE";
        try (PreparedStatement p = c.prepareStatement(sql)) {
            p.setInt(1, id);
            try (ResultSet r = p.executeQuery()) {
                if (!r.next()) throw new IllegalArgumentException("Account not found.");
                return r.getBigDecimal(1);
            }
        }
    }

    BigDecimal move(int id, Kind kind, BigDecimal amount) throws SQLException {
        if (amount.signum() <= 0 || amount.scale() > 2 || amount.compareTo(MAX_BALANCE) > 0) {
            throw new IllegalArgumentException("Amount must be positive, within range, and have at most two decimals.");
        }
        try (Connection c = Database.open()) {
            c.setAutoCommit(false);
            try {
                BigDecimal current = readBalance(c, id, true);
                BigDecimal next = kind == Kind.DEPOSIT ? current.add(amount) : current.subtract(amount);
                if (next.signum() < 0) throw new IllegalArgumentException("Insufficient funds.");
                if (next.compareTo(MAX_BALANCE) > 0) throw new IllegalArgumentException("Balance limit exceeded.");
                updateBalance(c, id, next);
                insertEntry(c, id, kind, amount, next);
                c.commit();
                return next;
            } catch (SQLException | RuntimeException e) {
                try { c.rollback(); } catch (SQLException rollbackError) { e.addSuppressed(rollbackError); }
                throw e;
            }
        }
    }

    private void updateBalance(Connection c, int id, BigDecimal next) throws SQLException {
        try (PreparedStatement p = c.prepareStatement("UPDATE accounts SET balance = ? WHERE account_id = ?")) {
            p.setBigDecimal(1, next);
            p.setInt(2, id);
            p.executeUpdate();
        }
    }

    private void insertEntry(Connection c, int id, Kind kind, BigDecimal amount, BigDecimal next) throws SQLException {
        String sql = "INSERT INTO transactions (account_id, transaction_type, amount, balance_after) VALUES (?, ?, ?, ?)";
        try (PreparedStatement p = c.prepareStatement(sql)) {
            p.setInt(1, id);
            p.setString(2, kind.name());
            p.setBigDecimal(3, amount);
            p.setBigDecimal(4, next);
            p.executeUpdate();
        }
    }

    List<Entry> history(int id) throws SQLException {
        String sql = "SELECT transaction_id, transaction_time, transaction_type, amount, balance_after "
                   + "FROM transactions WHERE account_id = ? ORDER BY transaction_time DESC, transaction_id DESC";
        List<Entry> entries = new ArrayList<>();
        try (Connection c = Database.open(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setInt(1, id);
            try (ResultSet r = p.executeQuery()) {
                while (r.next()) entries.add(new Entry(r.getLong(1), r.getTimestamp(2).toLocalDateTime(),
                    Kind.valueOf(r.getString(3)), r.getBigDecimal(4), r.getBigDecimal(5)));
            }
        }
        return entries;
    }
}
