package com.secured.util;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import io.github.cdimascio.dotenv.Dotenv;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.SQLException;

public class DatabaseConnection {

    private static final Logger log = LoggerFactory.getLogger(DatabaseConnection.class);
    private static DatabaseConnection instance;
    private final HikariDataSource dataSource;

    private DatabaseConnection() {
        Dotenv dotenv = Dotenv.configure().ignoreIfMissing().load();

        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(env(dotenv, "DB_URL"));
        config.setUsername(env(dotenv, "DB_USERNAME"));
        config.setPassword(env(dotenv, "DB_PASSWORD"));
        config.setMaximumPoolSize(5);
        config.setConnectionTimeout(30_000);
        config.setPoolName("SecuredPool");

        dataSource = new HikariDataSource(config);
        log.info("pool de conexoes iniciado");
    }

    public static synchronized DatabaseConnection getInstance() {
        if (instance == null) instance = new DatabaseConnection();
        return instance;
    }

    public Connection getConnection() throws SQLException {
        return dataSource.getConnection();
    }

    private static String env(Dotenv dotenv, String key) {
        String value = dotenv.get(key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Variavel de ambiente ausente: " + key + " (configure o .env)");
        }
        return value;
    }
}
