package com.forensics.tool.util;

import org.junit.jupiter.api.Test;
import java.util.Base64;
import static org.junit.jupiter.api.Assertions.*;

class PasswordUtilTest {
    private static final String SALT = "AAECAwQFBgcICQoLDA0ODw==";

    @Test
    void generatedSaltContainsSixteenBytes() {
        assertEquals(16, Base64.getDecoder().decode(PasswordUtil.generateSalt()).length);
    }

    @Test
    void verifiesCorrectPasswordAndRejectsWrongPassword() {
        String hash = PasswordUtil.hash("correct password", SALT);
        assertTrue(PasswordUtil.verify("correct password", SALT, hash));
        assertFalse(PasswordUtil.verify("wrong password", SALT, hash));
        assertEquals(hash, PasswordUtil.hash("correct password", SALT));
        assertEquals(32, Base64.getDecoder().decode(hash).length);
    }

    @Test
    void differentSaltsProduceDifferentHashes() {
        assertNotEquals(PasswordUtil.hash("password", SALT),
                PasswordUtil.hash("password", "Dw4NDAsKCQgHBgUEAwIBAA=="));
    }
}
