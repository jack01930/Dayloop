package io.github.jack01930.dayloop

import android.content.Context
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.room.Room
import java.time.LocalDate
import java.util.UUID

internal fun verifyQuickAdd(test: Context, app: Context) {
    val scroll = QuickScroll(24f)
    fun move(y: Float) = scroll.onPostScroll(Offset(0f, y), Offset.Zero, NestedScrollSource.UserInput)
    move(-15f)
    move(3f)
    move(-20f)
    check(scroll.visible)
    move(-4f)
    check(!scroll.visible)
    move(12f)
    move(12f)
    check(scroll.visible)

    val today = LocalDate.of(2026, 12, 28).toEpochDay()
    var now = today
    val monday = today + 7
    val dbName = "quick-${UUID.randomUUID()}.db"
    fun open() = Room.databaseBuilder(app, PlanDb::class.java, dbName).build()
    val group = Category(1, "Study", 0, 2)
    val first = QuickDraft(monday, TaskDraft(group.id, 5, "Outline", "Plan", calendarDraft(monday, now)))
    val second = first.next(group, now)
    check(second.requestId != first.requestId && second.origin == monday)
    check(second.form == TaskDraft(group.id, group.icon, schedule = first.form.schedule))
    val report = second.copy(form = second.form.copy(title = "Report"))
    val day26 = today - 2
    val yesterday = calendarDraft(today - 1, today)
    check(yesterday.completedDay == today - 1)
    val changed = calendarDraft(today, today).afterSelection(yesterday, today)
    check(changed.completedDay == null && yesterday == yesterday.copy(completedDay = null).afterSelection(changed, today))
    val range = yesterday.switchTo(DateMode.RANGE).afterSelection(yesterday, today)
    check(!range.canCheck && range.completedDay == null)
    val shared = range.withBounds(day26, today + 2).copy(completion = CompletionMode.ONCE, completedDay = today)
    val multi = first.copy(form = first.form.copy(schedule = shared))
    check(multi.next(group, now).form.schedule == shared.copy(completedDay = null))
    val sparse = shared.switchTo(DateMode.MULTIPLE).withDates(listOf(day26, today, today + 2))
        .copy(completion = CompletionMode.ONCE, completedDay = today)
    for (draft in listOf(sparse, shared.withBounds(day26, null), shared.switchTo(DateMode.DAILY), yesterday)) {
        val next = first.copy(form = first.form.copy(schedule = draft)).next(group, now)
        check(next.form.schedule == draft.withDefaultCompletion(now))
        check(next.form.schedule.completedDay == if (draft == yesterday) today - 1 else null)
    }
    fun PlanRepository.saveDraft(draft: QuickDraft) = createScheduled(draft.form.newTask(),
        draft.form.schedule.spec(), draft.form.schedule.completedDay, draft.requestId)
    try {
        app.openOrCreateDatabase(dbName, Context.MODE_PRIVATE, null).use {
            it.createSchema(test, 3)
            it.execSQL("INSERT INTO Category VALUES(1,'Study',0,2)")
            it.execSQL("INSERT INTO PlanDay VALUES($today)")
            it.execSQL("INSERT INTO Task VALUES(1,'Read','',1,2,1,0,0,0)")
            it.execSQL("INSERT INTO TaskSchedule VALUES(1,'DAILY',$today,NULL,'PER_DAY')")
            it.execSQL("INSERT INTO TaskRevision VALUES(1,$monday,'Read more','',1,2)")
        }
        val db = open()
        val saved: Long
        val waiting = QuickDraft(today, first.form.copy(title = "Late", schedule = changed))
        try {
            val repo = PlanRepository(db, app::getString) { now }
            check(db.openHelper.writableDatabase.version == 4)
            check(repo.read(monday).entries.single().title == "Read more")
            val before = repo.read().entries
            saved = repo.saveDraft(first)
            check(repo.saveDraft(first) == saved)
            val broken = report.copy(form = report.form.copy(title = "  "))
            check(runCatching { repo.saveDraft(broken) }.exceptionOrNull() is IllegalArgumentException)
            check(repo.createdTask(report.requestId) == null)
            repo.saveDraft(report)
            check(repo.read(monday).entries.map { it.title }.containsAll(listOf("Outline", "Report")))
            check(repo.read().entries == before)
            val backfill = first.copy(requestId = UUID.randomUUID().toString(),
                form = first.form.copy(schedule = yesterday.copy(completedDay = null)))
            repo.saveDraft(backfill)
            check(!repo.read(today - 1).entries.single().done)
            val moved = QuickDraft(day26, first.form.copy(title = "Moved", schedule = changed))
            val movedId = repo.saveDraft(moved)
            check(repo.read(day26).entries.none { it.task == movedId })
            check(repo.read(today).entries.single { it.task == movedId }.title == "Moved")
            val id = repo.saveDraft(QuickDraft(day26, multi.form))
            for (day in day26..today + 2) {
                check(repo.read(day).entries.single { it.task == id }.done == (day >= today))
            }
        } finally { db.close() }
        now++
        val reopened = open()
        try {
            val repo = PlanRepository(reopened, app::getString) { now }
            check(repo.createdTask(first.requestId) == saved && repo.saveDraft(first) == saved)
            check(repo.read(monday).entries.count { it.title == "Outline" } == 1)
            val late = repo.saveDraft(waiting)
            check(!repo.read(today).entries.single { it.task == late }.done)
            check(repo.read(now).entries.none { it.task == late })
            now = monday + 1
            val page = repo.read()
            check(page.filteredTasks(PlanStatus.ENDED, "outline", false).single { it.id == saved }.title == "Outline")
            check(page.filteredTasks(PlanStatus.ENDED, "", false).any { it.title == "Report" })
            check(page.filteredTasks(PlanStatus.ENDED, "report", true).isEmpty())
            // Identical content is allowed. Only replays of the same request are duplicates.
            var batch = QuickDraft(now, first.form.copy(title = "Practice", schedule = calendarDraft(now, now)))
            val ids = mutableSetOf<Long>()
            repeat(50) {
                val id = repo.saveDraft(batch)
                check(ids.add(id) && repo.saveDraft(batch) == id)
                val next = batch.next(group, now)
                batch = next.copy(form = next.form.copy(title = "Practice"))
            }
            check(repo.read().entries.count { it.title == "Practice" } == 50)
            reopened.openHelper.writableDatabase.query("PRAGMA foreign_key_check").use { check(!it.moveToFirst()) }
        } finally { reopened.close() }
    } finally { app.deleteDatabase(dbName) }
}
