package io.github.jack01930.dayloop

import android.content.Context
import androidx.room.Room
import java.time.LocalDate
import java.time.YearMonth

internal fun verifyCalendar(app: Context) {
    val dec25 = LocalDate.of(2027, 12, 25).toEpochDay()
    val january = YearMonth.of(2028, 1)
    val jan1 = january.atDay(1).toEpochDay()
    val jan25 = inMonth(dec25, january)
    val leapDay = inMonth(january.atEndOfMonth().toEpochDay(), january.plusMonths(1))
    check(leapDay == LocalDate.of(2028, 2, 29).toEpochDay())
    check(inMonth(jan25, january.minusMonths(1)) == dec25)
    for (month in 1..12) {
        val first = LocalDate.of(2028, month, 1)
        val days = calendarGrid(first)
        check(LocalDate.ofEpochDay(days.first).dayOfWeek.value == 1)
        check(LocalDate.ofEpochDay(days.last).dayOfWeek.value == 7)
        check(days.count() in listOf(28, 35, 42) && first.toEpochDay() in days &&
            first.withDayOfMonth(first.lengthOfMonth()).toEpochDay() in days)
    }
    check(jan1 in calendarGrid(LocalDate.ofEpochDay(dec25)))
    check(calendarDraft(dec25, dec25).completedDay == null)
    check(calendarDraft(jan25, dec25).spec() == ScheduleSpec.selected(listOf(jan25)))
    val backfill = calendarDraft(dec25 - 1, dec25)
    check(backfill.completedDay == dec25 - 1 && backfill.switchTo(DateMode.RANGE).completedDay == null)

    var today = dec25
    val db = Room.inMemoryDatabaseBuilder(app, PlanDb::class.java).build()
    try {
        val dao = db.dao()
        dao.add(PlanDay(today))
        dao.add(Category(name = "Plans", color = 0, icon = 0))
        val repo = PlanRepository(db, app::getString) { today }
        val task = Task(title = "Read", detail = "", category = 1, icon = 0, daily = false)
        fun add(spec: ScheduleSpec, done: Long? = null) = repo.createScheduled(task, spec, done)
        fun mark(day: Long, viewing: Long = day): CalendarMark {
            val page = repo.read(viewing)
            return calendarMark(day, page.now, page.marks.filter { it.day == day })
        }
        fun entry(day: Long, id: Long) = repo.read(day).entries.singleOrNull { it.task == id }
        fun editor(id: Long) = repo.openPlan(id) { emptySet() }
        fun apply(request: PlanChange) = repo.applyPlan(request) { emptySet() }
        fun progress(day: Long): DayProgress {
            val page = repo.read(day)
            val result = ProgressCalculator.forDay(page.entries.map { it.mark() })
            check(result == ProgressCalculator.forDay(page.marks.filter { it.day == day }))
            check(result == repo.progress(day, day).getValue(day))
            return result
        }

        val reading = add(ScheduleSpec(ScheduleKind.DAILY, dec25))
        val unchanged = repo.read().entries
        check(mark(jan1, dec25) == CalendarMark() && mark(dec25) == CalendarMark())
        val early = add(ScheduleSpec.selected(listOf(jan1)))
        repeat(2) { add(ScheduleSpec.selected(listOf(jan1))) }
        check(mark(jan1, dec25).count == 3)
        repo.setCompleted(early, jan1, true)
        check(mark(jan1, dec25).count == 3 && progress(jan1).custom == Progress(1, 3))
        check(mark(jan1, jan25).count == 3 && mark(dec25 - 1) == CalendarMark())
        val book = add(calendarDraft(jan25, dec25).spec())
        val bookEditor = editor(book)
        apply(PlanChange(bookEditor, PlanAction.SAVE, jan25, updated = bookEditor.task.copy(title = "Return book")))
        check(mark(jan25).count == 1 && repo.read(dec25).entries == unchanged)
        check(entry(jan25, book)?.title == "Return book")

        add(backfill.spec(), backfill.completedDay)
        check(progress(dec25 - 1).custom == Progress(1, 1) && repo.read().entries == unchanged)
        val past = dec25 - 2
        repeat(4) { add(ScheduleSpec(ScheduleKind.DAILY, past, past), past) }
        add(ScheduleSpec.selected(listOf(past)), past)
        add(ScheduleSpec.selected(listOf(past)))
        check(mark(past, dec25).progress == Progress(5, 6))
        check(progress(past) == DayProgress(Progress(4, 4), Progress(1, 2)))

        val day28 = dec25 + 3
        val one = editor(reading)
        apply(PlanChange(one, PlanAction.SAVE, day28, EditScope.DAY, one.task.copy(title = "Read 45")))
        check(entry(day28, reading)?.title == "Read 45" && entry(day28 + 1, reading)?.title == "Read")
        apply(PlanChange(editor(reading), PlanAction.SAVE, day28, EditScope.FROM, one.task.copy(title = "Read 60")))
        check((dec25 until day28).all { entry(it, reading)?.title == "Read" })
        check(entry(day28, reading)?.title == "Read 60" && entry(day28 + 1, reading)?.title == "Read 60")
        val days = listOf(dec25 + 1, day28, day28 + 2)
        val sparse = add(ScheduleSpec.selected(days))
        check(mark(day28, dec25).count == 1)
        apply(PlanChange(editor(sparse), PlanAction.REMOVE, day28))
        check(mark(day28, dec25) == CalendarMark() && progress(day28).custom.total == 0)
        check(mark(days.first()).count == 1 && mark(days.last()).count == 1)

        val shared = add(ScheduleSpec.selected(days, CompletionMode.ONCE))
        repo.setCompleted(shared, day28, true)
        val undo = checkNotNull(repo.setCompleted(shared, days.last(), false))
        check(undo.source.day == day28 && undo.dates == days.drop(1).toSet())
        check(days.map { entry(it, shared)?.done } == listOf(false, true, true))
        repo.confirmUndo(undo)
        check(days.all { entry(it, shared)?.done == false } && repo.read().entries == unchanged)
        check(dao.latest() == dec25 && dao.entries(jan1).isEmpty())

        today = jan1
        check(repo.read(jan25).day == jan25 && mark(jan1) == CalendarMark())
        check(entry(jan1, early)?.done == true && progress(jan1).custom == Progress(1, 3))
        repo.setCompleted(early, jan1, false)
        check(entry(jan1, early)?.done == false && progress(jan1).custom == Progress(0, 3))
        today++
        check(mark(jan1).progress == Progress(0, 4))
        check(repo.read(leapDay).day == leapDay && dao.latest() == today)
        repo.archive(reading, true)
        check(repo.read(archive = reading).timeline.any { it.day == day28 && it.title == "Read 60" })
        repo.setCompleted(reading, day28, true)
        check(entry(day28, reading)?.done == true && entry(day28 + 1, reading)?.done == false)
    } finally {
        db.close()
    }
}
