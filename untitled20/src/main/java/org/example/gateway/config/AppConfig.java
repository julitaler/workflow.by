package org.example.gateway.config;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Конфигурация шлюза. Читает {@code application.properties} из classpath, значения можно
 * переопределить системными свойствами JVM ({@code -Dimap.host=...}).
 *
 * <p>По умолчанию {@code demo.mode=true} — приложение работает без реального почтового
 * сервера, утилиты ЭЦП и доступа к API workflow.by (используются demo-реализации).
 */
public class AppConfig {

    private final Properties props = new Properties();

    public AppConfig() {
        this("application.properties");
    }

    public AppConfig(String resourceName) {
        try (InputStream in = AppConfig.class.getClassLoader().getResourceAsStream(resourceName)) {
            if (in != null) {
                props.load(in);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Не удалось прочитать " + resourceName, e);
        }
    }

    private String get(String key, String def) {
        return System.getProperty(key, props.getProperty(key, def));
    }

    public boolean isDemoMode() {
        return Boolean.parseBoolean(get("demo.mode", "true"));
    }

    // --- База данных ---
    public String dbUrl() {
        return get("db.url", "jdbc:h2:./data/gateway;AUTO_SERVER=TRUE");
    }

    public String dbUser() {
        return get("db.user", "sa");
    }

    public String dbPassword() {
        return get("db.password", "");
    }

    // --- IMAP ---
    public String imapHost() {
        return get("imap.host", "");
    }

    public int imapPort() {
        return Integer.parseInt(get("imap.port", "993"));
    }

    public String imapUser() {
        return get("imap.user", "");
    }

    public String imapPassword() {
        return get("imap.password", "");
    }

    public String imapFolder() {
        return get("imap.folder", "INBOX");
    }

    // --- Каталоги ---
    public String demoInboxDir() {
        return get("demo.inbox.dir", "demo-inbox");
    }

    public String downloadDir() {
        return get("download.dir", "data/downloads");
    }

    // --- ЭЦП ---
    /** Путь к внешней утилите подписания ЭЦП (вне demo-режима). */
    public String signCommand() {
        return get("sign.command", "");
    }

    // --- API workflow.by ---
    public String apiUrl() {
        return get("api.url", "http://workflow.by/api/documents");
    }

    public String apiToken() {
        return get("api.token", "");
    }

    // --- Дашборд ---
    public int dashboardPort() {
        return Integer.parseInt(get("dashboard.port", "8080"));
    }

    // --- Планировщик ---
    public int pollIntervalSeconds() {
        return Integer.parseInt(get("poll.interval.seconds", "5"));
    }
}
