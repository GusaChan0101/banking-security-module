package com.secured.service;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CryptoServiceTest {

    private static CryptoService crypto;

    @BeforeAll
    static void setUp() throws Exception {
        crypto = CryptoService.getInstance();
    }

    @Test
    void encryptDecryptRoundtrip() throws Exception {
        String original = "R$ 5.000,00";
        assertEquals(original, crypto.decrypt(crypto.encrypt(original)));
    }

    @Test
    void encryptedOutputDiffersFromPlaintext() throws Exception {
        assertNotEquals("dados sensiveis", crypto.encrypt("dados sensiveis"));
    }

    @Test
    void sameInputProducesDifferentCiphertexts() throws Exception {
        String text = "mesmo texto";
        // IV aleatorio garante que dois encrypts do mesmo texto nunca sao iguais
        assertNotEquals(crypto.encrypt(text), crypto.encrypt(text));
    }

    @Test
    void hashAndVerifyPassword() {
        String password = "Admin@123";
        String hash = crypto.hashPassword(password);
        assertTrue(crypto.verifyPassword(password, hash));
        assertFalse(crypto.verifyPassword("senhaErrada", hash));
    }

    @Test
    void hashesAreUnique() {
        String password = "minhaSenha";
        assertNotEquals(crypto.hashPassword(password), crypto.hashPassword(password));
    }
}
