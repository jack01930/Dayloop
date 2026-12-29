package io.github.jack01930.dayloop

import android.content.Context
import androidx.room.Room
import java.io.File
import java.time.LocalDate
import java.util.UUID

private val dec25 = LocalDate.of(2027, 12, 25).toEpochDay()
private val jan1 = LocalDate.of(2028, 1, 1).toEpochDay()
private val leapDay = LocalDate.of(2028, 2, 29).toEpochDay()

private class Plans(val db: PlanDb, app: Context) {
    var now = dec25
    val repo = PlanRepository(db, app::getString) { now }
    val dao = db.dao()
    private val template = Task(title = "Plan", detail = "", category = 1, icon = 0, daily = false)

    fun add(spec: ScheduleSpec, completedDay: Long? = null): Long =
        repo.createScheduled(template, spec, completedDay)

    fun entry(id: Long, day: Long) = repo.read(day).entries.single { it.task == id }
    fun missing(id: Long, day: Long) = repo.read(day).entries.none { it.task == id }
    fun progress(day: Long) = repo.progress(day, day).getValue(day)

    fun checkDates(): Pair<Long, Long> {
        // Keep the two completed items in today's list as a baseline.
        repeat(2) { add(ScheduleSpec.selected(listOf(now)), now) }
        val today = repo.read().entries
        check(progress(now).custom == Progress(2, 2))
        val tomorrow = add(ScheduleSpec.selected(listOf(now + 1, now + 1)))
        check(repo.read().entries == today && progress(now).custom == Progress(2, 2))
        check(!entry(tomorrow, now + 1).done && missing(tomorrow, now + 2))
        check(repo.setCompleted(tomorrow, now + 1, true) == null)
        check(progress(now + 1).plannedCustomCount == 1)
        check(progress(now + 1).custom == Progress(1, 1))
        check(progress(now).custom == Progress(2, 2))
        val mixed = repo.progress(now, now + 2)
        check(mixed.values.map { it.overall } == listOf(Progress(2, 2), Progress(1, 1), Progress(0, 0)))
        repo.save(dao.task(tomorrow)!!.copy(title = "Tomorrow"))
        check(entry(tomorrow, now + 1).title == "Tomorrow" && repo.read().entries == today)

        val daily = add(ScheduleSpec(ScheduleKind.DAILY, jan1, jan1 + 29))
        check(missing(daily, jan1 - 1) && !entry(daily, jan1).done)
        repo.setCompleted(daily, jan1, true)
        check(entry(daily, jan1).done && !entry(daily, jan1 + 1).done)
        check(progress(jan1).daily == Progress(1, 1) && progress(jan1).plannedCustomCount == 0)
        check(!entry(daily, jan1 + 29).done && missing(daily, jan1 + 30))
        val open = add(ScheduleSpec(ScheduleKind.RANGE, jan1 - 1, null, CompletionMode.ONCE))
        check(missing(open, jan1 - 2))
        check(!entry(open, jan1 - 1).daily && !entry(open, leapDay).daily)

        val annual = LocalDate.of(2028, 12, 25).toEpochDay()
        val far = add(ScheduleSpec.selected(listOf(annual)))
        repo.setCompleted(far, annual, true)
        check(entry(far, annual).done && progress(annual).custom == Progress(1, 2))
        check(dao.latest() == now && dao.entries(annual).isEmpty() && !repo.read().locked)
        repo.setCompleted(today.first().task, now, false)
        check(progress(now).custom == Progress(1, 2))
        repo.setCompleted(today.first().task, now, true)
        check(progress(now).custom == Progress(2, 2))
        val count = dao.tasks().size
        check(runCatching { add(ScheduleSpec.selected(listOf(annual)), now) }.isFailure)
        check(dao.tasks().size == count)
        check(runCatching { ScheduleSpec(ScheduleKind.DAILY, now, now - 1) }.isFailure)
        check(runCatching { ScheduleSpec.selected(emptyList()) }.isFailure)
        check(runCatching { ScheduleSpec(ScheduleKind.DAILY, now, null, CompletionMode.ONCE) }.isFailure)
        check(runCatching { repo.setCompleted(far, now, true) }.isFailure)
        return tomorrow to far
    }

    fun checkCompletionModes() {
        val days = listOf(dec25 + 1, dec25 + 3, dec25 + 5)
        for (mode in CompletionMode.entries) {
            val range = add(ScheduleSpec(ScheduleKind.RANGE, days.first(), days.last(), mode))
            val sparse = add(ScheduleSpec.selected(days.reversed(), mode))
            for (task in listOf(range, sparse)) {
                repo.setCompleted(task, dec25 + 3, true)
                check(!entry(task, dec25 + 1).done)
                check(entry(task, dec25 + 3).done)
                check(entry(task, dec25 + 5).done == (mode == CompletionMode.ONCE))
                check(missing(task, dec25 + 6))
                check(dao.completions(task).single().day == dec25 + 3)
            }
            check(missing(sparse, dec25 + 2) && missing(sparse, dec25 + 4))
            check(entry(range, dec25 + 4).done == (mode == CompletionMode.ONCE))
            if (mode == CompletionMode.PER_DAY) {
                repo.setCompleted(sparse, dec25 + 5, true)
                check(repo.setCompleted(sparse, dec25 + 3, false) == null)
                check(!entry(sparse, dec25 + 3).done && entry(sparse, dec25 + 5).done)
            } else {
                val request = checkNotNull(repo.setCompleted(sparse, dec25 + 5, false))
                check(request.source.day == dec25 + 3 && request.dates == days.drop(1).toSet())
                check(!request.affects(dec25 + 4) && request.affects(dec25 + 5))
                check(entry(sparse, dec25 + 5).done) // Dismiss preview.
                repo.confirmUndo(request)
                check(!entry(sparse, dec25 + 3).done && !entry(sparse, dec25 + 5).done)
                check(entry(range, dec25 + 5).done)
                check(runCatching { repo.confirmUndo(request) }.isFailure)
            }
        }
    }

    fun checkSnapshots(app: Context, tomorrow: Long) {
        val range = add(ScheduleSpec(ScheduleKind.RANGE, dec25 + 1, dec25 + 5, CompletionMode.ONCE))
        val source = dec25 + 3
        dao.saveException(TaskException(range, dec25 + 4, true))
        dao.saveException(TaskException(range, dec25 + 5, false, "Override", "Edited", 2, 7))
        check(missing(range, dec25 + 4))
        check(entry(range, dec25 + 5).let { it.title == "Override" && it.detail == "Edited" &&
            it.icon == 7 && it.category == dao.categories()[1].name })
        check(runCatching { repo.setCompleted(range, dec25 + 4, true) }.isFailure)
        repo.setCompleted(range, source, true)
        check(dao.latest() == dec25 && dao.entries(source).isEmpty() && !dao.task(range)!!.carry)
        now++
        check(entry(tomorrow, now).done)
        now = dec25 + 5
        check(!entry(range, dec25 + 2).done && entry(range, source).done)
        check(dao.task(range)!!.carry)
        check(missing(range, dec25 + 4) && entry(range, now).done)
        repo.note(entry(range, source), "Original")
        check(entry(range, now).note.isEmpty())
        repo.note(entry(range, now), "Later")
        val dir = File(app.noBackupFilesDir, "media/$source/$range")
        val created = dir.mkdirs()
        val media = File.createTempFile("schedule-", ".image", dir)
        try {
            media.writeText("marker")
            val undo = checkNotNull(repo.setCompleted(range, now, false))
            check(undo.source.day == source && undo.endDay == now)
            check(undo.affects(source) && !undo.affects(dec25 + 4) && undo.affects(now))
            check(entry(range, source).done && entry(range, now).done)
            repo.confirmUndo(undo)
            check(!entry(range, now).done && !entry(range, source).done)
            check(entry(range, source).note == "Original" && entry(range, now).note == "Later")
            check(media.readText() == "marker" && dao.completions(range).isEmpty())
            check(!dao.task(range)!!.carry)
        } finally {
            media.delete()
            if (created) dir.delete()
        }
        repo.setCompleted(range, source, true)
        check(!entry(range, source - 1).done && entry(range, now).done)
        val past = now - 10
        val unchanged = repo.read().entries
        val retro = add(ScheduleSpec.selected(listOf(past)), past)
        check(entry(retro, past).done && repo.read().entries == unchanged)
        check(dao.first() == past && dao.latest() == now)
        val backfill = add(ScheduleSpec.selected(listOf(past, past + 2, now + 3), CompletionMode.ONCE), past + 2)
        check(!entry(backfill, past).done && entry(backfill, past + 2).done && entry(backfill, now + 3).done)
        check(repo.read().entries == unchanged && dao.entries(now + 3).isEmpty())

        val open = add(ScheduleSpec(ScheduleKind.RANGE, now, null, CompletionMode.ONCE), now)
        val stale = checkNotNull(repo.setCompleted(open, leapDay, false))
        check(stale.source.day == now && stale.endDay == null && stale.affects(leapDay))
        dao.saveException(TaskException(open, leapDay + 1, true))
        check(runCatching { repo.confirmUndo(stale) }.isFailure)
        check(entry(open, now).done && entry(open, leapDay).done)
        repo.confirmUndo(checkNotNull(repo.setCompleted(open, leapDay, false)))
        check(!entry(open, leapDay).done && !entry(open, now).done)
        val leapPlan = add(ScheduleSpec(ScheduleKind.DAILY, leapDay - 1, leapDay + 1))
        repo.setCompleted(leapPlan, leapDay, true)
        now = leapDay + 1
        check(!entry(leapPlan, leapDay - 1).done && entry(leapPlan, leapDay).done && !entry(leapPlan, now).done)
        check(dao.entries(jan1).single { it.daily }.done && !dao.entries(jan1 + 1).single { it.daily }.done)
        now--
        check(repo.read().locked)
        check(runCatching { repo.setCompleted(leapPlan, leapDay, false) }.isFailure)
        check(runCatching { add(ScheduleSpec.selected(listOf(leapDay))) }.isFailure)
        now++
    }
}

internal fun verifyScheduling(app: Context) {
    val name = "schedule-${UUID.randomUUID()}.db"
    fun <T> withDatabase(block: Plans.() -> T): T {
        val db = Room.databaseBuilder(app, PlanDb::class.java, name).build()
        try { return Plans(db, app).block() } finally { db.close() }
    }
    try {
        val (tomorrow, far) = withDatabase {
            repo.read().tasks.forEach { repo.archive(it.id, true) }
            check(progress(now).overall == Progress(0, 0))
            val ids = checkDates()
            checkCompletionModes()
            ids
        }
        withDatabase {
            check(dao.latest() == dec25)
            checkSnapshots(app, tomorrow)
        }
        withDatabase {
            now = LocalDate.of(2028, 12, 25).toEpochDay()
            check(entry(far, now).done)
            check(dao.latest() == now && !repo.read().locked)
        }
        val marks = (1L..6L).map { Mark(dec25, it, it != 6L, it <= 4L) }
        val stats = ProgressCalculator.forDay(marks)
        check(stats.overall == Progress(5, 6) && stats.daily == Progress(4, 4) && stats.custom == Progress(1, 2))
    } finally {
        app.deleteDatabase(name)
    }
}
