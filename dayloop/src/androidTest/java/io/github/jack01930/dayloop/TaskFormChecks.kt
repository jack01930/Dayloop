package io.github.jack01930.dayloop

import android.content.Context
import androidx.room.Room
import java.time.LocalDate

internal fun verifyTaskForm(app: Context) {
    val now = LocalDate.of(2027, 12, 28).toEpochDay()
    val single = ScheduleDraft(DateMode.SINGLE, now)
    val range = single.switchTo(DateMode.RANGE)
    val once = range.copy(completion = CompletionMode.ONCE, completedDay = now + 1)
    val sparse = single.switchTo(DateMode.MULTIPLE).withDates(listOf(now + 4, now, now + 2, now))
        .copy(completion = CompletionMode.ONCE, completedDay = now + 2)
    check(!single.multiple && single.canCheck && range.multiple && !range.canCheck)
    check(sparse.multiple && sparse.canCheck && !sparse.includes(now + 1))
    check(sparse.days == listOf(now, now + 2, now + 4))
    check(sparse.withDates(sparse.days) == sparse)
    for (draft in listOf(once.withBounds(now, now), once.switchTo(DateMode.SINGLE),
        sparse.withDates(listOf(now)), sparse.switchTo(DateMode.DAILY))) {
        check(!draft.multiple && draft.completedDay == null && draft.spec().completionMode == CompletionMode.PER_DAY)
    }
    val daily = once.switchTo(DateMode.DAILY).withBounds(now, now + 10)
    check(!daily.multiple && !daily.canCheck)
    for (draft in listOf(single, range, once, once.withBounds(now, null), sparse, daily)) {
        check(ScheduleDraft.from(draft.spec()).spec() == draft.spec())
    }

    val db = Room.inMemoryDatabaseBuilder(app, PlanDb::class.java).build()
    try {
        val repo = PlanRepository(db, app::getString) { now }
        val initial = repo.read()
        val template = Task(title = "Walk", detail = "", category = initial.groups.first().id, icon = 0, daily = true)
        fun progress() = repo.progress(now, now).getValue(now)
        val before = progress()
        val id = repo.createScheduled(template, sparse.spec(), sparse.completedDay)
        fun task() = checkNotNull(db.dao().task(id))
        fun entry(day: Long) = repo.read(day).entries.singleOrNull { it.task == id }
        fun edit(old: ScheduleSpec, next: ScheduleSpec, media: Boolean = false) =
            repo.updateScheduled(task(), old, next) { day, key -> media && day == now && key == id }
        fun blocked(action: () -> Unit) {
            check(runCatching(action).exceptionOrNull() is IllegalArgumentException)
        }
        check(repo.scheduleSpec(id) == sparse.spec() && !task().daily)
        check(progress() == before.copy(custom = before.custom.copy(total = before.custom.total + 1)))
        check(entry(now)?.done == false && entry(now + 1) == null && entry(now + 4)?.done == true)
        val saved = repo.scheduleSpec(id)
        val form = TaskDraft(initial.groups.last().id, 2, title = " Hike ", schedule = ScheduleDraft.from(saved))
        repo.updateScheduled(form.applyTo(task()), saved, form.schedule.spec()) { _, _ -> false }
        check(task().title == "Hike" && task().category == form.category && entry(now + 2)?.done == true)
        blocked { edit(saved, single.spec()) } // Would discard a future shared completion.
        val future = ScheduleSpec.selected(listOf(now + 2, now + 4), CompletionMode.ONCE)
        blocked { edit(saved, future, media = true) }
        repo.note(checkNotNull(entry(now)), "keep")
        blocked { edit(saved, future) }
        check(repo.scheduleSpec(id) == saved && entry(now)?.note == "keep")
        val undo = checkNotNull(repo.setCompleted(id, now + 4, false))
        repo.confirmUndo(undo)
        edit(saved, daily.spec())
        check(task().daily && db.dao().datesForTask(id).isEmpty() && entry(now)?.note == "keep")
        check(progress() == before.copy(daily = before.daily.copy(total = before.daily.total + 1)))
        blocked { edit(saved, single.spec()) } // A stale editor cannot replace the new plan.
        check(repo.scheduleSpec(id) == daily.spec())

        val tomorrow = ScheduleSpec.selected(listOf(now + 1))
        val other = repo.createScheduled(template, tomorrow)
        val past = ScheduleSpec.selected(listOf(now - 2, now - 1))
        repo.updateScheduled(template.copy(id = other), tomorrow, past) { _, _ -> false }
        fun prior() = repo.read(now - 1).entries.single { it.task == other }
        repo.note(prior(), "history")
        repo.updateScheduled(template.copy(id = other, title = "Changed"), past, tomorrow) { _, _ -> false }
        check(prior().title == template.title && prior().note == "history")
        check(repo.read(now + 1).entries.single { it.task == other }.title == "Changed")
    } finally {
        db.close()
    }
}
