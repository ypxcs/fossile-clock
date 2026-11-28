package io.github.fossile.clock.alarm

import io.github.fossile.clock.model.Alarm

/**
 * The rules for what a firing alarm should do, kept free of Android types so they can
 * be unit tested directly. [AlarmReceiver] only performs the resulting side effects.
 */
internal object AlarmFireDecisions {

    sealed interface Outcome {
        /** Do nothing: the alarm was switched off before it fired. */
        data object Ignore : Outcome

        /** A one-shot alarm fired: ring it and switch it off. */
        data object RingAndDisable : Outcome

        /** A repeating alarm fired: ring it and arm the next occurrence. */
        data object RingAndReschedule : Outcome

        /** A snooze elapsed: ring without touching the alarm's enabled state. */
        data object RingFromSnooze : Outcome
    }

    /**
     * @param isSnooze whether the pending intent that fired was a snooze rather than
     *   the alarm's own occurrence.
     */
    fun decide(alarm: Alarm, isSnooze: Boolean): Outcome = when {
        // A snooze still rings: the one-shot alarm it belongs to was already switched
        // off when it originally fired.
        isSnooze -> Outcome.RingFromSnooze
        !alarm.enabled -> Outcome.Ignore
        alarm.days.isRepeating -> Outcome.RingAndReschedule
        else -> Outcome.RingAndDisable
    }
}
