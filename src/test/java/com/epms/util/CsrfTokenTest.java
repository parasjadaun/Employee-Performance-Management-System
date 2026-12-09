package com.epms.util;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Tests CSRF token generation and verification. */
class CsrfTokenTest {
    @Test
    void generatedTokensAreUniqueAndOnlyMatchTheirExactValue() {
        String first = CsrfToken.generate();
        String second = CsrfToken.generate();

        assertNotEquals(first, second);
        assertTrue(CsrfToken.matches(first, first));
        assertFalse(CsrfToken.matches(first, second));
        assertFalse(CsrfToken.matches(first, null));
    }
}
