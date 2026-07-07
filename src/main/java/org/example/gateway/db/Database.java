package org.example.gateway.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Управление подключением к встроенной БД H2 и создание схемы.
 *
 * <p>Каждое обращение открывает новое соединение по JDBC-URL; при {@code AUTO_SERVER=TRUE}
 * H2 допускает конкурентный доступ (планировщик + дашборд).
 */
public class Database {

    private final String url;
    private final String user;
    private final String password;

    public Database(String url, String user, String password) {
        this.url = url;
        this.user = user;
        this.password = password;
    }

    /** @return новое соединение с БД. */
    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    /** Создаёт таблицу {@code packages}, если она ещё не существует. */
    public void init() {
        String ddl = """
                CREATE TABLE IF NOT EXISTS packages (
                    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
                    file_name    VARCHAR(512) NOT NULL,
                    account      VARCHAR(128),
                    period       VARCHAR(16),
                    status       VARCHAR(32)  NOT NULL,
                    source_path  VARCHAR(1024),
                    signed_path  VARCHAR(1024),
                    payload      CLOB,
                    api_response CLOB,
                    error        CLOB,
                    fetched_at   TIMESTAMP    NOT NULL,
                    updated_at   TIMESTAMP    NOT NULL
                )
                """;
        try (Connection c = getConnection(); Statement st = c.createStatement()) {
            st.execute(ddl);
        } catch (SQLException e) {
            throw new IllegalStateException("Не удалось инициализировать схему БД", e);
        }
    }
}
