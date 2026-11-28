package io.github.fossile.clock.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AlarmSoundTest {

    @Test
    fun `a missing value means the default sound`() {
        assertEquals(AlarmSound.Default, AlarmSound.fromStored(null))
    }

    @Test
    fun `the silent marker round trips`() {
        assertEquals(AlarmSound.Silent, AlarmSound.fromStored(AlarmSound.SILENT))
        assertEquals(AlarmSound.SILENT, AlarmSound.Silent.toStored())
    }

    @Test
    fun `the default sound is stored as null`() {
        assertNull(AlarmSound.Default.toStored())
    }

    @Test
    fun `a content uri round trips`() {
        val uri = "content://media/external/audio/media/42"

        assertEquals(AlarmSound.Custom(uri), AlarmSound.fromStored(uri))
        assertEquals(uri, AlarmSound.Custom(uri).toStored())
    }

    @Test
    fun `a silent alarm has no playback candidates`() {
        assertTrue(AlarmSound.Silent.playbackCandidates("content://default").isEmpty())
    }

    @Test
    fun `the default sound plays only the default uri`() {
        assertEquals(
            listOf("content://default"),
            AlarmSound.Default.playbackCandidates("content://default"),
        )
    }

    @Test
    fun `a custom sound falls back to the default uri`() {
        assertEquals(
            listOf("content://custom", "content://default"),
            AlarmSound.Custom("content://custom").playbackCandidates("content://default"),
        )
    }
}