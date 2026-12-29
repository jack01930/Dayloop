package io.github.jack01930.dayloop

import java.time.LocalDate

/** A new plan, before Room assigns its task ID. Both ends are inclusive. */
data class ScheduleSpec(
    val kind: ScheduleKind,
    val startDay: Long,
    val endDay: Long? = null,
    val completionMode: CompletionMode = CompletionMode.PER_DAY,
    val dates: Set<Long> = emptySet()
) {
    init {
        LocalDate.ofEpochDay(startDay)
        if (endDay != null) {
            LocalDate.ofEpochDay(endDay)
            require(endDay >= startDay)
        }
        if (kind == ScheduleKind.DATES) {
            require(dates.isNotEmpty() && startDay == dates.min() && endDay == dates.max())
        } else require(dates.isEmpty())
        if (kind == ScheduleKind.DAILY || startDay == endDay) {
            require(completionMode == CompletionMode.PER_DAY)
        }
    }

    fun forTask(id: Long) = TaskSchedule(id, kind, startDay, endDay, completionMode)

    companion object {
        fun selected(days: Collection<Long>, mode: CompletionMode = CompletionMode.PER_DAY): ScheduleSpec {
            val dates = days.toSortedSet()
            require(dates.isNotEmpty())
            return ScheduleSpec(ScheduleKind.DATES, dates.first(), dates.last(),
                if (dates.size == 1) CompletionMode.PER_DAY else mode, dates)
        }
    }
}

/** Values for a bounded query window. No iteration from today to a future date. */
internal class ScheduleResolver(
    val schedule: TaskSchedule,
    private val dates: Set<Long>,
    private val exceptions: Map<Long, TaskException>
) {
    fun includes(day: Long): Boolean =
        day >= schedule.startDay && (schedule.endDay == null || day <= schedule.endDay) &&
            (schedule.kind != ScheduleKind.DATES || day in dates) && exceptions[day]?.cancelled != true

    fun occurrence(task: Task, day: Long): Task? {
        if (task.archived || !includes(day)) return null
        val override = exceptions[day] ?: return task
        return task.copy(
            title = override.title ?: task.title,
            detail = override.detail ?: task.detail,
            category = override.category ?: task.category,
            icon = override.icon ?: task.icon
        )
    }
}

/** Null endDay denotes an open range. A non-null dates set lists the exact affected dates. */
data class UndoPreview(
    val source: TaskCompletion,
    val endDay: Long?,
    val dates: Set<Long>?,
    val excluded: Set<Long>
) {
    fun affects(day: Long): Boolean = day >= source.day && (endDay == null || day <= endDay) &&
        (dates == null || day in dates) && day !in excluded
}

internal object CompletionPolicy {
    fun done(schedule: TaskSchedule, day: Long, source: TaskCompletion?): Boolean {
        if (source == null || source.task != schedule.task || source.day < schedule.startDay) return false
        return when (schedule.completionMode) {
            CompletionMode.PER_DAY -> !source.shared && source.day == day
            CompletionMode.ONCE -> source.shared && source.day <= day
        }
    }

    fun preview(schedule: TaskSchedule, source: TaskCompletion, dates: Set<Long>, excluded: Set<Long>): UndoPreview {
        require(source.shared && done(schedule, source.day, source))
        val end = schedule.endDay
        val skipped = excluded.filterTo(mutableSetOf()) { it >= source.day && (end == null || it <= end) }
        if (schedule.kind == ScheduleKind.DATES) {
            val affected = dates.filterTo(sortedSetOf()) { it >= source.day && it !in skipped }
            return UndoPreview(source, end, affected, emptySet())
        }
        return UndoPreview(source, end, null, skipped)
    }
}

data class Progress(val done: Int, val total: Int) {
    val ratio: Float get() = if (total == 0) 0f else done.toFloat() / total
}

data class DayProgress(val daily: Progress, val custom: Progress) {
    val overall get() = Progress(daily.done + custom.done, daily.total + custom.total)
    val plannedCustomCount get() = custom.total
}

object ProgressCalculator {
    fun forDay(marks: Iterable<Mark>): DayProgress {
        var daily = 0
        var dailyDone = 0
        var custom = 0
        var customDone = 0
        for (mark in marks) {
            if (mark.daily) {
                daily++
                if (mark.done) dailyDone++
            } else {
                custom++
                if (mark.done) customDone++
            }
        }
        return DayProgress(Progress(dailyDone, daily), Progress(customDone, custom))
    }
}

internal fun Entry.mark() = Mark(day, task, done, daily)
