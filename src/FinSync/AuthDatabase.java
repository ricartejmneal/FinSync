package FinSync;

import java.io.IOException;
import io.github.cdimascio.dotenv.Dotenv;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Base64;
import java.util.List;
import java.util.Locale;

final class AuthDatabase {
    private static final String DEFAULT_URL = "jdbc:mysql://localhost:3306/finsync";
    private static final String TABLE = "finsync_users";
    private static final Dotenv dotenv = Dotenv.load();

    static final class AuthException extends RuntimeException {
        AuthException(String message) {
            super(message);
        }

        AuthException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    private AuthDatabase() {}

    static void initialize() {
        try (Connection connection = openConnection()) {
            try (Statement statement = connection.createStatement()) {
                statement.executeQuery("SELECT 1 FROM " + TABLE + " LIMIT 0").close();
            } catch (SQLException ex) {
                throw new AuthException(
                        "Could not read the FinSync accounts table. Create the database and table by running "
                                + "database.sql in MySQL, then restart FinSync.",
                        ex);
            }
            migrateLegacyAccounts(connection);
        } catch (SQLException ex) {
            throw databaseError("connect to MySQL", ex);
        }
    }

    static String createAccount(String name, String email, String password, boolean acceptedDatabaseStorage) {
        if (name.isBlank()) throw new IllegalArgumentException("Please enter your full name.");
        if (email.isBlank()) throw new IllegalArgumentException("Please enter your email address.");
        if (!email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+"))
            throw new IllegalArgumentException("Please enter a valid email address.");
        if (password.length() < 8)
            throw new IllegalArgumentException("Password must be at least 8 characters.");
        if (!acceptedDatabaseStorage)
            throw new IllegalArgumentException("Please confirm that you understand your account is stored in MySQL.");

        String normalizedEmail = normalize(email);
        String passwordSalt = newSalt();
        String passwordHash = hashPassword(password, passwordSalt);
        String recoveryCode = generateRecoveryCode();
        String recoverySalt = newSalt();
        String recoveryHash = hashPassword(recoveryCode, recoverySalt);
        String sql = "INSERT INTO " + TABLE
                + " (email, full_name, password_salt, password_hash, recovery_salt, recovery_hash)"
                + " VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection connection = openConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, normalizedEmail);
            statement.setString(2, name.trim());
            statement.setString(3, passwordSalt);
            statement.setString(4, passwordHash);
            statement.setString(5, recoverySalt);
            statement.setString(6, recoveryHash);
            statement.executeUpdate();
            return recoveryCode;
        } catch (SQLException ex) {
            if ("23000".equals(ex.getSQLState()))
                throw new IllegalArgumentException("That email address is already registered.");
            throw databaseError("create the account", ex);
        }
    }

    static FinSyncAuth.User authenticate(String email, String password) {
        if (email.isBlank() || password.isBlank())
            throw new IllegalArgumentException("Please enter your email and password.");

        String sql = "SELECT full_name, email, password_salt, password_hash FROM " + TABLE + " WHERE email = ?";
        try (Connection connection = openConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, normalize(email));
            try (ResultSet results = statement.executeQuery()) {
                if (!results.next()) throw invalidCredentials();
                String actualHash = hashPassword(password, results.getString("password_salt"));
                if (!MessageDigest.isEqual(
                        actualHash.getBytes(StandardCharsets.UTF_8),
                        results.getString("password_hash").getBytes(StandardCharsets.UTF_8)))
                    throw invalidCredentials();
                return new FinSyncAuth.User(results.getString("full_name"), results.getString("email"));
            }
        } catch (SQLException ex) {
            throw databaseError("sign in", ex);
        }
    }

    static String ensureRecoveryCode(String identifier) {
        String normalizedEmail = normalize(identifier);
        String sql = "SELECT recovery_salt, recovery_hash FROM " + TABLE + " WHERE email = ?";
        try (Connection connection = openConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, normalizedEmail);
            try (ResultSet results = statement.executeQuery()) {
                if (!results.next()) throw invalidRecoveryCode();
                if (results.getString("recovery_hash") != null) return null;

                String recoveryCode = generateRecoveryCode();
                String recoverySalt = newSalt();
                String recoveryHash = hashPassword(recoveryCode, recoverySalt);
                try (PreparedStatement update = connection.prepareStatement(
                        "UPDATE " + TABLE + " SET recovery_salt = ?, recovery_hash = ? WHERE email = ?")) {
                    update.setString(1, recoverySalt);
                    update.setString(2, recoveryHash);
                    update.setString(3, normalizedEmail);
                    update.executeUpdate();
                }
                return recoveryCode;
            }
        } catch (SQLException ex) {
            throw databaseError("save the account recovery code", ex);
        }
    }

    static void resetPassword(String identifier, String recoveryCode, String newPassword, String confirmPassword) {
        if (identifier.isBlank() || recoveryCode.isBlank())
            throw new IllegalArgumentException("Enter your email and recovery code.");
        if (newPassword.length() < 8)
            throw new IllegalArgumentException("Password must be at least 8 characters.");
        if (!newPassword.equals(confirmPassword))
            throw new IllegalArgumentException("The passwords do not match.");

        String normalizedEmail = normalize(identifier);
        String sql = "SELECT recovery_salt, recovery_hash FROM " + TABLE + " WHERE email = ?";
        try (Connection connection = openConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, normalizedEmail);
            try (ResultSet results = statement.executeQuery()) {
                if (!results.next()) throw invalidRecoveryCode();
                String recoverySalt = results.getString("recovery_salt");
                String expectedHash = results.getString("recovery_hash");
                if (recoverySalt == null || expectedHash == null
                        || !MessageDigest.isEqual(
                                hashPassword(recoveryCode, recoverySalt).getBytes(StandardCharsets.UTF_8),
                                expectedHash.getBytes(StandardCharsets.UTF_8)))
                    throw invalidRecoveryCode();
            }

            String passwordSalt = newSalt();
            String passwordHash = hashPassword(newPassword, passwordSalt);
            try (PreparedStatement update = connection.prepareStatement(
                    "UPDATE " + TABLE + " SET password_salt = ?, password_hash = ? WHERE email = ?")) {
                update.setString(1, passwordSalt);
                update.setString(2, passwordHash);
                update.setString(3, normalizedEmail);
                if (update.executeUpdate() != 1) throw invalidRecoveryCode();
            }
        } catch (SQLException ex) {
            throw databaseError("reset the password", ex);
        }
    }

    private static Connection openConnection() throws SQLException {
        String username = dotenv.get("FINSYNC_DB_USER");
        if (username == null || username.isBlank())
            throw new AuthException("Set the FINSYNC_DB_USER environment variable before starting FinSync.");

        String url = dotenv.get("FINSYNC_DB_URL");
        if (url == null || url.isBlank()) url = DEFAULT_URL;
        String password = dotenv.get("FINSYNC_DB_PASSWORD");
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException ex) {
            throw new AuthException("MySQL Connector/J is missing. Build the Maven project and try again.", ex);
        }
        try {
            return DriverManager.getConnection(url, username, password == null ? "" : password);
        } catch (SQLException ex) {
            throw new AuthException("Could not connect to MySQL. Check FINSYNC_DB_URL, FINSYNC_DB_USER, "
                    + "FINSYNC_DB_PASSWORD, and that the MySQL server is running. " + ex.getMessage(), ex);
        }
    }

    private static void migrateLegacyAccounts(Connection connection) {
        Path legacyFile = Paths.get(System.getProperty("user.home"), ".finsync", "users.txt");
        if (!Files.exists(legacyFile)) return;

        List<String> lines;
        try {
            lines = Files.readAllLines(legacyFile, StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new AuthException("Could not read legacy local accounts for MySQL migration.", ex);
        }

        String sql = "INSERT INTO " + TABLE
                + " (email, full_name, password_salt, password_hash, recovery_salt, recovery_hash)"
                + " VALUES (?, ?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE id = id";
        try {
            boolean previousAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                for (String line : lines) {
                    String[] parts = line.split("\\|", -1);
                    if (parts.length == 0 || !"U".equals(parts[0])) continue;
                    if (parts.length < 5)
                        throw new AuthException("A legacy local account record is incomplete; "
                                + "the MySQL migration was stopped.");
                    statement.setString(1, normalize(parts[1]));
                    statement.setString(2, parts[2]);
                    statement.setString(3, parts[3]);
                    statement.setString(4, parts[4]);
                    if (parts.length >= 7) {
                        statement.setString(5, parts[5]);
                        statement.setString(6, parts[6]);
                    } else {
                        statement.setNull(5, java.sql.Types.VARCHAR);
                        statement.setNull(6, java.sql.Types.VARCHAR);
                    }
                    statement.addBatch();
                }
                statement.executeBatch();
                connection.commit();
            } catch (SQLException | RuntimeException ex) {
                connection.rollback();
                throw ex;
            } finally {
                connection.setAutoCommit(previousAutoCommit);
            }
        } catch (SQLException ex) {
            throw databaseError("migrate local accounts to MySQL", ex);
        }
    }

    private static String hashPassword(String password, String salt) {
        try {
            javax.crypto.SecretKeyFactory factory =
                    javax.crypto.SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            javax.crypto.spec.PBEKeySpec spec = new javax.crypto.spec.PBEKeySpec(
                    password.toCharArray(), Base64.getDecoder().decode(salt), 120000, 256);
            try {
                return Base64.getEncoder().encodeToString(factory.generateSecret(spec).getEncoded());
            } finally {
                spec.clearPassword();
            }
        } catch (GeneralSecurityException | IllegalArgumentException ex) {
            throw new AuthException("Could not process account credentials.", ex);
        }
    }

    private static String newSalt() {
        byte[] bytes = new byte[16];
        new SecureRandom().nextBytes(bytes);
        return Base64.getEncoder().encodeToString(bytes);
    }

    private static String generateRecoveryCode() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private static IllegalArgumentException invalidCredentials() {
        return new IllegalArgumentException("Incorrect email or password.");
    }

    private static IllegalArgumentException invalidRecoveryCode() {
        return new IllegalArgumentException("The email or recovery code is incorrect.");
    }

    private static AuthException databaseError(String operation, SQLException ex) {
        return new AuthException("Could not " + operation + ": " + ex.getMessage(), ex);
    }
}
