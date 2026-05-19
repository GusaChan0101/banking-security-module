package com.secured.service;

import com.secured.dao.UserDAO;
import com.secured.model.User;

import java.time.LocalDateTime;
import java.util.Optional;

public class AuthService {

    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final int LOCKOUT_MINUTES = 30;

    private static AuthService instance;
    private User currentUser;

    private final UserDAO userDAO;
    private final AuditService auditService;
    private final CryptoService cryptoService;

    private AuthService() throws Exception {
        this.userDAO = new UserDAO();
        this.auditService = AuditService.getInstance();
        this.cryptoService = CryptoService.getInstance();
    }

    public static synchronized AuthService getInstance() throws Exception {
        if (instance == null) instance = new AuthService();
        return instance;
    }

    public User login(String username, String password) throws Exception {
        if (username == null || username.isBlank())
            throw new AuthException("Usuario nao pode ser vazio.");
        // BCrypt processa apenas os primeiros 72 bytes — senhas maiores teriam
        // comportamento silenciosamente incorreto sem esta verificacao
        if (password == null || password.length() > 72)
            throw new AuthException("Senha invalida.");

        Optional<User> opt = userDAO.findByUsername(username);

        if (opt.isEmpty()) {
            auditService.log(0, "LOGIN_FAILED", "Usuario nao encontrado: " + username, "FAILURE");
            throw new AuthException("Credenciais invalidas.");
        }

        User user = opt.get();

        if (isLocked(user)) {
            auditService.log(user.getId(), "LOGIN_BLOQUEADO", "Conta bloqueada ate " + user.getLockedUntil(), "FAILURE");
            throw new AuthException("Conta bloqueada ate " + user.getLockedUntil() +
                    ". Aguarde ou contate o suporte.");
        }

        if (!cryptoService.verifyPassword(password, user.getPasswordHash())) {
            userDAO.incrementFailedAttempts(username);
            int attempts = user.getFailedAttempts() + 1;

            if (attempts >= MAX_FAILED_ATTEMPTS) {
                userDAO.lockAccount(username, LocalDateTime.now().plusMinutes(LOCKOUT_MINUTES));
                auditService.log(user.getId(), "CONTA_BLOQUEADA",
                        "Muitas tentativas incorretas (" + MAX_FAILED_ATTEMPTS + ")", "FAILURE");
                throw new AuthException("Conta bloqueada por " + LOCKOUT_MINUTES +
                        " minutos apos " + MAX_FAILED_ATTEMPTS + " tentativas falhas.");
            }

            int remaining = MAX_FAILED_ATTEMPTS - attempts;
            auditService.log(user.getId(), "LOGIN_FALHOU",
                    "Senha incorreta — tentativa " + attempts, "FAILURE");
            throw new AuthException("Credenciais invalidas. " + remaining + " tentativa(s) restante(s).");
        }

        userDAO.resetFailedAttempts(username);
        userDAO.updateLastLogin(username);
        currentUser = user;

        auditService.log(user.getId(), "LOGIN_OK", "Autenticacao bem-sucedida", "SUCCESS");
        return user;
    }

    public void logout() throws Exception {
        if (currentUser != null) {
            auditService.log(currentUser.getId(), "LOGOUT", "Sessao encerrada pelo usuario", "SUCCESS");
            currentUser = null;
        }
    }

    public User getCurrentUser() {
        return currentUser;
    }

    private boolean isLocked(User user) {
        return user.getLockedUntil() != null && user.getLockedUntil().isAfter(LocalDateTime.now());
    }

    public static class AuthException extends Exception {
        public AuthException(String message) { super(message); }
    }
}
