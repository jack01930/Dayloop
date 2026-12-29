package io.github.jack01930.dayloop

import java.io.Serializable
import java.util.UUID

internal enum class DateMode { DAILY, SINGLE, RANGE, MULTIPLE }

/** Saveable form values. Null text keeps the stored (possibly translated) starter label. */
internal data class TaskDraft(
    val category: Long,
    val icon: Int,
    val title: String? = null,
    val detail: String? = null,
    val schedule: ScheduleDraft
) : Serializable {
    fun applyTo(stored: Task) = stored.copy(
        title = title ?: stored.title, detail = detail ?: stored.detail, category = category,
        icon = icon, daily = schedule.mode == DateMode.DAILY
    )

    fun newTask() = Task(title = title.orEmpty(), detail = detail.orEmpty(), category = category,
        icon = icon, daily = schedule.mode == DateMode.DAILY)
}

internal data class QuickDraft(
    val origin: Long,
    val form: TaskDraft,
    val requestId: String = UUID.randomUUID().toString(),
    val keepOpen: Boolean = false
) : Serializable {
    fun next(group: Category, now: Long) = QuickDraft(origin,
        TaskDraft(form.category, group.icon, schedule = form.schedule.withDefaultCompletion(now)))
}

internal data class ScheduleDraft(
    val mode: DateMode,
    val start: Long,
    val end: Long? = null,
    val days: List<Long> = emptyList(),
    val completion: CompletionMode = CompletionMode.PER_DAY,
    val completedDay: Long? = null
) : Serializable {
    val multiple: Boolean get() = when (mode) {
        DateMode.RANGE -> end != start
        DateMode.MULTIPLE -> days.size > 1
        else -> false
    }
    val canCheck: Boolean get() = mode != DateMode.DAILY && (!multiple || completion == CompletionMode.ONCE)

    fun withDefaultCompletion(now: Long) =
        copy(completedDay = start.takeIf { mode != DateMode.DAILY && !multiple && it < now })

    fun afterSelection(previous: ScheduleDraft, now: Long): ScheduleDraft =
        if (mode != previous.mode || start != previous.start || end != previous.end || days != previous.days)
            withDefaultCompletion(now)
        else this

    fun spec(): ScheduleSpec = when (mode) {
        DateMode.DAILY -> ScheduleSpec(ScheduleKind.DAILY, start, end)
        DateMode.SINGLE -> ScheduleSpec.selected(listOf(start))
        DateMode.MULTIPLE -> ScheduleSpec.selected(days, completion)
        DateMode.RANGE -> ScheduleSpec(ScheduleKind.RANGE, start, end, completion)
    }

    fun switchTo(next: DateMode): ScheduleDraft {
        if (next == mode) return this
        return when (next) {
            DateMode.DAILY, DateMode.SINGLE -> ScheduleDraft(next, start)
            DateMode.RANGE -> ScheduleDraft(next, start, days.lastOrNull()?.takeIf { it > start } ?: (start + 1))
            DateMode.MULTIPLE -> ScheduleDraft(next, start, days = listOf(start))
        }
    }

    fun withDates(values: Collection<Long>): ScheduleDraft {
        val sorted = values.distinct().sorted()
        require(sorted.isNotEmpty())
        if (sorted == days) return this
        return copy(start = sorted.first(), days = sorted, completedDay = null,
            completion = if (sorted.size == 1) CompletionMode.PER_DAY else completion)
    }

    fun withBounds(first: Long, last: Long?): ScheduleDraft {
        require(last == null || first <= last)
        if (first == start && last == end) return this
        return copy(start = first, end = last, completedDay = null,
            completion = if (first == last) CompletionMode.PER_DAY else completion)
    }

    fun includes(day: Long): Boolean = when (mode) {
        DateMode.MULTIPLE -> day in days
        DateMode.SINGLE -> day == start
        else -> day >= start && (end == null || day <= end)
    }

    companion object {
        fun from(spec: ScheduleSpec): ScheduleDraft {
            val mode = when (spec.kind) {
                ScheduleKind.DAILY -> DateMode.DAILY
                ScheduleKind.RANGE -> DateMode.RANGE
                ScheduleKind.DATES -> if (spec.dates.size == 1) DateMode.SINGLE else DateMode.MULTIPLE
            }
            return ScheduleDraft(mode, spec.startDay, spec.endDay, spec.dates.sorted(), spec.completionMode)
        }
    }
}
