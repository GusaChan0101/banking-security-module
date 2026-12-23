package com.secured.service;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.attribute.PosixFilePermission;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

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

    @Test
    void encryptDecryptHandlesMultibyteUnicode() throws Exception {
        // Acentos, cedilha e emoji ocupam varios bytes em UTF-8 — garante que o
        // roundtrip preserva o texto exatamente, sem corromper a codificacao.
        String original = "Transferência de R$ 1.234,56 ✅ — conção 🏦";
        assertEquals(original, crypto.decrypt(crypto.encrypt(original)));
    }

    @Test
    void masterKeyFileIsOwnerOnly() throws Exception {
        Path keyPath = Paths.get(System.getProperty("user.home"), ".secured", "master.key");
        assumeTrue(keyPath.getFileSystem().supportedFileAttributeViews().contains("posix"),
                "teste de permissao so se aplica a sistemas POSIX");
        assumeTrue(Files.exists(keyPath), "chave mestra ainda nao foi gerada");

        Set<PosixFilePermission> perms = Files.getPosixFilePermissions(keyPath);
        assertEquals(Set.of(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE), perms,
                "master.key deve ser legivel/gravavel apenas pelo dono (chmod 600)");
    }
}
