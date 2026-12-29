package app.legenda.core.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class InstallerChooserTest {

    private val samsung = InstallerChooser.SAMSUNG
    private val google = InstallerChooser.GOOGLE

    @Test
    fun samsungIsNeverATargetEvenWhenItIsTheOnlyHandlerOrTheUserChoice() {
        assertNull(InstallerChooser.pick(null, listOf(samsung)))
        assertNull(InstallerChooser.pick(samsung, listOf(samsung)))
        assertEquals(google, InstallerChooser.pick(samsung, listOf(samsung, google)))
    }

    @Test
    fun userChoiceWinsWhenItHandlesTheIntent() {
        assertEquals("com.acme.tts", InstallerChooser.pick("com.acme.tts", listOf(google, "com.acme.tts")))
    }

    @Test
    fun userChoiceIsIgnoredWhenItDoesNotHandleTheIntent() {
        assertEquals(google, InstallerChooser.pick("com.acme.tts", listOf(google, "com.other")))
    }

    @Test
    fun blankOrNullChoiceFallsBackToGoogle() {
        assertEquals(google, InstallerChooser.pick(null, listOf("com.other", google)))
        assertEquals(google, InstallerChooser.pick("", listOf("com.other", google)))
        assertEquals(google, InstallerChooser.pick("   ", listOf("com.other", google)))
    }

    @Test
    fun googleIsPreferredOverOtherHandlersWhenNoUserChoiceApplies() {
        assertEquals(google, InstallerChooser.pick(null, listOf("com.acme.tts", google)))
    }

    @Test
    fun singleRemainingHandlerIsUsedWhenGoogleIsAbsent() {
        assertEquals("com.acme.tts", InstallerChooser.pick(null, listOf(samsung, "com.acme.tts")))
    }

    @Test
    fun severalUnrelatedHandlersLeaveTheIntentUntargeted() {
        assertNull(InstallerChooser.pick(null, listOf("com.a", "com.b")))
        assertNull(InstallerChooser.pick("com.c", listOf("com.a", "com.b")))
    }

    @Test
    fun noHandlersLeaveTheIntentUntargeted() {
        assertNull(InstallerChooser.pick(google, emptyList()))
        assertNull(InstallerChooser.pick(null, emptyList()))
    }

    @Test
    fun duplicateHandlerEntriesCountAsOne() {
        assertEquals("com.acme.tts", InstallerChooser.pick(null, listOf("com.acme.tts", "com.acme.tts", samsung)))
    }
}
