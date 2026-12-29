package io.github.jack01930.dayloop

enum class PlanStatus { ACTIVE, UPCOMING, ENDED, ARCHIVED }
internal enum class EditScope { DAY, FROM, WHOLE }
internal enum class PlanAction { SAVE, REMOVE, END, DELETE }

private fun TaskSchedule.next(from: Long, dates: Collection<Long>, excluded: Set<Long>): Long? {
    var day = maxOf(startDay, from)
    if (kind == ScheduleKind.DATES) return dates.filter { it >= day && it !in excluded }.minOrNull()
    while (day in excluded) day++
    return day.takeIf { endDay == null || it <= endDay }
}

internal fun planStatuses(
    dao: PlanDao, tasks: List<Task>, plans: Map<Long, TaskSchedule>, today: Long
): Map<Long, PlanStatus> {
    val removed = dao.cancellations().groupBy { it.task }
    val dates = if (removed.isEmpty()) emptyMap() else dao.datesWithCancellations().groupBy { it.task }
    return tasks.associate { task ->
        val row = plans.getValue(task.id)
        val skipped = removed[task.id].orEmpty().mapTo(mutableSetOf()) { it.day }
        val bounds = if (skipped.isEmpty()) row else {
            val selected = dates[task.id].orEmpty().map { it.day }
            val first = row.next(row.startDay, selected, skipped)
            var last = row.endDay
            if (row.kind == ScheduleKind.DATES) last = selected.lastOrNull { it !in skipped }
            else while (last != null && last in skipped) last--
            first?.let { row.copy(startDay = it, endDay = last) }
        }
        task.id to when {
            task.archived -> PlanStatus.ARCHIVED
            bounds == null || (bounds.endDay != null && bounds.endDay < today) -> PlanStatus.ENDED
            bounds.startDay > today -> PlanStatus.UPCOMING
            else -> PlanStatus.ACTIVE
        }
    }
}

internal fun Page.filteredTasks(status: PlanStatus, query: String, daily: Boolean?) = tasks.filter {
    statuses[it.id] == status && (daily == null || it.daily == daily) &&
        it.title.contains(query.trim(), ignoreCase = true)
}

/** The editor and the commit transaction use the same snapshot, including attachment dates. */
internal data class PlanEditor(
    val task: Task, val spec: ScheduleSpec, val now: Long,
    val exceptions: List<TaskException>, val revisions: List<TaskRevision>,
    val completions: List<TaskCompletion>, val records: Set<Long>, val visible: Boolean,
    val undo: UndoPreview?
) {
    private val skipped = exceptions.filter { it.cancelled }.mapTo(mutableSetOf()) { it.day }
    private val row = spec.forTask(task.id)
    val next = row.next(now, spec.dates, skipped)
    val single = spec.startDay == spec.endDay
    val scoped = !single && spec.completionMode == CompletionMode.PER_DAY
    val canDelete = !task.archived && spec.startDay > now && !visible &&
        completions.isEmpty() && records.isEmpty()
    fun scheduled(day: Long) = day >= now && day !in skipped && spec.includes(day)
    fun at(day: Long): Task {
        val base = revisions.lastOrNull { it.day <= day }?.applyTo(task) ?: task
        return ScheduleResolver(row, spec.dates, exceptions.associateBy { it.day }).occurrence(base, day) ?: base
    }

    fun endAt(day: Long): ScheduleSpec {
        require(scheduled(day))
        return if (spec.kind == ScheduleKind.DATES)
            ScheduleSpec.selected(spec.dates.filter { it <= day }, spec.completionMode)
        else spec.copy(endDay = day, completionMode = if (day == spec.startDay)
            CompletionMode.PER_DAY else spec.completionMode)
    }
}

internal fun ScheduleSpec.includes(day: Long) = day >= startDay && (endDay == null || day <= endDay) &&
    (kind != ScheduleKind.DATES || day in dates)

internal data class PlanChange(
    val editor: PlanEditor, val action: PlanAction, val day: Long,
    val scope: EditScope = EditScope.WHOLE, val updated: Task = editor.task,
    val spec: ScheduleSpec = editor.spec
) {
    private val original = editor.spec
    private fun removes(date: Long) = when (action) {
        PlanAction.REMOVE -> date == day
        PlanAction.DELETE -> true
        else -> !spec.includes(date)
    }
    private fun incompatible(record: TaskCompletion) =
        removes(record.day) || record.shared != (spec.completionMode == CompletionMode.ONCE)

    // A shared run shortened to the checked first day needs no undo. Its one
    // remaining occurrence keeps the same key and actual check-in time.
    val keepSingle = editor.undo?.source?.takeIf {
        action in listOf(PlanAction.END, PlanAction.SAVE) &&
            spec.startDay == spec.endDay && spec.startDay == it.day
    }
    val undo = editor.undo?.takeIf { keepSingle == null && action != PlanAction.DELETE && incompatible(it.source) }
    val conflicts = buildSet {
        addAll(editor.records.filter { it >= editor.now && removes(it) })
        editor.completions.filter { !it.shared && it.day >= editor.now && incompatible(it) }
            .forEach { add(it.day) }
    }
    val touched = (editor.records + editor.completions.map { it.day }).filter {
        if (undo?.source?.day == it) return@filter false
        if (editor.undo?.source?.day == it && undo == null) true else when (action) {
            PlanAction.REMOVE -> it == day
            PlanAction.END -> it > day
            PlanAction.DELETE -> true
            PlanAction.SAVE -> when (scope) {
                EditScope.DAY -> it == day
                EditScope.FROM -> it >= day
                EditScope.WHOLE -> true
            }
        }
    }.sorted()

    val contentChanged: Boolean get() {
        val prior = editor.at(day)
        return prior.title != updated.title.trim() || prior.detail != updated.detail.trim() ||
            prior.category != updated.category || prior.icon != updated.icon
    }

    // A later effective date must not alter the prefix, including its gaps or ring type.
    private fun preservesPrefix(): Boolean {
        if (spec == original) return true
        if (day == editor.now && spec.startDay >= day) return true
        if (spec.startDay >= day && original.startDay >= day) return true
        if (spec.kind != original.kind || spec.completionMode != original.completionMode) return false
        if (spec.kind == ScheduleKind.DATES)
            return spec.dates.filter { it < day }.toSet() == original.dates.filter { it < day }.toSet()
        return spec.startDay == original.startDay && (spec.endDay == null || spec.endDay >= day)
    }

    val valid: Boolean get() = !editor.task.archived && updated.id == editor.task.id && when (action) {
        PlanAction.DELETE -> editor.canDelete
        PlanAction.END -> !editor.single && editor.scheduled(day) && spec == editor.endAt(day)
        PlanAction.REMOVE -> editor.scheduled(day) && spec == original
        PlanAction.SAVE -> editor.scheduled(day) && updated.title.isNotBlank() &&
            spec.forTask(updated.id).next(spec.startDay, spec.dates,
                editor.exceptions.filter { it.cancelled }.mapTo(mutableSetOf()) { it.day }) != null && when (scope) {
            EditScope.WHOLE -> !editor.scoped
            EditScope.DAY -> editor.scoped && spec == original
            EditScope.FROM -> editor.scoped && preservesPrefix()
        }
    }
}
