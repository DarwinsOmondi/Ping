package com.example.ping

import com.example.ping.domain.util.Validators
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ValidatorsTest {

    @Test
    fun validateEmail_acceptsValidAndRejectsInvalid() {
        assertNull(Validators.validateEmail("darwin@ping.app"))
        assertNotNull(Validators.validateEmail(""))
        assertNotNull(Validators.validateEmail("not-an-email"))
    }

    @Test
    fun validatePassword_enforcesMinimumLength() {
        assertNull(Validators.validatePassword("secret123"))
        assertNotNull(Validators.validatePassword("12345"))
        assertNotNull(Validators.validatePassword(""))
    }

    @Test
    fun validateUsername_normalizesAtPrefixAndChecksPattern() {
        assertNull(Validators.validateUsername("@darwin_omondi"))
        assertEquals("darwin_omondi", Validators.normalizeUsername(" @Darwin_Omondi "))
        assertNotNull(Validators.validateUsername("ab"))
        assertNotNull(Validators.validateUsername("bad user!"))
    }

    @Test
    fun validateStatusContent_enforcesNonEmptyAndMaxLength() {
        assertNull(Validators.validateStatusContent("Grabbing coffee!"))
        assertNotNull(Validators.validateStatusContent("   "))
        assertNotNull(Validators.validateStatusContent("a".repeat(Validators.MAX_STATUS_LENGTH + 1)))
    }

    @Test
    fun normalizeTag_stripsHashPunctuationAndLowercases() {
        assertEquals("music_vibes", Validators.normalizeTag(" #Music_Vibes! "))
        assertEquals("", Validators.normalizeTag("###"))
    }
}
