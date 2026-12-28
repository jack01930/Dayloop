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

@Dao
interface PlanDao {
    @Query("SELECT * FROM Category ORDER BY id") fun categories():List<Category>
    @Query("SELECT * FROM Task ORDER BY rank,id") fun tasks():List<Task>
    @Query("SELECT * FROM Task WHERE id=:id") fun task(id:Long):Task?
    @Query("SELECT MAX(day) FROM PlanDay") fun latest():Long?
    @Query("SELECT MIN(day) FROM PlanDay") fun first():Long?
    @Query("SELECT * FROM Entry WHERE day=:day ORDER BY rank,task") fun entries(day:Long):List<Entry>
    @Query("SELECT day,task,done,daily FROM Entry WHERE visible=1 AND day BETWEEN :start AND :end")
    fun marks(start:Long,end:Long):List<Mark>
    @Query("SELECT * FROM Entry WHERE task=:id ORDER BY day DESC") fun timeline(id:Long):List<Entry>
    @Insert fun add(c:Category):Long
    @Insert fun add(t:Task):Long
    @Upsert fun saveSchedule(schedule:TaskSchedule)
    @Query("SELECT * FROM TaskSchedule WHERE task=:task")
    fun schedule(task:Long):TaskSchedule?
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
    @Update fun edit(t:Task)
    @Update fun edit(c:Category)
    @Upsert fun write(rows:List<Entry>)
    @Query("UPDATE Entry SET done=:done WHERE day=:day AND task=:task AND visible=1")
    fun check(day:Long, task:Long, done:Boolean):Int
    @Query("UPDATE Entry SET note=:note WHERE day=:day AND task=:task")
    fun note(day:Long, task:Long, note:String):Int
}

@Database(entities=[Category::class,Task::class,PlanDay::class,Entry::class,
    TaskSchedule::class,TaskDate::class,TaskException::class,TaskCompletion::class],
    version=2,exportSchema=true)
abstract class PlanDb: RoomDatabase() { abstract fun dao():PlanDao }

data class Page(val now:Long, val day:Long, val first:Long, val locked:Boolean, val tasks:List<Task>,
    val groups:List<Category>, val entries:List<Entry>, val marks:List<Mark>, val timeline:List<Entry>)

class PlanRepository(private val db:PlanDb, private val text:(Int)->String, private val today:()->Long = {LocalDate.now().toEpochDay()}) {
    private val dao=db.dao()

    // Until the date picker is available, the existing form creates open-ended plans.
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

    // Reconcile today's template with its own entries only. Never copy yesterday's notes.
    private fun snapshot(day:Long) {
        val old=dao.entries(day).associateBy { it.task }
        val groups=dao.categories().associateBy { it.id }
        dao.write(dao.tasks().mapNotNull { t ->
            val prev=old[t.id]
            if(t.archived) return@mapNotNull prev?.copy(visible=false)
            val c=groups.getValue(t.category)
            Entry(day,t.id,t.title,t.detail,c.name,c.color,t.icon,t.daily,t.rank,
                prev?.done ?: (!t.daily && t.carry),prev?.note.orEmpty(),true)
        })
    }

    private fun advance(now:Long) {
        val last=dao.latest()
        if(last==null) seed(now)
        for(d in (last?.plus(1) ?: now)..now) {
            dao.add(PlanDay(d))
            snapshot(d)
        }
    }

    fun read(selected:Long?=null, archive:Long?=null):Page = db.runInTransaction(java.util.concurrent.Callable {
        val now=today()
        advance(now)
        val day=selected?.coerceAtMost(now) ?: now
        val month=LocalDate.ofEpochDay(day).withDayOfMonth(1)
        Page(now,day,dao.first()!!,now<dao.latest()!!,dao.tasks(),dao.categories(),
            dao.entries(day).filter { it.visible },dao.marks(month.toEpochDay()-6,month.plusMonths(1).toEpochDay()-1),
            archive?.let { dao.timeline(it) }.orEmpty())
    })

    private fun change(rebuild:Boolean=false, action:(Long)->Unit) {
        db.runInTransaction(Runnable {
            val now=today()
            advance(now)
            require(now==dao.latest()) { text(R.string.clock) }
            action(now)
            if(rebuild) snapshot(now)
        })
    }
    fun mark(e:Entry,history:Boolean) = change { now ->
        require(e.day==now || (history && e.day<now)) { text(R.string.expired) }
        check(dao.check(e.day,e.task,!e.done)==1)
        // A correction to a past goal in the v1 UI changes that snapshot only.
        if(e.daily || e.day==now) {
            if(!e.daily) {
                dao.edit(dao.task(e.task)!!.copy(carry=!e.done))
                dao.clearShared(e.task)
            } else if(e.done) dao.clearDay(e.task,e.day)
            if(!e.done) dao.record(TaskCompletion(e.task,e.day,!e.daily,System.currentTimeMillis()))
        }
    }
    fun note(e:Entry,value:String) = change { check(dao.note(e.day,e.task,value)==1) }

    fun save(t:Task) = change(true) { now ->
        require(t.title.isNotBlank()) { text(R.string.missing_title) }
        val current=dao.task(t.id)
        val task=t.copy(title=t.title.trim(),detail=t.detail.trim())
        if(current==null) {
            require(t.id==0L)
            addTask(task.copy(rank=dao.tasks().size,carry=false),now)
        } else {
            val done=dao.entries(now).first { it.task==t.id }.done
            dao.edit(task.copy(rank=current.rank,carry=!t.daily && done,archived=current.archived))
            if(current.daily!=task.daily) {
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
