package ru.mirea.datacenter.android;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import ru.mirea.datacenter.android.util.PasswordRules;

public class PasswordRulesTest {

    @Test
    public void acceptsPasswordWithLetterAndDigit() {
        assertTrue(PasswordRules.isValid("Secret2026x", "alice"));
        assertNull(PasswordRules.describe("Secret2026x", "alice"));
    }

    @Test
    public void rejectsTooShortPassword() {
        assertFalse(PasswordRules.isValid("a1b2", "alice"));
    }

    @Test
    public void rejectsPasswordWithoutDigitOrLetter() {
        assertFalse(PasswordRules.isValid("onlyletters", "alice"));
        assertFalse(PasswordRules.isValid("123456789", "alice"));
    }

    @Test
    public void rejectsPasswordContainingLoginOrSpaces() {
        assertFalse(PasswordRules.isValid("alice12345", "alice"));
        assertFalse(PasswordRules.isValid("with space1", "bob"));
        assertNotNull(PasswordRules.describe("short", "bob"));
    }
}
