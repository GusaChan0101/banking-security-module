package com.secured.controller;

import com.secured.model.User;
import com.secured.service.AuthService;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class LoginController {

    private static final Logger log = LoggerFactory.getLogger(LoginController.class);

    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private Label errorLabel;
    @FXML private Button loginButton;

    @FXML
    private void handleLogin() {
        String username = usernameField.getText().trim();
        String password = passwordField.getText();

        if (username.isEmpty() || password.isEmpty()) {
            showError("Preencha usuario e senha.");
            return;
        }

        loginButton.setDisable(true);
        errorLabel.setVisible(false);

        try {
            User user = AuthService.getInstance().login(username, password);
            openDashboard(user);
        } catch (AuthService.AuthException e) {
            showError(e.getMessage());
        } catch (Exception e) {
            showError("Erro de sistema: " + e.getMessage());
        } finally {
            loginButton.setDisable(false);
            passwordField.clear();
        }
    }

    private void showError(String msg) {
        errorLabel.setText(msg);
        errorLabel.setVisible(true);
    }

    private void openDashboard(User user) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/dashboard.fxml"));
            Parent root = loader.load();
            DashboardController controller = loader.getController();
            controller.setup(user);

            Stage stage = (Stage) loginButton.getScene().getWindow();
            stage.setScene(new Scene(root, 920, 660));
            stage.setTitle("Secured Banking — Dashboard");
            stage.setResizable(true);
        } catch (Exception e) {
            showError("Erro ao abrir o sistema: " + e.getMessage());
            log.error("erro ao abrir dashboard", e);
        }
    }
}
