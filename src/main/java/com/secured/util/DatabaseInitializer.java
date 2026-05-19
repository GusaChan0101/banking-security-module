package com.secured.util;

import com.secured.dao.UserDAO;
import com.secured.model.User;
import com.secured.service.CryptoService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.Statement;

public class DatabaseInitializer {

    private static final Logger log = LoggerFactory.getLogger(DatabaseInitializer.class);

    public static void initialize() {
        try {
            runSchema();
            createDefaultAdmin();
        } catch (Exception e) {
            log.error("erro na inicializacao do banco", e);
        }
    }

    private static void runSchema() throws Exception {
        try (InputStream is = DatabaseInitializer.class.getResourceAsStream("/db/schema.sql")) {
            String sql = new String(is.readAllBytes(), StandardCharsets.UTF_8);
            try (Connection conn = DatabaseConnection.getInstance().getConnection();
                 Statement stmt = conn.createStatement()) {
                for (String statement : sql.split(";")) {
                    String trimmed = statement.trim();
                    if (!trimmed.isEmpty()) stmt.execute(trimmed);
                }
            }
        }
    }

    private static void createDefaultAdmin() throws Exception {
        UserDAO dao = new UserDAO();
        if (dao.findByUsername("admin").isEmpty()) {
            User admin = new User();
            admin.setUsername("admin");
            admin.setPasswordHash(CryptoService.getInstance().hashPassword("Admin@123"));
            admin.setEmail("admin@secured.com");
            admin.setFullName("Administrador");
            dao.save(admin);
            log.info("admin criado (senha: Admin@123)");
        }
    }
}
