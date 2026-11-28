package io.github.fossile.clock.model

import java.time.DayOfWeek

/**
 * A weekday selection encoded as a 7-bit mask, one bit per [DayOfWeek]
 * (bit 0 = Monday through bit 6 = Sunday, i.e. `1 shl (day.value - 1)`).
 *
 * The mask is tied to [DayOfWeek.getValue] rather than to a locale's first day of
 * the week, so the persisted value is stable regardless of region. [NONE] means
 * the alarm fires once and does not repeat.
 */
@JvmInline
value class DaysOfWeek(val mask: Int) {

    /** True when at least one day is selected (i.e. the alarm repeats). */
    val isRepeating: Boolean get() = mask != NONE

    val count: Int get() = Integer.bitCount(mask)

    /** Selected days ordered Monday-first. */
    val days: Set<DayOfWeek> get() = DayOfWeek.entries.filterTo(linkedSetOf()) { contains(it) }

    fun contains(day: DayOfWeek): Boolean = mask and bit(day) != NONE

    fun with(day: DayOfWeek): DaysOfWeek = DaysOfWeek(mask or bit(day))

    fun without(day: DayOfWeek): DaysOfWeek = DaysOfWeek(mask and bit(day).inv())

    fun toggle(day: DayOfWeek): DaysOfWeek = if (contains(day)) without(day) else with(day)

    companion object {
        const val NONE = 0

        /** All seven bits set. */
        const val MASK_ALL = 0b111_1111

        val EVERY_DAY = DaysOfWeek(MASK_ALL)

        val WEEKDAYS = of(
            DayOfWeek.MONDAY,
            DayOfWeek.TUESDAY,
            DayOfWeek.WEDNESDAY,
            DayOfWeek.THURSDAY,
            DayOfWeek.FRIDAY,
        )

        val WEEKEND = of(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)

        fun of(vararg days: DayOfWeek): DaysOfWeek =
            DaysOfWeek(days.fold(NONE) { acc, day -> acc or bit(day) })

        /** Re-masks the value so an out-of-range int can never leak in from storage. */
        fun fromMask(mask: Int): DaysOfWeek = DaysOfWeek(mask and MASK_ALL)

        fun bit(day: DayOfWeek): Int = 1 shl (day.value - 1)
    }
}
