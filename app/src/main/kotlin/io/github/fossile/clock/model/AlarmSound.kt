package io.github.fossile.clock.model

/**
 * The sound an alarm rings with.
 *
 * It is persisted in the existing nullable `ringtoneUri` column, so no migration is
 * needed: `null` is the device's default alarm sound, [SILENT] means an alarm that
 * only vibrates, and any other value is a content URI.
 */
sealed interface AlarmSound {

    /** Whatever the device currently uses as its default alarm sound. */
    data object Default : AlarmSound

    /** No sound at all; vibration still happens when the alarm enables it. */
    data object Silent : AlarmSound

    /** A sound stored at [uri], normally a ringtone-style content URI. */
    data class Custom(val uri: String) : AlarmSound

    /** The value persisted in [io.github.fossile.clock.model.Alarm.ringtoneUri]. */
    fun toStored(): String? = when (this) {
        Default -> null
        Silent -> SILENT
        is Custom -> uri
    }

    /**
     * URIs to try, in order, when the alarm rings. A custom sound falls back to the
     * default so a deleted or unreadable file can never leave the alarm silent.
     */
    fun playbackCandidates(defaultUri: String?): List<String> = when (this) {
        Silent -> emptyList()
        Default -> listOfNotNull(defaultUri)
        is Custom -> listOfNotNull(uri, defaultUri)
    }

    companion object {
        /** Stored marker for [Silent]; deliberately not a valid URI. */
        const val SILENT = "silent"

        fun fromStored(ringtoneUri: String?): AlarmSound = when (ringtoneUri) {
            null -> Default
            SILENT -> Silent
            else -> Custom(ringtoneUri)
        }
    }
}