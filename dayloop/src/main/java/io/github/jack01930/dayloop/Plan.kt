package io.github.jack01930.dayloop

import androidx.room.*
import java.time.LocalDate

@Entity
data class Category(@PrimaryKey(autoGenerate=true) val id:Long=0, val name:String, val color:Int, val icon:Int)
@Entity(indices=[Index("category")], foreignKeys=[ForeignKey(entity=Category::class,parentColumns=["id"],childColumns=["category"])])
data class Task(@PrimaryKey(autoGenerate=true) val id:Long=0, val title:String, val detail:String,
    val category:Long, val icon:Int, val daily:Boolean, val rank:Int=0, val archived:Boolean=false, val carry:Boolean=false)
@Entity
data class PlanDay(@PrimaryKey val day:Long)
@Entity(primaryKeys=["day","task"], indices=[Index("task","day")],
    foreignKeys=[ForeignKey(entity=Task::class,parentColumns=["id"],childColumns=["task"]),
        ForeignKey(entity=PlanDay::class,parentColumns=["day"],childColumns=["day"])])
data class Entry(val day:Long, val task:Long, val title:String, val detail:String, val category:String,
    val color:Int, val icon:Int, val daily:Boolean, val rank:Int, val done:Boolean, val note:String, val visible:Boolean)
data class Mark(val day:Long,val task:Long,val done:Boolean,val daily:Boolean)

// A restored form may predate the commit. Keep its receipt in the same transaction as the task.
@Entity(indices = [Index("task")], foreignKeys = [ForeignKey(entity = Task::class,
    parentColumns = ["id"], childColumns = ["task"], onDelete = ForeignKey.CASCADE)])
data class TaskCreation(@PrimaryKey val requestId: String, val task: Long)

@Dao
interface PlanDao {
    @Query("SELECT * FROM Category ORDER BY id") fun categories():List<Category>
    @Query("SELECT * FROM Task ORDER BY rank,id") fun tasks():List<Task>
    @Query("SELECT * FROM Task WHERE id=:id") fun task(id:Long):Task?
    @Query("SELECT MAX(day) FROM PlanDay") fun latest():Long?
    @Query("SELECT MIN(day) FROM PlanDay") fun first():Long?
    @Query("SELECT * FROM Entry WHERE day=:day ORDER BY rank,task") fun entries(day:Long):List<Entry>
    @Query("SELECT done FROM Entry WHERE day=:day AND task=:task AND visible=1")
    fun checked(day:Long,task:Long):Boolean?
    @Query("SELECT day,task,done,daily FROM Entry WHERE visible=1 AND day BETWEEN :start AND :end")
    fun marks(start:Long,end:Long):List<Mark>
    @Query("SELECT * FROM Entry WHERE task=:id ORDER BY day DESC") fun timeline(id:Long):List<Entry>
    @Insert fun add(c:Category):Long
    @Insert fun add(t:Task):Long
    @Insert fun record(creation: TaskCreation)
    @Query("SELECT task FROM TaskCreation WHERE requestId=:requestId")
    fun createdTask(requestId: String): Long?
    @Upsert fun saveSchedule(schedule:TaskSchedule)
    @Query("SELECT * FROM TaskSchedule WHERE task=:task")
    fun schedule(task:Long):TaskSchedule?
    @Query("SELECT * FROM TaskSchedule") fun allSchedules():List<TaskSchedule>
    @Query("SELECT * FROM TaskSchedule WHERE startDay<=:end AND (endDay IS NULL OR endDay>=:start)")
    fun schedules(start:Long,end:Long):List<TaskSchedule>
    @Insert fun addDates(dates:List<TaskDate>)
    @Query("DELETE FROM TaskDate WHERE task=:task") fun clearDates(task:Long)
    @Query("SELECT * FROM TaskDate WHERE day BETWEEN :start AND :end")
    fun dates(start:Long,end:Long):List<TaskDate>
    @Query("SELECT day FROM TaskDate WHERE task=:task ORDER BY day")
    fun datesForTask(task:Long):List<Long>
    @Upsert fun saveException(exception:TaskException)
    @Query("SELECT * FROM TaskException WHERE task=:id ORDER BY day")
    fun exceptionsFor(id: Long): List<TaskException>
    @Query("SELECT * FROM TaskException WHERE cancelled=1")
    fun cancellations(): List<TaskException>
    @Query("SELECT * FROM TaskDate WHERE task IN (SELECT task FROM TaskException WHERE cancelled=1) ORDER BY day")
    fun datesWithCancellations(): List<TaskDate>
    @Query("DELETE FROM TaskException WHERE task=:id AND day=:day")
    fun clearException(id: Long, day: Long)
    @Upsert fun revise(revision: TaskRevision)
    @Query("SELECT * FROM TaskRevision WHERE day<=:end ORDER BY day")
    fun revisions(end: Long): List<TaskRevision>
    @Query("SELECT * FROM TaskRevision WHERE task=:id ORDER BY day")
    fun revisionsFor(id: Long): List<TaskRevision>
    @Query("DELETE FROM TaskRevision WHERE task=:id AND day>=:day")
    fun clearRevisions(id: Long, day: Long)
    @Query("SELECT day FROM Entry WHERE task=:id AND (done=1 OR note!='')")
    fun recordedDays(id: Long): List<Long>
    @Query("SELECT day FROM Entry WHERE task=:id AND note!=''")
    fun notedDays(id: Long): List<Long>
    @Query("SELECT COUNT(*) FROM Entry WHERE task=:id AND visible=1")
    fun visibleCount(id: Long): Int
    @Query("DELETE FROM Entry WHERE task=:id AND visible=0 AND done=0 AND note=''")
    fun deleteEmptyEntries(id: Long)
    @Query("DELETE FROM Task WHERE id=:id")
    fun deleteTask(id: Long): Int
    @Query("SELECT * FROM TaskException WHERE day BETWEEN :start AND :end")
    fun exceptions(start:Long,end:Long):List<TaskException>
    @Query("SELECT day FROM TaskException WHERE task=:task AND cancelled=1")
    fun cancelled(task:Long):List<Long>
    @Query("SELECT day FROM Entry WHERE task=:task AND day>=:start AND (visible=0 OR done=0)")
    fun skipped(task:Long,start:Long):List<Long>
    @Query("""
        SELECT * FROM TaskCompletion WHERE day BETWEEN :start AND :end
        UNION ALL
        SELECT c.* FROM TaskSchedule s JOIN TaskCompletion c ON c.task=s.task
        WHERE s.completionMode='ONCE' AND (s.endDay IS NULL OR s.endDay>=:start)
          AND c.shared=1 AND c.day<:start
    """)
    fun completionsInRange(start:Long,end:Long):List<TaskCompletion>
    @Query("""
        UPDATE Task SET carry=1 WHERE id IN
            (SELECT task FROM TaskCompletion WHERE shared=1 AND day BETWEEN :start AND :end)
    """)
    fun advanceCarry(start:Long,end:Long)
    @Query("SELECT * FROM TaskCompletion WHERE task=:task AND shared=1")
    fun shared(task:Long):TaskCompletion?
    @Upsert fun record(completion:TaskCompletion)
    @Query("SELECT * FROM TaskCompletion WHERE task=:task ORDER BY day")
    fun completions(task:Long):List<TaskCompletion>
    @Query("SELECT completedAtMillis FROM TaskCompletion WHERE task=:task AND day=:day")
    fun completionTime(task:Long,day:Long):Long?
    @Query("DELETE FROM TaskCompletion WHERE task=:task AND day=:day AND shared=0")
    fun clearDay(task:Long,day:Long)
    @Query("DELETE FROM TaskCompletion WHERE task=:task AND shared=1")
    fun clearShared(task:Long)
    @Insert fun add(d:PlanDay)
    @Insert(onConflict=OnConflictStrategy.IGNORE) fun ensureDay(d:PlanDay)
    @Update fun edit(t:Task)
    @Update fun edit(c:Category)
    @Upsert fun write(rows:List<Entry>)
    @Query("UPDATE Entry SET done=:done WHERE day=:day AND task=:task AND visible=1")
    fun check(day:Long, task:Long, done:Boolean):Int
    @Query("""
        UPDATE Entry SET done=:done
        WHERE task=:task AND day>=:start AND (:end IS NULL OR day<=:end) AND visible=1
          AND (:explicit=0 OR day IN (SELECT day FROM TaskDate WHERE task=:task))
          AND day NOT IN (SELECT day FROM TaskException WHERE task=:task AND cancelled=1)
    """)
    fun checkRange(task:Long,start:Long,end:Long?,explicit:Boolean,done:Boolean)
    @Query("UPDATE Entry SET note=:note WHERE day=:day AND task=:task")
    fun note(day:Long, task:Long, note:String):Int
}

@Database(entities=[Category::class,Task::class,PlanDay::class,Entry::class,
    TaskSchedule::class,TaskDate::class,TaskException::class,TaskCompletion::class,TaskRevision::class,TaskCreation::class],
    version=4,autoMigrations=[AutoMigration(from=2,to=3), AutoMigration(from=3,to=4)],exportSchema=true)
abstract class PlanDb: RoomDatabase() { abstract fun dao():PlanDao }

data class Page(val now:Long, val day:Long, val first:Long, val locked:Boolean, val tasks:List<Task>,
    val groups:List<Category>, val entries:List<Entry>, val marks:List<Mark>, val timeline:List<Entry>,
    val schedules:Map<Long,TaskSchedule>, val statuses:Map<Long,PlanStatus>)

class PlanRepository(private val db:PlanDb, private val text:(Int)->String, private val today:()->Long = {LocalDate.now().toEpochDay()}) {
    private val dao=db.dao()

    // Starter tasks retain their open-ended schedules.
    private fun addTask(task:Task,day:Long) {
        val id=dao.add(task)
        dao.saveSchedule(TaskSchedule.legacy(id,task.daily,day))
    }

    private fun seed(day:Long) {
        val groups=listOf(text(R.string.group_0),text(R.string.group_1),text(R.string.group_2),text(R.string.group_3)).mapIndexed { i,n ->
            dao.add(Category(name=n,color=i,icon=i))
        }
        var rank=0
        fun plan(group:Int,icon:Int,title:String,detail:String,daily:Boolean=true) {
            addTask(Task(title=title,detail=detail,category=groups[group],icon=icon,daily=daily,rank=rank++),day)
        }
        plan(0,0,text(R.string.task_0),text(R.string.detail_0))
        plan(1,17,text(R.string.task_1),text(R.string.detail_1))
        plan(2,2,text(R.string.task_2),text(R.string.detail_2),false)
        plan(3,18,text(R.string.task_3),text(R.string.detail_3))
        plan(0,21,text(R.string.task_4),text(R.string.detail_4))
        plan(1,9,text(R.string.task_5),text(R.string.detail_5))
        plan(3,22,text(R.string.task_6),text(R.string.detail_6),false)
        plan(2,8,text(R.string.task_7),text(R.string.detail_7))
        plan(0,15,text(R.string.task_8),text(R.string.detail_8),false)
        plan(1,16,text(R.string.task_9),text(R.string.detail_9),false)
        plan(3,19,text(R.string.task_10),text(R.string.detail_10))
        plan(2,11,text(R.string.task_11),text(R.string.detail_11),false)
        plan(0,7,text(R.string.task_12),text(R.string.detail_12))
        plan(1,17,text(R.string.task_13),text(R.string.detail_13),false)
        plan(3,12,text(R.string.task_14),text(R.string.detail_14))
    }

    // Keep the current day's note and any explicit correction when the template changes.
    private fun snapshot(day: Long) {
        val old = dao.entries(day).associateBy { it.task }.toMutableMap()
        val rows = PlanWindow(dao, day, day).entries(day).map { item ->
            val prev = old.remove(item.task)
            if (prev == null) item else item.copy(done = prev.done, note = prev.note)
        }
        dao.write(rows + old.values.map { it.copy(visible = false) })
    }

    private fun advance(now: Long) {
        val last = dao.latest()
        if (last == null) seed(now)
        val first = last?.plus(1) ?: now
        if (first > now) return
        val window = PlanWindow(dao, first, now)
        for (day in first..now) {
            dao.add(PlanDay(day))
            dao.write(window.entries(day))
        }
        // Keep the legacy flag in sync only when a pre-completed day actually arrives.
        dao.advanceCarry(first, now)
    }

    private fun <T> transaction(write: Boolean = false, block: (Long) -> T): T =
        db.runInTransaction(java.util.concurrent.Callable {
            val now = today()
            advance(now)
            if (write) require(now == dao.latest()) { text(R.string.clock) }
            block(now)
        })

    private fun marks(start: Long, end: Long, last: Long, future: PlanWindow?): List<Mark> = buildList {
        if (start <= last) addAll(dao.marks(start, minOf(last, end)))
        if (future != null) {
            for (day in maxOf(start, last + 1)..end) {
                future.entries(day).mapTo(this) { it.mark() }
            }
        }
    }

    fun progress(start: Long, end: Long): Map<Long, DayProgress> = transaction {
        require(start <= end)
        val last = dao.latest()!!
        val window = if (end > last) PlanWindow(dao, maxOf(start, last + 1), end) else null
        val byDay = marks(start, end, last, window).groupBy { it.day }
        (start..end).associateWith { ProgressCalculator.forDay(byDay[it].orEmpty()) }
    }

    fun read(selected: Long? = null, archive: Long? = null): Page = transaction { now ->
        val last = dao.latest()!!
        val day = selected ?: now
        val month = LocalDate.ofEpochDay(day).withDayOfMonth(1)
        val start = month.toEpochDay() - 6
        // Read the calendar's entire grid, including the trailing days of the next
        // month, in the same transaction as the list. Today needs no projection.
        val end = if (selected != null) calendarGrid(month).last else now
        val tasks = dao.tasks()
        val groups = dao.categories()
        val window = if (end > last) PlanWindow(dao, maxOf(start, last + 1), end, tasks, groups) else null
        val entries = if (day > last) checkNotNull(window).entries(day)
            else dao.entries(day).filter { it.visible }
        val schedules = dao.allSchedules().associateBy { it.task }
        val revisions = dao.revisions(now).associateBy { it.task }
        val displayed = tasks.map { revisions[it.id]?.applyTo(it) ?: it }
        Page(now, day, dao.first()!!, now < last, displayed, groups, entries,
            marks(start, end, last, window), archive?.let { dao.timeline(it) }.orEmpty(),
            schedules, planStatuses(dao, tasks, schedules, now))
    }

    private fun change(rebuild: Boolean = false, action: (Long) -> Unit): Unit = transaction(write = true) { now ->
        action(now)
        if (rebuild) snapshot(now)
    }

    /** Create a plan without materializing future days. Backfill only this task's elapsed dates. */
    fun createScheduled(task: Task, spec: ScheduleSpec, completedDay: Long? = null, requestId: String? = null): Long =
        transaction(write = true) { now ->
            if (requestId != null) dao.createdTask(requestId)?.let { return@transaction it }
            require(task.id == 0L && !task.archived)
            require(task.title.isNotBlank()) { text(R.string.missing_title) }
            val shared = spec.completionMode == CompletionMode.ONCE
            val stored = task.copy(
                title = task.title.trim(), detail = task.detail.trim(), rank = dao.tasks().size,
                daily = spec.kind == ScheduleKind.DAILY,
                carry = shared && completedDay != null && completedDay <= now
            )
            val id = dao.add(stored)
            if (requestId != null) dao.record(TaskCreation(requestId, id))
            val schedule = spec.forTask(id)
            dao.saveSchedule(schedule)
            if (spec.dates.isNotEmpty()) dao.addDates(spec.dates.map { TaskDate(id, it) })
            if (completedDay != null) {
                require(ScheduleResolver(schedule, spec.dates, emptyMap()).includes(completedDay))
                dao.record(TaskCompletion(id, completedDay, shared, System.currentTimeMillis()))
            }
            fillDates(stored.copy(id = id), spec, now)
            id
        }

    internal fun createdTask(requestId: String) = dao.createdTask(requestId)

    // Only new dates get a snapshot. Preserve earlier edits, notes and gaps from archiving.
    private fun fillDates(task: Task, spec: ScheduleSpec, through: Long, previous: ScheduleResolver? = null) {
        val end = minOf(through, spec.endDay ?: through)
        if (spec.startDay > end) return
        val window by lazy { PlanWindow(dao, spec.startDay, end, listOf(task)) }
        val days = if (spec.kind == ScheduleKind.DATES) spec.dates.filter { it <= end }
            else spec.startDay..end
        for (day in days) {
            if (previous != null && (previous.includes(day) || dao.entries(day).any { it.task == task.id })) continue
            dao.ensureDay(PlanDay(day))
            dao.write(window.entries(day))
        }
    }

    private fun preview(schedule: TaskSchedule, source: TaskCompletion): UndoPreview {
        val task = schedule.task
        val dates = if (schedule.kind == ScheduleKind.DATES) dao.datesForTask(task).toSet() else emptySet()
        val excluded = dao.cancelled(task).toSet() + dao.skipped(task, source.day)
        return CompletionPolicy.preview(schedule, source, dates, excluded)
    }

    private fun updateShared(schedule: TaskSchedule, from: Long, done: Boolean, now: Long) {
        val id = schedule.task
        dao.clearShared(id)
        if (done) dao.record(TaskCompletion(id, from, true, System.currentTimeMillis()))
        if (from <= now) {
            dao.checkRange(id, from, schedule.endDay, schedule.kind == ScheduleKind.DATES, done)
            dao.edit(dao.task(id)!!.copy(carry = done))
        }
    }

    /** A non-null result is a proposed undo. Dismissing it requires no write. */
    fun setCompleted(task: Long, day: Long, done: Boolean): UndoPreview? =
        transaction(write = true) { now ->
            val schedule = requireNotNull(dao.schedule(task))
            val item = requireNotNull(dao.task(task))
            val occurrence = PlanWindow(dao, day, day, listOf(item)).entries(day).singleOrNull()
            // An archived or rescheduled plan can still have a visible historical
            // entry. A correction outside the current plan affects that entry alone.
            if (day < now && occurrence == null) {
                require(dao.checked(day, task) != null) { text(R.string.expired) }
                check(dao.check(day, task, done) == 1)
                return@transaction null
            }
            requireNotNull(occurrence) { text(R.string.expired) }
            val checked = if (day > now) occurrence.done
                else requireNotNull(dao.checked(day, task)) { text(R.string.expired) }
            if (checked == done) return@transaction null

            if (schedule.completionMode == CompletionMode.PER_DAY) {
                if (done) dao.record(TaskCompletion(task, day, false, System.currentTimeMillis()))
                else dao.clearDay(task, day)
                if (day <= now) check(dao.check(day, task, done) == 1)
                return@transaction null
            }

            val source = dao.shared(task)
            if (source != null && source.day <= day) {
                if (!done) return@transaction preview(schedule, source)
                // An independent v1 correction can be unchecked inside a completed run.
                check(dao.check(day, task, true) == 1)
            } else if (done) {
                updateShared(schedule, day, true, now)
            } else {
                // A checked historical snapshot outside the active run has no dependants.
                check(dao.check(day, task, false) == 1)
            }
            null
        }

    fun confirmUndo(request: UndoPreview) = change { now ->
        val id = request.source.task
        val schedule = requireNotNull(dao.schedule(id))
        val source = requireNotNull(dao.shared(id)) { text(R.string.expired) }
        require(dao.task(id)?.archived == false && preview(schedule, source) == request) {
            text(R.string.expired)
        }
        updateShared(schedule, source.day, false, now)
    }

    // Compatibility for the old single-day correction API. The UI uses setCompleted.
    fun mark(e: Entry, history: Boolean) = change { now ->
        require(e.day == now || (history && e.day < now)) { text(R.string.expired) }
        check(dao.check(e.day, e.task, !e.done) == 1)
        val schedule = dao.schedule(e.task)!!
        if (e.day < schedule.startDay) return@change
        if (schedule.completionMode == CompletionMode.PER_DAY) {
            if (e.done) dao.clearDay(e.task, e.day)
            else dao.record(TaskCompletion(e.task, e.day, false, System.currentTimeMillis()))
        } else if (e.day == now) {
            updateShared(schedule, now, !e.done, now)
        }
    }

    fun note(e:Entry,value:String) = change { check(dao.note(e.day,e.task,value)==1) }

    // Load explicit dates only when opening the editor, not on every page refresh.
    fun scheduleSpec(id: Long): ScheduleSpec = db.runInTransaction(java.util.concurrent.Callable {
        val row = requireNotNull(dao.schedule(id))
        val dates = if (row.kind == ScheduleKind.DATES) dao.datesForTask(id).toSet() else emptySet()
        ScheduleSpec(row.kind, row.startDay, row.endDay, row.completionMode, dates)
    })

    private fun inspectPlan(id: Long, now: Long, media: (Long) -> Set<Long>): PlanEditor {
        val task = requireNotNull(dao.task(id)) { text(R.string.plan_changed) }
        val spec = scheduleSpec(id)
        val undo = dao.shared(id)?.let { preview(spec.forTask(id), it) }
        val protected = dao.notedDays(id).toSet() + media(id)
        val records = protected + dao.recordedDays(id).filterNot { undo?.affects(it) == true }
        return PlanEditor(task, spec, now, dao.exceptionsFor(id), dao.revisionsFor(id),
            dao.completions(id), records, dao.visibleCount(id) > 0, undo)
    }

    internal fun openPlan(id: Long, media: (Long) -> Set<Long>) =
        transaction { now -> inspectPlan(id, now, media) }

    // Recheck the entire preview before writing. A shared undo is a separate user
    // decision, but both writes must succeed or roll back together.
    internal fun applyPlan(
        request: PlanChange, confirmedUndo: UndoPreview? = null, media: (Long) -> Set<Long>
    ) = change(rebuild = true) { now ->
        val old = request.editor
        val id = old.task.id
        val day = request.day
        require(inspectPlan(id, now, media) == old && request.valid) { text(R.string.plan_changed) }
        require(request.conflicts.isEmpty()) { text(R.string.plan_has_records) }
        require(request.undo == confirmedUndo) { text(R.string.plan_changed) }
        if (confirmedUndo != null) updateShared(old.spec.forTask(id),
            confirmedUndo.source.day, false, now)
        request.keepSingle?.let { completion ->
            dao.record(completion.copy(shared = false))
            dao.edit(old.task.copy(carry = false))
        }
        when (request.action) {
            PlanAction.DELETE -> {
                dao.deleteEmptyEntries(id)
                check(dao.deleteTask(id) == 1)
            }
            PlanAction.REMOVE -> dao.saveException(TaskException(id, day, cancelled = true))
            PlanAction.END -> writeSchedule(dao.task(id)!!, old.spec, request.spec, now)
            PlanAction.SAVE -> {
                val current = dao.task(id)!!
                val item = request.updated.copy(title = request.updated.title.trim(), detail = request.updated.detail.trim())
                if (request.scope == EditScope.DAY) {
                    dao.saveException(TaskException(id, day, false, item.title, item.detail, item.category, item.icon))
                } else {
                    val from = if (request.scope == EditScope.FROM) day else now
                    var base = current
                    if (request.contentChanged) {
                        dao.clearRevisions(id, from)
                        dao.clearException(id, day)
                        val revision = TaskRevision(id, from, item.title, item.detail, item.category, item.icon)
                        if (from <= now || from <= old.spec.startDay) {
                            dao.clearRevisions(id, Long.MIN_VALUE)
                            base = revision.applyTo(current)
                        } else dao.revise(revision)
                    }
                    writeSchedule(base.copy(daily = request.spec.kind == ScheduleKind.DAILY), old.spec, request.spec, now)
                }
            }
        }
    }

    private fun writeSchedule(task: Task, original: ScheduleSpec, spec: ScheduleSpec, now: Long) {
        if (spec != original) {
            dao.saveSchedule(spec.forTask(task.id))
            dao.clearDates(task.id)
            if (spec.dates.isNotEmpty()) dao.addDates(spec.dates.map { TaskDate(task.id, it) })
            fillDates(task, spec, now - 1, ScheduleResolver(original.forTask(task.id), original.dates, emptyMap()))
        }
        dao.edit(task)
    }

    /** Edit the plan without rewriting earlier snapshots or dropping saved check-ins. */
    fun updateScheduled(
        task: Task, original: ScheduleSpec, spec: ScheduleSpec,
        hasMedia: (Long, Long) -> Boolean
    ) = change(rebuild = true) { now ->
        val current = requireNotNull(dao.task(task.id))
        require(task.title.isNotBlank()) { text(R.string.missing_title) }
        require(!current.archived && scheduleSpec(task.id) == original) { text(R.string.plan_changed) }
        val updated = current.copy(title = task.title.trim(), detail = task.detail.trim(),
            icon = task.icon, category = task.category, daily = spec.kind == ScheduleKind.DAILY)
        if (spec != original) {
            val schedule = spec.forTask(task.id)
            val resolver = ScheduleResolver(schedule, spec.dates, emptyMap())
            val todayEntry = dao.entries(now).find { it.task == task.id && it.visible }
            if (todayEntry != null && !resolver.includes(now)) {
                require(!todayEntry.done && todayEntry.note.isEmpty() && !hasMedia(now, task.id)) {
                    text(R.string.plan_has_records)
                }
            }
            val shared = spec.completionMode == CompletionMode.ONCE
            val records = dao.completions(task.id).filter { it.shared || it.day >= now }
            require(records.all { resolver.includes(it.day) && it.shared == shared }) {
                text(R.string.plan_has_records)
            }
        }
        writeSchedule(updated, original, spec, now)
    }

    fun save(t:Task) = change(true) { now ->
        require(t.title.isNotBlank()) { text(R.string.missing_title) }
        val current=dao.task(t.id)
        val task=t.copy(title=t.title.trim(),detail=t.detail.trim())
        if(current==null) {
            require(t.id==0L)
            addTask(task.copy(rank=dao.tasks().size,carry=false),now)
        } else {
            val done=dao.checked(now,t.id) ?: false
            dao.edit(task.copy(rank=current.rank,carry=!t.daily && done,archived=current.archived))
            if(current.daily!=task.daily) {
                // The old two-way switch cannot represent a dated or bounded plan.
                require(dao.schedule(t.id)?.let {
                    it == TaskSchedule.legacy(t.id, current.daily, it.startDay) && it.startDay <= now
                } == true) { text(R.string.expired) }
                dao.saveSchedule(TaskSchedule.legacy(task.id,task.daily,now))
                val completedAt=dao.completionTime(task.id,now)
                dao.clearShared(task.id)
                dao.clearDay(task.id,now)
                if(done) dao.record(TaskCompletion(task.id,now,!task.daily,completedAt))
            }
        }
    }
    fun save(c:Category) = change(true) {
        val clean=c.copy(name=c.name.trim())
        require(clean.name.isNotEmpty()) { text(R.string.missing_name) }
        require(dao.categories().none { it.id!=c.id && it.name==clean.name }) { text(R.string.duplicate) }
        if(c.id==0L) dao.add(clean) else dao.edit(clean)
    }
    fun archive(id:Long,value:Boolean) = change(true) {
        dao.edit(dao.task(id)!!.copy(archived=value))
    }
    fun order(ids:List<Long>) = change(true) {
        val all=dao.tasks()
        val moving=all.filter { it.id in ids }
        require(moving.size==ids.size && ids.distinct().size==ids.size)
        val slots=moving.map { it.rank }
        val lookup=moving.associateBy { it.id }
        ids.forEachIndexed { i,id -> dao.edit(lookup.getValue(id).copy(rank=slots[i])) }
    }
}
