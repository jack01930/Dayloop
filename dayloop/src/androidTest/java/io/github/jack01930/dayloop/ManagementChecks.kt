package io.github.jack01930.dayloop

import android.content.Context
import androidx.room.Room
import java.io.File
import java.time.LocalDate
import java.util.UUID

internal fun verifyManagement(test: Context, app: Context) {
    val name = "management-${UUID.randomUUID()}.db"
    val root = File(app.cacheDir, name)
    val start = LocalDate.of(2027, 12, 25).toEpochDay()
    var today = start
    val media = { task: Long -> attachmentDays(root, task) }
    fun blocked(action: () -> Unit) {
        check(runCatching(action).exceptionOrNull() is IllegalArgumentException)
    }
    fun open() = Room.databaseBuilder(app, PlanDb::class.java, name).build()
    try {
        app.openOrCreateDatabase(name, Context.MODE_PRIVATE, null).use {
            it.createSchema(test, 2)
            it.execSQL("INSERT INTO Category VALUES(1,'Reading',0,0)")
            it.execSQL("INSERT INTO Task VALUES(1,'Read 30','',1,0,1,0,0,0)")
            it.execSQL("INSERT INTO TaskSchedule VALUES(1,'DAILY',$start,NULL,'PER_DAY')")
            it.execSQL("INSERT INTO PlanDay VALUES($start)")
            it.execSQL("INSERT INTO Entry VALUES($start,1,'Read 30','','Reading',0,0,1,0,0,'note',1)")
            it.execSQL("INSERT INTO TaskException VALUES(1,${start + 1},0,'Special',NULL,NULL,NULL)")
        }
        val db = open()
        val sharedId: Long
        val futureId: Long
        val attachment: File
        try {
            val repo = PlanRepository(db, app::getString) { today }
            fun editor(id: Long) = repo.openPlan(id, media)
            fun apply(change: PlanChange) = repo.applyPlan(change, media = media)
            fun entry(id: Long, day: Long) = repo.read(day).entries.singleOrNull { it.task == id }
            fun status(id: Long) = repo.read().statuses.getValue(id)
            fun add(spec: ScheduleSpec, done: Long? = null, title: String = "Walk") =
                repo.createScheduled(Task(title = title, detail = "", category = 1, icon = 0, daily = false), spec, done)
            fun end(id: Long, day: Long): PlanChange {
                val old = editor(id)
                return PlanChange(old, PlanAction.END, day, spec = old.endAt(day))
            }
            check(db.openHelper.writableDatabase.version == 4)
            check(entry(1, start)?.note == "note")
            val day28 = start + 3
            val daily = editor(1)
            val once = PlanChange(daily, PlanAction.SAVE, day28, EditScope.DAY, daily.task.copy(title = "Read 45"))
            apply(once)
            check(entry(1, day28)?.title == "Read 45" && entry(1, day28 + 1)?.title == "Read 30")
            blocked { apply(once) }
            val onward = once.copy(editor = editor(1), scope = EditScope.FROM, updated = daily.task.copy(title = "Read 60"))
            blocked { apply(onward.copy(spec = daily.spec.copy(startDay = day28))) }
            apply(onward)
            check((0L..3L).map { entry(1, start + it)?.title } == listOf("Read 30", "Special", "Read 30", "Read 60"))
            check(entry(1, day28 + 365)?.title == "Read 60")
            check(db.dao().latest() == start && db.dao().revisionsFor(1).size == 1)
            blocked { apply(PlanChange(editor(1), PlanAction.REMOVE, start)) }

            val sparse = add(ScheduleSpec.selected(listOf(start + 1, day28, start + 5)))
            check(status(sparse) == PlanStatus.UPCOMING)
            val sparsePlan = editor(sparse)
            apply(PlanChange(sparsePlan, PlanAction.SAVE, day28, EditScope.FROM, sparsePlan.task.copy(title = "Trail")))
            check(entry(sparse, day28 - 1) == null && entry(sparse, day28 + 1) == null)
            check(repo.progress(day28, day28).getValue(day28).plannedCustomCount == 1)
            apply(PlanChange(editor(sparse), PlanAction.REMOVE, day28))
            check(repo.progress(day28, day28).getValue(day28).plannedCustomCount == 0)
            check(entry(sparse, start + 1)?.title == "Walk" && entry(sparse, start + 5)?.title == "Trail")

            val tomorrow = ScheduleSpec.selected(listOf(start + 1))
            val empty = add(tomorrow)
            val delete = PlanChange(editor(empty), PlanAction.DELETE, start + 1)
            check(delete.valid)
            blocked { repo.applyPlan(delete) { setOf(start + 1) } }
            check(!repo.openPlan(empty) { setOf(start + 1) }.canDelete)
            apply(delete)
            check(db.dao().task(empty) == null && db.dao().schedule(empty) == null &&
                db.dao().datesForTask(empty).isEmpty())
            futureId = add(tomorrow, start + 1, "Book return")
            check(!editor(futureId).canDelete)
            blocked { apply(PlanChange(editor(futureId), PlanAction.DELETE, start + 1)) }
            blocked { apply(PlanChange(editor(futureId), PlanAction.REMOVE, start + 1)) }
            repo.archive(futureId, true)
            check(status(futureId) == PlanStatus.ARCHIVED && entry(futureId, start + 1) == null)
            repo.archive(futureId, false)
            check(status(futureId) == PlanStatus.UPCOMING && entry(futureId, start + 1)?.done == true)

            val open = ScheduleSpec(ScheduleKind.RANGE, start, null, CompletionMode.ONCE)
            val firstOnly = add(open, start)
            val checkIn = checkNotNull(db.dao().shared(firstOnly))
            apply(end(firstOnly, start))
            check(db.dao().completions(firstOnly).single() == checkIn.copy(shared = false))
            check(entry(firstOnly, start)?.done == true && entry(firstOnly, start + 1) == null)
            val pending = add(open, day28)
            val shorten = end(pending, start + 1)
            check(shorten.undo?.source?.day == day28)
            blocked { apply(shorten) }
            check(entry(pending, day28)?.done == true)
            repo.applyPlan(shorten, shorten.undo, media)
            check(entry(pending, day28) == null && db.dao().shared(pending) == null)
            sharedId = add(open, start)
            repo.note(checkNotNull(entry(sharedId, start)), "keep")
            attachment = File(root, "media/$start/$sharedId/proof.image")
            check(attachment.parentFile!!.mkdirs())
            attachment.writeText("kept")
            check(media(sharedId) == setOf(start))
            val jan1 = start + 7
            apply(end(sharedId, jan1))
            check(entry(sharedId, jan1)?.done == true && entry(sharedId, jan1 + 1) == null)
            apply(end(1, jan1 - 1))
            val bounded = add(ScheduleSpec(ScheduleKind.DAILY, jan1, jan1 + 29))
            val totals = repo.progress(jan1, jan1 + 30)
            check((jan1..jan1 + 29).all { totals.getValue(it).daily.total == 1 })
            check(totals.getValue(jan1 + 30).daily.total == 0 && entry(bounded, jan1 - 1) == null)
            today = start + 2
            check(status(sparse) == PlanStatus.ACTIVE && status(futureId) == PlanStatus.ENDED)
            check(repo.read().filteredTasks(PlanStatus.ENDED, " book ", false).single().id == futureId)
            check(repo.read().filteredTasks(PlanStatus.ENDED, "book", true).isEmpty())
            repo.archive(futureId, true)
            repo.archive(futureId, false)
            check(status(futureId) == PlanStatus.ENDED)
            today = jan1
            check(status(sharedId) == PlanStatus.ACTIVE)
            check(repo.read().tasks.single { it.id == 1L }.title == "Read 60")
        } finally { db.close() }
        today++
        val reopened = open()
        try {
            val repo = PlanRepository(reopened, app::getString) { today }
            check(repo.read().statuses[sharedId] == PlanStatus.ENDED)
            val original = repo.read(start).entries.single { it.task == sharedId }
            check(original.done && original.note == "keep" && attachment.readText() == "kept")
            check(repo.read(start + 1).entries.single { it.task == futureId }.done)
            check(repo.read(start + 3).entries.single { it.task == 1L }.title == "Read 60")
            reopened.openHelper.writableDatabase.query("PRAGMA foreign_key_check").use { check(!it.moveToFirst()) }
        } finally { reopened.close() }
    } finally {
        app.deleteDatabase(name)
        root.deleteRecursively()
    }
}
