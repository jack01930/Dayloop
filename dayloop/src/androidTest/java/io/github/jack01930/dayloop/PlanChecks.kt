package io.github.jack01930.dayloop

import android.app.Activity
import android.app.Instrumentation
import android.os.Bundle
import androidx.room.Room
import java.time.LocalDate

class PlanChecks : Instrumentation() {
    override fun onCreate(arguments:Bundle?) { super.onCreate(arguments); start() }
    override fun onStart() {
        val output=Bundle()
        try {
            verifyMigration(context,targetContext)
            verifyScheduling(targetContext)
            verifyTaskForm(targetContext)
            verifyManagement(context, targetContext)
            verifyCalendar(targetContext)
            verifyQuickAdd(context, targetContext)
            val db=Room.inMemoryDatabaseBuilder(targetContext,PlanDb::class.java).build()
            try { verify(db) } finally { db.close() }
            output.putString("stream","PASS Dayloop migration, scheduling, task form, management, completion, progress, calendar and quick add checks")
            finish(Activity.RESULT_OK,output)
        } catch(e:Throwable) {
            output.putString("stream",e.stackTraceToString())
            finish(Activity.RESULT_CANCELED,output)
        }
    }
    private fun verify(db:PlanDb) {
        check(phoneOrientation(0)==android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT)
        check(phoneOrientation(90)==android.content.pm.ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE)
        check(phoneOrientation(270)==android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE)
        check((135..225).all { phoneOrientation(it)==null })
        check(phoneOrientation(-1)==null)
        val start=LocalDate.of(2028,2,28).toEpochDay()
        var now=start
        val repo=PlanRepository(db,targetContext::getString) {now}
        val page=repo.read()
        val dao=db.dao()
        page.tasks.forEach { task ->
            check(dao.schedule(task.id)==TaskSchedule.legacy(task.id,task.daily,start))
        }
        val chinese=targetContext.inLanguage(java.util.Locale.SIMPLIFIED_CHINESE)
        val english=targetContext.inLanguage(java.util.Locale.US)
        check(languageFor(java.util.Locale.TAIWAN)==java.util.Locale.SIMPLIFIED_CHINESE)
        check(languageFor(java.util.Locale.FRANCE)==java.util.Locale.ENGLISH)
        for (context in listOf(chinese,english,chinese)) {
            val labels=StarterLabels(context)
            val shown=labels.display(page)
            check(shown.tasks.first().title==context.getString(R.string.task_0))
            check(shown.entries.first().detail==context.getString(R.string.detail_0))
            check(shown.groups.first().name==context.getString(R.string.group_0))
            val custom=page.entries.first().copy(title="My 清单",note="原文 123",detail="custom")
            check(labels.display(page.copy(entries=listOf(custom))).entries.single()==custom.copy(category=shown.groups.first().name))
            check(context.getString(R.string.version_label,BuildConfig.VERSION_NAME).contains(BuildConfig.VERSION_NAME))
        }
        check(repo.read()==page)
        val goals=page.tasks.filterNot { it.daily }
        goals.forEach { repo.archive(it.id,true) }
        check(repo.read().entries.none { !it.daily })
        repo.save(Task(title="Goal",detail="",category=page.groups.first().id,icon=0,daily=false))
        val newGoal=repo.read().entries.single { !it.daily }
        check(dao.schedule(newGoal.task)==TaskSchedule(newGoal.task,ScheduleKind.RANGE,start,null,CompletionMode.ONCE))
        check(!newGoal.done)
        repo.mark(newGoal,false)
        check(repo.read().entries.single { !it.daily }.done)
        repo.archive(newGoal.task,true)
        goals.forEach { repo.archive(it.id,false) }
        check(page.entries.size==15 && page.groups.size==4 && page.entries.count {it.daily}==9)
        val a=page.entries.first {it.daily}
        val b=page.entries.first {!it.daily}
        val longNote="长备注开头\n"+"今天的读书笔记。📝\n".repeat(8000)+"最后一行"
        repo.note(a,longNote)
        check(repo.read().entries.first { it.task==a.task }.note==longNote)
        repo.mark(a,false)
        repo.mark(b,false)
        check(dao.completions(a.task).single().let { !it.shared && it.day==start && it.completedAtMillis!=null })
        check(dao.completions(b.task).single().let { it.shared && it.day==start && it.completedAtMillis!=null })
        repo.note(b,"记录🗓️\n第二行")
        now++
        check(repo.read(start).entries.first { it.task==a.task }.note==longNote)
        repo.note(a,"昨晚")
        check(repo.read().entries.none {it.note.isNotEmpty()})
        check(repo.read().entries.filter {it.done}.single().task==b.task)
        check(repo.read(start).entries.first {it.task==a.task}.note=="昨晚")
        check(runCatching {repo.mark(a,false)}.isFailure)
        repo.mark(repo.read(start).entries.first {it.task==b.task},true)
        check(repo.read(start).entries.first {it.task==b.task}.let {!it.done && it.note=="记录🗓️\n第二行"})
        now+=4
        check(repo.read().entries.first {it.task==b.task}.done)
        check(repo.read(start+3).entries.first {it.task==b.task}.done)
        repo.save(page.tasks.first {it.id==b.task}.copy(title="新标题",daily=true))
        check(dao.schedule(b.task)==TaskSchedule.legacy(b.task,true,now))
        check(dao.completions(b.task).single().let { !it.shared && it.day==now })
        check(repo.read().entries.first {it.task==b.task}.done)
        check(repo.read(start).entries.first {it.task==b.task}.title==b.title)
        repo.note(repo.read().entries.first {it.task==a.task},"保留")
        repo.archive(a.task,true)
        check(repo.read().entries.size==14)
        repo.archive(a.task,false)
        check(repo.read().entries.first {it.task==a.task}.note=="保留")
        repo.archive(a.task,true)
        now++
        check(repo.read().entries.none {it.done})
        repo.archive(a.task,false)
        check(repo.read().entries.first {it.task==a.task}.note.isEmpty())
        val c=page.groups.first()
        repo.save(c.copy(name="健康",color=4))
        check(repo.read(start).entries.first().category==c.name)
        repo.save(Category(name="生活",color=0,icon=1))
        val group=repo.read().groups.last()
        repo.save(Task(title="样例",detail="测试",category=group.id,icon=1,daily=true))
        val task=repo.read().tasks.last()
        repo.mark(repo.read().entries.last(),false)
        val completedAt=checkNotNull(dao.completionTime(task.id,now))
        repo.save(task.copy(daily=false))
        check(dao.schedule(task.id)==TaskSchedule.legacy(task.id,false,now))
        check(dao.completions(task.id).single()==TaskCompletion(task.id,now,true,completedAt))
        val order=repo.read().tasks.map {it.id}.reversed()
        repo.order(order)
        now++
        check(repo.read().entries.first().let {it.task==task.id && it.done})
        repo.mark(repo.read().entries.first(),false)
        check(dao.completions(task.id).isEmpty())
        now++
        check(!repo.read().entries.first().done)
        order.forEach {repo.archive(it,true)}
        now++
        check(repo.read().entries.isEmpty() && repo.read().tasks.size==17)
        now--
        check(repo.read().locked && runCatching {repo.archive(a.task,false)}.isFailure)
    }
}
