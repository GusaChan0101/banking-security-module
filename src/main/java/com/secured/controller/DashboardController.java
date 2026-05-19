package com.secured.controller;

import com.secured.model.AuditLog;
import com.secured.model.User;
import com.secured.service.AuditService;
import com.secured.service.AuthService;
import com.secured.service.CryptoService;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.format.DateTimeFormatter;
import java.util.List;

public class DashboardController {

    private static final Logger log = LoggerFactory.getLogger(DashboardController.class);

    @FXML private Label welcomeLabel;
    @FXML private Label lastLoginLabel;
    @FXML private TableView<AuditLog> auditTable;
    @FXML private TableColumn<AuditLog, String> actionCol;
    @FXML private TableColumn<AuditLog, String> detailsCol;
    @FXML private TableColumn<AuditLog, String> statusCol;
    @FXML private TableColumn<AuditLog, String> timeCol;
    @FXML private TextField encryptInput;
    @FXML private Label encryptOutput;

    @FXML
    private void initialize() {
        actionCol.setCellValueFactory(new PropertyValueFactory<>("action"));
        detailsCol.setCellValueFactory(new PropertyValueFactory<>("details"));
        statusCol.setCellValueFactory(new PropertyValueFactory<>("status"));
        timeCol.setCellValueFactory(new PropertyValueFactory<>("createdAtFormatted"));

        statusCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setText(null); setStyle(""); return; }
                setText(item);
                setStyle("-fx-font-weight: bold; -fx-text-fill: " +
                        ("SUCCESS".equals(item) ? "#2e7d32" : "#c62828") + ";");
            }
        });
    }

    public void setup(User user) {
        welcomeLabel.setText("Bem-vindo, " + user.getUsername() + "!");

        if (user.getLastLogin() != null) {
            lastLoginLabel.setText("Ultimo acesso: " +
                    user.getLastLogin().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")));
        } else {
            lastLoginLabel.setText("Primeiro acesso ao sistema");
        }

        try {
            List<AuditLog> logs = AuditService.getInstance().getLogsForUser(user.getId());
            auditTable.setItems(FXCollections.observableArrayList(logs));
        } catch (Exception e) {
            log.error("erro ao carregar log de auditoria", e);
        }
    }

    @FXML
    private void handleLogout() {
        try {
            AuthService.getInstance().logout();
            Parent root = FXMLLoader.load(getClass().getResource("/fxml/login.fxml"));
            Stage stage = (Stage) welcomeLabel.getScene().getWindow();
            stage.setScene(new Scene(root, 500, 430));
            stage.setTitle("Secured Banking — Login");
            stage.setResizable(false);
        } catch (Exception e) {
            log.error("erro ao fazer logout", e);
        }
    }

    @FXML
    private void handleEncrypt() {
        String text = encryptInput.getText().trim();
        if (text.isEmpty()) {
            encryptOutput.setText("Digite um dado sensivel para testar.");
            return;
        }
        try {
            CryptoService crypto = CryptoService.getInstance();
            String encrypted = crypto.encrypt(text);
            String decrypted = crypto.decrypt(encrypted);
            String preview = encrypted.length() > 44 ? encrypted.substring(0, 44) + "..." : encrypted;
            encryptOutput.setText("Cifrado : " + preview + "\nOriginal: " + decrypted);
        } catch (Exception e) {
            encryptOutput.setText("Erro: " + e.getMessage());
        }
    }
}
