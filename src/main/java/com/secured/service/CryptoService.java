package com.secured.service;

import org.mindrot.jbcrypt.BCrypt;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.nio.file.attribute.PosixFilePermission;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.EnumSet;
import java.util.Set;

public class CryptoService {

    private static final Logger log = LoggerFactory.getLogger(CryptoService.class);
    private static final String ALGORITHM = "AES/GCM/NoPadding";
    private static final int KEY_BITS = 256;
    private static final int IV_BYTES = 12;
    private static final int TAG_BITS = 128;
    private static final int BCRYPT_COST = 12;
    private static final int KEY_BYTES = KEY_BITS / 8;

    private static final Path KEY_PATH = Paths.get(
            System.getProperty("user.home"), ".secured", "master.key");

    // Uma unica instancia de SecureRandom, semeada pelo SO, reutilizada em todas
    // as operacoes — criar uma nova a cada chamada e desnecessario e mais lento.
    private static final SecureRandom RANDOM = new SecureRandom();

    private static CryptoService instance;
    private final SecretKey masterKey;

    private CryptoService() throws Exception {
        this.masterKey = loadOrCreateMasterKey();
    }

    public static synchronized CryptoService getInstance() throws Exception {
        if (instance == null) instance = new CryptoService();
        return instance;
    }

    public String hashPassword(String password) {
        return BCrypt.hashpw(password, BCrypt.gensalt(BCRYPT_COST));
    }

    public boolean verifyPassword(String password, String hash) {
        return BCrypt.checkpw(password, hash);
    }

    public String encrypt(String plaintext) throws Exception {
        byte[] iv = new byte[IV_BYTES];
        RANDOM.nextBytes(iv);

        Cipher cipher = Cipher.getInstance(ALGORITHM);
        cipher.init(Cipher.ENCRYPT_MODE, masterKey, new GCMParameterSpec(TAG_BITS, iv));
        byte[] ciphertext = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));

        byte[] result = new byte[IV_BYTES + ciphertext.length];
        System.arraycopy(iv, 0, result, 0, IV_BYTES);
        System.arraycopy(ciphertext, 0, result, IV_BYTES, ciphertext.length);

        return Base64.getEncoder().encodeToString(result);
    }

    public String decrypt(String encoded) throws Exception {
        byte[] data = Base64.getDecoder().decode(encoded);
        byte[] iv = new byte[IV_BYTES];
        byte[] ciphertext = new byte[data.length - IV_BYTES];

        System.arraycopy(data, 0, iv, 0, IV_BYTES);
        System.arraycopy(data, IV_BYTES, ciphertext, 0, ciphertext.length);

        Cipher cipher = Cipher.getInstance(ALGORITHM);
        cipher.init(Cipher.DECRYPT_MODE, masterKey, new GCMParameterSpec(TAG_BITS, iv));

        return new String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8);
    }

    private SecretKey loadOrCreateMasterKey() throws Exception {
        Files.createDirectories(KEY_PATH.getParent());
        restrictPermissions(KEY_PATH.getParent(), DIR_PERMS);

        if (Files.exists(KEY_PATH)) {
            byte[] keyBytes = Files.readAllBytes(KEY_PATH);
            if (keyBytes.length != KEY_BYTES) {
                throw new IllegalStateException("Chave mestra invalida em " + KEY_PATH
                        + " (esperado " + KEY_BYTES + " bytes, encontrado " + keyBytes.length
                        + "). Remova o arquivo para gerar uma nova chave.");
            }
            restrictPermissions(KEY_PATH, FILE_PERMS);
            return new SecretKeySpec(keyBytes, "AES");
        }

        KeyGenerator kg = KeyGenerator.getInstance("AES");
        kg.init(KEY_BITS, RANDOM);
        SecretKey key = kg.generateKey();
        Files.write(KEY_PATH, key.getEncoded(),
                StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
        restrictPermissions(KEY_PATH, FILE_PERMS);
        log.info("chave mestra gerada em: {}", KEY_PATH);
        return key;
    }

    private static final Set<PosixFilePermission> FILE_PERMS = EnumSet.of(
            PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE);
    private static final Set<PosixFilePermission> DIR_PERMS = EnumSet.of(
            PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE,
            PosixFilePermission.OWNER_EXECUTE);

    /**
     * Restringe o arquivo/pasta ao dono (equivalente a chmod 600 / 700).
     * Em sistemas sem POSIX (ex.: Windows) a operacao e ignorada silenciosamente,
     * pois o controle de acesso ali e feito por ACLs nativas.
     */
    private static void restrictPermissions(Path path, Set<PosixFilePermission> perms) {
        if (!path.getFileSystem().supportedFileAttributeViews().contains("posix")) {
            return;
        }
        try {
            Files.setPosixFilePermissions(path, perms);
        } catch (IOException e) {
            log.warn("nao foi possivel restringir permissoes de {}: {}", path, e.getMessage());
        }
    }
}
