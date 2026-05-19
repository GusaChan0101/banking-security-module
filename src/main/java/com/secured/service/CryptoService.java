package com.secured.service;

import org.mindrot.jbcrypt.BCrypt;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.SecureRandom;
import java.util.Base64;

public class CryptoService {

    private static final Logger log = LoggerFactory.getLogger(CryptoService.class);
    private static final String ALGORITHM = "AES/GCM/NoPadding";
    private static final int KEY_BITS = 256;
    private static final int IV_BYTES = 12;
    private static final int TAG_BITS = 128;
    private static final int BCRYPT_COST = 12;

    private static final Path KEY_PATH = Paths.get(
            System.getProperty("user.home"), ".secured", "master.key");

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
        new SecureRandom().nextBytes(iv);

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
        if (Files.exists(KEY_PATH)) {
            byte[] keyBytes = Files.readAllBytes(KEY_PATH);
            return new SecretKeySpec(keyBytes, "AES");
        }
        KeyGenerator kg = KeyGenerator.getInstance("AES");
        kg.init(KEY_BITS, new SecureRandom());
        SecretKey key = kg.generateKey();
        Files.write(KEY_PATH, key.getEncoded(),
                StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
        log.info("chave gerada em: {}", KEY_PATH);
        return key;
    }
}
