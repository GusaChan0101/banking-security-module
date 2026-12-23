package com.secured.service;

import com.secured.dao.UserDAO;
import com.secured.model.User;
import org.mindrot.jbcrypt.BCrypt;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Optional;

public class AuthService {

    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final int LOCKOUT_MINUTES = 30;
    // BCrypt opera apenas sobre os primeiros 72 BYTES da senha (nao caracteres):
    // em UTF-8 um unico caractere acentuado/emoji ocupa 2-4 bytes, entao o limite
    // precisa ser medido em bytes, nunca em String.length().
    private static final int BCRYPT_MAX_BYTES = 72;
    // Hash BCrypt descartavel (custo 12, igual ao real) usado quando o usuario nao
    // existe. Verificar a senha contra ele faz o login gastar o mesmo tempo com ou
    // sem usuario, frustrando a enumeracao de contas por analise de tempo.
    private static final String DUMMY_HASH = BCrypt.hashpw("timing-equalizer", BCrypt.gensalt(12));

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
        // Mede o tamanho em BYTES UTF-8: evita que uma senha longa seja truncada
        // silenciosamente pelo BCrypt (que ignora tudo depois do 72o byte).
        if (password == null || password.getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_BYTES)
            throw new AuthException("Senha invalida.");

        Optional<User> opt = userDAO.findByUsername(username);

        if (opt.isEmpty()) {
            // Executa um hash descartavel para equalizar o tempo de resposta com o
            // caminho em que o usuario existe (anti-enumeracao por timing).
            cryptoService.verifyPassword(password, DUMMY_HASH);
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
